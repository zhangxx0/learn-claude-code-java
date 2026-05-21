package com.learn.agent.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;

public class ToolResult {
    private final String type = "tool_result";
    @JsonProperty("tool_use_id")
    private String toolUseId;
    private String content;

    public ToolResult() {}
    public ToolResult(String toolUseId, String content) {
        this.toolUseId = toolUseId;
        this.content = content;
    }

    public String getType() { return type; }
    public String getToolUseId() { return toolUseId; }
    public void setToolUseId(String toolUseId) { this.toolUseId = toolUseId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}
