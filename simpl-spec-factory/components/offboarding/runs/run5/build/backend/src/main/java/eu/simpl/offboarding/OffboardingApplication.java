package eu.simpl.offboarding;

import eu.simpl.offboarding.domain.EmailRenderer;
import eu.simpl.offboarding.support.Json;
import eu.simpl.offboarding.support.Settings;
import io.micrometer.prometheusmetrics.PrometheusConfig;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import org.apache.catalina.connector.Connector;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.scheduling.annotation.EnableScheduling;
import tools.jackson.databind.JsonNode;

@SpringBootApplication
@EnableScheduling
public class OffboardingApplication {
  private static final Logger LOG = LoggerFactory.getLogger(OffboardingApplication.class);

  public static void main(String[] args) {
    SpringApplication.run(OffboardingApplication.class, args);
  }

  @Bean
  PrometheusMeterRegistry prometheusMeterRegistry() {
    return new PrometheusMeterRegistry(PrometheusConfig.DEFAULT);
  }

  @Bean
  EmailRenderer emailRenderer(Settings s) throws IOException {
    Map<String, String> texts = new HashMap<>();
    try (InputStream in = new ClassPathResource("texts.json").getInputStream()) {
      JsonNode n = Json.parse(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8));
      for (String k : n.propertyNames()) {
        if (n.get(k).isString()) {
          texts.put(k, n.get(k).asString());
        }
      }
    }
    return new EmailRenderer(texts, s.dataSpaceName, s.authorityName, s.authorityContact, s.timeZone);
  }

  /** Migrations run as the schema owner (E104, D123); the application connects as offboarding. */
  @Bean
  Object migrations(Settings s) {
    for (int attempt = 1; attempt <= 10; attempt++) {
      try {
        Flyway.configure().dataSource(s.jdbcUrl, s.ownerUser, s.ownerPassword).connectRetries(2).load().migrate();
        return Boolean.TRUE;
      } catch (RuntimeException e) {
        if (!s.migrationRequired) {
          LOG.warn("schema migration skipped: store unavailable ({})", e.getMessage());
          return Boolean.FALSE;
        }
        if (attempt == 10) {
          throw e;
        }
        LOG.warn("schema migration failed, retrying: {}", e.getMessage());
        sleep();
      }
    }
    return Boolean.FALSE;
  }

  private static void sleep() {
    try {
      Thread.sleep(3000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  /** TRACE reaches the API (405, D153); unusual characters reach the gate so it answers in the problem format. */
  @Bean
  WebServerFactoryCustomizer<TomcatServletWebServerFactory> tomcat() {
    return f -> {
      f.addConnectorCustomizers((Connector c) -> {
        c.setAllowTrace(true);
        c.setProperty("relaxedQueryChars", "[]|{}^\\`\"<>");
        c.setProperty("relaxedPathChars", "[]|{}^\\`\"<>");
        c.setEncodedSolidusHandling("passthrough");
        c.setProperty("rejectIllegalHeader", "false");
      });
      // the host installs its own error report valve at start; name ours so it is the one that answers
      f.addContextCustomizers(ctx -> {
        if (ctx.getParent() instanceof org.apache.catalina.core.StandardHost host) {
          host.setErrorReportValveClass(ProblemErrorValve.class.getName());
        }
      });
    };
  }
}
