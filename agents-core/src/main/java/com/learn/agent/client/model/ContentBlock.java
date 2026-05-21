package com.learn.agent.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ContentBlock {
    private String type;
    private String text;
    private String id;
    private String name;
    private JsonNode input;

    public ContentBlock() {}

    public static ContentBlock text(String text) {
        ContentBlock b = new ContentBlock();
        b.type = "text";
        b.text = text;
        return b;
    }

    public static ContentBlock toolUse(String id, String name, JsonNode input) {
        ContentBlock b = new ContentBlock();
        b.type = "tool_use";
        b.id = id;
        b.name = name;
        b.input = input;
        return b;
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public JsonNode getInput() { return input; }
    public void setInput(JsonNode input) { this.input = input; }

    public boolean isToolUse() { return "tool_use".equals(type); }
    public boolean isText() { return "text".equals(type); }
}
