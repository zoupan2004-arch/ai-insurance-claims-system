package com.insurance.aichat.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

public class ChatRequest {

    @NotNull
    private Long userId;

    @NotBlank
    private String message;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
