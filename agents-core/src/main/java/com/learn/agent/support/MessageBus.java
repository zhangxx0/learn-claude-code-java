package com.learn.agent.support;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.*;

/**
 * MessageBus: JSONL inbox per teammate.
 * Communication via append-only inboxes.
 */
public class MessageBus {
    private static final Set<String> VALID_MSG_TYPES = Set.of(
            "message", "broadcast", "shutdown_request", "shutdown_response", "plan_approval_response"
    );
    private final Path inboxDir;
    private final ObjectMapper mapper = new ObjectMapper();

    public MessageBus(Path inboxDir) {
        this.inboxDir = inboxDir;
        try { Files.createDirectories(inboxDir); } catch (IOException e) { /* ignore */ }
    }

    public String send(String sender, String to, String content, String msgType, Map<String, Object> extra) {
        if (!VALID_MSG_TYPES.contains(msgType)) {
            return "Error: Invalid type '" + msgType + "'. Valid: " + VALID_MSG_TYPES;
        }
        Map<String, Object> msg = new LinkedHashMap<>();
        msg.put("type", msgType);
        msg.put("from", sender);
        msg.put("content", content);
        msg.put("timestamp", System.currentTimeMillis() / 1000.0);
        if (extra != null) msg.putAll(extra);
        try {
            Path inbox = inboxDir.resolve(to + ".jsonl");
            String line = mapper.writeValueAsString(msg) + "\n";
            Files.writeString(inbox, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            return "Sent " + msgType + " to " + to;
        } catch (IOException e) {
            return "Error: " + e.getMessage();
        }
    }

    public String send(String sender, String to, String content, String msgType) {
        return send(sender, to, content, msgType, null);
    }

    public String send(String sender, String to, String content) {
        return send(sender, to, content, "message", null);
    }

    @SuppressWarnings("unchecked")
    public List<Map<String, Object>> readInbox(String name) {
        Path inbox = inboxDir.resolve(name + ".jsonl");
        if (!Files.exists(inbox)) return Collections.emptyList();
        try {
            List<Map<String, Object>> messages = new ArrayList<>();
            String text = Files.readString(inbox).trim();
            if (!text.isEmpty()) {
                for (String line : text.split("\n")) {
                    if (!line.isBlank()) {
                        messages.add(mapper.readValue(line, Map.class));
                    }
                }
            }
            Files.writeString(inbox, ""); // drain
            return messages;
        } catch (IOException e) {
            return Collections.emptyList();
        }
    }

    public String broadcast(String sender, String content, List<String> teammates) {
        int count = 0;
        for (String name : teammates) {
            if (!name.equals(sender)) {
                send(sender, name, content, "broadcast");
                count++;
            }
        }
        return "Broadcast to " + count + " teammates";
    }

    public static Set<String> getValidMsgTypes() {
        return VALID_MSG_TYPES;
    }
}
