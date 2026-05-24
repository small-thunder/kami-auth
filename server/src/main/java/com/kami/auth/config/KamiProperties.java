package com.kami.auth.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Data
@Configuration
@ConfigurationProperties(prefix = "kami")
public class KamiProperties {

    private Jwt jwt = new Jwt();
    private Crypto crypto = new Crypto();
    private Security security = new Security();
    private Cors cors = new Cors();

    @Data
    public static class Jwt {
        private String adminSecret;
        private int adminTtlMinutes = 120;
        private String clientSecret;
        private int clientDefaultTtlMinutes = 5;
    }

    @Data
    public static class Crypto {
        /** 32 字节 AES key，加密落库的产品 RSA 私钥 / HMAC secret */
        private String dbAesKey;
    }

    @Data
    public static class Security {
        private int requestTtlSeconds = 300;
        private RateLimit rateLimit = new RateLimit();

        @Data
        public static class RateLimit {
            private boolean enabled = true;
            /** /api/client/activate 每分钟每 IP */
            private int activateRatePerMin = 10;
            /** /api/client/{heartbeat,verify,unbind} 每分钟每 IP */
            private int heartbeatRatePerMin = 600;
            /** /api/admin/auth/login 每分钟每 IP */
            private int adminLoginRatePerMin = 30;
        }
    }

    @Data
    public static class Cors {
        private List<String> allowedOrigins = List.of("http://localhost:5173");
        private boolean allowCredentials = true;
    }
}
