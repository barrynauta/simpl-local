package eu.europa.ec.simpl.domebridge.application.port;

/** One entry per call to a changing operation, and one when asynchronous work ends (D25). */
public interface AuditLog {

    /** Result of an audited action. */
    enum Result {
        ACCEPTED,
        SUCCESS,
        FAILURE
    }

    void record(String user, String action, String target, Result result);
}
