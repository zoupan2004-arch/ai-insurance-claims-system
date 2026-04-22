package com.insurance.aichat.service;

import com.insurance.aichat.config.AiModelProperties;
import com.insurance.aichat.model.KnowledgeChunk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class KnowledgeBaseService implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBaseService.class);

    private final KnowledgeDocumentLoader knowledgeDocumentLoader;
    private final LocalVectorStoreService localVectorStoreService;
    private final QwenApiClient qwenApiClient;
    private final AiModelProperties aiModelProperties;

    public KnowledgeBaseService(KnowledgeDocumentLoader knowledgeDocumentLoader,
                                LocalVectorStoreService localVectorStoreService,
                                QwenApiClient qwenApiClient,
                                AiModelProperties aiModelProperties) {
        this.knowledgeDocumentLoader = knowledgeDocumentLoader;
        this.localVectorStoreService = localVectorStoreService;
        this.qwenApiClient = qwenApiClient;
        this.aiModelProperties = aiModelProperties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (Boolean.TRUE.equals(aiModelProperties.getRag().getRebuildOnStartup())) {
            try {
                rebuildKnowledgeBase();
            } catch (Exception exception) {
                log.warn("知识库初始化未完成: {}", exception.getMessage());
            }
        }
    }

    public Map<String, Object> rebuildKnowledgeBase() {
        List<KnowledgeChunk> chunks = knowledgeDocumentLoader.loadChunks();
        Map<String, Object> result = new HashMap<String, Object>();
        result.put("chunkCount", chunks.size());

        if (!qwenApiClient.configured()) {
            result.put("success", false);
            result.put("message", "未配置 DASHSCOPE_API_KEY，知识库文档已准备好，但尚未生成本地向量索引");
            return result;
        }

        localVectorStoreService.rebuildIndex(chunks);
        result.put("success", true);
        result.put("message", "本地知识库向量索引重建完成");
        result.put("indexSize", localVectorStoreService.size());
        return result;
    }
}
