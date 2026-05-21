package com.learn.agent.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.learn.agent.client.model.ToolDefinition;

import java.util.*;
import java.util.stream.Collectors;

public class ToolRegistry {
    private final Map<String, Tool> tools = new LinkedHashMap<>();

    public ToolRegistry register(Tool tool) {
        tools.put(tool.name(), tool);
        return this;
    }

    public String execute(String name, JsonNode input) {
        Tool tool = tools.get(name);
        if (tool == null) {
            return "Unknown tool: " + name;
        }
        try {
            return tool.execute(input);
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    public List<ToolDefinition> definitions() {
        return tools.values().stream()
            .map(Tool::toDefinition)
            .collect(Collectors.toList());
    }

    public boolean has(String name) {
        return tools.containsKey(name);
    }
}
