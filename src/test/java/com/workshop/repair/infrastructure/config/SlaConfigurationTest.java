
package com.workshop.repair.infrastructure.config;

import org.junit.jupiter.api.Test;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class SlaConfigurationTest {

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(SlaProperties.class)
    static class TestConfiguration {
    }

    private final ApplicationContextRunner runner =
            new ApplicationContextRunner()
                    .withUserConfiguration(
                            TestConfiguration.class
                    );

    @Test
    void acceptsValidConfiguration() {
        runner.withPropertyValues(
                "repair.sla.normal=48h",
                "repair.sla.urgent=4h"
        ).run(context -> {
            assertThat(context).hasNotFailed();

            SlaProperties properties =
                    context.getBean(SlaProperties.class);

            assertThat(properties.normal())
                    .isEqualTo(Duration.ofHours(48));

            assertThat(properties.urgent())
                    .isEqualTo(Duration.ofHours(4));
        });
    }

    @Test
    void rejectsUrgentSlaLongerThanNormal() {
        runner.withPropertyValues(
                "repair.sla.normal=48h",
                "repair.sla.urgent=50h"
        ).run(context -> {
            assertThat(context).hasFailed();
            assertThat(context.getStartupFailure())
                    .hasRootCauseInstanceOf(
                            IllegalArgumentException.class
                    );
        });
    }

    @Test
    void rejectsZeroSla() {
        runner.withPropertyValues(
                "repair.sla.normal=48h",
                "repair.sla.urgent=0h"
        ).run(context -> {
            assertThat(context).hasFailed();
        });
    }

    @Test
    void rejectsMissingSla() {
        runner.withPropertyValues(
                "repair.sla.normal=48h"
        ).run(context -> {
            assertThat(context).hasFailed();
        });
    }

    @Test
    void rejectsNegativeSla() {
        runner.withPropertyValues(
                "repair.sla.normal=48h",
                "repair.sla.urgent=-2h"
        ).run(context -> {
            assertThat(context).hasFailed();
        });
    }

    @Test
    void rejectsEqualSlaDurations() {
        runner.withPropertyValues(
                "repair.sla.normal=48h",
                "repair.sla.urgent=48h"
        ).run(context -> {
            assertThat(context).hasFailed();
        });
    }
}
