package com.insurance.aichat.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.insurance.aichat.config.AiModelProperties;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class QwenApiClient {

    private final RestTemplate restTemplate;
    private final AiModelProperties aiModelProperties;

    public QwenApiClient(RestTemplate restTemplate, AiModelProperties aiModelProperties) {
        this.restTemplate = restTemplate;
        this.aiModelProperties = aiModelProperties;
    }

    public boolean configured() {
        return StringUtils.hasText(aiModelProperties.getQwen().getApiKey());
    }

    public String chat(List<Map<String, String>> messages) {
        ensureConfigured();
        Map<String, Object> payload = new HashMap<String, Object>();
        payload.put("model", aiModelProperties.getQwen().getChatModel());
        payload.put("messages", messages);
        payload.put("temperature", aiModelProperties.getQwen().getTemperature());

        JsonNode response = post("/chat/completions", payload);
        JsonNode contentNode = response.path("choices").path(0).path("message").path("content");
        if (contentNode.isMissingNode()) {
            throw new IllegalStateException("千问聊天接口返回为空");
        }
        return contentNode.asText();
    }

    public List<Double> embedding(String text) {
        ensureConfigured();
        Map<String, Object> payload = new HashMap<String, Object>();
        payload.put("model", aiModelProperties.getQwen().getEmbeddingModel());
        payload.put("input", text);
        payload.put("dimensions", aiModelProperties.getQwen().getEmbeddingDimensions());
        payload.put("encoding_format", "float");

        JsonNode response = post("/embeddings", payload);
        JsonNode dataNode = response.path("data").path(0).path("embedding");
        if (!dataNode.isArray()) {
            throw new IllegalStateException("千问向量接口返回为空");
        }
        List<Double> vector = new ArrayList<Double>();
        for (JsonNode node : dataNode) {
            vector.add(node.asDouble());
        }
        return vector;
    }

    private JsonNode post(String path, Object payload) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(aiModelProperties.getQwen().getApiKey());
        HttpEntity<Object> requestEntity = new HttpEntity<Object>(payload, headers);
        ResponseEntity<JsonNode> response = restTemplate.exchange(
                aiModelProperties.getQwen().getBaseUrl() + path,
                HttpMethod.POST,
                requestEntity,
                JsonNode.class
        );
        return response.getBody();
    }

    private void ensureConfigured() {
        if (!configured()) {
            throw new IllegalStateException("未配置 DASHSCOPE_API_KEY，请先在环境变量或 application.yml 中填写千问 API Key");
        }
    }
}
