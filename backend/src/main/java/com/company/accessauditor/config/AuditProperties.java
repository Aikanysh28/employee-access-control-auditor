package com.company.accessauditor.config;

import java.time.Duration;
import java.time.temporal.ChronoUnit;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.boot.convert.DurationUnit;

/**
 * Settings of the audit engine ({@code audit.*}).
 *
 * @param batchSize employees evaluated and recorded per transaction
 */
@ConfigurationProperties(prefix = "audit")
public record AuditProperties(
        @DefaultValue("200") int batchSize,
        @DefaultValue InactiveAccount inactiveAccount) {

    public AuditProperties {
        if (batchSize <= 0) {
            throw new IllegalArgumentException("audit.batch-size must be positive");
        }
    }

    /**
     * @param inactiveDays a plain number means days, for example {@code 90}
     */
    public record InactiveAccount(
            @DefaultValue("true") boolean enabled,
            @DefaultValue("90") @DurationUnit(ChronoUnit.DAYS) Duration inactiveDays) {

        public InactiveAccount {
            if (inactiveDays.isNegative() || inactiveDays.isZero()) {
                throw new IllegalArgumentException("audit.inactive-account.inactive-days must be positive");
            }
        }
    }
}
