package eu.simpl.offboarding.config;

import eu.simpl.offboarding.domain.AddressPolicy;
import eu.simpl.offboarding.domain.EmailRenderer;
import org.apache.catalina.connector.Connector;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Configuration
public class AppConfig {

    @Bean
    public AppClock appClock() {
        return new AppClock();
    }

    @Bean
    public AddressPolicy addressPolicy(OffboardingProperties p) {
        return new AddressPolicy(p.suffixes(), p.blockedRanges());
    }

    @Bean
    public EmailRenderer emailRenderer(OffboardingProperties p, JsonMapper mapper) throws Exception {
        StartupChecks.requireMailConfiguration(p);
        Map<String, String> texts = new HashMap<>();
        try (InputStream in = getClass().getResourceAsStream("/texts.json")) {
            JsonNode root = mapper.readTree(in);
            for (Map.Entry<String, JsonNode> e : root.properties()) {
                JsonNode v = e.getValue();
                texts.put(e.getKey(), v.isString() ? v.asString() : v.path("text").asString(""));
            }
        }
        return new EmailRenderer(texts, p.dataSpaceName(), p.authorityName(), p.authorityContact(),
                ZoneId.of(p.timeZone()));
    }

    /** Bounded executor for the parallel checks (Q103: at most 20 agents and the Catalogue per attempt). */
    @Bean(destroyMethod = "shutdownNow")
    public ExecutorService checkExecutor() {
        return new ThreadPoolExecutor(32, 128, 60, TimeUnit.SECONDS, new LinkedBlockingQueue<>(512));
    }

    /** A second connector for the management port (E106): /health, /metrics and the test clock. */
    @Bean
    public WebServerFactoryCustomizer<TomcatServletWebServerFactory> managementConnector(OffboardingProperties p) {
        return factory -> {
            Connector connector = new Connector(TomcatServletWebServerFactory.DEFAULT_PROTOCOL);
            connector.setPort(p.managementPort());
            factory.addAdditionalConnectors(connector);
        };
    }
}
