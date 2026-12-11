package eu.simpl.offboarding.web;

import static net.logstash.logback.argument.StructuredArguments.kv;

import eu.simpl.offboarding.clients.Unavailable;
import eu.simpl.offboarding.service.AttemptQueries;
import eu.simpl.offboarding.service.ForcedRequests;
import eu.simpl.offboarding.service.OffboardingService;
import eu.simpl.offboarding.store.StoreUnavailable;
import eu.simpl.offboarding.support.Caller;
import eu.simpl.offboarding.support.Ctx;
import eu.simpl.offboarding.support.Json;
import eu.simpl.offboarding.support.Settings;
import eu.simpl.offboarding.support.TokenValidator;
import eu.simpl.offboarding.support.Tracing;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanKind;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * The front controller of the API. Judges a request in the order of D153: token (401), role (403), path (404),
 * method (405 with Allow), Content-Type (415), size (413), Accept (406), path, query and body (400); then calls
 * the operation. Every refusal is one structured log line with a correlation id and raises the refusal counter.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiGate extends OncePerRequestFilter {
  private static final Logger LOG = LoggerFactory.getLogger("offboarding.api");
  private static final Pattern CORRELATION = Pattern.compile("^[A-Za-z0-9-]{1,64}$");
  private static final Set<String> STATES = Set.of("PENDING", "CONFIRMED", "CANCELLED", "EXPIRED");

  private final TokenValidator tokens;
  private final OffboardingService offboarding;
  private final ForcedRequests forced;
  private final AttemptQueries queries;
  private final MeterRegistry registry;
  private final Settings settings;
  private final byte[] openapi;

  public ApiGate(TokenValidator tokens, OffboardingService offboarding, ForcedRequests forced, AttemptQueries queries,
      MeterRegistry registry, Settings settings) throws IOException {
    this.tokens = tokens;
    this.offboarding = offboarding;
    this.forced = forced;
    this.queries = queries;
    this.registry = registry;
    this.settings = settings;
    try (InputStream in = new ClassPathResource("openapi/offboarding-v1.yaml").getInputStream()) {
      this.openapi = in.readAllBytes();
    }
  }

  @Override
  protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
      throws ServletException, IOException {
    Instant started = Instant.now();
    long t0 = System.nanoTime();
    String incoming = req.getHeader("X-Correlation-Id");
    String correlationId = incoming != null && CORRELATION.matcher(incoming).matches()
        ? incoming : UUID.randomUUID().toString();
    res.setHeader("X-Correlation-Id", correlationId);
    String path = req.getRequestURI();
    Routes.Match route = Routes.match(path);
    String operation = route == null ? "unknown" : route.operations().getOrDefault(req.getMethod(), "unknown");
    Span span = Tracing.start(operation, req::getHeader, SpanKind.SERVER);
    MDC.put("correlationId", correlationId);
    MDC.put("traceId", span.getSpanContext().getTraceId());
    MDC.put("spanId", span.getSpanContext().getSpanId());
    Ctx ctx = new Ctx(correlationId, Tracing.traceparent(span), started, operation);
    Caller caller = null;
    int status = 500;
    try {
      if ("/v1/openapi.yaml".equals(path) && "GET".equals(req.getMethod())) {
        status = 200;
        res.setStatus(200);
        res.setContentType("application/yaml");
        res.getOutputStream().write(openapi);
        return;
      }
      caller = tokens.validate(req.getHeader("Authorization"));
      status = handle(req, res, route, operation, caller, ctx);
    } catch (ApiException e) {
      status = e.type.status;
      refuse(res, e, operation, caller, route, req);
    } finally {
      Timer.builder("http.server.requests").tag("operation", operation).tag("status", String.valueOf(status))
          .register(registry).record(System.nanoTime() - t0, java.util.concurrent.TimeUnit.NANOSECONDS);
      span.end();
      MDC.clear();
    }
  }

  private int handle(HttpServletRequest req, HttpServletResponse res, Routes.Match route, String operation,
      Caller caller, Ctx ctx) throws IOException {
    if (caller == null) {
      throw new ApiException(ProblemType.AUTHENTICATION_REQUIRED, "A valid bearer token is required");
    }
    if (!caller.operator()) {
      throw new ApiException(ProblemType.ACCESS_DENIED, "Operation not permitted");
    }
    if (route == null) {
      throw new ApiException(ProblemType.RESOURCE_NOT_FOUND, "The path does not exist");
    }
    if ("unknown".equals(operation)) {
      throw new ApiException(ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this path", route.allow());
    }
    byte[] body = Routes.hasBody(operation) ? readBody(req) : null;
    if (!Inputs.acceptable(req.getHeader("Accept"))) {
      throw new ApiException(ProblemType.NOT_ACCEPTABLE, "The Accept header allows no supported media type");
    }
    UUID pid = Inputs.uuid(route.params().get(0), "participantId");
    Map<String, List<String>> query = Inputs.query(req.getQueryString());
    try {
      return dispatch(res, route, operation, caller, ctx, pid, query, body);
    } catch (StoreUnavailable e) {
      throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "The store of the Offboarding service is unavailable");
    } catch (Unavailable e) {
      throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable");
    } catch (ApiException e) {
      throw e;
    } catch (RuntimeException e) {
      LOG.error("unexpected error in {}", operation, e);
      throw new ApiException(ProblemType.INTERNAL_ERROR, "An unexpected error occurred");
    }
  }

  private int dispatch(HttpServletResponse res, Routes.Match route, String operation, Caller caller, Ctx ctx,
      UUID pid, Map<String, List<String>> query, byte[] body) throws IOException {
    switch (operation) {
      case "offboardParticipant" -> {
        String reason = Inputs.reason(body);
        return created(res, offboarding.offboard(caller, pid, reason, ctx));
      }
      case "getOffboarding" -> {
        UUID oid = Inputs.uuid(route.params().get(1), "offboardingId");
        return ok(res, Json.write(queries.get(pid, oid)));
      }
      case "createForcedOffboardingRequest" -> {
        String reason = Inputs.reason(body);
        return created(res, forced.create(caller, pid, reason, ctx));
      }
      case "listForcedOffboardingRequests" -> {
        return ok(res, Json.write(forced.list(pid, states(query), ctx)));
      }
      case "confirmForcedOffboardingRequest" -> {
        UUID rid = Inputs.uuid(route.params().get(1), "requestId");
        return created(res, forced.confirm(caller, pid, rid, ctx));
      }
      case "cancelForcedOffboardingRequest" -> {
        UUID rid = Inputs.uuid(route.params().get(1), "requestId");
        return ok(res, Json.write(forced.cancel(caller, pid, rid, ctx)));
      }
      default -> throw new ApiException(ProblemType.METHOD_NOT_ALLOWED, "The method is not allowed on this path",
          route.allow());
    }
  }

  static Set<String> states(Map<String, List<String>> query) {
    Set<String> out = new LinkedHashSet<>();
    for (String v : query.getOrDefault("states", List.of())) {
      if (!STATES.contains(v) || !out.add(v)) {
        throw new ApiException(ProblemType.INVALID_INPUT, "Query parameter 'states' has a value that is not allowed");
      }
    }
    return out;
  }

  /** D120: 415 for a body that is not application/json, 413 above the limit; no body gives an empty array. */
  private byte[] readBody(HttpServletRequest req) throws IOException {
    long length = req.getContentLengthLong();
    boolean chunked = req.getHeader("Transfer-Encoding") != null;
    if (length <= 0 && !chunked) {
      return new byte[0];
    }
    if (!Inputs.isJson(req.getContentType())) {
      throw new ApiException(ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request body must be application/json");
    }
    if (length > settings.bodyLimit) {
      throw new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "The request body is too large");
    }
    byte[] b = req.getInputStream().readNBytes(settings.bodyLimit + 1);
    if (b.length > settings.bodyLimit) {
      throw new ApiException(ProblemType.PAYLOAD_TOO_LARGE, "The request body is too large");
    }
    return b;
  }

  private static int created(HttpServletResponse res, OffboardingService.Answer a) throws IOException {
    res.setHeader("Location", a.location());
    write(res, 201, Json.write(a.body()));
    return 201;
  }

  private static int ok(HttpServletResponse res, String json) throws IOException {
    write(res, 200, json);
    return 200;
  }

  private static void write(HttpServletResponse res, int status, String json) throws IOException {
    byte[] b = json.getBytes(StandardCharsets.UTF_8);
    res.setStatus(status);
    res.setContentType("application/json");
    res.setContentLength(b.length);
    res.getOutputStream().write(b);
  }

  private void refuse(HttpServletResponse res, ApiException e, String operation, Caller caller, Routes.Match route,
      HttpServletRequest req) throws IOException {
    if (!res.isCommitted()) {
      Problems.write(res, e);
    }
    registry.counter("offboarding.refused.requests", "operation", operation, "status", String.valueOf(e.type.status),
        "reason", e.type.suffix).increment();
    String participantId = route == null ? null : route.params().get(0);
    if (participantId != null && (participantId.length() > 64 || !participantId.matches("[0-9A-Za-z%-]*"))) {
      participantId = participantId.substring(0, Math.min(64, participantId.length())).replaceAll("[^0-9A-Za-z-]", "?");
    }
    LOG.info("call answered with a problem", kv("operation", operation), kv("method", safe(req.getMethod())),
        kv("participantId", participantId), kv("status", e.type.status), kv("problemType", e.type.suffix),
        kv("userId", caller == null ? null : caller.subject()));
  }

  private static String safe(String s) {
    return s == null ? null : s.replaceAll("[^A-Za-z-]", "?");
  }

  @Override
  protected boolean shouldNotFilterAsyncDispatch() {
    return true;
  }

  @Override
  protected boolean shouldNotFilterErrorDispatch() {
    return true;
  }
}
