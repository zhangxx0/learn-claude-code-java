package com.learn.agent.support;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;

/**
 * BackgroundManager: threaded execution + notification queue.
 * Run commands in background threads. A notification queue is drained
 * before each LLM call to deliver results.
 */
public class BackgroundManager {
    private final Map<String, TaskEntry> tasks = new ConcurrentHashMap<>();
    private final BlockingQueue<Map<String, String>> notificationQueue = new LinkedBlockingQueue<>();
    private final ExecutorService executor = Executors.newCachedThreadPool();
    private final Path workDir;

    public BackgroundManager(Path workDir) {
        this.workDir = workDir;
    }

    public String run(String command) {
        String taskId = UUID.randomUUID().toString().substring(0, 8);
        tasks.put(taskId, new TaskEntry("running", null, command));
        executor.submit(() -> execute(taskId, command));
        return "Background task " + taskId + " started: " + command.substring(0, Math.min(80, command.length()));
    }

    private void execute(String taskId, String command) {
        String output;
        String status;
        try {
            ProcessBuilder pb;
            String os = System.getProperty("os.name").toLowerCase();
            if (os.contains("win")) {
                pb = new ProcessBuilder("cmd", "/c", command);
            } else {
                pb = new ProcessBuilder("sh", "-c", command);
            }
            pb.directory(workDir.toFile());
            pb.redirectErrorStream(true);
            Process process = pb.start();
            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
            }
            boolean finished = process.waitFor(300, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                output = "Error: Timeout (300s)";
                status = "timeout";
            } else {
                output = sb.toString().trim();
                if (output.isEmpty()) output = "(no output)";
                if (output.length() > 50000) output = output.substring(0, 50000);
                status = "completed";
            }
        } catch (Exception e) {
            output = "Error: " + e.getMessage();
            status = "error";
        }
        tasks.put(taskId, new TaskEntry(status, output, command));
        Map<String, String> notification = new LinkedHashMap<>();
        notification.put("task_id", taskId);
        notification.put("status", status);
        notification.put("command", command.substring(0, Math.min(80, command.length())));
        notification.put("result", output.substring(0, Math.min(500, output.length())));
        notificationQueue.add(notification);
    }

    public String check(String taskId) {
        if (taskId != null && !taskId.isEmpty()) {
            TaskEntry entry = tasks.get(taskId);
            if (entry == null) return "Error: Unknown task " + taskId;
            return "[" + entry.status + "] " + entry.command.substring(0, Math.min(60, entry.command.length())) +
                    "\n" + (entry.result != null ? entry.result : "(running)");
        }
        if (tasks.isEmpty()) return "No background tasks.";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, TaskEntry> e : tasks.entrySet()) {
            sb.append(e.getKey()).append(": [").append(e.getValue().status).append("] ")
                    .append(e.getValue().command, 0, Math.min(60, e.getValue().command.length())).append("\n");
        }
        return sb.toString().trim();
    }

    public List<Map<String, String>> drainNotifications() {
        List<Map<String, String>> notifs = new ArrayList<>();
        notificationQueue.drainTo(notifs);
        return notifs;
    }

    private record TaskEntry(String status, String result, String command) {}
}
