package eu.europa.ec.simpl.domebridge.application.port;

/** What can go wrong in a call to DOME, sorted the way the retry rules need it (V21, V23). */
public abstract class DomeException extends RuntimeException {

    DomeException(String message, Throwable cause) {
        super(message, cause);
    }

    /** No answer in time, no connection, or an answer 408, 429 or 5xx: worth a retry. */
    public static class Technical extends DomeException {

        private final transient Integer status;

        /** DOME answered with a status that is worth a retry. */
        public Technical(int status, String reason) {
            super("DOME answered " + status + (reason.isBlank() ? "" : ": " + reason), null);
            this.status = status;
        }

        /** DOME gave no usable answer. */
        public Technical(String message, Throwable cause) {
            super(message, cause);
            this.status = null;
        }

        /** The status DOME answered, or null when it gave no answer. */
        public Integer status() {
            return status;
        }

        /** True when a request may have been carried out although no answer was read. */
        public boolean isAnswerLost() {
            return status == null;
        }
    }

    /** Any other 4xx: DOME understood the request and refuses it. */
    public static class Rejection extends DomeException {

        private final int status;
        private final String reason;

        public Rejection(int status, String reason) {
            super("DOME rejected the request (" + status + ")" + (reason.isBlank() ? "" : ": " + reason), null);
            this.status = status;
            this.reason = reason;
        }

        public int status() {
            return status;
        }

        public String reason() {
            return reason;
        }
    }

    /** DOME was not called because the circuit is open. */
    public static class CircuitOpen extends DomeException {

        private final int retryAfterSeconds;

        public CircuitOpen(int retryAfterSeconds) {
            super("DOME is not called: the circuit is open", null);
            this.retryAfterSeconds = retryAfterSeconds;
        }

        public int retryAfterSeconds() {
            return retryAfterSeconds;
        }
    }
}
