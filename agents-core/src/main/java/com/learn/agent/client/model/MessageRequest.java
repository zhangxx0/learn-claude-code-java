package com.learn.agent.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public class MessageRequest {
    private String model;
    private String system;
    private List<Map<String, Object>> messages;
    private List<ToolDefinition> tools;
    @JsonProperty("max_tokens")
    private int maxTokens = 8000;

    public MessageRequest() {}

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getSystem() { return system; }
    public void setSystem(String system) { this.system = system; }
    public List<Map<String, Object>> getMessages() { return messages; }
    public void setMessages(List<Map<String, Object>> messages) { this.messages = messages; }
    public List<ToolDefinition> getTools() { return tools; }
    public void setTools(List<ToolDefinition> tools) { this.tools = tools; }
    public int getMaxTokens() { return maxTokens; }
    public void setMaxTokens(int maxTokens) { this.maxTokens = maxTokens; }
}
