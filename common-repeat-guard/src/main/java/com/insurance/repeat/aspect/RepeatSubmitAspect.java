package com.insurance.repeat.aspect;

import com.insurance.repeat.annotation.PreventRepeatSubmit;
import com.insurance.repeat.exception.RepeatSubmitException;
import com.insurance.repeat.support.RepeatSubmitKeyBuilder;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Aspect
@Component
public class RepeatSubmitAspect {

    private static final Logger log = LoggerFactory.getLogger(RepeatSubmitAspect.class);

    private final StringRedisTemplate stringRedisTemplate;
    private final RepeatSubmitKeyBuilder repeatSubmitKeyBuilder;

    public RepeatSubmitAspect(StringRedisTemplate stringRedisTemplate,
                              RepeatSubmitKeyBuilder repeatSubmitKeyBuilder) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.repeatSubmitKeyBuilder = repeatSubmitKeyBuilder;
    }

    @Around("@annotation(preventRepeatSubmit)")
    public Object around(ProceedingJoinPoint joinPoint, PreventRepeatSubmit preventRepeatSubmit) throws Throwable {
        String redisKey = repeatSubmitKeyBuilder.build(joinPoint, preventRepeatSubmit);
        try {
            Boolean success = stringRedisTemplate.opsForValue().setIfAbsent(
                    redisKey,
                    "1",
                    Duration.ofSeconds(preventRepeatSubmit.expireSeconds())
            );
            if (!Boolean.TRUE.equals(success)) {
                throw new RepeatSubmitException(preventRepeatSubmit.message());
            }
        } catch (RepeatSubmitException exception) {
            throw exception;
        } catch (Exception exception) {
            log.warn("Repeat submit guard degraded because Redis is unavailable, key={}, reason={}", redisKey, exception.getMessage());
        }
        return joinPoint.proceed();
    }
}
