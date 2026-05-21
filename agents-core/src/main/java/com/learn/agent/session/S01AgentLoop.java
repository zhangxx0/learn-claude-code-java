package com.learn.agent.session;

import com.fasterxml.jackson.databind.JsonNode;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.AnthropicConfig;
import com.learn.agent.client.model.*;
import com.learn.agent.tool.BashTool;
import com.learn.agent.tool.ToolRegistry;

import java.nio.file.Path;
import java.util.*;

/**
 * S01: The Agent Loop
 *
 * The entire secret of an AI coding agent in one pattern:
 *
 *     while (stopReason == "tool_use") {
 *         response = LLM(messages, tools);
 *         execute tools;
 *         append results;
 *     }
 *
 * This is the core loop: feed tool results back to the model
 * until the model decides to stop.
 */
public class S01AgentLoop {
    private final AnthropicClient client;
    private final ToolRegistry tools;
    private final String system;

    public S01AgentLoop() {
        AnthropicConfig config = new AnthropicConfig();
        this.client = new AnthropicClient(config);
        Path workDir = Path.of(System.getProperty("user.dir"));
        this.system = "You are a coding agent at " + workDir + ". Use bash to solve tasks. Act, don't explain.";
        this.tools = new ToolRegistry().register(new BashTool(workDir));
    }

    /**
     * The core pattern: a while loop that calls tools until the model stops.
     */
    public void agentLoop(List<Map<String, Object>> messages) throws Exception {
        while (true) {
            MessageRequest request = new MessageRequest();
            request.setSystem(system);
            request.setMessages(messages);
            request.setTools(tools.definitions());
            request.setMaxTokens(8000);

            MessageResponse response = client.createMessage(request);

            // Append assistant turn
            Map<String, Object> assistantMsg = new HashMap<>();
            assistantMsg.put("role", "assistant");
            assistantMsg.put("content", response.getContent());
            messages.add(assistantMsg);

            // If the model didn't call a tool, we're done
            if (!response.isToolUse()) {
                return;
            }

            // Execute each tool call, collect results
            List<Map<String, Object>> results = new ArrayList<>();
            for (ContentBlock block : response.getContent()) {
                if (block.isToolUse()) {
                    String cmd = block.getInput().has("command") ? block.getInput().get("command").asText() : "";
                    System.out.println("\033[33m$ " + cmd + "\033[0m");
                    String output = tools.execute(block.getName(), block.getInput());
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
        S01AgentLoop agent = new S01AgentLoop();
        List<Map<String, Object>> history = new ArrayList<>();
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.print("\033[36ms01 >> \033[0m");
            System.out.flush();
            if (!scanner.hasNextLine()) break;
            String query = scanner.nextLine().trim();
            if (query.isEmpty() || query.equalsIgnoreCase("q") || query.equalsIgnoreCase("exit")) {
                break;
            }
            Map<String, Object> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", query);
            history.add(userMsg);

            agent.agentLoop(history);

            // Print final text response
            Map<String, Object> lastMsg = history.get(history.size() - 1);
            Object content = lastMsg.get("content");
            if (content instanceof List<?> blocks) {
                for (Object b : blocks) {
                    if (b instanceof ContentBlock cb && cb.isText()) {
                        System.out.println(cb.getText());
                    }
                }
            }
            System.out.println();
        }
    }
}
