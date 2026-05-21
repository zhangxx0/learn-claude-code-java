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
import java.util.concurrent.ConcurrentHashMap;

/**
 * S10: Team Protocols
 *
 * Shutdown protocol and plan approval protocol, both using the same
 * request_id correlation pattern. Builds on s09's team messaging.
 *
 * Key insight: "Same request_id correlation pattern, two domains."
 */
public class S10TeamProtocols {
    private final AnthropicClient client;
    private final ToolRegistry tools;
    private final MessageBus bus;
    private final TeammateManager team;
    private final String system;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, Map<String, Object>> shutdownRequests = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> planRequests = new ConcurrentHashMap<>();

    public S10TeamProtocols() {
        AnthropicConfig config = new AnthropicConfig();
        this.client = new AnthropicClient(config);
        Path workDir = Path.of(System.getProperty("user.dir"));
        Path teamDir = workDir.resolve(".team");
        this.bus = new MessageBus(teamDir.resolve("inbox"));
        this.team = new TeammateManager(teamDir, client, bus, workDir);
        this.system = "You are a team lead at " + workDir + ". Manage teammates with shutdown and plan approval protocols.";
        this.tools = new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir))
                .register(createTool("spawn_teammate", "Spawn a persistent teammate.",
                        List.of("name", "role", "prompt"), input ->
                        team.spawn(input.get("name").asText(), input.get("role").asText(), input.get("prompt").asText())))
                .register(createTool("list_teammates", "List all teammates.", List.of(), input -> team.listAll()))
                .register(createTool("send_message", "Send a message to a teammate.",
                        List.of("to", "content"), input ->
                        bus.send("lead", input.get("to").asText(), input.get("content").asText(),
                                input.has("msg_type") ? input.get("msg_type").asText() : "message")))
                .register(createTool("read_inbox", "Read and drain the lead's inbox.", List.of(), input -> {
                    try { return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(bus.readInbox("lead")); }
                    catch (Exception e) { return "Error: " + e.getMessage(); }
                }))
                .register(createTool("broadcast", "Send a message to all teammates.",
                        List.of("content"), input -> bus.broadcast("lead", input.get("content").asText(), team.memberNames())))
                .register(createTool("shutdown_request", "Request a teammate to shut down gracefully.",
                        List.of("teammate"), input -> handleShutdownRequest(input.get("teammate").asText())))
                .register(createTool("plan_approval", "Approve or reject a teammate's plan.",
                        List.of("request_id", "approve"), input ->
                        handlePlanReview(input.get("request_id").asText(), input.get("approve").asBoolean(),
                                input.has("feedback") ? input.get("feedback").asText() : "")));
    }

    private String handleShutdownRequest(String teammate) {
        String reqId = UUID.randomUUID().toString().substring(0, 8);
        shutdownRequests.put(reqId, Map.of("target", teammate, "status", "pending"));
        bus.send("lead", teammate, "Please shut down gracefully.", "shutdown_request",
                Map.of("request_id", reqId));
        return "Shutdown request " + reqId + " sent to '" + teammate + "' (status: pending)";
    }

    private String handlePlanReview(String requestId, boolean approve, String feedback) {
        Map<String, Object> req = planRequests.get(requestId);
        if (req == null) return "Error: Unknown plan request_id '" + requestId + "'";
        String status = approve ? "approved" : "rejected";
        planRequests.put(requestId, Map.of("from", req.get("from"), "status", status));
        bus.send("lead", (String) req.get("from"), feedback, "plan_approval_response",
                Map.of("request_id", requestId, "approve", approve, "feedback", feedback));
        return "Plan " + status + " for '" + req.get("from") + "'";
    }

    private Tool createTool(String name, String desc, List<String> required, java.util.function.Function<JsonNode, String> handler) {
        return new Tool() {
            @Override public String name() { return name; }
            @Override public String description() { return desc; }
            @Override public JsonNode inputSchema() {
                ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
                ObjectNode p = s.putObject("properties");
                for (String r : required) p.putObject(r).put("type", "string");
                if (!required.isEmpty()) { var arr = s.putArray("required"); required.forEach(arr::add); }
                return s;
            }
            @Override public String execute(JsonNode input) { return handler.apply(input); }
        };
    }

    public void agentLoop(List<Map<String, Object>> messages) throws Exception {
        while (true) {
            List<Map<String, Object>> inbox = bus.readInbox("lead");
            if (!inbox.isEmpty()) {
                messages.add(Map.of("role", "user", "content",
                        "<inbox>" + mapper.writeValueAsString(inbox) + "</inbox>"));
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
                    System.out.println("> " + block.getName() + ": " + output.substring(0, Math.min(200, output.length())));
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
        S10TeamProtocols agent = new S10TeamProtocols();
        List<Map<String, Object>> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("\033[36ms10 >> \033[0m");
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
