package com.musicinsights.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.itunes")
public record ItunesProperties(
        String baseUrl,
        String searchPath,
        String lookupPath,
        int connectTimeoutMs,
        int readTimeoutMs
) {}
