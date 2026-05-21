package com.learn.agent.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class BashTool implements Tool {
    private static final List<String> DANGEROUS = List.of(
        "rm -rf /", "sudo", "shutdown", "reboot", "> /dev/"
    );
    private final Path workDir;

    public BashTool(Path workDir) {
        this.workDir = workDir;
    }

    @Override public String name() { return "bash"; }
    @Override public String description() { return "Run a shell command."; }

    @Override
    public JsonNode inputSchema() {
        ObjectMapper m = new ObjectMapper();
        ObjectNode schema = m.createObjectNode();
        schema.put("type", "object");
        ObjectNode props = schema.putObject("properties");
        props.putObject("command").put("type", "string");
        schema.putArray("required").add("command");
        return schema;
    }

    @Override
    public String execute(JsonNode input) {
        String command = input.get("command").asText();
        for (String d : DANGEROUS) {
            if (command.contains(d)) {
                return "Error: Dangerous command blocked";
            }
        }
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
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
            }
            boolean finished = process.waitFor(120, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return "Error: Timeout (120s)";
            }
            String result = output.toString().trim();
            if (result.isEmpty()) return "(no output)";
            return result.length() > 50000 ? result.substring(0, 50000) : result;
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }
}
