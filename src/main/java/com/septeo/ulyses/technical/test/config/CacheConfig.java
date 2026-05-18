package com.septeo.ulyses.technical.test.config;

import com.septeo.ulyses.technical.test.cache.TtlCacheManager;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cache configuration: enables Spring caching backed by our
 * {@link TtlCacheManager}. The TTL is bound via {@link CacheProperties}.
 */
@Configuration
@EnableCaching
@EnableConfigurationProperties(CacheProperties.class)
public class CacheConfig {

    @Bean
    public CacheManager cacheManager(CacheProperties properties) {
        return new TtlCacheManager(properties.ttl());
    }
}
