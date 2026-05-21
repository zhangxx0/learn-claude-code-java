package com.learn.agent.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.learn.agent.client.model.MessageRequest;
import com.learn.agent.client.model.MessageResponse;
import okhttp3.*;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

public class AnthropicClient {
    private static final MediaType JSON_TYPE = MediaType.get("application/json");
    private final OkHttpClient http;
    private final String baseUrl;
    private final String apiKey;
    private final String model;
    private final ObjectMapper mapper;

    public AnthropicClient(AnthropicConfig config) {
        this.baseUrl = config.getBaseUrl();
        this.apiKey = config.getApiKey();
        this.model = config.getModel();
        this.mapper = new ObjectMapper();
        this.mapper.configure(SerializationFeature.FAIL_ON_EMPTY_BEANS, false);
        this.http = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();
    }

    public MessageResponse createMessage(MessageRequest request) throws IOException {
        if (request.getModel() == null) {
            request.setModel(model);
        }
        String body = mapper.writeValueAsString(request);
        Request httpReq = new Request.Builder()
            .url(baseUrl + "/v1/messages")
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("content-type", "application/json")
            .post(RequestBody.create(body, JSON_TYPE))
            .build();

        try (Response response = http.newCall(httpReq).execute()) {
            String responseBody = response.body().string();
            if (!response.isSuccessful()) {
                throw new IOException("API error " + response.code() + ": " + responseBody);
            }
            return mapper.readValue(responseBody, MessageResponse.class);
        }
    }

    public String getModel() { return model; }
    public ObjectMapper getMapper() { return mapper; }
}
