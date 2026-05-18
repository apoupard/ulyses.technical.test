package com.septeo.ulyses.technical.test.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Configuration properties for the Brand cache (prefix
 * {@code app.cache.brand}).
 */
@ConfigurationProperties(prefix = "app.cache.brand")
public record CacheProperties(@DefaultValue("60s") Duration ttl) {
}
