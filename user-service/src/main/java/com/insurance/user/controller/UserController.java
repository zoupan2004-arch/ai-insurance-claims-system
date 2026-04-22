package com.insurance.user.controller;

import com.insurance.repeat.annotation.PreventRepeatSubmit;
import com.insurance.user.dto.LoginRequest;
import com.insurance.user.dto.RegisterRequest;
import com.insurance.user.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    @PreventRepeatSubmit(key = "user:register", expireSeconds = 5, message = "注册请求过于频繁，请稍后再试")
    public Map<String, Object> register(@Valid @RequestBody RegisterRequest request) {
        return userService.register(request);
    }

    @PostMapping("/login")
    @PreventRepeatSubmit(key = "user:login", expireSeconds = 3, message = "登录请求过于频繁，请勿重复点击")
    public Map<String, Object> login(@Valid @RequestBody LoginRequest request) {
        return userService.login(request);
    }

    @GetMapping("/me")
    public Map<String, Object> me(@RequestHeader("Authorization") String token) {
        return userService.currentUser(token);
    }
}
