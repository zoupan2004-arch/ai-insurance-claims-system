package com.insurance.claim.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

@FeignClient(name = "ai-chat-service")
public interface AiChatClient {

    @GetMapping("/api/chat/risk-evaluation")
    Map<String, Object> riskEvaluation(@RequestParam("claimType") String claimType,
                                       @RequestParam("amount") Double amount,
                                       @RequestParam("description") String description);
}
