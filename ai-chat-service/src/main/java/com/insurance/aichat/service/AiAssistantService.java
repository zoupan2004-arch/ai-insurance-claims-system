package com.insurance.aichat.service;

import com.insurance.aichat.config.AiModelProperties;
import com.insurance.aichat.dto.ChatRequest;
import com.insurance.aichat.entity.ChatMessage;
import com.insurance.aichat.model.KnowledgeSearchResult;
import com.insurance.aichat.repository.ChatMessageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AiAssistantService {

    private static final Logger log = LoggerFactory.getLogger(AiAssistantService.class);

    private final ChatMessageRepository chatMessageRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final QwenApiClient qwenApiClient;
    private final LocalVectorStoreService localVectorStoreService;
    private final AiModelProperties aiModelProperties;

    public AiAssistantService(ChatMessageRepository chatMessageRepository,
                              StringRedisTemplate stringRedisTemplate,
                              QwenApiClient qwenApiClient,
                              LocalVectorStoreService localVectorStoreService,
                              AiModelProperties aiModelProperties) {
        this.chatMessageRepository = chatMessageRepository;
        this.stringRedisTemplate = stringRedisTemplate;
        this.qwenApiClient = qwenApiClient;
        this.localVectorStoreService = localVectorStoreService;
        this.aiModelProperties = aiModelProperties;
    }

    public Map<String, Object> reply(ChatRequest request) {
        saveMessage(request.getUserId(), "user", request.getMessage());

        List<KnowledgeSearchResult> references = new ArrayList<KnowledgeSearchResult>();
        try {
            references = localVectorStoreService.search(
                    request.getMessage(),
                    aiModelProperties.getRag().getTopK().intValue()
            );
        } catch (Exception exception) {
            log.warn("Local vector search degraded: {}", exception.getMessage());
        }

        String answer;
        try {
            answer = qwenApiClient.configured()
                    ? buildModelAnswer(request.getUserId(), request.getMessage(), references)
                    : buildFallbackAnswer(request.getMessage(), references);
        } catch (Exception exception) {
            answer = buildFallbackAnswer(request.getMessage(), references)
                    + "\n\n系统提示：" + exception.getMessage();
        }

        saveMessage(request.getUserId(), "assistant", answer);

        Map<String, Object> result = new HashMap<String, Object>();
        result.put("reply", answer);
        result.put("userId", request.getUserId());
        result.put("references", references.stream().map(this::mapReference).collect(Collectors.toList()));
        result.put("llmEnabled", qwenApiClient.configured());
        return result;
    }

    public List<Map<String, Object>> history(Long userId) {
        return chatMessageRepository.findByUserIdOrderByCreatedAtAsc(userId)
                .stream()
                .map(message -> {
                    Map<String, Object> result = new LinkedHashMap<String, Object>();
                    result.put("role", message.getRole());
                    result.put("content", message.getContent());
                    result.put("createdAt", message.getCreatedAt());
                    return result;
                })
                .collect(Collectors.toList());
    }

    public Map<String, Object> riskEvaluation(String claimType, Double amount, String description) {
        String riskLevel = "LOW";
        String suggestion = "建议快速进入自动审核通道。";

        if (amount.doubleValue() > 10000D) {
            riskLevel = "MEDIUM";
            suggestion = "金额较高，建议补充票据、诊疗证明或维修证明后进入人工复核。";
        }
        if (containsAny(description, "多次", "重复", "严重", "夸大", "失联") || amount.doubleValue() > 50000D) {
            riskLevel = "HIGH";
            suggestion = "命中高风险规则，建议进行人工核损、影像校验、责任核验和反欺诈复核。";
        }
        if (containsAny(claimType, "医疗", "住院", "门诊")) {
            suggestion = suggestion + " 医疗类案件应重点核验病历、发票、费用清单、医保结算单和就诊时间逻辑。";
        }
        if (containsAny(claimType, "车险", "车辆", "机动车")) {
            suggestion = suggestion + " 车险案件应补充事故证明、现场照片、维修清单和责任认定材料。";
        }

        Map<String, Object> result = new HashMap<String, Object>();
        result.put("riskLevel", riskLevel);
        result.put("suggestion", suggestion);
        return result;
    }

    private String buildModelAnswer(Long userId, String question, List<KnowledgeSearchResult> references) {
        List<Map<String, String>> messages = new ArrayList<Map<String, String>>();
        messages.add(message("system", buildSystemPrompt()));
        messages.add(message("system", buildKnowledgePrompt(references)));

        List<ChatMessage> history = chatMessageRepository.findByUserIdOrderByCreatedAtAsc(userId);
        int start = Math.max(0, history.size() - 6);
        for (int i = start; i < history.size(); i++) {
            ChatMessage chatMessage = history.get(i);
            messages.add(message("assistant".equals(chatMessage.getRole()) ? "assistant" : "user", chatMessage.getContent()));
        }
        messages.add(message("user", question));
        return qwenApiClient.chat(messages);
    }

    private String buildFallbackAnswer(String question, List<KnowledgeSearchResult> references) {
        StringBuilder builder = new StringBuilder();
        builder.append("当前尚未配置千问 API Key，我先基于本地专业知识库给出建议。\n");
        builder.append("问题：").append(question).append("\n");
        if (references.isEmpty()) {
            builder.append("目前未检索到知识片段，请先在 ai-chat-service 的 application.yml 或环境变量中填写 DASHSCOPE_API_KEY 后重建知识库。");
            return builder.toString();
        }
        builder.append("相关专业依据：\n");
        for (int i = 0; i < references.size(); i++) {
            KnowledgeSearchResult result = references.get(i);
            builder.append(i + 1)
                    .append(". ")
                    .append(result.getTitle())
                    .append("：")
                    .append(result.getContent())
                    .append("\n");
        }
        builder.append("建议优先核对保险合同责任范围、事故经过、理赔时效要求、申请材料完整性和是否存在反欺诈风险信号。");
        return builder.toString();
    }

    private String buildSystemPrompt() {
        return "你是保险公司的高级AI理赔与客服助理，服务对象包括客户、理赔专员和审核人员。"
                + "你的目标是提供专业、稳健、合规、可执行的理赔答复。"
                + "必须优先依据检索到的知识库内容回答，不得编造法规、条款、时效或赔付结论。"
                + "如果知识不足或具体赔付取决于保险合同、责任免除、当地监管规则或案件细节，要明确说明不确定点，并提出需要补充的材料。"
                + "回答时默认使用中文，优先给出结论、依据、所需材料、风险提示和下一步建议。"
                + "对于理赔审核问题，要提醒核验保单责任、事故真实性、时间线一致性、票据一致性、身份一致性、重复赔付和夸大损失等风险点。"
                + "对于客户咨询问题，不要直接承诺赔付成功，只能给出专业判断和流程建议。";
    }

    private String buildKnowledgePrompt(List<KnowledgeSearchResult> references) {
        if (references.isEmpty()) {
            return "当前没有检索到知识库片段，请在回答中明确说明依据不足，并给出需要补充的信息。";
        }
        StringBuilder builder = new StringBuilder();
        builder.append("以下是与当前问题最相关的知识库片段，请优先引用其含义进行回答：\n");
        for (int i = 0; i < references.size(); i++) {
            KnowledgeSearchResult result = references.get(i);
            builder.append("片段").append(i + 1).append("【")
                    .append(result.getTitle()).append(" / ").append(result.getSource()).append("】\n")
                    .append(result.getContent()).append("\n");
        }
        return builder.toString();
    }

    private Map<String, Object> mapReference(KnowledgeSearchResult result) {
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("title", result.getTitle());
        data.put("source", result.getSource());
        data.put("score", result.getScore());
        return data;
    }

    private Map<String, String> message(String role, String content) {
        Map<String, String> message = new HashMap<String, String>();
        message.put("role", role);
        message.put("content", content);
        return message;
    }

    private boolean containsAny(String text, String a, String b, String c) {
        if (text == null) {
            return false;
        }
        return text.contains(a) || text.contains(b) || text.contains(c);
    }

    private boolean containsAny(String text, String a, String b, String c, String d, String e) {
        if (text == null) {
            return false;
        }
        return text.contains(a) || text.contains(b) || text.contains(c) || text.contains(d) || text.contains(e);
    }

    private void saveMessage(Long userId, String role, String content) {
        ChatMessage message = new ChatMessage();
        message.setUserId(userId);
        message.setRole(role);
        message.setContent(content);
        message.setCreatedAt(LocalDateTime.now());
        chatMessageRepository.save(message);
        try {
            stringRedisTemplate.opsForValue().set("insurance:chat:last-role:" + userId, role, Duration.ofMinutes(30));
        } catch (Exception exception) {
            log.warn("Redis unavailable while saving chat context, degraded to Mongo only: {}", exception.getMessage());
        }
    }
}
