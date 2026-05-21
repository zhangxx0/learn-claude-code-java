package com.learn.agent;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.AnthropicConfig;
import com.learn.agent.client.model.*;
import com.learn.agent.support.*;
import com.learn.agent.tool.*;

import java.nio.file.Path;
import java.util.*;

/**
 * SFullAgent - The Complete Agent
 *
 * Combines all harness mechanisms:
 * - Agent loop (S01)
 * - Multi-tool dispatch (S02)
 * - Todo tracking with nag reminder (S03)
 * - Subagent delegation (S04)
 * - Skill loading (S05)
 * - Context compaction (S06)
 * - Persistent task system (S07)
 * - Background tasks (S08)
 *
 * (S09-S12 team features are omitted for simplicity in the full agent,
 *  as they require multi-agent orchestration)
 */
public class SFullAgent {
    private final AnthropicClient client;
    private final ToolRegistry tools;
    private final TodoManager todoManager;
    private final SkillLoader skillLoader;
    private final ContextCompactor compactor;
    private final TaskManager taskManager;
    private final BackgroundManager backgroundManager;
    private final String system;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Path workDir;

    public SFullAgent() {
        AnthropicConfig config = new AnthropicConfig();
        this.client = new AnthropicClient(config);
        this.workDir = Path.of(System.getProperty("user.dir"));
        this.todoManager = new TodoManager();
        this.skillLoader = new SkillLoader(workDir.resolve("skills"));
        this.compactor = new ContextCompactor(client, workDir, 50000);
        this.taskManager = new TaskManager(workDir.resolve(".tasks"));
        this.backgroundManager = new BackgroundManager(workDir);

        this.system = "You are a full-featured coding agent at " + workDir + ".\n" +
                "You have: bash, file tools, todo tracking, subagent delegation, skill loading, " +
                "task management, and background execution.\n" +
                "Use todo to plan multi-step work. Use task tools for persistent tracking.\n" +
                "Use background_run for long commands. Use load_skill for specialized knowledge.\n\n" +
                "Skills available:\n" + skillLoader.getDescriptions();

        this.tools = new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir))
                .register(createTodoTool())
                .register(createTaskTool())
                .register(createLoadSkillTool())
                .register(createSubagentTool())
                .register(createBackgroundRunTool())
                .register(createCheckBackgroundTool())
                .register(createCompactTool())
                .register(createTaskCreateTool())
                .register(createTaskUpdateTool())
                .register(createTaskListTool())
                .register(createTaskGetTool());
    }

    public void agentLoop(List<Map<String, Object>> messages) throws Exception {
        int roundsSinceTodo = 0;
        while (true) {
            // Context compaction
            compactor.microCompact(messages);
            if (compactor.shouldAutoCompact(messages)) {
                System.out.println("[auto_compact triggered]");
                List<Map<String, Object>> compressed = compactor.autoCompact(messages);
                messages.clear();
                messages.addAll(compressed);
            }

            // Drain background notifications
            List<Map<String, String>> notifs = backgroundManager.drainNotifications();
            if (!notifs.isEmpty()) {
                StringBuilder notifText = new StringBuilder();
                for (Map<String, String> n : notifs) {
                    notifText.append("[bg:").append(n.get("task_id")).append("] ")
                            .append(n.get("status")).append(": ").append(n.get("result")).append("\n");
                }
                messages.add(Map.of("role", "user", "content",
                        "<background-results>\n" + notifText + "</background-results>"));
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
            boolean usedTodo = false;
            boolean manualCompact = false;
            for (ContentBlock block : response.getContent()) {
                if (block.isToolUse()) {
                    String output;
                    if ("compact".equals(block.getName())) {
                        manualCompact = true;
                        output = "Compressing...";
                    } else {
                        output = tools.execute(block.getName(), block.getInput());
                    }
                    System.out.println("> " + block.getName() + ":");
                    System.out.println(output.substring(0, Math.min(200, output.length())));
                    Map<String, Object> result = new HashMap<>();
                    result.put("type", "tool_result");
                    result.put("tool_use_id", block.getId());
                    result.put("content", output);
                    results.add(result);
                    if ("todo".equals(block.getName())) usedTodo = true;
                }
            }

            roundsSinceTodo = usedTodo ? 0 : roundsSinceTodo + 1;
            if (roundsSinceTodo >= 3) {
                Map<String, Object> reminder = new HashMap<>();
                reminder.put("type", "text");
                reminder.put("text", "<reminder>Update your todos.</reminder>");
                results.add(reminder);
            }

            messages.add(Map.of("role", "user", "content", results));

            if (manualCompact) {
                System.out.println("[manual compact]");
                List<Map<String, Object>> compressed = compactor.autoCompact(messages);
                messages.clear();
                messages.addAll(compressed);
                return;
            }
        }
    }

    // -- Tool factories --

    private Tool createTodoTool() {
        return new Tool() {
            @Override public String name() { return "todo"; }
            @Override public String description() { return "Update task list. Track progress on multi-step tasks."; }
            @Override public JsonNode inputSchema() {
                ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
                ObjectNode p = s.putObject("properties");
                ObjectNode items = p.putObject("items"); items.put("type", "array");
                ObjectNode itemSchema = items.putObject("items"); itemSchema.put("type", "object");
                ObjectNode ip = itemSchema.putObject("properties");
                ip.putObject("id").put("type", "string");
                ip.putObject("text").put("type", "string");
                var st = ip.putObject("status"); st.put("type", "string"); st.putArray("enum").add("pending").add("in_progress").add("completed");
                itemSchema.putArray("required").add("id").add("text").add("status");
                s.putArray("required").add("items");
                return s;
            }
            @Override public String execute(JsonNode input) {
                try {
                    List<Map<String, String>> items = mapper.convertValue(input.get("items"), new TypeReference<>() {});
                    return todoManager.update(items);
                } catch (Exception e) { return "Error: " + e.getMessage(); }
            }
        };
    }

    private Tool createTaskTool() {
        return new Tool() {
            @Override public String name() { return "task"; }
            @Override public String description() { return "Spawn a subagent with fresh context."; }
            @Override public JsonNode inputSchema() {
                ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
                ObjectNode p = s.putObject("properties");
                p.putObject("prompt").put("type", "string");
                p.putObject("description").put("type", "string");
                s.putArray("required").add("prompt");
                return s;
            }
            @Override public String execute(JsonNode input) {
                try { return runSubagent(input.get("prompt").asText()); }
                catch (Exception e) { return "Error: " + e.getMessage(); }
            }
        };
    }

    private Tool createLoadSkillTool() {
        return new Tool() {
            @Override public String name() { return "load_skill"; }
            @Override public String description() { return "Load specialized knowledge by name."; }
            @Override public JsonNode inputSchema() {
                ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
                s.putObject("properties").putObject("name").put("type", "string");
                s.putArray("required").add("name");
                return s;
            }
            @Override public String execute(JsonNode input) { return skillLoader.getContent(input.get("name").asText()); }
        };
    }

    private Tool createSubagentTool() {
        return createTaskTool(); // alias handled by createTaskTool
    }

    private Tool createBackgroundRunTool() {
        return new Tool() {
            @Override public String name() { return "background_run"; }
            @Override public String description() { return "Run command in background. Returns task_id immediately."; }
            @Override public JsonNode inputSchema() {
                ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
                s.putObject("properties").putObject("command").put("type", "string");
                s.putArray("required").add("command");
                return s;
            }
            @Override public String execute(JsonNode input) { return backgroundManager.run(input.get("command").asText()); }
        };
    }

    private Tool createCheckBackgroundTool() {
        return new Tool() {
            @Override public String name() { return "check_background"; }
            @Override public String description() { return "Check background task status."; }
            @Override public JsonNode inputSchema() {
                ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
                s.putObject("properties").putObject("task_id").put("type", "string");
                return s;
            }
            @Override public String execute(JsonNode input) {
                return backgroundManager.check(input.has("task_id") ? input.get("task_id").asText() : null);
            }
        };
    }

    private Tool createCompactTool() {
        return new Tool() {
            @Override public String name() { return "compact"; }
            @Override public String description() { return "Trigger manual conversation compression."; }
            @Override public JsonNode inputSchema() {
                ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
                s.putObject("properties").putObject("focus").put("type", "string");
                return s;
            }
            @Override public String execute(JsonNode input) { return "Manual compression requested."; }
        };
    }

    private Tool createTaskCreateTool() {
        return new Tool() {
            @Override public String name() { return "task_create"; }
            @Override public String description() { return "Create a persistent task."; }
            @Override public JsonNode inputSchema() {
                ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
                ObjectNode p = s.putObject("properties");
                p.putObject("subject").put("type", "string");
                p.putObject("description").put("type", "string");
                s.putArray("required").add("subject");
                return s;
            }
            @Override public String execute(JsonNode input) {
                try { return taskManager.create(input.get("subject").asText(), input.has("description") ? input.get("description").asText() : ""); }
                catch (Exception e) { return "Error: " + e.getMessage(); }
            }
        };
    }

    private Tool createTaskUpdateTool() {
        return new Tool() {
            @Override public String name() { return "task_update"; }
            @Override public String description() { return "Update a task's status."; }
            @Override public JsonNode inputSchema() {
                ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
                ObjectNode p = s.putObject("properties");
                p.putObject("task_id").put("type", "integer");
                var st = p.putObject("status"); st.put("type", "string"); st.putArray("enum").add("pending").add("in_progress").add("completed");
                s.putArray("required").add("task_id");
                return s;
            }
            @Override public String execute(JsonNode input) {
                try { return taskManager.update(input.get("task_id").asInt(), input.has("status") ? input.get("status").asText() : null, null, null); }
                catch (Exception e) { return "Error: " + e.getMessage(); }
            }
        };
    }

    private Tool createTaskListTool() {
        return new Tool() {
            @Override public String name() { return "task_list"; }
            @Override public String description() { return "List all persistent tasks."; }
            @Override public JsonNode inputSchema() { ObjectNode s = mapper.createObjectNode(); s.put("type", "object"); s.putObject("properties"); return s; }
            @Override public String execute(JsonNode input) {
                try { return taskManager.listAll(); } catch (Exception e) { return "Error: " + e.getMessage(); }
            }
        };
    }

    private Tool createTaskGetTool() {
        return new Tool() {
            @Override public String name() { return "task_get"; }
            @Override public String description() { return "Get task details by ID."; }
            @Override public JsonNode inputSchema() {
                ObjectNode s = mapper.createObjectNode(); s.put("type", "object");
                s.putObject("properties").putObject("task_id").put("type", "integer");
                s.putArray("required").add("task_id");
                return s;
            }
            @Override public String execute(JsonNode input) {
                try { return taskManager.get(input.get("task_id").asInt()); } catch (Exception e) { return "Error: " + e.getMessage(); }
            }
        };
    }

    private String runSubagent(String prompt) throws Exception {
        String subSystem = "You are a coding subagent at " + workDir + ". Complete the given task, then summarize.";
        ToolRegistry childTools = new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir));

        List<Map<String, Object>> subMessages = new ArrayList<>();
        subMessages.add(Map.of("role", "user", "content", prompt));

        MessageResponse response = null;
        for (int i = 0; i < 30; i++) {
            MessageRequest request = new MessageRequest();
            request.setSystem(subSystem);
            request.setMessages(subMessages);
            request.setTools(childTools.definitions());
            request.setMaxTokens(8000);
            response = client.createMessage(request);

            Map<String, Object> aMsg = new HashMap<>();
            aMsg.put("role", "assistant");
            aMsg.put("content", response.getContent());
            subMessages.add(aMsg);

            if (!response.isToolUse()) break;

            List<Map<String, Object>> results = new ArrayList<>();
            for (ContentBlock block : response.getContent()) {
                if (block.isToolUse()) {
                    String output = childTools.execute(block.getName(), block.getInput());
                    results.add(Map.of("type", "tool_result", "tool_use_id", block.getId(),
                            "content", output.length() > 50000 ? output.substring(0, 50000) : output));
                }
            }
            subMessages.add(Map.of("role", "user", "content", results));
        }
        return response != null ? (response.getTextContent().isEmpty() ? "(no summary)" : response.getTextContent()) : "(no summary)";
    }

    public static void main(String[] args) throws Exception {
        SFullAgent agent = new SFullAgent();
        List<Map<String, Object>> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);
        System.out.println("Full Agent (all mechanisms combined). Type 'q' to exit.");
        while (true) {
            System.out.print("\033[36mfull >> \033[0m");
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
