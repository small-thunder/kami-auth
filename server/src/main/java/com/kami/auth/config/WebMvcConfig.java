package com.kami.auth.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final KamiProperties props;

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        var origins = props.getCors().getAllowedOrigins();
        if (origins == null || origins.isEmpty()) return;
        registry.addMapping("/**")
                .allowedOriginPatterns(origins.toArray(new String[0]))
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH")
                .allowedHeaders("*")
                .allowCredentials(props.getCors().isAllowCredentials())
                .maxAge(3600);
    }
}
