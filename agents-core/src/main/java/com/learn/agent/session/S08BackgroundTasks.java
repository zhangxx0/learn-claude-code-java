package com.learn.agent.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.AnthropicConfig;
import com.learn.agent.client.model.*;
import com.learn.agent.support.BackgroundManager;
import com.learn.agent.tool.*;

import java.nio.file.Path;
import java.util.*;

/**
 * S08: Background Tasks
 *
 * Run commands in background threads. A notification queue is drained
 * before each LLM call to deliver results.
 *
 * Key insight: "Fire and forget -- the agent doesn't block while the command runs."
 */
public class S08BackgroundTasks {
    private final AnthropicClient client;
    private final ToolRegistry tools;
    private final BackgroundManager bg;
    private final String system;
    private final ObjectMapper mapper = new ObjectMapper();

    public S08BackgroundTasks() {
        AnthropicConfig config = new AnthropicConfig();
        this.client = new AnthropicClient(config);
        Path workDir = Path.of(System.getProperty("user.dir"));
        this.bg = new BackgroundManager(workDir);
        this.system = "You are a coding agent at " + workDir + ". Use background_run for long-running commands.";
        this.tools = new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir))
                .register(new BackgroundRunTool())
                .register(new CheckBackgroundTool());
    }

    private class BackgroundRunTool implements Tool {
        @Override public String name() { return "background_run"; }
        @Override public String description() { return "Run command in background thread. Returns task_id immediately."; }
        @Override public JsonNode inputSchema() {
            ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
            s.putObject("properties").putObject("command").put("type", "string");
            s.putArray("required").add("command");
            return s;
        }
        @Override public String execute(JsonNode input) {
            return bg.run(input.get("command").asText());
        }
    }

    private class CheckBackgroundTool implements Tool {
        @Override public String name() { return "check_background"; }
        @Override public String description() { return "Check background task status. Omit task_id to list all."; }
        @Override public JsonNode inputSchema() {
            ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
            s.putObject("properties").putObject("task_id").put("type", "string");
            return s;
        }
        @Override public String execute(JsonNode input) {
            String taskId = input.has("task_id") ? input.get("task_id").asText() : null;
            return bg.check(taskId);
        }
    }

    public void agentLoop(List<Map<String, Object>> messages) throws Exception {
        while (true) {
            // Drain background notifications and inject before LLM call
            List<Map<String, String>> notifs = bg.drainNotifications();
            if (!notifs.isEmpty() && !messages.isEmpty()) {
                StringBuilder notifText = new StringBuilder();
                for (Map<String, String> n : notifs) {
                    notifText.append("[bg:").append(n.get("task_id")).append("] ")
                            .append(n.get("status")).append(": ").append(n.get("result")).append("\n");
                }
                Map<String, Object> notifMsg = new HashMap<>();
                notifMsg.put("role", "user");
                notifMsg.put("content", "<background-results>\n" + notifText + "</background-results>");
                messages.add(notifMsg);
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
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", results);
            messages.add(userMsg);
        }
    }

    public static void main(String[] args) throws Exception {
        S08BackgroundTasks agent = new S08BackgroundTasks();
        List<Map<String, Object>> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("\033[36ms08 >> \033[0m");
            System.out.flush();
            if (!scanner.hasNextLine()) break;
            String query = scanner.nextLine().trim();
            if (query.isEmpty() || query.equalsIgnoreCase("q") || query.equalsIgnoreCase("exit")) break;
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
