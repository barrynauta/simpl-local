package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import eu.europa.ec.simpl.offboarding.observability.TraceContext;
import java.sql.Timestamp;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Deletes attempt entries older than the audit retention (E107) through the SECURITY DEFINER
 * function purge_attempts(cutoff), executed with the offboarding_retention role that has no direct
 * DELETE grant (E104). Runs daily and only when the retention role is configured.
 */
@Service
public class RetentionService {

    private static final Logger log = LoggerFactory.getLogger(RetentionService.class);

    private final OffboardingProperties props;
    private final DomainClock clock;
    private final Metrics metrics;

    public RetentionService(OffboardingProperties props, DomainClock clock, Metrics metrics) {
        this.props = props;
        this.clock = clock;
        this.metrics = metrics;
    }

    @Scheduled(cron = "0 15 3 * * *")
    @SchedulerLock(name = "offboarding-retention", lockAtMostFor = "PT10M", lockAtLeastFor = "PT0S")
    public void purge() {
        try (var ignored = TraceContext.startJob()) {
            metrics.jobRun("retention");
            if (props.getRetentionJdbcUrl() == null
                    || props.getRetentionJdbcUrl().isBlank()) {
                log.info("Retention role not configured; purge skipped");
                return;
            }
            Timestamp cutoff = Timestamp.from(clock.now().minus(props.getAuditRetention()));
            try {
                JdbcTemplate jdbc = retentionJdbc();
                Integer count = jdbc.queryForObject("SELECT purge_attempts(?)", Integer.class, cutoff);
                log.info("Retention purged {} attempt entries", count);
                for (int i = 0; i < (count == null ? 0 : count); i++) {
                    metrics.jobItem("retention");
                }
            } catch (Exception e) {
                metrics.jobFailure("retention");
                log.warn("Retention job failed", e);
            }
        }
    }

    private JdbcTemplate retentionJdbc() {
        DriverManagerDataSource ds = new DriverManagerDataSource();
        ds.setUrl(props.getRetentionJdbcUrl());
        if (props.getRetentionUsername() != null) {
            ds.setUsername(props.getRetentionUsername());
        }
        if (props.getRetentionPassword() != null) {
            ds.setPassword(props.getRetentionPassword());
        }
        return new JdbcTemplate(ds);
    }
}
