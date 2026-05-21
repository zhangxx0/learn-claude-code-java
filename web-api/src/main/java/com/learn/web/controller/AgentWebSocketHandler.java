package com.learn.web.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.AnthropicConfig;
import com.learn.agent.client.model.*;
import com.learn.agent.tool.*;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AgentWebSocketHandler extends TextWebSocketHandler {
    private final ObjectMapper mapper = new ObjectMapper();
    private final Map<String, List<Map<String, Object>>> sessionHistories = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessionHistories.put(session.getId(), new ArrayList<>());
        sendJson(session, Map.of("type", "connected", "message", "Agent ready."));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, String> payload = mapper.readValue(message.getPayload(), Map.class);
            String query = payload.getOrDefault("content", "").trim();
            if (query.isEmpty()) return;

            List<Map<String, Object>> history = sessionHistories.get(session.getId());
            if (history == null) history = new ArrayList<>();

            history.add(Map.of("role", "user", "content", query));

            // Run agent loop
            AnthropicConfig config = new AnthropicConfig();
            AnthropicClient client = new AnthropicClient(config);
            Path workDir = Path.of(System.getProperty("user.dir"));
            ToolRegistry tools = new ToolRegistry()
                    .register(new BashTool(workDir))
                    .register(new ReadFileTool(workDir))
                    .register(new WriteFileTool(workDir))
                    .register(new EditFileTool(workDir));

            String system = "You are a coding agent at " + workDir + ". Use tools to solve tasks. Act, don't explain.";

            while (true) {
                MessageRequest request = new MessageRequest();
                request.setSystem(system);
                request.setMessages(history);
                request.setTools(tools.definitions());
                request.setMaxTokens(8000);

                MessageResponse response = client.createMessage(request);

                Map<String, Object> assistantMsg = new HashMap<>();
                assistantMsg.put("role", "assistant");
                assistantMsg.put("content", response.getContent());
                history.add(assistantMsg);

                if (!response.isToolUse()) {
                    // Send final text
                    String text = response.getTextContent();
                    sendJson(session, Map.of("type", "response", "content", text));
                    break;
                }

                // Execute tools and send updates
                List<Map<String, Object>> results = new ArrayList<>();
                for (ContentBlock block : response.getContent()) {
                    if (block.isToolUse()) {
                        sendJson(session, Map.of("type", "tool_call", "tool", block.getName(),
                                "input", mapper.writeValueAsString(block.getInput())));
                        String output = tools.execute(block.getName(), block.getInput());
                        sendJson(session, Map.of("type", "tool_result", "tool", block.getName(),
                                "output", output.substring(0, Math.min(500, output.length()))));
                        Map<String, Object> result = new HashMap<>();
                        result.put("type", "tool_result");
                        result.put("tool_use_id", block.getId());
                        result.put("content", output);
                        results.add(result);
                    }
                }
                history.add(Map.of("role", "user", "content", results));
            }
        } catch (Exception e) {
            sendJson(session, Map.of("type", "error", "message", e.getMessage()));
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessionHistories.remove(session.getId());
    }

    private void sendJson(WebSocketSession session, Map<String, String> data) {
        try {
            session.sendMessage(new TextMessage(mapper.writeValueAsString(data)));
        } catch (Exception e) { /* ignore */ }
    }
}
