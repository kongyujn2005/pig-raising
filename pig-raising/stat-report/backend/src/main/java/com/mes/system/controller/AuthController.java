package com.mes.system.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.mes.common.AuthContext;
import com.mes.common.BizException;
import com.mes.common.JwtUtil;
import com.mes.common.Result;
import com.mes.system.entity.SysUser;
import com.mes.system.mapper.SysUserMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 登录鉴权
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final SysUserMapper userMapper;
    private final JwtUtil jwtUtil;

    public AuthController(SysUserMapper userMapper, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody LoginRequest request) {
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()
                || request.getPassword() == null) {
            throw new BizException(400, "请输入账号和密码");
        }
        SysUser user = userMapper.selectOne(new QueryWrapper<SysUser>()
                .eq("username", request.getUsername().trim()));
        if (user == null) {
            throw new BizException(400, "账号不存在");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BizException(400, "账号已停用，请联系管理员");
        }
        if (!sha256(request.getPassword()).equalsIgnoreCase(user.getPassword())) {
            throw new BizException(400, "密码错误");
        }
        String token = jwtUtil.createToken(user.getId(), user.getUsername(), user.getRealName(), user.getRole());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("token", token);
        data.put("user", toUserInfo(user));
        return Result.ok("登录成功", data);
    }

    @GetMapping("/me")
    public Result<Map<String, Object>> me() {
        AuthContext.LoginUser current = AuthContext.get();
        if (current == null) {
            throw new BizException(401, "未登录");
        }
        SysUser user = userMapper.selectById(current.getId());
        if (user == null) {
            throw new BizException(401, "账号不存在");
        }
        return Result.ok(toUserInfo(user));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.ok();
    }

    private Map<String, Object> toUserInfo(SysUser user) {
        Map<String, Object> info = new HashMap<>();
        info.put("id", user.getId());
        info.put("username", user.getUsername());
        info.put("realName", user.getRealName());
        info.put("role", user.getRole());
        info.put("phone", user.getPhone());
        return info;
    }

    public static String sha256(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(bytes.length * 2);
            for (byte b : bytes) {
                String hex = Integer.toHexString(b & 0xFF);
                if (hex.length() == 1) {
                    sb.append('0');
                }
                sb.append(hex);
            }
            return sb.toString();
        } catch (Exception e) {
            throw new BizException("密码加密失败");
        }
    }

    public static class LoginRequest {
        private String username;
        private String password;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }
}
