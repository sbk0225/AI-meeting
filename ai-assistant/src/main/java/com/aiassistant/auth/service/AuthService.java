package com.aiassistant.auth.service;

import cn.dev33.satoken.secure.BCrypt;
import cn.dev33.satoken.stp.StpUtil;
import com.aiassistant.auth.model.User;
import com.aiassistant.auth.repository.UserRepository;
import com.aiassistant.common.ApiCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;

    public User register(String username, String email, String password, String nickname) {
        if (userRepository.existsByUsername(username)) {
            throw new IllegalArgumentException("用户名已存在");
        }
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("邮箱已注册");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(BCrypt.hashpw(password));
        user.setNickname(nickname != null ? nickname : username);
        user.setStatus(1);

        userRepository.save(user);
        log.info("用户注册成功: userId={}, username={}", user.getId(), username);
        return user;
    }

    public Map<String, Object> login(String account, String password) {
        User user = userRepository.findByUsernameOrEmail(account, account)
                .orElseThrow(() -> new IllegalArgumentException("用户名或密码错误"));

        if (!BCrypt.checkpw(password, user.getPasswordHash())) {
            log.warn("登录失败: 密码错误, account={}", account);
            throw new IllegalArgumentException("用户名或密码错误");
        }

        if (user.getStatus() == 0) {
            throw new IllegalArgumentException("账户已被禁用");
        }

        StpUtil.login(user.getId());
        user.setLastLoginAt(LocalDateTime.now());
        userRepository.save(user);

        Map<String, Object> result = new HashMap<>();
        Map<String, Object> userMap = new HashMap<>();
        userMap.put("id", user.getId());
        userMap.put("username", user.getUsername());
        userMap.put("nickname", user.getNickname());
        userMap.put("avatar_url", user.getAvatarUrl());
        result.put("user", userMap);

        log.info("用户登录成功: userId={}", user.getId());
        return result;
    }

    public Map<String, Object> refreshToken() {
        long userId = StpUtil.getLoginIdAsLong();
        StpUtil.login(userId);

        Map<String, Object> result = new HashMap<>();
        result.put("expires_in", StpUtil.getTokenTimeout());

        log.debug("Token 刷新成功: userId={}", userId);
        return result;
    }

    public void logout() {
        long userId = StpUtil.getLoginIdAsLong();
        StpUtil.logout();
        log.info("用户退出登录: userId={}", userId);
    }

    public Map<String, Object> getCurrentUser() {
        long userId = StpUtil.getLoginIdAsLong();
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        Map<String, Object> userMap = new HashMap<>();
        userMap.put("id", user.getId());
        userMap.put("username", user.getUsername());
        userMap.put("nickname", user.getNickname());
        userMap.put("avatar_url", user.getAvatarUrl());
        return userMap;
    }
}