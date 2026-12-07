package eu.simpl.offboarding.web;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import net.logstash.logback.argument.StructuredArguments;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Writes problem answers (D4 form), logs each refusal and counts it (A19, D113). */
@Component
public class Problems {
    public static final String PROBLEM_JSON = "application/problem+json";
    private static final Logger LOG = LoggerFactory.getLogger(Problems.class);
    private static final Pattern PARTICIPANT = Pattern.compile("^/v1/participants/([^/]+)");

    private final JsonMapper mapper;
    private final MeterRegistry registry;

    public Problems(JsonMapper mapper, MeterRegistry registry) {
        this.mapper = mapper;
        this.registry = registry;
    }

    public byte[] body(ProblemType type, String detail) {
        ObjectNode node = mapper.createObjectNode();
        node.put("type", type.uri());
        node.put("title", type.title());
        node.put("status", type.status());
        String d = detail == null || detail.isBlank() ? type.title() : detail;
        node.put("detail", d.length() > 1000 ? d.substring(0, 1000) : d);
        node.put("instance", "urn:uuid:" + UUID.randomUUID());
        return mapper.writeValueAsBytes(node);
    }

    public ResponseEntity<byte[]> entity(HttpServletRequest request, ProblemType type, String detail) {
        record(request, type, detail);
        return ResponseEntity.status(HttpStatus.valueOf(type.status()))
                .header(HttpHeaders.CONTENT_TYPE, PROBLEM_JSON).body(body(type, detail));
    }

    public void write(HttpServletRequest request, HttpServletResponse response, ProblemType type, String detail)
            throws IOException {
        record(request, type, detail);
        response.setStatus(type.status());
        response.setContentType(PROBLEM_JSON);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getOutputStream().write(body(type, detail));
    }

    /** One structured log line per refused or failed call, with the counter of D113. */
    public void record(HttpServletRequest request, ProblemType type, String detail) {
        String operation = Operations.operationId(request.getMethod(), request.getRequestURI());
        registry.counter("offboarding_refused_requests", "operation", operation,
                "status", String.valueOf(type.status())).increment();
        LOG.info("Call refused", StructuredArguments.keyValue("operation", operation),
                StructuredArguments.keyValue("status", type.status()),
                StructuredArguments.keyValue("problemType", type.uri()),
                StructuredArguments.keyValue("participantId", participantId(request)),
                StructuredArguments.keyValue("userId", userId()),
                StructuredArguments.keyValue("detail", detail));
    }

    static String participantId(HttpServletRequest request) {
        Matcher m = PARTICIPANT.matcher(request.getRequestURI());
        return m.find() ? m.group(1) : null;
    }

    static String userId() {
        Authentication a = SecurityContextHolder.getContext().getAuthentication();
        if (a != null && a.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return null;
    }
}
