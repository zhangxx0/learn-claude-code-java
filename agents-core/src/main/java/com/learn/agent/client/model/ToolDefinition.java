package com.learn.agent.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

public class ToolDefinition {
    private String name;
    private String description;
    @JsonProperty("input_schema")
    private JsonNode inputSchema;

    public ToolDefinition() {}
    public ToolDefinition(String name, String description, JsonNode inputSchema) {
        this.name = name;
        this.description = description;
        this.inputSchema = inputSchema;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public JsonNode getInputSchema() { return inputSchema; }
    public void setInputSchema(JsonNode inputSchema) { this.inputSchema = inputSchema; }
}
