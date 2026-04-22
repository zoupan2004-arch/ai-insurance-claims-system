package com.insurance.user.service;

import com.insurance.user.dto.LoginRequest;
import com.insurance.user.dto.RegisterRequest;
import com.insurance.user.entity.UserAccount;
import com.insurance.user.repository.UserAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private static final String TOKEN_PREFIX = "insurance:token:";
    private static final Duration TOKEN_TTL = Duration.ofHours(12);

    private final UserAccountRepository userAccountRepository;
    private final StringRedisTemplate stringRedisTemplate;
    private final Map<String, LocalToken> localTokenStore = new ConcurrentHashMap<String, LocalToken>();

    public UserService(UserAccountRepository userAccountRepository, StringRedisTemplate stringRedisTemplate) {
        this.userAccountRepository = userAccountRepository;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public Map<String, Object> register(RegisterRequest request) {
        userAccountRepository.findByUsername(request.getUsername()).ifPresent(user -> {
            throw new IllegalArgumentException("用户名已存在");
        });

        UserAccount user = new UserAccount();
        user.setUsername(request.getUsername());
        user.setPassword(md5(request.getPassword()));
        user.setRealName(request.getRealName());
        user.setPhone(request.getPhone());
        user.setCreatedAt(LocalDateTime.now());
        userAccountRepository.save(user);

        Map<String, Object> result = new HashMap<String, Object>();
        result.put("message", "注册成功");
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        return result;
    }

    public Map<String, Object> login(LoginRequest request) {
        UserAccount user = userAccountRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        if (!user.getPassword().equals(md5(request.getPassword()))) {
            throw new IllegalArgumentException("密码错误");
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        saveToken(token, user.getId());

        Map<String, Object> result = new HashMap<String, Object>();
        result.put("token", token);
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        result.put("tokenStorage", localTokenStore.containsKey(token) ? "MEMORY_FALLBACK" : "REDIS");
        return result;
    }

    public Map<String, Object> currentUser(String token) {
        String userId = loadTokenUserId(cleanToken(token));
        if (userId == null) {
            throw new IllegalArgumentException("登录已过期");
        }

        UserAccount user = userAccountRepository.findById(Long.valueOf(userId))
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        Map<String, Object> result = new HashMap<String, Object>();
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("realName", user.getRealName());
        result.put("phone", user.getPhone());
        return result;
    }

    private void saveToken(String token, Long userId) {
        try {
            stringRedisTemplate.opsForValue().set(TOKEN_PREFIX + token, String.valueOf(userId), TOKEN_TTL);
        } catch (Exception exception) {
            log.warn("Redis unavailable while saving login token, switching to local fallback: {}", exception.getMessage());
            localTokenStore.put(token, new LocalToken(String.valueOf(userId), System.currentTimeMillis() + TOKEN_TTL.toMillis()));
        }
    }

    private String loadTokenUserId(String token) {
        try {
            return stringRedisTemplate.opsForValue().get(TOKEN_PREFIX + token);
        } catch (Exception exception) {
            log.warn("Redis unavailable while loading login token, reading local fallback: {}", exception.getMessage());
            clearExpiredLocalTokens();
            LocalToken localToken = localTokenStore.get(token);
            if (localToken == null || localToken.getExpireAt() < System.currentTimeMillis()) {
                localTokenStore.remove(token);
                return null;
            }
            return localToken.getUserId();
        }
    }

    private void clearExpiredLocalTokens() {
        Iterator<Map.Entry<String, LocalToken>> iterator = localTokenStore.entrySet().iterator();
        long now = System.currentTimeMillis();
        while (iterator.hasNext()) {
            Map.Entry<String, LocalToken> entry = iterator.next();
            if (entry.getValue().getExpireAt() < now) {
                iterator.remove();
            }
        }
    }

    private String cleanToken(String token) {
        return token.replace("Bearer ", "").trim();
    }

    private String md5(String text) {
        return DigestUtils.md5DigestAsHex(text.getBytes(StandardCharsets.UTF_8));
    }

    private static class LocalToken {
        private final String userId;
        private final long expireAt;

        private LocalToken(String userId, long expireAt) {
            this.userId = userId;
            this.expireAt = expireAt;
        }

        public String getUserId() {
            return userId;
        }

        public long getExpireAt() {
            return expireAt;
        }
    }
}
