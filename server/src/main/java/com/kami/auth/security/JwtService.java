package com.kami.auth.security;

import com.kami.auth.common.BizException;
import com.kami.auth.common.ErrorCode;
import com.kami.auth.config.KamiProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final KamiProperties props;
    private SecretKey adminKey;
    private SecretKey clientKey;

    @PostConstruct
    void init() {
        this.adminKey = decodeKey(props.getJwt().getAdminSecret(), "admin");
        this.clientKey = decodeKey(props.getJwt().getClientSecret(), "client");
    }

    private SecretKey decodeKey(String b64, String label) {
        if (b64 == null || b64.isBlank()) {
            throw new BizException(ErrorCode.CRYPTO_ERROR, "kami.jwt." + label + "-secret 未配置");
        }
        byte[] raw;
        try {
            raw = Base64.getDecoder().decode(b64);
        } catch (IllegalArgumentException e) {
            raw = b64.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }
        if (raw.length < 32) {
            throw new BizException(ErrorCode.CRYPTO_ERROR,
                    "JWT " + label + " 密钥长度不足 32 字节");
        }
        return Keys.hmacShaKeyFor(raw);
    }

    // ===== Admin =====

    public String issueAdmin(Long adminId, String username, String role) {
        Instant now = Instant.now();
        Instant exp = now.plus(Duration.ofMinutes(props.getJwt().getAdminTtlMinutes()));
        return Jwts.builder()
                .subject(String.valueOf(adminId))
                .claims(Map.of("u", username, "r", role, "k", "admin"))
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(adminKey)
                .compact();
    }

    public Claims parseAdmin(String token) {
        return parse(token, adminKey, "admin");
    }

    // ===== Client =====

    public String issueClient(Long deviceId, Long cardId, Long productId, int ttlSeconds) {
        Instant now = Instant.now();
        Instant exp = now.plusSeconds(Math.max(ttlSeconds, 30));
        return Jwts.builder()
                .subject(String.valueOf(deviceId))
                .claims(Map.of("c", cardId, "p", productId, "k", "client"))
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(clientKey)
                .compact();
    }

    public Claims parseClient(String token) {
        return parse(token, clientKey, "client");
    }

    private Claims parse(String token, SecretKey key, String kind) {
        try {
            Claims c = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload();
            Object k = c.get("k");
            if (k == null || !kind.equals(k.toString())) {
                throw new BizException(ErrorCode.TOKEN_INVALID, "token kind 不匹配");
            }
            return c;
        } catch (ExpiredJwtException e) {
            throw new BizException(ErrorCode.TOKEN_EXPIRED, "令牌已过期");
        } catch (JwtException e) {
            throw new BizException(ErrorCode.TOKEN_INVALID, "令牌无效");
        }
    }
}
