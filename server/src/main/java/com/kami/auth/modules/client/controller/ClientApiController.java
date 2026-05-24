package com.kami.auth.modules.client.controller;

import com.kami.auth.modules.client.dto.ClientEnvelope;
import com.kami.auth.modules.client.service.ClientActivateService;
import com.kami.auth.modules.client.service.ClientSessionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "客户端 API")
@RestController
@RequestMapping("/api/client")
@RequiredArgsConstructor
public class ClientApiController {

    private final ClientActivateService activateService;
    private final ClientSessionService sessionService;

    @Operation(summary = "激活：RSA + HMAC（产品密钥）",
            description = "明文 payload 用 product.rsaPubKey RSA-OAEP-SHA256 加密；sign 用 product.hmacSecret")
    @PostMapping("/activate")
    public ClientEnvelope activate(@Valid @RequestBody ClientEnvelope env,
                                   HttpServletRequest http) {
        return activateService.activate(env, http);
    }

    @Operation(summary = "心跳：AES-GCM + HMAC（sessionKey）",
            description = "需 Authorization: Bearer <token>；body payload 用 AES-256-GCM(sessionKey) 加密；sign 用 sessionKey")
    @PostMapping("/heartbeat")
    public ClientEnvelope heartbeat(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth,
                                    @Valid @RequestBody ClientEnvelope env,
                                    HttpServletRequest http) {
        return sessionService.heartbeat(auth, env, http);
    }

    @Operation(summary = "深度校验：业务侧关键判定（次数卡此处计数）")
    @PostMapping("/verify")
    public ClientEnvelope verify(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth,
                                 @Valid @RequestBody ClientEnvelope env,
                                 HttpServletRequest http) {
        return sessionService.verify(auth, env, http);
    }

    @Operation(summary = "解绑：客户端主动释放设备绑定")
    @PostMapping("/unbind")
    public ClientEnvelope unbind(@RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String auth,
                                 @Valid @RequestBody ClientEnvelope env,
                                 HttpServletRequest http) {
        return sessionService.unbind(auth, env, http);
    }
}
