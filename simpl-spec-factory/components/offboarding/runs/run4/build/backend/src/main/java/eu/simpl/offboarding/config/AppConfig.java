package eu.simpl.offboarding.config;

import eu.simpl.offboarding.domain.EmailRenderer;
import eu.simpl.offboarding.observability.Json;
import eu.simpl.offboarding.web.RequestGateFilter;
import io.micrometer.common.KeyValue;
import io.micrometer.common.KeyValues;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.server.observation.DefaultServerRequestObservationConvention;
import org.springframework.http.server.observation.ServerRequestObservationContext;
import org.springframework.http.server.observation.ServerRequestObservationConvention;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;
import tools.jackson.databind.JsonNode;

/** Executors (bounded, Q103), the e-mail renderer with its mandatory configuration (OFFB-12/AC11), metric tags. */
@Configuration
public class AppConfig {

    private static final Logger LOG = LoggerFactory.getLogger(AppConfig.class);

    @Bean(destroyMethod = "shutdownNow")
    ExecutorService checksExecutor() {
        return bounded("checks-", 64, 512);
    }

    @Bean(destroyMethod = "shutdownNow")
    ExecutorService stepsExecutor() {
        return bounded("steps-", 32, 64);
    }

    private static ExecutorService bounded(String prefix, int threads, int queue) {
        return new ThreadPoolExecutor(threads, threads, 60, TimeUnit.SECONDS, new ArrayBlockingQueue<>(queue),
                new CustomizableThreadFactory(prefix), new ThreadPoolExecutor.AbortPolicy());
    }

    @Bean
    EmailRenderer emailRenderer(OffboardingProperties props) throws IOException {
        List<String> missing = new ArrayList<>();
        if (blank(props.dataSpaceName())) {
            missing.add("OFFBOARDING_DATA_SPACE_NAME");
        }
        if (blank(props.authorityName())) {
            missing.add("OFFBOARDING_AUTHORITY_NAME");
        }
        if (blank(props.authorityContact())) {
            missing.add("OFFBOARDING_AUTHORITY_CONTACT");
        }
        if (!missing.isEmpty()) {
            LOG.error("Configuration value missing, the service does not start: {}", String.join(", ", missing));
            throw new IllegalStateException("Missing configuration: " + String.join(", ", missing));
        }
        Map<String, String> texts = new LinkedHashMap<>();
        try (InputStream in = new ClassPathResource("email-texts.json").getInputStream()) {
            JsonNode node = Json.MAPPER.readTree(in);
            for (String name : node.propertyNames()) {
                texts.put(name, node.get(name).asString());
            }
        }
        return new EmailRenderer(texts, props.dataSpaceName(), props.authorityName(), props.authorityContact(), props.zone());
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    /** http_server_requests_seconds gets the tag operation (D139). */
    @Bean
    ServerRequestObservationConvention operationTag() {
        return new DefaultServerRequestObservationConvention() {
            @Override
            public KeyValues getLowCardinalityKeyValues(ServerRequestObservationContext context) {
                Object operation = context.getCarrier().getAttribute(RequestGateFilter.ATTR_OPERATION);
                return super.getLowCardinalityKeyValues(context)
                        .and(KeyValue.of("operation", operation == null ? "none" : operation.toString()));
            }
        };
    }
}
