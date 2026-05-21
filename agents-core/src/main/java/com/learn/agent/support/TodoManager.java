package com.learn.agent.support;

import java.util.*;
import java.util.stream.Collectors;

/**
 * TodoManager: structured state the LLM writes to.
 * Tracks tasks with pending/in_progress/completed status.
 * Only one task can be in_progress at a time.
 */
public class TodoManager {
    private List<Map<String, String>> items = new ArrayList<>();

    public String update(List<Map<String, String>> newItems) {
        if (newItems.size() > 20) {
            throw new IllegalArgumentException("Max 20 todos allowed");
        }
        List<Map<String, String>> validated = new ArrayList<>();
        int inProgressCount = 0;
        for (int i = 0; i < newItems.size(); i++) {
            Map<String, String> item = newItems.get(i);
            String text = item.getOrDefault("text", "").trim();
            String status = item.getOrDefault("status", "pending").toLowerCase();
            String id = item.getOrDefault("id", String.valueOf(i + 1));
            if (text.isEmpty()) {
                throw new IllegalArgumentException("Item " + id + ": text required");
            }
            if (!List.of("pending", "in_progress", "completed").contains(status)) {
                throw new IllegalArgumentException("Item " + id + ": invalid status '" + status + "'");
            }
            if ("in_progress".equals(status)) {
                inProgressCount++;
            }
            Map<String, String> v = new LinkedHashMap<>();
            v.put("id", id);
            v.put("text", text);
            v.put("status", status);
            validated.add(v);
        }
        if (inProgressCount > 1) {
            throw new IllegalArgumentException("Only one task can be in_progress at a time");
        }
        this.items = validated;
        return render();
    }

    public String render() {
        if (items.isEmpty()) return "No todos.";
        StringBuilder sb = new StringBuilder();
        for (Map<String, String> item : items) {
            String marker = switch (item.get("status")) {
                case "pending" -> "[ ]";
                case "in_progress" -> "[>]";
                case "completed" -> "[x]";
                default -> "[?]";
            };
            sb.append(marker).append(" #").append(item.get("id")).append(": ").append(item.get("text")).append("\n");
        }
        long done = items.stream().filter(i -> "completed".equals(i.get("status"))).count();
        sb.append("\n(").append(done).append("/").append(items.size()).append(" completed)");
        return sb.toString();
    }

    public List<Map<String, String>> getItems() {
        return Collections.unmodifiableList(items);
    }
}
