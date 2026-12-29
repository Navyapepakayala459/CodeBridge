package com.codebridge;

import com.codebridge.configuration.CodeBridgeProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(CodeBridgeProperties.class)
public class CodeBridgeApplication {
    public static void main(String[] args) {
        SpringApplication.run(CodeBridgeApplication.class, args);
    }
}
