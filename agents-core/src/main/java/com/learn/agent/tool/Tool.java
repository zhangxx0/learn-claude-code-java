package com.learn.agent.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.learn.agent.client.model.ToolDefinition;

public interface Tool {
    String name();
    String description();
    JsonNode inputSchema();
    String execute(JsonNode input);

    default ToolDefinition toDefinition() {
        return new ToolDefinition(name(), description(), inputSchema());
    }
}
