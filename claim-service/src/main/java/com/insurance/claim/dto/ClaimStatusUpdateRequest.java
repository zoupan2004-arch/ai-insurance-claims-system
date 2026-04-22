package com.insurance.claim.dto;

import javax.validation.constraints.NotBlank;

public class ClaimStatusUpdateRequest {

    @NotBlank
    private String status;

    private String auditComment;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getAuditComment() {
        return auditComment;
    }

    public void setAuditComment(String auditComment) {
        this.auditComment = auditComment;
    }
}
