package eu.europa.ec.simpl.offboarding.service;

import eu.europa.ec.simpl.offboarding.domain.AttemptRecord;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.message.MapMessage;
import org.springframework.stereotype.Component;

/**
 * Writes the full attempt record into the structured log line (m27, A26): a nested JSON object under the member
 * 'offboarding', every member its own field, never a serialised string. Holds no e-mail address or token (CODE-32).
 */
@Component
public class AttemptLogger {

    private static final Logger LOG = LogManager.getLogger("eu.europa.ec.simpl.offboarding.attempts");

    public void recorded(AttemptRecord record) {
        AttemptMessage message = new AttemptMessage();
        message.with("event", "offboardingAttempt");
        message.with("offboarding", asMap(record));
        LOG.info(message);
    }

    /** A map message whose text stays short; the record itself is the member 'offboarding'. */
    static final class AttemptMessage extends MapMessage<AttemptMessage, Object> {
        @Override
        public String getFormattedMessage() {
            return "Off-boarding attempt recorded";
        }

        @Override
        public void formatTo(StringBuilder buffer) {
            buffer.append(getFormattedMessage());
        }

        @Override
        public String getFormattedMessage(String[] formats) {
            return getFormattedMessage();
        }
    }

    static Map<String, Object> asMap(AttemptRecord r) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", r.id().toString());
        map.put(
                "participant",
                Map.of("id", r.participantId().toString(), "status", String.valueOf(r.participantStatus())));
        map.put("requestedBy", r.requestedBy());
        map.put("requestedAt", r.requestedAt().toString());
        map.put("finishedAt", r.finishedAt().toString());
        map.put("reason", r.reason());
        map.put("result", r.result().name());
        List<Map<String, Object>> checks = new ArrayList<>();
        for (CheckOutcome c : r.checks()) {
            Map<String, Object> check = new LinkedHashMap<>();
            check.put("check", c.check().name());
            check.put("outcome", c.outcome().name());
            if (c.activeCount() != null) {
                check.put("activeCount", c.activeCount());
            }
            checks.add(check);
        }
        map.put("checks", checks);
        map.put("revokedCredentials", r.revokedCredentials());
        map.put("failedRevocations", r.failedRevocations());
        map.put("disabledAccounts", r.disabledAccounts());
        map.put(
                "disabledUserIds",
                r.disabledUserIds().stream().map(Object::toString).toList());
        map.put("failedAccounts", r.failedAccounts());
        map.put("notification", r.notification().name());
        if (r.recovered()) {
            map.put("recovered", true);
        }
        if (r.forcedRequest() != null) {
            map.put(
                    "forcedRequest",
                    Map.of(
                            "id", r.forcedRequest().id().toString(),
                            "requestedBy", r.forcedRequest().requestedBy(),
                            "confirmedBy", r.forcedRequest().confirmedBy(),
                            "reason", r.forcedRequest().reason()));
        }
        if (r.interruptionReason() != null) {
            map.put("interruptionReason", r.interruptionReason().name());
            map.put("interruptionText", "another attempt completed first");
        }
        return map;
    }
}
