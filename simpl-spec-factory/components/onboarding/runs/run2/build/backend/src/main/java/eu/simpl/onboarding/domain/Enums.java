package eu.simpl.onboarding.domain;

import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

/** Value sets of the glossary (DDD-04): the same values in the CDM, the API enums and the UI. */
public final class Enums {

    private Enums() {
    }

    /** Onboarding request status with its fixed label and stable id (D7, D28). */
    public enum RequestStatus {
        IN_PROGRESS("In progress", "3f0a6a8e-1b5e-4b1b-9b3e-000000000001"),
        EVALUATING("Evaluating", "3f0a6a8e-1b5e-4b1b-9b3e-000000000002"),
        IN_REVIEW("In review", "3f0a6a8e-1b5e-4b1b-9b3e-000000000003"),
        APPROVED("Approved", "3f0a6a8e-1b5e-4b1b-9b3e-000000000004"),
        REJECTED("Rejected", "3f0a6a8e-1b5e-4b1b-9b3e-000000000005");

        private final String label;
        private final UUID id;

        RequestStatus(String label, String id) {
            this.label = label;
            this.id = UUID.fromString(id);
        }

        public String label() {
            return label;
        }

        public UUID id() {
            return id;
        }

        public boolean isFinal() {
            return this == APPROVED || this == REJECTED;
        }
    }

    /** Participant type, a fixed set of four (D33). */
    public enum ParticipantTypeValue {
        CONSUMER("Consumer", "8c6b2d1a-5f3e-4a77-8d2c-000000000001"),
        DATA_PROVIDER("Data Provider", "8c6b2d1a-5f3e-4a77-8d2c-000000000002"),
        INFRASTRUCTURE_PROVIDER("Infrastructure Provider", "8c6b2d1a-5f3e-4a77-8d2c-000000000003"),
        APPLICATION_PROVIDER("Application Provider", "8c6b2d1a-5f3e-4a77-8d2c-000000000004");

        private final String label;
        private final UUID id;

        ParticipantTypeValue(String label, String id) {
            this.label = label;
            this.id = UUID.fromString(id);
        }

        public String label() {
            return label;
        }

        public UUID id() {
            return id;
        }

        public static Optional<ParticipantTypeValue> byId(UUID id) {
            return Arrays.stream(values()).filter(v -> v.id.equals(id)).findFirst();
        }
    }

    /** Expiration time unit (D12). */
    public enum TimeUnit {
        HOUR(1), DAY(24), YEAR(8760);

        private final long hours;

        TimeUnit(long hours) {
            this.hours = hours;
        }

        public long hours() {
            return hours;
        }
    }

    public enum DocumentType { UPLOAD, EIDAS }

    public enum RuleType { DOCUMENT_CONTENT_CHECK, DOCUMENT_PRESENCE_CHECK, COMPOSITE, EIDAS }

    public enum Strategy { ALL, AT_LEAST_ONE }

    public enum PersonType { NATURAL_PERSON, LEGAL_PERSON }

    public enum Condition { IS_PRESENT, CONTAINS }

    /** Rule execution status (D8). */
    public enum ExecutionStatus { NOT_EXECUTED, IN_PROGRESS, SUCCESS, REJECTED, FAULT }

    /** Authentication provider claim of the token (E1). */
    public enum AuthProvider { SIMPL_AUTH, EIDAS, OID4VP }

    /** Parses an enum value exactly (case-sensitive), or empty. */
    public static <E extends Enum<E>> Optional<E> parse(Class<E> type, String value) {
        if (value == null) {
            return Optional.empty();
        }
        for (E e : type.getEnumConstants()) {
            if (e.name().equals(value)) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }
}
