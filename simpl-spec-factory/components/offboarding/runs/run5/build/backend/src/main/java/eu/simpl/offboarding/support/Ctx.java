package eu.simpl.offboarding.support;

import java.time.Instant;

/** Per-call context passed to every outbound call: correlation id (D127) and W3C trace parent (D139). */
public record Ctx(String correlationId, String traceparent, Instant started, String operation) {}
