package com.insurance.repeat.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface PreventRepeatSubmit {

    String key() default "";

    long expireSeconds() default 3L;

    String message() default "操作过于频繁，请勿重复提交";

    boolean includeUser() default true;

    boolean includeIp() default true;

    boolean includeArgsDigest() default true;
}
