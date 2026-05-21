package com.learn.agent.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.nio.file.Files;
import java.nio.file.Path;

public class WriteFileTool implements Tool {
    private final Path workDir;

    public WriteFileTool(Path workDir) { this.workDir = workDir; }

    @Override public String name() { return "write_file"; }
    @Override public String description() { return "Write content to file."; }

    @Override
    public JsonNode inputSchema() {
        ObjectMapper m = new ObjectMapper();
        ObjectNode schema = m.createObjectNode();
        schema.put("type", "object");
        ObjectNode props = schema.putObject("properties");
        props.putObject("path").put("type", "string");
        props.putObject("content").put("type", "string");
        schema.putArray("required").add("path").add("content");
        return schema;
    }

    @Override
    public String execute(JsonNode input) {
        String filePath = input.get("path").asText();
        String content = input.get("content").asText();
        try {
            Path resolved = workDir.resolve(filePath).normalize();
            if (!resolved.startsWith(workDir)) {
                return "Error: Path escapes workspace: " + filePath;
            }
            Files.createDirectories(resolved.getParent());
            Files.writeString(resolved, content);
            return "Wrote " + content.length() + " bytes to " + filePath;
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }
}
