package com.insurance.claim.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.claim.client.AiChatClient;
import com.insurance.claim.dto.ClaimCreateRequest;
import com.insurance.claim.dto.ClaimStatusUpdateRequest;
import com.insurance.claim.entity.ClaimCase;
import com.insurance.claim.entity.ClaimStatus;
import com.insurance.claim.repository.ClaimCaseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ClaimService {

    private static final Logger log = LoggerFactory.getLogger(ClaimService.class);
    private static final String DASHBOARD_KEY = "insurance:dashboard:summary";

    private final ClaimCaseRepository claimCaseRepository;
    private final AiChatClient aiChatClient;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ClaimService(ClaimCaseRepository claimCaseRepository,
                        AiChatClient aiChatClient,
                        StringRedisTemplate stringRedisTemplate) {
        this.claimCaseRepository = claimCaseRepository;
        this.aiChatClient = aiChatClient;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public Map<String, Object> createClaim(ClaimCreateRequest request) {
        Map<String, Object> aiResult = safeRiskEvaluation(request);

        ClaimCase claimCase = new ClaimCase();
        claimCase.setUserId(request.getUserId());
        claimCase.setPolicyNo(request.getPolicyNo());
        claimCase.setClaimType(request.getClaimType());
        claimCase.setDescription(request.getDescription());
        claimCase.setAmount(request.getAmount());
        claimCase.setStatus(ClaimStatus.SUBMITTED);
        claimCase.setAiSuggestion(String.valueOf(aiResult.get("suggestion")));
        claimCase.setCreatedAt(LocalDateTime.now());
        claimCase.setUpdatedAt(LocalDateTime.now());
        claimCaseRepository.save(claimCase);

        safeDeleteDashboardCache();
        return mapClaim(claimCase);
    }

    public List<Map<String, Object>> listClaims(Long userId) {
        List<ClaimCase> claims = userId == null
                ? claimCaseRepository.findAll().stream()
                .sorted(Comparator.comparing(ClaimCase::getCreatedAt).reversed())
                .collect(Collectors.toList())
                : claimCaseRepository.findByUserIdOrderByCreatedAtDesc(userId);

        return claims.stream().map(this::mapClaim).collect(Collectors.toList());
    }

    public Map<String, Object> getClaimDetail(Long id) {
        ClaimCase claimCase = loadClaim(id);
        return mapClaim(claimCase);
    }

    public Map<String, Object> updateStatus(Long id, ClaimStatusUpdateRequest request) {
        ClaimCase claimCase = loadClaim(id);
        claimCase.setStatus(ClaimStatus.valueOf(request.getStatus()));
        claimCase.setAuditComment(request.getAuditComment());
        claimCase.setUpdatedAt(LocalDateTime.now());
        claimCaseRepository.save(claimCase);
        safeDeleteDashboardCache();
        return mapClaim(claimCase);
    }

    public Map<String, Object> dashboardSummary() {
        try {
            String cached = stringRedisTemplate.opsForValue().get(DASHBOARD_KEY);
            if (cached != null) {
                return objectMapper.readValue(cached, Map.class);
            }
        } catch (Exception exception) {
            log.warn("Redis unavailable while reading claim dashboard cache, using DB summary: {}", exception.getMessage());
        }

        List<ClaimCase> claims = claimCaseRepository.findAll();
        Map<String, Object> summary = new LinkedHashMap<String, Object>();
        summary.put("totalClaims", claims.size());
        summary.put("submitted", claims.stream().filter(c -> c.getStatus() == ClaimStatus.SUBMITTED).count());
        summary.put("reviewing", claims.stream().filter(c -> c.getStatus() == ClaimStatus.REVIEWING).count());
        summary.put("approved", claims.stream().filter(c -> c.getStatus() == ClaimStatus.APPROVED).count());
        summary.put("rejected", claims.stream().filter(c -> c.getStatus() == ClaimStatus.REJECTED).count());
        summary.put("totalAmount", claims.stream().mapToDouble(ClaimCase::getAmount).sum());

        try {
            stringRedisTemplate.opsForValue().set(DASHBOARD_KEY, objectMapper.writeValueAsString(summary), Duration.ofMinutes(10));
        } catch (Exception exception) {
            log.warn("Redis unavailable while caching claim dashboard summary: {}", exception.getMessage());
        }
        return summary;
    }

    private Map<String, Object> safeRiskEvaluation(ClaimCreateRequest request) {
        try {
            return aiChatClient.riskEvaluation(
                    request.getClaimType(),
                    request.getAmount(),
                    request.getDescription()
            );
        } catch (Exception exception) {
            log.warn("AI risk evaluation degraded during claim submit: {}", exception.getMessage());
            Map<String, Object> fallback = new LinkedHashMap<String, Object>();
            fallback.put("riskLevel", "UNKNOWN");
            fallback.put("suggestion", "AI 风险评估暂时不可用，系统已受理理赔申请，建议后续进入人工复核。");
            return fallback;
        }
    }

    private void safeDeleteDashboardCache() {
        try {
            stringRedisTemplate.delete(DASHBOARD_KEY);
        } catch (Exception exception) {
            log.warn("Redis unavailable while clearing claim dashboard cache: {}", exception.getMessage());
        }
    }

    private ClaimCase loadClaim(Long id) {
        return claimCaseRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("理赔单不存在"));
    }

    private Map<String, Object> mapClaim(ClaimCase claimCase) {
        Map<String, Object> result = new LinkedHashMap<String, Object>();
        result.put("id", claimCase.getId());
        result.put("userId", claimCase.getUserId());
        result.put("policyNo", claimCase.getPolicyNo());
        result.put("claimType", claimCase.getClaimType());
        result.put("description", claimCase.getDescription());
        result.put("amount", claimCase.getAmount());
        result.put("status", claimCase.getStatus().name());
        result.put("aiSuggestion", claimCase.getAiSuggestion());
        result.put("auditComment", claimCase.getAuditComment());
        result.put("createdAt", claimCase.getCreatedAt());
        result.put("updatedAt", claimCase.getUpdatedAt());
        return result;
    }
}
