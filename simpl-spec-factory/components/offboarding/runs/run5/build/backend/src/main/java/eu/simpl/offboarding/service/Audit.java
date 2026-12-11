package eu.simpl.offboarding.service;

import static net.logstash.logback.argument.StructuredArguments.kv;

import eu.simpl.offboarding.support.Json;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.node.ObjectNode;

/** The structured log line of each recorded attempt (m27, A26) and the attempt metric (D139). */
@Component
public class Audit {
  private static final Logger LOG = LoggerFactory.getLogger("offboarding.audit");
  private final MeterRegistry registry;

  public Audit(MeterRegistry registry) {
    this.registry = registry;
  }

  @SuppressWarnings("unchecked")
  public void recorded(ObjectNode attempt, String event) {
    Map<String, Object> record = Json.MAPPER.convertValue(attempt, Map.class);
    LOG.info("off-boarding attempt recorded: " + event, kv("offboarding", record));
    registry.counter("offboarding_attempts", "result", attempt.path("result").asString()).increment();
  }
}
