package com.learn.agent.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class EditFileTool implements Tool {
    private final Path workDir;

    public EditFileTool(Path workDir) { this.workDir = workDir; }

    @Override public String name() { return "edit_file"; }
    @Override public String description() { return "Replace exact text in file."; }

    @Override
    public JsonNode inputSchema() {
        ObjectMapper m = new ObjectMapper();
        ObjectNode schema = m.createObjectNode();
        schema.put("type", "object");
        ObjectNode props = schema.putObject("properties");
        props.putObject("path").put("type", "string");
        props.putObject("old_text").put("type", "string");
        props.putObject("new_text").put("type", "string");
        schema.putArray("required").add("path").add("old_text").add("new_text");
        return schema;
    }

    @Override
    public String execute(JsonNode input) {
        String filePath = input.get("path").asText();
        String oldText = input.get("old_text").asText();
        String newText = input.get("new_text").asText();
        try {
            Path resolved = workDir.resolve(filePath).normalize();
            if (!resolved.startsWith(workDir)) {
                return "Error: Path escapes workspace: " + filePath;
            }
            String content = Files.readString(resolved);
            if (!content.contains(oldText)) {
                return "Error: Text not found in " + filePath;
            }
            content = content.replaceFirst(Pattern.quote(oldText), Matcher.quoteReplacement(newText));
            Files.writeString(resolved, content);
            return "Edited " + filePath;
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }
}
