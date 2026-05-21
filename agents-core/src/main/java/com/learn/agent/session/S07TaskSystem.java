package com.learn.agent.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.AnthropicConfig;
import com.learn.agent.client.model.*;
import com.learn.agent.support.TaskManager;
import com.learn.agent.tool.*;

import java.nio.file.Path;
import java.util.*;

/**
 * S07: Task System
 *
 * Tasks persist as JSON files in .tasks/ so they survive context compression.
 * Each task has a dependency graph (blockedBy).
 *
 * Key insight: "State that survives compression -- because it's outside the conversation."
 */
public class S07TaskSystem {
    private final AnthropicClient client;
    private final ToolRegistry tools;
    private final TaskManager taskManager;
    private final String system;
    private final ObjectMapper mapper = new ObjectMapper();

    public S07TaskSystem() {
        AnthropicConfig config = new AnthropicConfig();
        this.client = new AnthropicClient(config);
        Path workDir = Path.of(System.getProperty("user.dir"));
        this.taskManager = new TaskManager(workDir.resolve(".tasks"));
        this.system = "You are a coding agent at " + workDir + ". Use task tools to plan and track work.";
        this.tools = new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir))
                .register(new TaskCreateTool())
                .register(new TaskUpdateTool())
                .register(new TaskListTool())
                .register(new TaskGetTool());
    }

    private class TaskCreateTool implements Tool {
        @Override public String name() { return "task_create"; }
        @Override public String description() { return "Create a new task."; }
        @Override public JsonNode inputSchema() {
            ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
            ObjectNode p = s.putObject("properties");
            p.putObject("subject").put("type", "string");
            p.putObject("description").put("type", "string");
            s.putArray("required").add("subject");
            return s;
        }
        @Override public String execute(JsonNode input) {
            try {
                return taskManager.create(input.get("subject").asText(), input.has("description") ? input.get("description").asText() : "");
            } catch (Exception e) { return "Error: " + e.getMessage(); }
        }
    }

    private class TaskUpdateTool implements Tool {
        @Override public String name() { return "task_update"; }
        @Override public String description() { return "Update a task's status or dependencies."; }
        @Override public JsonNode inputSchema() {
            ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
            ObjectNode p = s.putObject("properties");
            p.putObject("task_id").put("type", "integer");
            ObjectNode st = p.putObject("status"); st.put("type", "string"); st.putArray("enum").add("pending").add("in_progress").add("completed");
            ObjectNode ab = p.putObject("addBlockedBy"); ab.put("type", "array"); ab.putObject("items").put("type", "integer");
            ObjectNode rb = p.putObject("removeBlockedBy"); rb.put("type", "array"); rb.putObject("items").put("type", "integer");
            s.putArray("required").add("task_id");
            return s;
        }
        @Override public String execute(JsonNode input) {
            try {
                int id = input.get("task_id").asInt();
                String status = input.has("status") ? input.get("status").asText() : null;
                List<Integer> add = input.has("addBlockedBy") ? jsonArrayToIntList(input.get("addBlockedBy")) : null;
                List<Integer> remove = input.has("removeBlockedBy") ? jsonArrayToIntList(input.get("removeBlockedBy")) : null;
                return taskManager.update(id, status, add, remove);
            } catch (Exception e) { return "Error: " + e.getMessage(); }
        }
    }

    private class TaskListTool implements Tool {
        @Override public String name() { return "task_list"; }
        @Override public String description() { return "List all tasks with status summary."; }
        @Override public JsonNode inputSchema() {
            ObjectNode s = mapper.createObjectNode(); s.put("type", "object"); s.putObject("properties");
            return s;
        }
        @Override public String execute(JsonNode input) {
            try { return taskManager.listAll(); } catch (Exception e) { return "Error: " + e.getMessage(); }
        }
    }

    private class TaskGetTool implements Tool {
        @Override public String name() { return "task_get"; }
        @Override public String description() { return "Get full details of a task by ID."; }
        @Override public JsonNode inputSchema() {
            ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
            ObjectNode p = s.putObject("properties");
            p.putObject("task_id").put("type", "integer");
            s.putArray("required").add("task_id");
            return s;
        }
        @Override public String execute(JsonNode input) {
            try { return taskManager.get(input.get("task_id").asInt()); } catch (Exception e) { return "Error: " + e.getMessage(); }
        }
    }

    private List<Integer> jsonArrayToIntList(JsonNode node) {
        List<Integer> list = new ArrayList<>();
        if (node != null && node.isArray()) {
            for (JsonNode n : node) list.add(n.asInt());
        }
        return list;
    }

    public void agentLoop(List<Map<String, Object>> messages) throws Exception {
        while (true) {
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
        S07TaskSystem agent = new S07TaskSystem();
        List<Map<String, Object>> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("\033[36ms07 >> \033[0m");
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
