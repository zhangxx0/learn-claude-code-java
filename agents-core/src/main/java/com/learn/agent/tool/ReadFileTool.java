package com.learn.agent.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ReadFileTool implements Tool {
    private final Path workDir;

    public ReadFileTool(Path workDir) { this.workDir = workDir; }

    @Override public String name() { return "read_file"; }
    @Override public String description() { return "Read file contents."; }

    @Override
    public JsonNode inputSchema() {
        ObjectMapper m = new ObjectMapper();
        ObjectNode schema = m.createObjectNode();
        schema.put("type", "object");
        ObjectNode props = schema.putObject("properties");
        props.putObject("path").put("type", "string");
        props.putObject("limit").put("type", "integer");
        schema.putArray("required").add("path");
        return schema;
    }

    @Override
    public String execute(JsonNode input) {
        String filePath = input.get("path").asText();
        int limit = input.has("limit") ? input.get("limit").asInt() : -1;
        try {
            Path resolved = workDir.resolve(filePath).normalize();
            if (!resolved.startsWith(workDir)) {
                return "Error: Path escapes workspace: " + filePath;
            }
            List<String> lines = Files.readAllLines(resolved);
            if (limit > 0 && limit < lines.size()) {
                int remaining = lines.size() - limit;
                lines = new ArrayList<>(lines.subList(0, limit));
                lines.add("... (" + remaining + " more)");
            }
            String result = String.join("\n", lines);
            return result.length() > 50000 ? result.substring(0, 50000) : result;
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }
}
