package com.travel.aligo.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "openai.api")
@Data
public class OpenAiConfig {

    private String apiKey;
    private String baseUrl;

}
