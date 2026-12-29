package com.codebridge.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI codeBridgeApi() {
        return new OpenAPI().info(new Info().title("CodeBridge API").version("1.0").description("""
                REST API for the reasoning-first learning platform. Call POST /api/auth/login first. \
                The browser then keeps the login in an HttpOnly cookie. Every POST, PUT and DELETE also needs \
                the X-XSRF-TOKEN header, which this page sends for you."""));
    }
}
