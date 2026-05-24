package com.kami.auth.modules.client.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kami.auth.common.BizException;
import com.kami.auth.common.ErrorCode;
import com.kami.auth.modules.card.entity.CardKey;
import com.kami.auth.modules.card.service.CardKeyService;
import com.kami.auth.modules.client.dto.ClientEnvelope;
import com.kami.auth.modules.client.dto.HeartbeatPayload;
import com.kami.auth.modules.client.dto.HeartbeatResponsePayload;
import com.kami.auth.modules.device.entity.Device;
import com.kami.auth.modules.device.service.DeviceService;
import com.kami.auth.modules.log.entity.HeartbeatLog;
import com.kami.auth.modules.log.service.HeartbeatLogService;
import com.kami.auth.modules.product.entity.Product;
import com.kami.auth.modules.product.service.ProductService;
import com.kami.auth.security.CryptoUtils;
import com.kami.auth.security.DbCipher;
import com.kami.auth.security.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

/**
 * 客户端业务会话：心跳 / 校验 / 解绑
 * 协议：信封 + AES-GCM(sessionKey) + HMAC(sessionKey) + Bearer JWT
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ClientSessionService {

    private final ProductService productService;
    private final CardKeyService cardService;
    private final DeviceService deviceService;
    private final NonceStore nonceStore;
    private final JwtService jwtService;
    private final DbCipher dbCipher;
    private final HeartbeatLogService logService;
    private final ObjectMapper om = new ObjectMapper();

    public ClientEnvelope heartbeat(String bearer, ClientEnvelope env, HttpServletRequest http) {
        return handle("heartbeat", bearer, env, http, false);
    }

    public ClientEnvelope verify(String bearer, ClientEnvelope env, HttpServletRequest http) {
        return handle("verify", bearer, env, http, true);
    }

    public ClientEnvelope unbind(String bearer, ClientEnvelope env, HttpServletRequest http) {
        return handle("unbind", bearer, env, http, false);
    }

    @Transactional
    protected ClientEnvelope handle(String action, String bearer, ClientEnvelope env,
                                    HttpServletRequest http, boolean consumeCount) {
        long t0 = System.currentTimeMillis();
        Long productId = null, cardId = null, deviceId = null;
        String fp = null;
        String code = "0", message = "ok";
        byte result = 0;
        try {
            if (bearer == null || !bearer.startsWith("Bearer ")) {
                throw new BizException(ErrorCode.UNAUTHORIZED);
            }
            // 1) JWT
            Claims c = jwtService.parseClient(bearer.substring(7));
            deviceId = Long.valueOf(c.getSubject());
            cardId = c.get("c", Long.class);
            productId = c.get("p", Long.class);

            // 2) load entities
            Product product = productService.getOrThrow(productId);
            if (!product.getProductKey().equals(env.getProductKey())) {
                throw new BizException(ErrorCode.PARAM_INVALID, "productKey 不匹配 token");
            }
            Device device = deviceService.getOrThrow(deviceId);
            if (device.getStatus() == null || device.getStatus() != Device.STATUS_NORMAL) {
                throw new BizException(ErrorCode.DEVICE_NOT_BOUND);
            }
            if (!CryptoUtils.constantTimeEquals(
                    device.getSessionTokenHash(), CryptoUtils.sha256Hex(bearer.substring(7)))) {
                throw new BizException(ErrorCode.TOKEN_INVALID, "token 与设备绑定不一致");
            }
            CardKey card = cardService.getOrThrow(cardId);
            if (card.getStatus() == CardKey.STATUS_DISABLED)
                throw new BizException(ErrorCode.CARD_DISABLED);
            if (card.getStatus() == CardKey.STATUS_EXHAUST)
                throw new BizException(ErrorCode.CARD_EXHAUSTED);

            // 3) 解密 sessionKey
            byte[] sessionKey = CryptoUtils.base64Decode(dbCipher.decrypt(device.getSessionKeyEnc()));

            // 4) ts/nonce
            nonceStore.checkAndConsume(env.getProductKey(), env.getTs(), env.getNonce());

            // 5) sign with sessionKey（统一公式：keyEnvelope 段对 heartbeat 永远为空字符串）
            String signSrc = env.getProductKey() + env.getTs() + env.getNonce()
                    + (env.getKeyEnvelope() == null ? "" : env.getKeyEnvelope())
                    + env.getPayload();
            String expected = CryptoUtils.hmacSha256(sessionKey, signSrc);
            if (!CryptoUtils.constantTimeEquals(expected, env.getSign())) {
                throw new BizException(ErrorCode.SIGN_INVALID);
            }

            // 6) AES-GCM 解密 payload
            byte[] plain = CryptoUtils.aesGcmDecrypt(sessionKey, env.getPayload());
            HeartbeatPayload body = om.readValue(plain, HeartbeatPayload.class);
            fp = body.getDeviceFingerprint();
            if (fp == null || !fp.equals(device.getDeviceFingerprint())) {
                throw new BizException(ErrorCode.DEVICE_FINGERPRINT_MISMATCH);
            }

            // 7) 业务处理
            LocalDateTime now = LocalDateTime.now();
            Long expireMs = null;
            Long remainTtl = null;
            Integer remainCount = null;

            // 卡密过期 / 耗尽 判定（时长卡 / 次数卡）
            if (card.getCardType() == CardKey.TYPE_DURATION && card.getExpireAt() != null) {
                if (card.getExpireAt().isBefore(now)) {
                    card.setStatus(CardKey.STATUS_EXPIRED);
                    cardService.mapper().updateById(card);
                    throw new BizException(ErrorCode.CARD_EXPIRED);
                }
                remainTtl = java.time.Duration.between(now, card.getExpireAt()).getSeconds();
                expireMs = card.getExpireAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            } else if (card.getCardType() == CardKey.TYPE_UNLIMITED) {
                remainTtl = -1L;
            }

            if (card.getCardType() == CardKey.TYPE_COUNT) {
                remainCount = Math.max(0, card.getTotalCount() - card.getUsedCount());
                if (remainCount <= 0) {
                    card.setStatus(CardKey.STATUS_EXHAUST);
                    cardService.mapper().updateById(card);
                    throw new BizException(ErrorCode.CARD_EXHAUSTED);
                }
                if (consumeCount) {
                    card.setUsedCount(card.getUsedCount() + 1);
                    remainCount -= 1;
                    if (remainCount == 0) card.setStatus(CardKey.STATUS_EXHAUST);
                    cardService.mapper().updateById(card);
                }
            }

            // 解绑
            if ("unbind".equals(action)) {
                device.setStatus(Device.STATUS_UNBOUND);
                device.setOnlineStatus((byte) 0);
                device.setUnbindAt(now);
                device.setUnbindReason("client-self");
                device.setSessionKeyEnc(null);
                device.setSessionTokenHash(null);
            } else {
                device.setLastHeartbeatAt(now);
                device.setLastIp(http == null ? null : clientIp(http));
                device.setOnlineStatus((byte) 1);
            }
            deviceService.mapper().updateById(device);

            // 8) 响应明文 → AES-GCM(sessionKey) → HMAC(sessionKey)
            HeartbeatResponsePayload respPlain = HeartbeatResponsePayload.builder()
                    .remainTtl(remainTtl)
                    .remainCount(remainCount)
                    .expireAt(expireMs)
                    .serverTs(System.currentTimeMillis())
                    .build();
            String respCipher = CryptoUtils.aesGcmEncrypt(sessionKey, om.writeValueAsBytes(respPlain));

            ClientEnvelope resp = new ClientEnvelope();
            resp.setProductKey(env.getProductKey());
            resp.setTs(System.currentTimeMillis());
            resp.setNonce(UUID.randomUUID().toString());
            resp.setPayload(respCipher);
            resp.setSign(CryptoUtils.hmacSha256(sessionKey,
                    resp.getProductKey() + resp.getTs() + resp.getNonce() + resp.getPayload()));
            result = 1;
            return resp;
        } catch (BizException e) {
            code = String.valueOf(e.getCode());
            message = e.getMessage();
            throw e;
        } catch (Exception e) {
            log.error("{} fail", action, e);
            code = String.valueOf(ErrorCode.SYSTEM_ERROR.getCode());
            message = e.getMessage();
            throw new BizException(ErrorCode.SYSTEM_ERROR, e.getMessage());
        } finally {
            HeartbeatLog hb = new HeartbeatLog();
            hb.setProductId(productId);
            hb.setCardId(cardId);
            hb.setDeviceId(deviceId);
            hb.setFingerprint(fp);
            hb.setIp(clientIp(http));
            hb.setAction(action);
            hb.setResult(result);
            hb.setCode(code);
            hb.setMessage(message == null ? null : message.substring(0, Math.min(message.length(), 500)));
            hb.setLatencyMs((int) (System.currentTimeMillis() - t0));
            logService.saveAsync(hb);
        }
    }

    private static String clientIp(HttpServletRequest req) {
        if (req == null) return null;
        String[] hs = {"X-Forwarded-For", "X-Real-IP"};
        for (String h : hs) {
            String v = req.getHeader(h);
            if (v != null && !v.isBlank()) {
                int c = v.indexOf(',');
                return (c > 0 ? v.substring(0, c) : v).trim();
            }
        }
        return req.getRemoteAddr();
    }
}
