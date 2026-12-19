package com.deeksha.failureanalyzer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "anthropic")
public record AnthropicProperties(
        String apiKey,
        @DefaultValue("claude-sonnet-5-5") String model,
        @DefaultValue("https://api.anthropic.com") String baseUrl,
        @DefaultValue("1024") int maxTokens,
        @DefaultValue("30") int timeoutSeconds,
        @DefaultValue("5") int fallbackRetryMinutes) {

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }
}
