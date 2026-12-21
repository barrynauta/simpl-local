package eu.simpl.contract.ui.config;

import eu.simpl.contract.common.ApiKeyRegistry;
import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.NeighbourFactory;
import eu.simpl.contract.common.OperationScopes;
import eu.simpl.contract.common.OperationScopes.Access;
import eu.simpl.contract.common.ProblemWriter;
import eu.simpl.contract.common.SecuritySupport;
import eu.simpl.contract.common.TraceContextInterceptor;
import io.micrometer.observation.ObservationRegistry;
import io.micrometer.tracing.Tracer;
import io.micrometer.tracing.propagation.Propagator;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.AndRequestMatcher;
import org.springframework.security.web.util.matcher.NegatedRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.client.RestClient;

/** Beans of the Contract UI backend: security, the Contract Manager client and the scheduler lock. */
@Configuration
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "${ui.lock-at-most-for}")
@EnableConfigurationProperties(UiProperties.class)
public class UiConfig {

    public static final String CONTRACT_MANAGER = "CONTRACT_MANAGER";

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public ApiKeyRegistry apiKeyRegistry(UiProperties p) {
        return new ApiKeyRegistry(Map.of(CONTRACT_MANAGER, p.apiKey()));
    }

    /**
     * The user-facing operations of D26 (Keycloak token); all others are API key operations. Only
     * /contractOffers/{id} is shared with an API key operation (POST): every other method there is a user call, so a
     * user with a wrong method gets 405 (D28).
     */
    static RequestMatcher userOperations() {
        PathPatternRequestMatcher.Builder users = PathPatternRequestMatcher.withDefaults();
        return new OrRequestMatcher(
                users.matcher("/contract-ui/v1/contractOffers"),
                new AndRequestMatcher(
                        users.matcher("/contract-ui/v1/contractOffers/*"),
                        new NegatedRequestMatcher(users.matcher(HttpMethod.POST, "/contract-ui/v1/contractOffers/*"))),
                users.matcher("/contract-ui/v1/contractOffers/*/*"));
    }

    /** Token validation of D26 and E2 without clock skew, so an expired token answers 401. */
    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwkSetUri,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:}") String issuer,
            @Value("${spring.security.oauth2.resourceserver.jwt.audiences:}") List<String> audiences) {
        return SecuritySupport.jwtDecoder(jwkSetUri, issuer, audiences);
    }

    /** The role or key scope of every operation (D14, D26), checked right after the credentials (D60). */
    static OperationScopes operationScopes() {
        String b = "/contract-ui/v1";
        return new OperationScopes()
                .add(HttpMethod.POST, b + "/contractOffers/*", Access.key(CONTRACT_MANAGER))
                .add(HttpMethod.GET, b + "/contractOffers", Access.read())
                .add(HttpMethod.GET, b + "/contractOffers/*", Access.read())
                .add(HttpMethod.PATCH, b + "/contractOffers/*/*", Access.write());
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, ApiKeyRegistry keys, ProblemWriter writer)
            throws Exception {
        return SecuritySupport.chain(
                http,
                keys,
                writer,
                userOperations(),
                operationScopes(),
                "/health",
                "/contract-ui/v1/health",
                "/contract-ui/v1/openapi.yaml",
                "/actuator/health/**",
                "/actuator/prometheus");
    }

    @Bean
    public Neighbour contractManager(
            RestClient.Builder builder,
            ObservationRegistry observations,
            ObjectProvider<Tracer> tracer,
            ObjectProvider<Propagator> propagator,
            UiProperties p) {
        return new NeighbourFactory(
                        builder,
                        observations,
                        p.connectTimeout(),
                        p.readTimeout(),
                        p.circuitOpen(),
                        traceInterceptors(tracer, propagator))
                .create("contract-manager", p.contractManagerUrl(), p.contractManagerApiKey());
    }

    @Bean
    public LockProvider lockProvider(DataSource dataSource) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(new JdbcTemplate(dataSource))
                .usingDbTime()
                .build());
    }

    static ClientHttpRequestInterceptor[] traceInterceptors(
            ObjectProvider<Tracer> tracer, ObjectProvider<Propagator> propagator) {
        Tracer t = tracer.getIfAvailable();
        Propagator p = propagator.getIfAvailable();
        if (t == null || p == null) {
            return new ClientHttpRequestInterceptor[0];
        }
        return new ClientHttpRequestInterceptor[] {new TraceContextInterceptor(t, p)};
    }
}
