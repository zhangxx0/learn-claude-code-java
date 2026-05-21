package com.learn.agent.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.AnthropicConfig;
import com.learn.agent.client.model.*;
import com.learn.agent.support.TaskManager;
import com.learn.agent.tool.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * S12: Worktree + Task Isolation
 *
 * Directory-level isolation for parallel task execution.
 * Tasks are the control plane and worktrees are the execution plane.
 *
 * Key insight: "Isolate by directory, coordinate by task ID."
 */
public class S12WorktreeTaskIsolation {
    private final AnthropicClient client;
    private final ToolRegistry tools;
    private final TaskManager taskManager;
    private final String system;
    private final ObjectMapper mapper = new ObjectMapper();
    private final Path workDir;
    private final Path worktreeDir;

    public S12WorktreeTaskIsolation() {
        AnthropicConfig config = new AnthropicConfig();
        this.client = new AnthropicClient(config);
        this.workDir = Path.of(System.getProperty("user.dir"));
        this.worktreeDir = workDir.resolve(".worktrees");
        this.taskManager = new TaskManager(workDir.resolve(".tasks"));
        this.system = "You are a coding agent at " + workDir + ". " +
                "Use task + worktree tools for multi-task work. " +
                "For parallel or risky changes: create tasks, allocate worktree lanes, " +
                "run commands in those lanes.";
        try { Files.createDirectories(worktreeDir); } catch (Exception e) { /* ignore */ }

        this.tools = new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir))
                .register(createTool("task_create", "Create a new task.", List.of("subject"), input -> {
                    try { return taskManager.create(input.get("subject").asText(), input.has("description") ? input.get("description").asText() : ""); }
                    catch (Exception e) { return "Error: " + e.getMessage(); }
                }))
                .register(createTool("task_list", "List all tasks.", List.of(), input -> {
                    try { return taskManager.listAll(); } catch (Exception e) { return "Error: " + e.getMessage(); }
                }))
                .register(createTool("task_get", "Get task details by ID.", List.of("task_id"), input -> {
                    try { return taskManager.get(input.get("task_id").asInt()); } catch (Exception e) { return "Error: " + e.getMessage(); }
                }))
                .register(createTool("task_update", "Update task status.", List.of("task_id"), input -> {
                    try { return taskManager.update(input.get("task_id").asInt(), input.has("status") ? input.get("status").asText() : null, null, null); }
                    catch (Exception e) { return "Error: " + e.getMessage(); }
                }))
                .register(createTool("worktree_create", "Create a git worktree.", List.of("name"), input -> createWorktree(input)))
                .register(createTool("worktree_list", "List worktrees.", List.of(), input -> listWorktrees()))
                .register(createTool("worktree_run", "Run command in a worktree.", List.of("name", "command"), input -> runInWorktree(input)))
                .register(createTool("worktree_remove", "Remove a worktree.", List.of("name"), input -> removeWorktree(input)));
    }

    private String createWorktree(JsonNode input) {
        String name = input.get("name").asText();
        String baseRef = input.has("base_ref") ? input.get("base_ref").asText() : "HEAD";
        Path path = worktreeDir.resolve(name);
        String branch = "wt/" + name;
        try {
            runGit("worktree", "add", "-b", branch, path.toString(), baseRef);
            return "Created worktree '" + name + "' at " + path;
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    private String listWorktrees() {
        try {
            return runGit("worktree", "list");
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    private String runInWorktree(JsonNode input) {
        String name = input.get("name").asText();
        String command = input.get("command").asText();
        Path path = worktreeDir.resolve(name);
        if (!Files.isDirectory(path)) return "Error: Worktree '" + name + "' not found at " + path;
        try {
            ProcessBuilder pb;
            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                pb = new ProcessBuilder("cmd", "/c", command);
            } else {
                pb = new ProcessBuilder("sh", "-c", command);
            }
            pb.directory(path.toFile());
            pb.redirectErrorStream(true);
            Process process = pb.start();
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) output.append(line).append("\n");
            }
            process.waitFor(300, TimeUnit.SECONDS);
            String result = output.toString().trim();
            return result.isEmpty() ? "(no output)" : (result.length() > 50000 ? result.substring(0, 50000) : result);
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    private String removeWorktree(JsonNode input) {
        String name = input.get("name").asText();
        Path path = worktreeDir.resolve(name);
        try {
            boolean force = input.has("force") && input.get("force").asBoolean();
            List<String> args = new ArrayList<>(List.of("worktree", "remove"));
            if (force) args.add("--force");
            args.add(path.toString());
            runGit(args.toArray(new String[0]));
            return "Removed worktree '" + name + "'";
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    private String runGit(String... args) throws Exception {
        List<String> cmd = new ArrayList<>();
        cmd.add("git");
        cmd.addAll(Arrays.asList(args));
        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.directory(workDir.toFile());
        pb.redirectErrorStream(true);
        Process process = pb.start();
        StringBuilder output = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) output.append(line).append("\n");
        }
        boolean finished = process.waitFor(120, TimeUnit.SECONDS);
        if (!finished) { process.destroyForcibly(); throw new RuntimeException("git timeout"); }
        if (process.exitValue() != 0) throw new RuntimeException(output.toString().trim());
        return output.toString().trim().isEmpty() ? "(no output)" : output.toString().trim();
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
        S12WorktreeTaskIsolation agent = new S12WorktreeTaskIsolation();
        List<Map<String, Object>> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("\033[36ms12 >> \033[0m");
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
