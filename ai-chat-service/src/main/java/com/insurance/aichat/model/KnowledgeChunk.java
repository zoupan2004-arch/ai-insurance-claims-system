package com.insurance.aichat.model;

public class KnowledgeChunk {

    private Long id;
    private String title;
    private String source;
    private String content;

    public KnowledgeChunk() {
    }

    public KnowledgeChunk(Long id, String title, String source, String content) {
        this.id = id;
        this.title = title;
        this.source = source;
        this.content = content;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
