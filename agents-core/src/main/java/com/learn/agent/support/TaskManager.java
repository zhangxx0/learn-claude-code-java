package com.learn.agent.support;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

/**
 * TaskManager: CRUD with dependency graph, persisted as JSON files.
 * Tasks persist as .tasks/task_N.json so they survive context compression.
 */
public class TaskManager {
    private final Path dir;
    private final ObjectMapper mapper = new ObjectMapper();
    private int nextId;

    public TaskManager(Path tasksDir) {
        this.dir = tasksDir;
        try { Files.createDirectories(dir); } catch (IOException e) { /* ignore */ }
        this.nextId = maxId() + 1;
    }

    private int maxId() {
        try (Stream<Path> files = Files.list(dir)) {
            return files
                    .filter(f -> f.getFileName().toString().matches("task_\\d+\\.json"))
                    .mapToInt(f -> {
                        String name = f.getFileName().toString();
                        return Integer.parseInt(name.substring(5, name.length() - 5));
                    })
                    .max().orElse(0);
        } catch (IOException e) {
            return 0;
        }
    }

    private Path taskPath(int id) {
        return dir.resolve("task_" + id + ".json");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> load(int taskId) throws IOException {
        Path path = taskPath(taskId);
        if (!Files.exists(path)) throw new IllegalArgumentException("Task " + taskId + " not found");
        return mapper.readValue(Files.readString(path), Map.class);
    }

    private void save(Map<String, Object> task) throws IOException {
        int id = ((Number) task.get("id")).intValue();
        Files.writeString(taskPath(id), mapper.writerWithDefaultPrettyPrinter().writeValueAsString(task));
    }

    public String create(String subject, String description) throws IOException {
        Map<String, Object> task = new LinkedHashMap<>();
        task.put("id", nextId);
        task.put("subject", subject);
        task.put("description", description);
        task.put("status", "pending");
        task.put("blockedBy", new ArrayList<>());
        task.put("owner", "");
        save(task);
        nextId++;
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(task);
    }

    public String get(int taskId) throws IOException {
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(load(taskId));
    }

    public boolean exists(int taskId) {
        return Files.exists(taskPath(taskId));
    }

    @SuppressWarnings("unchecked")
    public String update(int taskId, String status, List<Integer> addBlockedBy, List<Integer> removeBlockedBy) throws IOException {
        Map<String, Object> task = load(taskId);
        if (status != null) {
            if (!List.of("pending", "in_progress", "completed").contains(status)) {
                throw new IllegalArgumentException("Invalid status: " + status);
            }
            task.put("status", status);
            if ("completed".equals(status)) {
                clearDependency(taskId);
            }
        }
        if (addBlockedBy != null) {
            List<Integer> blocked = (List<Integer>) task.get("blockedBy");
            Set<Integer> set = new LinkedHashSet<>(blocked);
            set.addAll(addBlockedBy);
            task.put("blockedBy", new ArrayList<>(set));
        }
        if (removeBlockedBy != null) {
            List<Integer> blocked = (List<Integer>) task.get("blockedBy");
            blocked.removeAll(removeBlockedBy);
            task.put("blockedBy", blocked);
        }
        save(task);
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(task);
    }

    @SuppressWarnings("unchecked")
    private void clearDependency(int completedId) throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            List<Path> taskFiles = files
                    .filter(f -> f.getFileName().toString().matches("task_\\d+\\.json"))
                    .toList();
            for (Path f : taskFiles) {
                Map<String, Object> task = mapper.readValue(Files.readString(f), Map.class);
                List<Integer> blocked = (List<Integer>) task.get("blockedBy");
                if (blocked != null && blocked.contains(completedId)) {
                    blocked.remove(Integer.valueOf(completedId));
                    task.put("blockedBy", blocked);
                    save(task);
                }
            }
        }
    }

    @SuppressWarnings("unchecked")
    public String listAll() throws IOException {
        try (Stream<Path> files = Files.list(dir)) {
            List<Path> taskFiles = files
                    .filter(f -> f.getFileName().toString().matches("task_\\d+\\.json"))
                    .sorted(Comparator.comparingInt(f -> {
                        String name = f.getFileName().toString();
                        return Integer.parseInt(name.substring(5, name.length() - 5));
                    }))
                    .toList();
            if (taskFiles.isEmpty()) return "No tasks.";
            StringBuilder sb = new StringBuilder();
            for (Path f : taskFiles) {
                Map<String, Object> t = mapper.readValue(Files.readString(f), Map.class);
                String marker = switch ((String) t.get("status")) {
                    case "pending" -> "[ ]";
                    case "in_progress" -> "[>]";
                    case "completed" -> "[x]";
                    default -> "[?]";
                };
                List<Integer> blocked = (List<Integer>) t.get("blockedBy");
                String blockedStr = (blocked != null && !blocked.isEmpty()) ? " (blocked by: " + blocked + ")" : "";
                sb.append(marker).append(" #").append(t.get("id")).append(": ").append(t.get("subject")).append(blockedStr).append("\n");
            }
            return sb.toString().trim();
        }
    }
}
