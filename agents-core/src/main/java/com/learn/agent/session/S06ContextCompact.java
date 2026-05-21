package com.learn.agent.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.AnthropicConfig;
import com.learn.agent.client.model.*;
import com.learn.agent.support.ContextCompactor;
import com.learn.agent.tool.*;

import java.nio.file.Path;
import java.util.*;

/**
 * S06: Context Compact
 *
 * Three-layer compression pipeline so the agent can work forever:
 *   Layer 1: micro_compact (silent, every turn)
 *   Layer 2: auto_compact (when tokens > threshold)
 *   Layer 3: compact tool (model triggers manually)
 *
 * Key insight: "The agent can forget strategically and keep working forever."
 */
public class S06ContextCompact {
    private final AnthropicClient client;
    private final ToolRegistry tools;
    private final ContextCompactor compactor;
    private final String system;
    private final ObjectMapper mapper = new ObjectMapper();

    public S06ContextCompact() {
        AnthropicConfig config = new AnthropicConfig();
        this.client = new AnthropicClient(config);
        Path workDir = Path.of(System.getProperty("user.dir"));
        this.system = "You are a coding agent at " + workDir + ". Use tools to solve tasks.";
        this.compactor = new ContextCompactor(client, workDir, 50000);
        this.tools = new ToolRegistry()
                .register(new BashTool(workDir))
                .register(new ReadFileTool(workDir))
                .register(new WriteFileTool(workDir))
                .register(new EditFileTool(workDir))
                .register(new CompactTool());
    }

    private class CompactTool implements Tool {
        @Override public String name() { return "compact"; }
        @Override public String description() { return "Trigger manual conversation compression."; }

        @Override
        public JsonNode inputSchema() {
            ObjectNode schema = mapper.createObjectNode();
            schema.put("type", "object");
            ObjectNode props = schema.putObject("properties");
            ObjectNode focus = props.putObject("focus");
            focus.put("type", "string");
            focus.put("description", "What to preserve in the summary");
            return schema;
        }

        @Override
        public String execute(JsonNode input) {
            return "Manual compression requested.";
        }
    }

    public void agentLoop(List<Map<String, Object>> messages) throws Exception {
        while (true) {
            // Layer 1: micro_compact before each LLM call
            compactor.microCompact(messages);

            // Layer 2: auto_compact if token estimate exceeds threshold
            if (compactor.shouldAutoCompact(messages)) {
                System.out.println("[auto_compact triggered]");
                List<Map<String, Object>> compressed = compactor.autoCompact(messages);
                messages.clear();
                messages.addAll(compressed);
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
                }
            }
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", results);
            messages.add(userMsg);

            // Layer 3: manual compact triggered by the compact tool
            if (manualCompact) {
                System.out.println("[manual compact]");
                List<Map<String, Object>> compressed = compactor.autoCompact(messages);
                messages.clear();
                messages.addAll(compressed);
                return;
            }
        }
    }

    public static void main(String[] args) throws Exception {
        S06ContextCompact agent = new S06ContextCompact();
        List<Map<String, Object>> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print("\033[36ms06 >> \033[0m");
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
