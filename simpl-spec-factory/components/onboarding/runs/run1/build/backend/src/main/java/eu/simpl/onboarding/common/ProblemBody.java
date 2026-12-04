package eu.simpl.onboarding.common;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.UUID;

/** RFC 9457 body with exactly the members of decision D4. */
@JsonPropertyOrder({"type", "title", "status", "detail", "instance"})
public record ProblemBody(String type, String title, int status, String detail, String instance) {

    public static ProblemBody of(ProblemType type, String detail) {
        return new ProblemBody(
                type.uri(), type.title(), type.status().value(), detail, "urn:uuid:" + UUID.randomUUID());
    }
}
