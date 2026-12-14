package com.mes.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * 轻量 JWT 实现（HS256），只依赖 JDK 与 Jackson：
 * header.payload.signature，签名使用 HmacSHA256 + Base64URL。
 */
@Component
public class JwtUtil {

    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";

    @Value("${mes.jwt.secret}")
    private String secret;

    @Value("${mes.jwt.expire-hours:12}")
    private long expireHours;

    public String createToken(Long userId, String username, String realName, String role) {
        long exp = System.currentTimeMillis() / 1000 + expireHours * 3600;
        ObjectNode payload = MAPPER.createObjectNode();
        payload.put("uid", userId);
        payload.put("uname", username);
        payload.put("rname", realName == null ? "" : realName);
        payload.put("role", role);
        payload.put("exp", exp);

        String head = b64(HEADER_JSON);
        String body = b64(payload.toString());
        String sign = sign(head + "." + body);
        return head + "." + body + "." + sign;
    }

    /**
     * 校验并解析 token，失败返回 null
     */
    public JsonNode parse(String token) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return null;
        }
        String expected = sign(parts[0] + "." + parts[1]);
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        try {
            JsonNode payload = MAPPER.readTree(new String(Base64.getUrlDecoder().decode(parts[1]),
                    StandardCharsets.UTF_8));
            long exp = payload.path("exp").asLong(0);
            if (exp > 0 && exp < System.currentTimeMillis() / 1000) {
                return null;
            }
            return payload;
        } catch (Exception e) {
            return null;
        }
    }

    private String b64(String text) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    private String sign(String content) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(content.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new BizException("token 签名失败");
        }
    }
}
