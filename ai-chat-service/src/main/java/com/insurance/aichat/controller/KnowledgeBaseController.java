package com.insurance.aichat.controller;

import com.insurance.repeat.annotation.PreventRepeatSubmit;
import com.insurance.aichat.service.KnowledgeBaseService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/chat/knowledge")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @PostMapping("/reindex")
    @PreventRepeatSubmit(key = "chat:knowledge:reindex", expireSeconds = 10, message = "知识库正在重建中，请勿重复操作")
    public Map<String, Object> reindex() {
        return knowledgeBaseService.rebuildKnowledgeBase();
    }
}
