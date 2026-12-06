package eu.simpl.offboarding.web;

import eu.simpl.offboarding.domain.TextRules;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/** The request checks after token and role: 415, 413, 406, 400 (D5 order as refined by D120). */
@Component
public class RequestGate {
    public static final int MAX_BODY = 16 * 1024;
    private static final Pattern UUID = Pattern.compile(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    private final JsonMapper mapper;

    public RequestGate(JsonMapper mapper) {
        this.mapper = mapper.rebuild().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
    }

    public void uuid(String name, String value) {
        if (value == null || !UUID.matcher(value).matches()) {
            throw ApiException.badInput("Path parameter '" + name + "' must be a UUID");
        }
    }

    public void accept(HttpServletRequest request) {
        if (!TextRules.acceptable(request.getHeader("Accept"))) {
            throw new ApiException(ProblemType.NOT_ACCEPTABLE, "The Accept header allows no supported media type");
        }
    }

    /** Reads the body with the reason (D120): 415 before 413, no body 400, invalid JSON or schema 400. */
    public String reasonBody(HttpServletRequest request) {
        long declared = request.getContentLengthLong();
        byte[] body = declared > MAX_BODY ? null : read(request);
        boolean hasBody = declared > 0 || body == null || body.length > 0;
        if (hasBody && !json(request.getContentType())) {
            throw new ApiException(ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request body must be application/json");
        }
        if (body == null) {
            throw new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "The request body is too large");
        }
        accept(request);
        if (body.length == 0) {
            throw ApiException.badInput("Body member 'reason' is required");
        }
        return reason(body);
    }

    String reason(byte[] body) {
        JsonNode node;
        try {
            node = mapper.readTree(new String(body, StandardCharsets.UTF_8));
        } catch (JacksonException e) {
            throw ApiException.badInput("The request body is not valid JSON");
        }
        if (node == null || !node.isObject()) {
            throw ApiException.badInput("The request body must be a JSON object");
        }
        for (String name : node.propertyNames()) {
            if (!"reason".equals(name)) {
                throw ApiException.badInput("Body member '" + name + "' is not allowed");
            }
        }
        JsonNode reason = node.get("reason");
        String problem = TextRules.reasonProblem(reason != null && reason.isString() ? reason.asString() : null);
        if (problem != null) {
            throw ApiException.badInput(problem);
        }
        return reason.asString();
    }

    static boolean json(String contentType) {
        if (contentType == null) {
            return false;
        }
        try {
            MediaType type = MediaType.parseMediaType(contentType);
            return type.getType().equals("application") && type.getSubtype().equals("json");
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Reads at most MAX_BODY + 1 bytes; null means larger than the limit. */
    private static byte[] read(HttpServletRequest request) {
        try (InputStream in = request.getInputStream()) {
            byte[] data = in.readNBytes(MAX_BODY + 1);
            return data.length > MAX_BODY ? null : data;
        } catch (IOException e) {
            throw ApiException.badInput("The request body cannot be read");
        }
    }
}
