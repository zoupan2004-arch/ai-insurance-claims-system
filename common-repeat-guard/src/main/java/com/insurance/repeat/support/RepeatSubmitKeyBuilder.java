package com.insurance.repeat.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.insurance.repeat.annotation.PreventRepeatSubmit;
import org.aspectj.lang.ProceedingJoinPoint;
import org.springframework.stereotype.Component;
import org.springframework.util.DigestUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;

@Component
public class RepeatSubmitKeyBuilder {

    private final ObjectMapper objectMapper = new ObjectMapper();

    public String build(ProceedingJoinPoint joinPoint, PreventRepeatSubmit annotation) {
        StringBuilder builder = new StringBuilder("insurance:repeat:");
        HttpServletRequest request = currentRequest();

        if (StringUtils.hasText(annotation.key())) {
            builder.append(annotation.key());
        } else {
            builder.append(joinPoint.getSignature().toShortString());
        }

        if (request != null) {
            builder.append(":").append(request.getMethod());
            builder.append(":").append(request.getRequestURI());
        }

        if (annotation.includeUser()) {
            builder.append(":u=").append(resolveUserIdentity(request));
        }

        if (annotation.includeIp()) {
            builder.append(":ip=").append(resolveClientIp(request));
        }

        if (annotation.includeArgsDigest()) {
            builder.append(":arg=").append(buildArgsDigest(joinPoint.getArgs()));
        }

        return builder.toString();
    }

    private HttpServletRequest currentRequest() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes) {
            return ((ServletRequestAttributes) attributes).getRequest();
        }
        return null;
    }

    private String resolveUserIdentity(HttpServletRequest request) {
        if (request == null) {
            return "anonymous";
        }
        String authorization = request.getHeader("Authorization");
        if (StringUtils.hasText(authorization)) {
            return shortMd5(authorization);
        }
        String userId = request.getParameter("userId");
        if (StringUtils.hasText(userId)) {
            return userId;
        }
        return "anonymous";
    }

    private String resolveClientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private String buildArgsDigest(Object[] args) {
        if (args == null || args.length == 0) {
            return "empty";
        }
        StringBuilder builder = new StringBuilder();
        for (Object arg : args) {
            if (arg == null || arg instanceof HttpServletRequest || arg instanceof HttpServletResponse) {
                builder.append("null;");
            } else {
                builder.append(stableJson(arg)).append(';');
            }
        }
        return shortMd5(builder.toString());
    }

    private String stableJson(Object arg) {
        try {
            return objectMapper.writeValueAsString(arg);
        } catch (JsonProcessingException e) {
            return String.valueOf(arg);
        }
    }

    private String shortMd5(String text) {
        String md5 = DigestUtils.md5DigestAsHex(text.getBytes(StandardCharsets.UTF_8));
        return md5.substring(0, 16);
    }
}
