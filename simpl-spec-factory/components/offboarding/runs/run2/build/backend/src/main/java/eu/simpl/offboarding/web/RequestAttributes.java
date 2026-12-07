package eu.simpl.offboarding.web;

/** Request attribute names used by the filters and the access log. */
public final class RequestAttributes {

    public static final String USER_ID = "offboarding.userId";
    public static final String PROBLEM_TYPE = "offboarding.problemType";
    public static final String BODY = "offboarding.body";
    public static final String CORRELATION_ID = "correlationId";

    private RequestAttributes() {
    }
}
