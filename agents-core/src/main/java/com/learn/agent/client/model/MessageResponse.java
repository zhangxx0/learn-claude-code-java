package com.learn.agent.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class MessageResponse {
    private List<ContentBlock> content;
    @JsonProperty("stop_reason")
    private String stopReason;

    public List<ContentBlock> getContent() { return content; }
    public void setContent(List<ContentBlock> content) { this.content = content; }
    public String getStopReason() { return stopReason; }
    public void setStopReason(String stopReason) { this.stopReason = stopReason; }

    public boolean isToolUse() { return "tool_use".equals(stopReason); }

    public String getTextContent() {
        if (content == null) return "";
        return content.stream()
            .filter(ContentBlock::isText)
            .map(ContentBlock::getText)
            .reduce("", (a, b) -> a + b);
    }
}
