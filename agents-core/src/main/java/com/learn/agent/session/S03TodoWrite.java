package com.learn.agent.session;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.AnthropicConfig;
import com.learn.agent.client.model.*;
import com.learn.agent.support.TodoManager;
import com.learn.agent.tool.*;

import java.nio.file.Path;
import java.util.*;

/**
 * S03: TodoWrite
 *
 * The model tracks its own progress via a TodoManager. A nag reminder
 * forces it to keep updating when it forgets.
 *
 * Key insight: "The agent can track its own progress -- and I can see it."
 */
public class S03TodoWrite {
    private final AnthropicClient client;
    private final ToolRegistry tools;
    private final TodoManager todoManager;
    private final String system;
    private final ObjectMapper mapper = new ObjectMapper();

    public S03TodoWrite() {
        AnthropicConfig config = new AnthropicConfig();
        this.client = new AnthropicClient(config);
        this.todoManager = new TodoManager();
        Path workDir = Path.of(System.getProperty("user.dir"));
        this.system = "You are a coding agent at " + workDir + ".\n" +
                "Use the todo tool to plan multi-step tasks. Mark in_progress before starting, completed when done.\n" +
                "Prefer tools over prose.";
        this.tools = new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir))
                .register(new TodoTool());
    }

    /**
     * Custom tool that delegates to TodoManager.
     */
    private class TodoTool implements Tool {
        @Override public String name() { return "todo"; }
        @Override public String description() { return "Update task list. Track progress on multi-step tasks."; }

        @Override
        public JsonNode inputSchema() {
            ObjectNode schema = mapper.createObjectNode();
            schema.put("type", "object");
            ObjectNode props = schema.putObject("properties");
            ObjectNode itemsNode = props.putObject("items");
            itemsNode.put("type", "array");
            ObjectNode itemSchema = itemsNode.putObject("items");
            itemSchema.put("type", "object");
            ObjectNode itemProps = itemSchema.putObject("properties");
            itemProps.putObject("id").put("type", "string");
            itemProps.putObject("text").put("type", "string");
            ObjectNode statusNode = itemProps.putObject("status");
            statusNode.put("type", "string");
            statusNode.putArray("enum").add("pending").add("in_progress").add("completed");
            itemSchema.putArray("required").add("id").add("text").add("status");
            schema.putArray("required").add("items");
            return schema;
        }

        @Override
        public String execute(JsonNode input) {
            try {
                JsonNode itemsNode = input.get("items");
                List<Map<String, String>> items = mapper.convertValue(itemsNode,
                        new TypeReference<List<Map<String, String>>>() {});
                return todoManager.update(items);
            } catch (Exception e) {
                return "Error: " + e.getMessage();
            }
        }
    }

    public void agentLoop(List<Map<String, Object>> messages) throws Exception {
        int roundsSinceTodo = 0;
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
            boolean usedTodo = false;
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
                    if ("todo".equals(block.getName())) usedTodo = true;
                }
            }
            roundsSinceTodo = usedTodo ? 0 : roundsSinceTodo + 1;
            // Nag reminder injection
            if (roundsSinceTodo >= 3) {
                Map<String, Object> reminder = new HashMap<>();
                reminder.put("type", "text");
                reminder.put("text", "<reminder>Update your todos.</reminder>");
                results.add(reminder);
            }
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", results);
            messages.add(userMsg);
        }
    }

    public static void main(String[] args) throws Exception {
        S03TodoWrite agent = new S03TodoWrite();
        List<Map<String, Object>> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("\033[36ms03 >> \033[0m");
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
