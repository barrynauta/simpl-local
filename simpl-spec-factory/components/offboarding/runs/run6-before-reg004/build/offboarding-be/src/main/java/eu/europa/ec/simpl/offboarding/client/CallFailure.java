package eu.europa.ec.simpl.offboarding.client;

/** An outbound call that ended without an HTTP answer. */
public class CallFailure extends Exception {
    public enum Kind {
        TIMEOUT,
        CONNECT,
        TLS,
        BLOCKED,
        TOKEN,
        DEADLINE,
        OTHER
    }

    private final Kind kind;

    public CallFailure(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    /** Retried: a timeout and a connection failure (C7, D133). */
    public boolean retryable() {
        return kind == Kind.TIMEOUT || kind == Kind.CONNECT;
    }
}
