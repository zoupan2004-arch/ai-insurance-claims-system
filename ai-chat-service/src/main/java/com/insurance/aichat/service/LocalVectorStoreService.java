package com.insurance.aichat.service;

import com.insurance.aichat.model.KnowledgeChunk;
import com.insurance.aichat.model.KnowledgeSearchResult;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

@Service
public class LocalVectorStoreService {

    private final QwenApiClient qwenApiClient;
    private final List<StoredVector> store = Collections.synchronizedList(new ArrayList<StoredVector>());

    public LocalVectorStoreService(QwenApiClient qwenApiClient) {
        this.qwenApiClient = qwenApiClient;
    }

    public void rebuildIndex(List<KnowledgeChunk> chunks) {
        List<StoredVector> nextStore = new ArrayList<StoredVector>();
        for (KnowledgeChunk chunk : chunks) {
            List<Double> vector = qwenApiClient.embedding(chunk.getContent());
            nextStore.add(new StoredVector(chunk.getTitle(), chunk.getSource(), chunk.getContent(), vector));
        }
        synchronized (store) {
            store.clear();
            store.addAll(nextStore);
        }
    }

    public List<KnowledgeSearchResult> search(String query, int topK) {
        if (!qwenApiClient.configured()) {
            return new ArrayList<KnowledgeSearchResult>();
        }
        List<Double> queryVector = qwenApiClient.embedding(query);
        List<KnowledgeSearchResult> results = new ArrayList<KnowledgeSearchResult>();
        synchronized (store) {
            for (StoredVector item : store) {
                KnowledgeSearchResult result = new KnowledgeSearchResult();
                result.setTitle(item.getTitle());
                result.setSource(item.getSource());
                result.setContent(item.getContent());
                result.setScore(cosineSimilarity(queryVector, item.getVector()));
                results.add(result);
            }
        }
        results.sort(Comparator.comparing(KnowledgeSearchResult::getScore).reversed());
        if (results.size() > topK) {
            return new ArrayList<KnowledgeSearchResult>(results.subList(0, topK));
        }
        return results;
    }

    public int size() {
        return store.size();
    }

    private double cosineSimilarity(List<Double> a, List<Double> b) {
        if (a == null || b == null || a.isEmpty() || b.isEmpty() || a.size() != b.size()) {
            return 0D;
        }
        double dot = 0D;
        double normA = 0D;
        double normB = 0D;
        for (int i = 0; i < a.size(); i++) {
            double av = a.get(i).doubleValue();
            double bv = b.get(i).doubleValue();
            dot += av * bv;
            normA += av * av;
            normB += bv * bv;
        }
        if (normA == 0D || normB == 0D) {
            return 0D;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private static class StoredVector {
        private final String title;
        private final String source;
        private final String content;
        private final List<Double> vector;

        private StoredVector(String title, String source, String content, List<Double> vector) {
            this.title = title;
            this.source = source;
            this.content = content;
            this.vector = vector;
        }

        public String getTitle() {
            return title;
        }

        public String getSource() {
            return source;
        }

        public String getContent() {
            return content;
        }

        public List<Double> getVector() {
            return vector;
        }
    }
}
