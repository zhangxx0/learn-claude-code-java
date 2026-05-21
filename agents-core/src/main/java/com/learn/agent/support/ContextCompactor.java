package com.learn.agent.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learn.agent.client.AnthropicClient;
import com.learn.agent.client.model.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;

/**
 * Three-layer compression pipeline so the agent can work forever:
 * Layer 1: micro_compact - replace old tool results with placeholders
 * Layer 2: auto_compact - save transcript + LLM summarize
 * Layer 3: compact tool - model triggers manual compression
 */
public class ContextCompactor {
    private static final int KEEP_RECENT = 3;
    private static final Set<String> PRESERVE_RESULT_TOOLS = Set.of("read_file");
    private final int threshold;
    private final Path transcriptDir;
    private final AnthropicClient client;
    private final ObjectMapper mapper = new ObjectMapper();

    public ContextCompactor(AnthropicClient client, Path workDir, int threshold) {
        this.client = client;
        this.threshold = threshold;
        this.transcriptDir = workDir.resolve(".transcripts");
    }

    /**
     * Rough token count: ~4 chars per token.
     */
    public int estimateTokens(List<Map<String, Object>> messages) {
        return messages.toString().length() / 4;
    }

    public boolean shouldAutoCompact(List<Map<String, Object>> messages) {
        return estimateTokens(messages) > threshold;
    }

    /**
     * Layer 1: replace old tool_result content with placeholders.
     * Preserves read_file results (reference material).
     */
    @SuppressWarnings("unchecked")
    public void microCompact(List<Map<String, Object>> messages) {
        // Collect tool_use_id -> tool_name mapping from assistant messages
        Map<String, String> toolNameMap = new HashMap<>();
        for (Map<String, Object> msg : messages) {
            if ("assistant".equals(msg.get("role"))) {
                Object content = msg.get("content");
                if (content instanceof List<?> blocks) {
                    for (Object b : blocks) {
                        if (b instanceof ContentBlock cb && cb.isToolUse()) {
                            toolNameMap.put(cb.getId(), cb.getName());
                        }
                    }
                }
            }
        }

        // Collect all tool_result entries
        List<Map<String, Object>> allResults = new ArrayList<>();
        for (Map<String, Object> msg : messages) {
            if ("user".equals(msg.get("role")) && msg.get("content") instanceof List<?> parts) {
                for (Object part : parts) {
                    if (part instanceof Map<?, ?> map && "tool_result".equals(map.get("type"))) {
                        allResults.add((Map<String, Object>) map);
                    }
                }
            }
        }

        if (allResults.size() <= KEEP_RECENT) return;

        // Clear old results (keep last KEEP_RECENT)
        List<Map<String, Object>> toClear = allResults.subList(0, allResults.size() - KEEP_RECENT);
        for (Map<String, Object> result : toClear) {
            Object contentObj = result.get("content");
            if (!(contentObj instanceof String content) || content.length() <= 100) continue;
            String toolId = (String) result.get("tool_use_id");
            String toolName = toolNameMap.getOrDefault(toolId, "unknown");
            if (PRESERVE_RESULT_TOOLS.contains(toolName)) continue;
            result.put("content", "[Previous: used " + toolName + "]");
        }
    }

    /**
     * Layer 2: save full transcript to disk, ask LLM to summarize, replace messages.
     */
    public List<Map<String, Object>> autoCompact(List<Map<String, Object>> messages) throws IOException {
        // Save transcript
        try {
            Files.createDirectories(transcriptDir);
        } catch (IOException e) { /* ignore */ }
        Path transcriptPath = transcriptDir.resolve("transcript_" + Instant.now().getEpochSecond() + ".jsonl");
        StringBuilder sb = new StringBuilder();
        for (Map<String, Object> msg : messages) {
            sb.append(mapper.writeValueAsString(msg)).append("\n");
        }
        Files.writeString(transcriptPath, sb.toString());
        System.out.println("[transcript saved: " + transcriptPath + "]");

        // Ask LLM to summarize
        String conversationText = sb.toString();
        if (conversationText.length() > 80000) {
            conversationText = conversationText.substring(conversationText.length() - 80000);
        }

        MessageRequest request = new MessageRequest();
        request.setMessages(List.of(Map.of("role", "user", "content",
                "Summarize this conversation for continuity. Include: " +
                "1) What was accomplished, 2) Current state, 3) Key decisions made. " +
                "Be concise but preserve critical details.\n\n" + conversationText)));
        request.setMaxTokens(2000);

        String summary;
        try {
            MessageResponse response = client.createMessage(request);
            summary = response.getTextContent();
            if (summary.isEmpty()) summary = "No summary generated.";
        } catch (Exception e) {
            summary = "Summary failed: " + e.getMessage();
        }

        // Replace all messages with compressed summary
        List<Map<String, Object>> compressed = new ArrayList<>();
        compressed.add(Map.of("role", "user", "content",
                "[Conversation compressed. Transcript: " + transcriptPath + "]\n\n" + summary));
        return compressed;
    }
}
