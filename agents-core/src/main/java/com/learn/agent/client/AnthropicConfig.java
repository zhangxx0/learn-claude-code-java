package com.learn.agent.client;

import io.github.cdimascio.dotenv.Dotenv;

public class AnthropicConfig {
    private final String apiKey;
    private final String baseUrl;
    private final String model;

    public AnthropicConfig() {
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
        this.apiKey = dotenv.get("ANTHROPIC_API_KEY", "");
        this.baseUrl = dotenv.get("ANTHROPIC_BASE_URL", "https://api.anthropic.com");
        this.model = dotenv.get("MODEL_ID", "deepseek-chat");
    }

    public AnthropicConfig(String apiKey, String baseUrl, String model) {
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.model = model;
    }

    public String getApiKey() { return apiKey; }
    public String getBaseUrl() { return baseUrl; }
    public String getModel() { return model; }
}
