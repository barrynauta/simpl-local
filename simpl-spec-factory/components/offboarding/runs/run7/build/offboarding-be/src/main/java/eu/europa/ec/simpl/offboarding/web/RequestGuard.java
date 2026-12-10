package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.Enums.RequestState;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.domain.ReasonRule;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The pure rules of the request checks (D120, D143, D153, D161); the filter applies them in order. */
public final class RequestGuard {
    static final Pattern UUID_TEXT =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");
    private static final JsonMapper STRICT = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private RequestGuard() {}

    /** A refusal found by a rule. */
    public record Refusal(ProblemType type, String detail) {}

    /** 415 when a body is sent with another media type than application/json (D120 case 1). */
    public static Refusal mediaType(String contentType) {
        if (contentType == null) {
            return new Refusal(ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request body must be application/json");
        }
        try {
            MediaType type = MediaType.parseMediaType(contentType);
            if (type.getType().equalsIgnoreCase("application")
                    && type.getSubtype().equalsIgnoreCase("json")) {
                return null;
            }
        } catch (InvalidMediaTypeException e) {
            // falls through to 415
        }
        return new Refusal(ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request body must be application/json");
    }

    /**
     * 400 when a request without a body carries a Content-Type that cannot be read (D161, REG-004): one that does
     * not parse, or a multipart type without its boundary.
     */
    public static Refusal unreadableContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return null;
        }
        try {
            MediaType type = MediaType.parseMediaType(contentType);
            if (!type.getType().equalsIgnoreCase("multipart") || type.getParameter("boundary") != null) {
                return null;
            }
        } catch (InvalidMediaTypeException e) {
            // falls through to 400
        }
        return new Refusal(ProblemType.INVALID_INPUT, "The request cannot be read: its Content-Type is not valid");
    }

    /** 406 when the Accept header allows neither application/json nor application/problem+json. */
    public static Refusal accept(List<String> acceptHeaders) {
        if (acceptHeaders.isEmpty()) {
            return null;
        }
        try {
            for (String header : acceptHeaders) {
                for (MediaType range : MediaType.parseMediaTypes(header)) {
                    if (range.getQualityValue() > 0
                            && (range.includes(MediaType.APPLICATION_JSON)
                                    || range.includes(MediaType.APPLICATION_PROBLEM_JSON))) {
                        return null;
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            // an unreadable Accept header allows nothing we can give
        }
        return new Refusal(ProblemType.NOT_ACCEPTABLE, "The Accept header allows no supported media type");
    }

    /** 400 for a path id that is not a UUID. */
    public static Refusal pathIds(List<String> ids, List<String> names) {
        for (int i = 0; i < ids.size(); i++) {
            if (!UUID_TEXT.matcher(ids.get(i)).matches()) {
                return new Refusal(ProblemType.INVALID_INPUT, "Path parameter '" + names.get(i) + "' must be a UUID");
            }
        }
        return null;
    }

    /** A query parameter as read from the raw query string. */
    public record Param(String name, String value) {}

    /** Parses the raw query string; null when it cannot be parsed (D143). */
    public static List<Param> query(String raw) {
        List<Param> params = new ArrayList<>();
        if (raw == null || raw.isEmpty()) {
            return params;
        }
        for (String part : raw.split("&", -1)) {
            if (part.isEmpty()) {
                continue;
            }
            int eq = part.indexOf('=');
            String name = decode(eq < 0 ? part : part.substring(0, eq));
            String value = eq < 0 ? "" : decode(part.substring(eq + 1));
            if (name == null || value == null || name.isEmpty()) {
                return null;
            }
            params.add(new Param(name, value));
        }
        return params;
    }

    static String decode(String text) {
        ByteBuffer bytes = ByteBuffer.allocate(text.length() * 4);
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '%') {
                if (i + 2 >= text.length()) {
                    return null;
                }
                int hi = Character.digit(text.charAt(i + 1), 16);
                int lo = Character.digit(text.charAt(i + 2), 16);
                if (hi < 0 || lo < 0) {
                    return null;
                }
                bytes.put((byte) (hi * 16 + lo));
                i += 2;
            } else if (c == '+') {
                bytes.put((byte) ' ');
            } else {
                bytes.put(String.valueOf(c).getBytes(StandardCharsets.UTF_8));
            }
        }
        bytes.flip();
        try {
            return StandardCharsets.UTF_8
                    .newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(bytes)
                    .toString();
        } catch (CharacterCodingException e) {
            return null;
        }
    }

    /** The states filter of listForcedOffboardingRequests: enum values, no repeats. */
    public static Set<RequestState> states(List<Param> params) {
        Set<RequestState> states = new LinkedHashSet<>();
        for (Param p : params) {
            if (!p.name().equals("states")) {
                continue;
            }
            RequestState state;
            try {
                state = RequestState.valueOf(p.value());
            } catch (IllegalArgumentException e) {
                return null;
            }
            if (!states.add(state)) {
                return null;
            }
        }
        return states;
    }

    /** The body of the two create operations: an object with exactly a valid reason (V1). */
    public static String reason(byte[] body, Refusal[] refusal) {
        if (body == null || body.length == 0) {
            refusal[0] = new Refusal(ProblemType.INVALID_INPUT, "The body with member 'reason' is required");
            return null;
        }
        JsonNode node;
        try {
            node = STRICT.readTree(body);
        } catch (JacksonException e) {
            refusal[0] = new Refusal(ProblemType.INVALID_INPUT, "The body is not valid JSON");
            return null;
        }
        if (node == null || !node.isObject()) {
            refusal[0] = new Refusal(ProblemType.INVALID_INPUT, "The body must be a JSON object");
            return null;
        }
        for (String name : node.propertyNames()) {
            if (!name.equals("reason")) {
                refusal[0] = new Refusal(ProblemType.INVALID_INPUT, "Member '" + clip(name) + "' is not allowed");
                return null;
            }
        }
        JsonNode reason = node.get("reason");
        String text = reason != null && reason.isString() ? reason.asString() : null;
        String problem =
                reason != null && !reason.isString() ? "Member 'reason' must be a string" : ReasonRule.check(text);
        if (problem != null) {
            refusal[0] = new Refusal(ProblemType.INVALID_INPUT, problem);
            return null;
        }
        return text;
    }

    private static String clip(String name) {
        String clean = name.replaceAll("\\p{Cntrl}", "");
        return clean.length() > 50 ? clean.substring(0, 50) : clean;
    }
}
