package com.septeo.ulyses.technical.test.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for {@link CacheProperties}.
 */
class CachePropertiesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(org.springframework.boot.autoconfigure.AutoConfigurations.of(
                    ConfigurationPropertiesAutoConfiguration.class))
            .withUserConfiguration(CacheConfig.class);

    @Test
    void bindsDurationSuffix() {
        runner.withPropertyValues("app.cache.brand.ttl=2s")
                .run(ctx -> assertThat(ctx.getBean(CacheProperties.class).ttl())
                        .isEqualTo(Duration.ofSeconds(2)));
    }

    @Test
    void parsesIso8601() {
        runner.withPropertyValues("app.cache.brand.ttl=PT5M")
                .run(ctx -> assertThat(ctx.getBean(CacheProperties.class).ttl())
                        .isEqualTo(Duration.ofMinutes(5)));
    }

    @Test
    void fallsBackToDefaultWhenAbsent() {
        runner.run(ctx -> assertThat(ctx.getBean(CacheProperties.class).ttl())
                .isEqualTo(Duration.ofSeconds(60)));
    }

    @Test
    void rejectsUnparseableValueAtStartup() {
        runner.withPropertyValues("app.cache.brand.ttl=oops")
                .run(ctx -> assertThat(ctx).hasFailed());
    }
}
