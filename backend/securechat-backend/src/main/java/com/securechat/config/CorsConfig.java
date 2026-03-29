package com.securechat.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig {

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")
                        // ✅ Cho phép tất cả origin trong giai đoạn dev
                        .allowedOriginPatterns("*")
                        // ✅ Cho phép các method frontend có thể gửi
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        // ✅ Cho phép mọi header
                        .allowedHeaders("*")
                        // ⚠️ KHÔNG cần credentials vì bạn không dùng cookie/session
                        .allowCredentials(false)
                        // ✅ Đặt thời gian cache preflight (giảm lag)
                        .maxAge(3600);
            }
        };
    }
}
