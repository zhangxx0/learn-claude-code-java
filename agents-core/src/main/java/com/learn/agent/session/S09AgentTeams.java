package com.learn.agent.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.AnthropicConfig;
import com.learn.agent.client.model.*;
import com.learn.agent.support.MessageBus;
import com.learn.agent.support.TeammateManager;
import com.learn.agent.tool.*;

import java.nio.file.Path;
import java.util.*;

/**
 * S09: Agent Teams
 *
 * Persistent named agents with file-based JSONL inboxes. Each teammate runs
 * its own agent loop in a separate thread. Communication via append-only inboxes.
 *
 * Key insight: "Teammates that can talk to each other."
 */
public class S09AgentTeams {
    private final AnthropicClient client;
    private final ToolRegistry tools;
    private final MessageBus bus;
    private final TeammateManager team;
    private final String system;
    private final ObjectMapper mapper = new ObjectMapper();

    public S09AgentTeams() {
        AnthropicConfig config = new AnthropicConfig();
        this.client = new AnthropicClient(config);
        Path workDir = Path.of(System.getProperty("user.dir"));
        Path teamDir = workDir.resolve(".team");
        this.bus = new MessageBus(teamDir.resolve("inbox"));
        this.team = new TeammateManager(teamDir, client, bus, workDir);
        this.system = "You are a team lead at " + workDir + ". Spawn teammates and communicate via inboxes.";
        this.tools = new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir))
                .register(new SpawnTool())
                .register(new ListTeammatesTool())
                .register(new SendMessageTool())
                .register(new ReadInboxTool())
                .register(new BroadcastTool());
    }

    private class SpawnTool implements Tool {
        @Override public String name() { return "spawn_teammate"; }
        @Override public String description() { return "Spawn a persistent teammate that runs in its own thread."; }
        @Override public JsonNode inputSchema() {
            ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
            ObjectNode p = s.putObject("properties");
            p.putObject("name").put("type", "string");
            p.putObject("role").put("type", "string");
            p.putObject("prompt").put("type", "string");
            s.putArray("required").add("name").add("role").add("prompt");
            return s;
        }
        @Override public String execute(JsonNode input) {
            return team.spawn(input.get("name").asText(), input.get("role").asText(), input.get("prompt").asText());
        }
    }

    private class ListTeammatesTool implements Tool {
        @Override public String name() { return "list_teammates"; }
        @Override public String description() { return "List all teammates with name, role, status."; }
        @Override public JsonNode inputSchema() { ObjectNode s = mapper.createObjectNode(); s.put("type", "object"); s.putObject("properties"); return s; }
        @Override public String execute(JsonNode input) { return team.listAll(); }
    }

    private class SendMessageTool implements Tool {
        @Override public String name() { return "send_message"; }
        @Override public String description() { return "Send a message to a teammate's inbox."; }
        @Override public JsonNode inputSchema() {
            ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
            ObjectNode p = s.putObject("properties");
            p.putObject("to").put("type", "string");
            p.putObject("content").put("type", "string");
            var mt = p.putObject("msg_type"); mt.put("type", "string");
            var en = mt.putArray("enum"); MessageBus.getValidMsgTypes().forEach(en::add);
            s.putArray("required").add("to").add("content");
            return s;
        }
        @Override public String execute(JsonNode input) {
            return bus.send("lead", input.get("to").asText(), input.get("content").asText(),
                    input.has("msg_type") ? input.get("msg_type").asText() : "message");
        }
    }

    private class ReadInboxTool implements Tool {
        @Override public String name() { return "read_inbox"; }
        @Override public String description() { return "Read and drain the lead's inbox."; }
        @Override public JsonNode inputSchema() { ObjectNode s = mapper.createObjectNode(); s.put("type", "object"); s.putObject("properties"); return s; }
        @Override public String execute(JsonNode input) {
            try { return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(bus.readInbox("lead")); }
            catch (Exception e) { return "Error: " + e.getMessage(); }
        }
    }

    private class BroadcastTool implements Tool {
        @Override public String name() { return "broadcast"; }
        @Override public String description() { return "Send a message to all teammates."; }
        @Override public JsonNode inputSchema() {
            ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
            s.putObject("properties").putObject("content").put("type", "string");
            s.putArray("required").add("content");
            return s;
        }
        @Override public String execute(JsonNode input) {
            return bus.broadcast("lead", input.get("content").asText(), team.memberNames());
        }
    }

    public void agentLoop(List<Map<String, Object>> messages) throws Exception {
        while (true) {
            List<Map<String, Object>> inbox = bus.readInbox("lead");
            if (!inbox.isEmpty()) {
                try {
                    messages.add(Map.of("role", "user", "content",
                            "<inbox>" + mapper.writerWithDefaultPrettyPrinter().writeValueAsString(inbox) + "</inbox>"));
                } catch (Exception e) { /* ignore */ }
            }

            MessageRequest request = new MessageRequest();
            request.setSystem(system);
            request.setMessages(messages);
            request.setTools(tools.definitions());
            request.setMaxTokens(8000);

            MessageResponse response = client.createMessage(request);
            Map<String, Object> assistantMsg = new HashMap<>();
            assistantMsg.put("role", "assistant");
            assistantMsg.put("content", response.getContent());
            messages.add(assistantMsg);

            if (!response.isToolUse()) return;

            List<Map<String, Object>> results = new ArrayList<>();
            for (ContentBlock block : response.getContent()) {
                if (block.isToolUse()) {
                    String output = tools.execute(block.getName(), block.getInput());
                    System.out.println("> " + block.getName() + ":");
                    System.out.println(output.substring(0, Math.min(200, output.length())));
                    Map<String, Object> result = new HashMap<>();
                    result.put("type", "tool_result");
                    result.put("tool_use_id", block.getId());
                    result.put("content", output);
                    results.add(result);
                }
            }
            messages.add(Map.of("role", "user", "content", results));
        }
    }

    public static void main(String[] args) throws Exception {
        S09AgentTeams agent = new S09AgentTeams();
        List<Map<String, Object>> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("\033[36ms09 >> \033[0m");
            System.out.flush();
            if (!scanner.hasNextLine()) break;
            String query = scanner.nextLine().trim();
            if (query.isEmpty() || query.equalsIgnoreCase("q") || query.equalsIgnoreCase("exit")) break;
            if ("/team".equals(query)) { System.out.println(agent.team.listAll()); continue; }
            if ("/inbox".equals(query)) {
                try { System.out.println(agent.mapper.writerWithDefaultPrettyPrinter().writeValueAsString(agent.bus.readInbox("lead"))); }
                catch (Exception e) { System.out.println("Error: " + e.getMessage()); }
                continue;
            }
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", query);
            history.add(userMsg);
            agent.agentLoop(history);
            Map<String, Object> lastMsg = history.get(history.size() - 1);
            Object content = lastMsg.get("content");
            if (content instanceof List<?> blocks) {
                for (Object b : blocks) {
                    if (b instanceof ContentBlock cb && cb.isText()) System.out.println(cb.getText());
                }
            }
            System.out.println();
        }
    }
}
