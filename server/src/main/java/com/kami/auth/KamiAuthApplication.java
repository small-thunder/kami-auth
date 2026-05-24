package com.kami.auth;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.security.Security;

@SpringBootApplication
@MapperScan("com.kami.auth.modules.**.mapper")
@EnableScheduling
@EnableAsync
public class KamiAuthApplication {

    public static void main(String[] args) {
        // 注册 BouncyCastle 作为 JCE provider，提供 AES-GCM/RSA-OAEP 等强加密算法
        Security.addProvider(new org.bouncycastle.jce.provider.BouncyCastleProvider());
        SpringApplication.run(KamiAuthApplication.class, args);
    }
}
