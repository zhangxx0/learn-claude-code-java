package com.learn.agent.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.AnthropicConfig;
import com.learn.agent.client.model.*;
import com.learn.agent.tool.*;

import java.nio.file.Path;
import java.util.*;

/**
 * S04: Subagents
 *
 * Spawn a child agent with fresh messages=[]. The child works in its own
 * context, sharing the filesystem, then returns only a summary to the parent.
 *
 * Key insight: "Process isolation gives context isolation for free."
 */
public class S04Subagent {
    private final AnthropicClient client;
    private final ToolRegistry parentTools;
    private final ToolRegistry childTools;
    private final String system;
    private final String subagentSystem;
    private final Path workDir;
    private final ObjectMapper mapper = new ObjectMapper();

    public S04Subagent() {
        AnthropicConfig config = new AnthropicConfig();
        this.client = new AnthropicClient(config);
        this.workDir = Path.of(System.getProperty("user.dir"));
        this.system = "You are a coding agent at " + workDir + ". Use the task tool to delegate exploration or subtasks.";
        this.subagentSystem = "You are a coding subagent at " + workDir + ". Complete the given task, then summarize your findings.";

        // Child gets base tools (no task tool - no recursive spawning)
        this.childTools = new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir));

        // Parent gets base tools + task dispatcher
        this.parentTools = new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir))
                .register(new TaskTool());
    }

    /**
     * Task tool: spawns a subagent with fresh context.
     */
    private class TaskTool implements Tool {
        @Override public String name() { return "task"; }
        @Override public String description() {
            return "Spawn a subagent with fresh context. It shares the filesystem but not conversation history.";
        }

        @Override
        public JsonNode inputSchema() {
            ObjectNode schema = mapper.createObjectNode();
            schema.put("type", "object");
            ObjectNode props = schema.putObject("properties");
            props.putObject("prompt").put("type", "string");
            props.putObject("description").put("type", "string").put("description", "Short description of the task");
            schema.putArray("required").add("prompt");
            return schema;
        }

        @Override
        public String execute(JsonNode input) {
            String prompt = input.get("prompt").asText();
            String desc = input.has("description") ? input.get("description").asText() : "subtask";
            System.out.println("> task (" + desc + "): " + prompt.substring(0, Math.min(80, prompt.length())));
            try {
                return runSubagent(prompt);
            } catch (Exception e) {
                return "Error: " + e.getMessage();
            }
        }
    }

    /**
     * Subagent: fresh context, filtered tools, summary-only return.
     */
    private String runSubagent(String prompt) throws Exception {
        List<Map<String, Object>> subMessages = new ArrayList<>();
        Map<String, Object> userMsg = new HashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", prompt);
        subMessages.add(userMsg);

        MessageResponse response = null;
        for (int i = 0; i < 30; i++) { // safety limit
            MessageRequest request = new MessageRequest();
            request.setSystem(subagentSystem);
            request.setMessages(subMessages);
            request.setTools(childTools.definitions());
            request.setMaxTokens(8000);

            response = client.createMessage(request);

            Map<String, Object> assistantMsg = new HashMap<>();
            assistantMsg.put("role", "assistant");
            assistantMsg.put("content", response.getContent());
            subMessages.add(assistantMsg);

            if (!response.isToolUse()) break;

            List<Map<String, Object>> results = new ArrayList<>();
            for (ContentBlock block : response.getContent()) {
                if (block.isToolUse()) {
                    String output = childTools.execute(block.getName(), block.getInput());
                    Map<String, Object> result = new HashMap<>();
                    result.put("type", "tool_result");
                    result.put("tool_use_id", block.getId());
                    result.put("content", output.length() > 50000 ? output.substring(0, 50000) : output);
                    results.add(result);
                }
            }
            Map<String, Object> resultMsg = new HashMap<>();
            resultMsg.put("role", "user");
            resultMsg.put("content", results);
            subMessages.add(resultMsg);
        }

        // Only the final text returns to the parent
        if (response != null) {
            String text = response.getTextContent();
            return text.isEmpty() ? "(no summary)" : text;
        }
        return "(no summary)";
    }

    public void agentLoop(List<Map<String, Object>> messages) throws Exception {
        while (true) {
            MessageRequest request = new MessageRequest();
            request.setSystem(system);
            request.setMessages(messages);
            request.setTools(parentTools.definitions());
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
                    String output = parentTools.execute(block.getName(), block.getInput());
                    System.out.println("  " + output.substring(0, Math.min(200, output.length())));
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
        S04Subagent agent = new S04Subagent();
        List<Map<String, Object>> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("\033[36ms04 >> \033[0m");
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
