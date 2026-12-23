package eu.europa.ec.simpl.domebridge.domain;

import java.util.List;

/** A refusal or failure with a defined answer in the contract. */
public class ProblemException extends RuntimeException {

    private final ProblemType type;
    private final transient List<InvalidParam> invalidParams;
    private final Integer retryAfterSeconds;

    public ProblemException(ProblemType type) {
        this(type, null, List.of(), null);
    }

    public ProblemException(ProblemType type, String detail) {
        this(type, detail, List.of(), null);
    }

    private ProblemException(
            ProblemType type, String detail, List<InvalidParam> invalidParams, Integer retryAfterSeconds) {
        super(detail == null ? type.title() : detail);
        this.type = type;
        this.invalidParams = List.copyOf(invalidParams);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    /** A malformed request; the fields are named. */
    public static ProblemException badRequest(List<InvalidParam> invalidParams) {
        return new ProblemException(ProblemType.BAD_REQUEST, null, invalidParams, null);
    }

    /** A malformed request with one wrong field. */
    public static ProblemException badRequest(String name, String reason) {
        return badRequest(List.of(new InvalidParam(name, reason)));
    }

    /** A description that does not satisfy the DOME publication schema. */
    public static ProblemException mappingFailed(List<InvalidParam> invalidParams) {
        return new ProblemException(ProblemType.MAPPING_FAILED, null, invalidParams, null);
    }

    /** DOME is not called because the circuit is open; the caller may try again later. */
    public static ProblemException circuitOpen(int retryAfterSeconds) {
        return new ProblemException(ProblemType.DOME_UNAVAILABLE, null, List.of(), retryAfterSeconds);
    }

    public ProblemType type() {
        return type;
    }

    public List<InvalidParam> invalidParams() {
        return invalidParams;
    }

    /** Seconds after which a new try makes sense, or null. */
    public Integer retryAfterSeconds() {
        return retryAfterSeconds;
    }
}
