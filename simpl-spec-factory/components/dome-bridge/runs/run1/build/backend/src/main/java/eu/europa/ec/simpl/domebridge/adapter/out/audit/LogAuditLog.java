package eu.europa.ec.simpl.domebridge.adapter.out.audit;

import eu.europa.ec.simpl.domebridge.application.port.AuditLog;
import java.time.Clock;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Writes audit entries as JSON log lines of the logger {@code audit}; the correlationId comes from the log context. */
@Component
class LogAuditLog implements AuditLog {

    private static final Logger AUDIT = LoggerFactory.getLogger("audit");

    private final Clock clock;

    LogAuditLog(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void record(String user, String action, String target, Result result) {
        AUDIT.atInfo()
                .addKeyValue("user", user)
                .addKeyValue("time", clock.instant().toString())
                .addKeyValue("action", action)
                .addKeyValue("target", target)
                .addKeyValue("result", result.name().toLowerCase(Locale.ROOT))
                .log("audit");
    }
}
