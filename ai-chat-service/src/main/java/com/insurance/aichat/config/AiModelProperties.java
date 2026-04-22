package com.insurance.aichat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "ai")
public class AiModelProperties {

    private Qwen qwen = new Qwen();
    private Rag rag = new Rag();

    public Qwen getQwen() {
        return qwen;
    }

    public void setQwen(Qwen qwen) {
        this.qwen = qwen;
    }

    public Rag getRag() {
        return rag;
    }

    public void setRag(Rag rag) {
        this.rag = rag;
    }

    public static class Qwen {
        private String apiKey;
        private String baseUrl;
        private String chatModel;
        private String embeddingModel;
        private Integer embeddingDimensions = 256;
        private Double temperature = 0.2;

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getChatModel() {
            return chatModel;
        }

        public void setChatModel(String chatModel) {
            this.chatModel = chatModel;
        }

        public String getEmbeddingModel() {
            return embeddingModel;
        }

        public void setEmbeddingModel(String embeddingModel) {
            this.embeddingModel = embeddingModel;
        }

        public Integer getEmbeddingDimensions() {
            return embeddingDimensions;
        }

        public void setEmbeddingDimensions(Integer embeddingDimensions) {
            this.embeddingDimensions = embeddingDimensions;
        }

        public Double getTemperature() {
            return temperature;
        }

        public void setTemperature(Double temperature) {
            this.temperature = temperature;
        }
    }

    public static class Rag {
        private Integer topK = 5;
        private Integer chunkSize = 520;
        private Integer chunkOverlap = 90;
        private Boolean rebuildOnStartup = true;

        public Integer getTopK() {
            return topK;
        }

        public void setTopK(Integer topK) {
            this.topK = topK;
        }

        public Integer getChunkSize() {
            return chunkSize;
        }

        public void setChunkSize(Integer chunkSize) {
            this.chunkSize = chunkSize;
        }

        public Integer getChunkOverlap() {
            return chunkOverlap;
        }

        public void setChunkOverlap(Integer chunkOverlap) {
            this.chunkOverlap = chunkOverlap;
        }

        public Boolean getRebuildOnStartup() {
            return rebuildOnStartup;
        }

        public void setRebuildOnStartup(Boolean rebuildOnStartup) {
            this.rebuildOnStartup = rebuildOnStartup;
        }
    }
}
