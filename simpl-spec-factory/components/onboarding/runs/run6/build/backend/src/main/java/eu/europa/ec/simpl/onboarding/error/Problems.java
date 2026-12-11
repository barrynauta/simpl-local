package eu.europa.ec.simpl.onboarding.error;

import java.net.URI;
import java.util.UUID;
import org.slf4j.MDC;
import org.springframework.http.ProblemDetail;

/** Builds RFC 9457 problem bodies with the members D4 asks for, plus the trace id. */
public final class Problems {

    private Problems() {}

    public static ProblemDetail of(ProblemType type, int status, String title, String detail) {
        ProblemDetail p = ProblemDetail.forStatus(status);
        p.setType(URI.create(type.uri()));
        p.setTitle(title == null ? type.defaultTitle() : title);
        p.setDetail(detail);
        decorate(p);
        return p;
    }

    public static ProblemDetail of(ApiException e) {
        return of(e.type(), e.status(), e.title(), e.getMessage());
    }

    /** Adds instance and traceId to any problem body. */
    public static void decorate(ProblemDetail p) {
        p.setInstance(URI.create("urn:uuid:" + UUID.randomUUID()));
        String traceId = MDC.get("traceId");
        if (traceId != null) {
            p.setProperty("traceId", traceId);
        }
    }
}
