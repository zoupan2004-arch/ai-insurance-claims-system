package com.insurance.aichat.controller;

import com.insurance.aichat.dto.ChatRequest;
import com.insurance.aichat.service.AiAssistantService;
import com.insurance.repeat.annotation.PreventRepeatSubmit;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class AiChatController {

    private final AiAssistantService aiAssistantService;

    public AiChatController(AiAssistantService aiAssistantService) {
        this.aiAssistantService = aiAssistantService;
    }

    @PostMapping("/message")
    @PreventRepeatSubmit(key = "chat:message", expireSeconds = 2, message = "消息发送过快，请勿重复点击")
    public Map<String, Object> chat(@Valid @RequestBody ChatRequest request) {
        return aiAssistantService.reply(request);
    }

    @GetMapping("/history")
    public List<Map<String, Object>> history(@RequestParam Long userId) {
        return aiAssistantService.history(userId);
    }

    @GetMapping("/risk-evaluation")
    public Map<String, Object> riskEvaluation(@RequestParam String claimType,
                                              @RequestParam Double amount,
                                              @RequestParam String description) {
        return aiAssistantService.riskEvaluation(claimType, amount, description);
    }
}
