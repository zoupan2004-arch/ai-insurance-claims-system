package com.insurance.claim.controller;

import com.insurance.claim.dto.ClaimCreateRequest;
import com.insurance.claim.dto.ClaimStatusUpdateRequest;
import com.insurance.claim.service.ClaimService;
import com.insurance.repeat.annotation.PreventRepeatSubmit;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/claims")
public class ClaimController {

    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @PostMapping
    @PreventRepeatSubmit(key = "claim:create", expireSeconds = 5, message = "理赔申请已在处理中，请勿重复提交")
    public Map<String, Object> create(@Valid @RequestBody ClaimCreateRequest request) {
        return claimService.createClaim(request);
    }

    @GetMapping
    public List<Map<String, Object>> list(@RequestParam(required = false) Long userId) {
        return claimService.listClaims(userId);
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        return claimService.getClaimDetail(id);
    }

    @PutMapping("/{id}/status")
    @PreventRepeatSubmit(key = "claim:status:update", expireSeconds = 3, message = "状态更新过于频繁，请稍后重试")
    public Map<String, Object> updateStatus(@PathVariable Long id, @Valid @RequestBody ClaimStatusUpdateRequest request) {
        return claimService.updateStatus(id, request);
    }

    @GetMapping("/dashboard/summary")
    public Map<String, Object> summary() {
        return claimService.dashboardSummary();
    }
}
