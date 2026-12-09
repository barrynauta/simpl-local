package eu.simpl.onboarding.logging;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.spi.LoggingEventBuilder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Business log (D29 settled): only the four events of SIMPL-32181 and SIMPL-31516, logger name 'business',
 * operation names in lower case (spec note), written after the change is committed.
 * No token, password, document content, e-mail address or eIDAS value is logged.
 */
@Component
public class BusinessLog {

    public static final String CREATED = "onboarding_request_created";
    public static final String STATUS_CHANGE = "onboarding_request_status_change";
    public static final String DELETED = "onboarding_request_deleted";
    public static final String ACCOUNT_DELETED = "applicant_account_deleted";

    private static final Logger LOG = LoggerFactory.getLogger("business");

    /** Builds a record; actor is USER (with the user id) or SYSTEM. */
    public Record record(String operation) {
        return new Record(operation);
    }

    public final class Record {
        private final Map<String, Object> fields = new LinkedHashMap<>();

        private Record(String operation) {
            fields.put("businessOperation", operation);
            fields.put("eventTimestamp", Instant.now().toString());
        }

        public Record user(String userId) {
            fields.put("actor", "USER");
            if (userId != null) {
                fields.put("user_id", userId);
            }
            return this;
        }

        public Record system() {
            fields.put("actor", "SYSTEM");
            return this;
        }

        public Record with(String key, Object value) {
            if (value != null) {
                fields.put(key, value instanceof Enum<?> en ? en.name() : value.toString());
            }
            return this;
        }

        /** Writes the line after commit when a transaction is active, at once otherwise. */
        public void write() {
            Map<String, Object> snapshot = new LinkedHashMap<>(fields);
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                Runnable task = TraceContext.wrap(() -> emit(snapshot));
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        task.run();
                    }
                });
            } else {
                emit(snapshot);
            }
        }
    }

    private static void emit(Map<String, Object> fields) {
        LoggingEventBuilder b = LOG.atInfo();
        fields.forEach(b::addKeyValue);
        b.log("{}", fields.get("businessOperation"));
    }
}
