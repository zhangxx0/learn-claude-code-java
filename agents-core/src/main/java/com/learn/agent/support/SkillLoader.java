package com.learn.agent.support;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * SkillLoader: scan skills/<name>/SKILL.md with YAML frontmatter.
 * 
 * Layer 1 (cheap): skill names in system prompt (~100 tokens/skill)
 * Layer 2 (on demand): full skill body in tool_result
 */
public class SkillLoader {
    private static final Pattern FRONTMATTER_PATTERN = Pattern.compile(
            "^---\\n(.*?)\\n---\\n(.*)", Pattern.DOTALL);

    private final Map<String, SkillEntry> skills = new LinkedHashMap<>();

    public SkillLoader(Path skillsDir) {
        if (skillsDir != null && Files.isDirectory(skillsDir)) {
            loadAll(skillsDir);
        }
    }

    private void loadAll(Path skillsDir) {
        try (Stream<Path> paths = Files.walk(skillsDir)) {
            paths.filter(p -> p.getFileName().toString().equals("SKILL.md"))
                    .sorted()
                    .forEach(this::loadSkill);
        } catch (IOException e) {
            // silently ignore
        }
    }

    private void loadSkill(Path path) {
        try {
            String text = Files.readString(path);
            Matcher matcher = FRONTMATTER_PATTERN.matcher(text);
            String name;
            String description;
            String body;
            if (matcher.matches()) {
                String frontmatter = matcher.group(1);
                body = matcher.group(2).trim();
                name = extractYamlValue(frontmatter, "name");
                description = extractYamlValue(frontmatter, "description");
                if (name == null || name.isEmpty()) {
                    name = path.getParent().getFileName().toString();
                }
                if (description == null) description = "No description";
            } else {
                name = path.getParent().getFileName().toString();
                description = "No description";
                body = text;
            }
            skills.put(name, new SkillEntry(name, description, body, path.toString()));
        } catch (IOException e) {
            // skip
        }
    }

    private String extractYamlValue(String yaml, String key) {
        for (String line : yaml.split("\n")) {
            if (line.startsWith(key + ":")) {
                String value = line.substring(key.length() + 1).trim();
                // Remove quotes if present
                if (value.startsWith("\"") && value.endsWith("\"")) {
                    value = value.substring(1, value.length() - 1);
                }
                return value;
            }
        }
        return null;
    }

    /**
     * Layer 1: short descriptions for the system prompt.
     */
    public String getDescriptions() {
        if (skills.isEmpty()) return "(no skills available)";
        StringBuilder sb = new StringBuilder();
        for (SkillEntry entry : skills.values()) {
            sb.append("  - ").append(entry.name).append(": ").append(entry.description).append("\n");
        }
        return sb.toString().trim();
    }

    /**
     * Layer 2: full skill body returned in tool_result.
     */
    public String getContent(String name) {
        SkillEntry entry = skills.get(name);
        if (entry == null) {
            return "Error: Unknown skill '" + name + "'. Available: " + String.join(", ", skills.keySet());
        }
        return "<skill name=\"" + name + "\">\n" + entry.body + "\n</skill>";
    }

    public Set<String> getSkillNames() {
        return Collections.unmodifiableSet(skills.keySet());
    }

    private record SkillEntry(String name, String description, String body, String path) {}
}
