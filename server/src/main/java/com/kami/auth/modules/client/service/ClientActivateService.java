package com.kami.auth.modules.client.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kami.auth.common.BizException;
import com.kami.auth.common.ErrorCode;
import com.kami.auth.config.KamiProperties;
import com.kami.auth.modules.card.entity.CardKey;
import com.kami.auth.modules.card.service.CardKeyService;
import com.kami.auth.modules.client.dto.ActivatePayload;
import com.kami.auth.modules.client.dto.ActivateResponsePayload;
import com.kami.auth.modules.client.dto.ClientEnvelope;
import com.kami.auth.modules.device.entity.Device;
import com.kami.auth.modules.device.service.DeviceService;
import com.kami.auth.modules.log.entity.HeartbeatLog;
import com.kami.auth.modules.log.service.HeartbeatLogService;
import com.kami.auth.modules.product.entity.Product;
import com.kami.auth.modules.product.service.ProductService;
import com.kami.auth.security.CryptoUtils;
import com.kami.auth.security.DbCipher;
import com.kami.auth.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ClientActivateService {

    private final ProductService productService;
    private final CardKeyService cardService;
    private final DeviceService deviceService;
    private final NonceStore nonceStore;
    private final JwtService jwtService;
    private final DbCipher dbCipher;
    private final HeartbeatLogService logService;
    private final KamiProperties props;
    private final ObjectMapper om = new ObjectMapper();

    /**
     * 激活：信封 → RSA 解 payload → 校卡密 → 绑设备 → 下发 sessionKey/token
     * 返回的是 加密+签名 后的 ClientEnvelope（响应也走信封）
     */
    @Transactional
    public ClientEnvelope activate(ClientEnvelope env, HttpServletRequest http) {
        long t0 = System.currentTimeMillis();
        Long productId = null, cardId = null, deviceId = null;
        String code = "0";
        String message = "ok";
        byte result = 0;
        String fp = null;
        try {
            // 1) load product + check status
            Product product = productService.getByKeyOrThrow(env.getProductKey());
            productId = product.getId();
            if (product.getStatus() != null && product.getStatus() == 0) {
                throw new BizException(ErrorCode.PRODUCT_DISABLED);
            }

            // 2) ts + nonce
            nonceStore.checkAndConsume(env.getProductKey(), env.getTs(), env.getNonce());

            // 3) sign HMAC(productHmac, productKey + ts + nonce + (keyEnvelope||"") + payload)
            String hmacSecret = productService.decryptHmacSecret(product);
            String signSrc = env.getProductKey() + env.getTs() + env.getNonce()
                    + nullSafe(env.getKeyEnvelope()) + env.getPayload();
            String expected = CryptoUtils.hmacSha256(base64ToBytes(hmacSecret), signSrc);
            if (!CryptoUtils.constantTimeEquals(expected, env.getSign())) {
                throw new BizException(ErrorCode.SIGN_INVALID);
            }
            if (env.getKeyEnvelope() == null || env.getKeyEnvelope().isBlank()) {
                throw new BizException(ErrorCode.PARAM_INVALID,
                        "activate 请求必须携带 keyEnvelope=RSA(productPubKey, reqAesKey)");
            }

            // 4) 混合解密：RSA(productPriv) keyEnvelope → reqAesKey；AES-GCM(reqAesKey) payload → plain
            PrivateKey priv = CryptoUtils.loadPrivateKey(productService.decryptPrivKey(product));
            byte[] reqAesKey = CryptoUtils.rsaOaepDecrypt(priv, env.getKeyEnvelope());
            byte[] plain = CryptoUtils.aesGcmDecrypt(reqAesKey, env.getPayload());
            ActivatePayload body = om.readValue(plain, ActivatePayload.class);
            if (body.getCardNo() == null || body.getDeviceFingerprint() == null
                    || body.getClientPubKey() == null) {
                throw new BizException(ErrorCode.PARAM_INVALID, "cardNo / deviceFingerprint / clientPubKey 必填");
            }
            fp = body.getDeviceFingerprint();

            // 5) 验卡密
            CardKey card = cardService.getByHashOrThrow(CryptoUtils.sha256Hex(body.getCardNo()));
            cardId = card.getId();
            if (!card.getProductId().equals(product.getId())) {
                throw new BizException(ErrorCode.CARD_PRODUCT_MISMATCH);
            }
            switch (card.getStatus()) {
                case CardKey.STATUS_DISABLED -> throw new BizException(ErrorCode.CARD_DISABLED);
                case CardKey.STATUS_EXPIRED  -> throw new BizException(ErrorCode.CARD_EXPIRED);
                case CardKey.STATUS_EXHAUST  -> throw new BizException(ErrorCode.CARD_EXHAUSTED);
                default -> { /* 0=inactive 或 1=active 都允许 */ }
            }
            // 时长卡：若已激活且已过期，置 EXPIRED 并抛
            if (card.getCardType() == CardKey.TYPE_DURATION
                    && card.getStatus() == CardKey.STATUS_ACTIVE
                    && card.getExpireAt() != null
                    && card.getExpireAt().isBefore(LocalDateTime.now())) {
                card.setStatus(CardKey.STATUS_EXPIRED);
                cardService.mapper().updateById(card);
                throw new BizException(ErrorCode.CARD_EXPIRED);
            }

            // 6) 设备绑定
            Device device = deviceService.findActiveByCardAndFingerprint(card.getId(), body.getDeviceFingerprint());
            boolean newBound = device == null;
            if (newBound) {
                // 校验当前已绑定数量
                int bound = deviceService.countBoundDevices(card.getId());
                if (bound >= product.getMaxDevicePerCard()) {
                    throw new BizException(ErrorCode.CARD_DEVICE_LIMIT);
                }
                device = new Device();
                device.setProductId(product.getId());
                device.setCardId(card.getId());
                device.setDeviceFingerprint(body.getDeviceFingerprint());
                device.setBindAt(LocalDateTime.now());
            } else if (device.getStatus() != null && device.getStatus() == Device.STATUS_BANNED) {
                throw new BizException(ErrorCode.DEVICE_BANNED);
            }
            device.setDeviceName(body.getDeviceName());
            device.setDeviceInfo(body.getDeviceInfo() == null ? null
                    : om.writeValueAsString(body.getDeviceInfo()));
            device.setLastIp(clientIp(http));
            device.setLastHeartbeatAt(LocalDateTime.now());
            device.setOnlineStatus((byte) 1);
            device.setStatus(Device.STATUS_NORMAL);

            // 7) 生成 sessionKey + token
            byte[] sessionKey = CryptoUtils.randomAesKey();
            String sessionKeyB64 = CryptoUtils.base64Encode(sessionKey);
            int tokenTtl = Math.max(60, product.getHeartbeatInterval() * 3);
            String token = jwtService.issueClient(0L /* placeholder, will replace after insert */,
                    card.getId(), product.getId(), tokenTtl);
            // 暂存：device.session_key_enc / session_token_hash
            device.setSessionKeyEnc(dbCipher.encrypt(sessionKeyB64));
            device.setSessionTokenHash(CryptoUtils.sha256Hex(token));

            if (newBound) deviceService.mapper().insert(device);
            else          deviceService.mapper().updateById(device);
            deviceId = device.getId();
            // 重签 token，把真实 deviceId 放进去
            token = jwtService.issueClient(device.getId(), card.getId(), product.getId(), tokenTtl);
            device.setSessionTokenHash(CryptoUtils.sha256Hex(token));
            deviceService.mapper().updateById(device);

            // 8) 卡密状态机
            Long expireMs = null;
            Integer remainCount = null;
            if (card.getStatus() == CardKey.STATUS_INACTIVE) {
                card.setActivatedAt(LocalDateTime.now());
                if (card.getCardType() == CardKey.TYPE_DURATION) {
                    LocalDateTime exp = LocalDateTime.now().plusSeconds(card.getDuration());
                    card.setExpireAt(exp);
                }
                card.setStatus(CardKey.STATUS_ACTIVE);
                cardService.mapper().updateById(card);
            }
            if (card.getCardType() == CardKey.TYPE_DURATION && card.getExpireAt() != null) {
                expireMs = card.getExpireAt().atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
            }
            if (card.getCardType() == CardKey.TYPE_COUNT) {
                remainCount = Math.max(0, card.getTotalCount() - card.getUsedCount());
            }

            // 9) 构造响应明文 → RSA(clientPubKey) 加密 → 用 sessionKey 做响应 sign
            ActivateResponsePayload respPlain = ActivateResponsePayload.builder()
                    .token(token).sessionKey(sessionKeyB64)
                    .expireAt(expireMs).remainCount(remainCount)
                    .tokenTtl(tokenTtl)
                    .heartbeatInterval(product.getHeartbeatInterval())
                    .build();

            // 混合加密：
            //   keyEnvelope = RSA-OAEP(clientPubKey, sessionKey)  ← 解决 RSA 单块 190B 上限
            //   payload     = AES-GCM(sessionKey, plainJSON)
            //   sign        = HMAC(product.hmac, productKey + ts + nonce + keyEnvelope + payload)
            PublicKey clientPub = CryptoUtils.loadPublicKey(body.getClientPubKey());
            String keyEnvelope = CryptoUtils.rsaOaepEncrypt(clientPub, sessionKey);
            String respCipher = CryptoUtils.aesGcmEncrypt(sessionKey, om.writeValueAsBytes(respPlain));

            ClientEnvelope resp = new ClientEnvelope();
            resp.setProductKey(env.getProductKey());
            resp.setTs(System.currentTimeMillis());
            resp.setNonce(UUID.randomUUID().toString());
            resp.setKeyEnvelope(keyEnvelope);
            resp.setPayload(respCipher);
            resp.setSign(CryptoUtils.hmacSha256(
                    base64ToBytes(hmacSecret),
                    resp.getProductKey() + resp.getTs() + resp.getNonce()
                            + resp.getKeyEnvelope() + resp.getPayload()));
            result = 1;
            return resp;
        } catch (BizException e) {
            code = String.valueOf(e.getCode());
            message = e.getMessage();
            throw e;
        } catch (Exception e) {
            log.error("activate fail", e);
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
            hb.setAction("activate");
            hb.setResult(result);
            hb.setCode(code);
            hb.setMessage(safe(message));
            hb.setLatencyMs((int) (System.currentTimeMillis() - t0));
            logService.saveAsync(hb);
        }
    }

    private static byte[] base64ToBytes(String b64) {
        return CryptoUtils.base64Decode(b64);
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s;
    }

    private static String clientIp(HttpServletRequest req) {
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

    private static String safe(String s) {
        if (s == null) return null;
        return s.substring(0, Math.min(s.length(), 500));
    }
}
