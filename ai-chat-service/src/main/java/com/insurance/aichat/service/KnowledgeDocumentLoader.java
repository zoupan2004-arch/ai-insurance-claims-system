package com.insurance.aichat.service;

import com.insurance.aichat.config.AiModelProperties;
import com.insurance.aichat.model.KnowledgeChunk;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class KnowledgeDocumentLoader {

    private final AiModelProperties aiModelProperties;

    public KnowledgeDocumentLoader(AiModelProperties aiModelProperties) {
        this.aiModelProperties = aiModelProperties;
    }

    public List<KnowledgeChunk> loadChunks() {
        List<KnowledgeChunk> chunks = new ArrayList<KnowledgeChunk>();
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        try {
            Resource[] resources = resolver.getResources("classpath*:knowledge/*.md");
            long nextId = 1L;
            for (Resource resource : resources) {
                String text = readText(resource);
                List<KnowledgeChunk> partial = splitDocument(resource.getFilename(), text, nextId);
                chunks.addAll(partial);
                nextId = nextId + partial.size();
            }
        } catch (IOException e) {
            throw new IllegalStateException("加载知识库文档失败", e);
        }
        return chunks;
    }

    private List<KnowledgeChunk> splitDocument(String filename, String text, long startId) {
        List<KnowledgeChunk> chunks = new ArrayList<KnowledgeChunk>();
        String[] paragraphs = text.split("\\r?\\n\\r?\\n");
        String currentTitle = filename == null ? "保险理赔知识库" : filename;
        StringBuilder current = new StringBuilder();
        long currentId = startId;
        int chunkSize = aiModelProperties.getRag().getChunkSize().intValue();
        int overlap = aiModelProperties.getRag().getChunkOverlap().intValue();

        for (String rawParagraph : paragraphs) {
            String paragraph = rawParagraph.trim();
            if (paragraph.length() == 0) {
                continue;
            }
            if (paragraph.startsWith("#")) {
                currentTitle = paragraph.replace("#", "").trim();
            }
            if (current.length() > 0 && current.length() + paragraph.length() + 2 > chunkSize) {
                String content = current.toString().trim();
                chunks.add(new KnowledgeChunk(currentId++, currentTitle, filename, content));
                String seed = content.substring(Math.max(0, content.length() - overlap));
                current = new StringBuilder(seed);
            }
            if (current.length() > 0) {
                current.append("\n\n");
            }
            current.append(paragraph);
        }
        if (current.length() > 0) {
            chunks.add(new KnowledgeChunk(currentId, currentTitle, filename, current.toString().trim()));
        }
        return chunks;
    }

    private String readText(Resource resource) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8));
        StringBuilder builder = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            builder.append(line).append("\n");
        }
        return builder.toString();
    }
}
