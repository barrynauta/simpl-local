package eu.simpl.contract.manager.config;

import eu.simpl.contract.common.ApiKeyRegistry;
import eu.simpl.contract.common.MdcTaskDecorator;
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
import org.springframework.core.task.TaskExecutor;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.client.RestClient;

/** Beans of the Contract Manager: security, neighbours, bounded executors and the scheduler lock. */
@Configuration
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "${cm.lock-at-most-for}")
@EnableConfigurationProperties(CmProperties.class)
public class CmConfig {

    public static final String CONNECTOR = "CONNECTOR";
    public static final String UI_BACKEND = "UI_BACKEND";
    public static final String MONITORING = "MONITORING";
    public static final String PLAIN = "PLAIN";

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public ApiKeyRegistry apiKeyRegistry(CmProperties p) {
        return new ApiKeyRegistry(Map.of(
                CONNECTOR, p.apiKeyConnector(),
                UI_BACKEND, p.apiKeyUiBackend(),
                MONITORING, p.apiKeyMonitoring(),
                PLAIN, p.apiKeyPlain()));
    }

    /**
     * The user-facing operations of D26 (Keycloak token); all others are API key operations. These paths have no API key
     * operation, so any method matches and a token with a wrong method still gets 405.
     */
    static RequestMatcher userOperations() {
        PathPatternRequestMatcher.Builder users = PathPatternRequestMatcher.withDefaults();
        return new OrRequestMatcher(
                users.matcher("/contract/v1/usageContracts"),
                users.matcher("/contract/v1/usageContracts/*"),
                users.matcher("/contract/v1/usageContracts/*/actions"),
                users.matcher("/contract/v1/contractClauseDocuments"));
    }

    /** Token validation of D26 and E2 without clock skew, so an expired token answers 401. */
    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwkSetUri,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:}") String issuer,
            @Value("${spring.security.oauth2.resourceserver.jwt.audiences:}") List<String> audiences) {
        return SecuritySupport.jwtDecoder(jwkSetUri, issuer, audiences);
    }

    /** The role or key scope of every operation (D26, D50, D24), checked right after the credentials (D60). */
    static OperationScopes operationScopes() {
        String b = "/contract/v1";
        Access connector = Access.key(CONNECTOR);
        return new OperationScopes()
                .add(HttpMethod.POST, b + "/agreements/search", connector)
                .add(HttpMethod.POST, b + "/agreements/*/search", connector)
                .add(HttpMethod.GET, b + "/agreements/*", connector)
                .add(HttpMethod.GET, b + "/agreements/*/file", connector)
                .add(HttpMethod.POST, b + "/credentials/agreements/*/definitions/*/create", connector)
                .add(HttpMethod.POST, b + "/credentials/agreements/*/definitions/*/issue", connector)
                .add(HttpMethod.PATCH, b + "/agreements/*/definitions/*/status", connector)
                .add(HttpMethod.PUT, b + "/verifications/*", connector)
                .add(HttpMethod.POST, b + "/contractOffers/*", connector)
                .add(HttpMethod.PATCH, b + "/contractOffers/*/*", Access.key(UI_BACKEND))
                .add(HttpMethod.GET, b + "/reporting/contractStatistics", Access.key(MONITORING))
                .add(HttpMethod.GET, b + "/usageContracts", Access.read())
                .add(HttpMethod.GET, b + "/usageContracts/*", Access.read())
                .add(HttpMethod.POST, b + "/usageContracts/*/actions", Access.write())
                .add(HttpMethod.POST, b + "/usageContracts/*/lifecycleMessages", connector)
                .add(HttpMethod.POST, b + "/contractClauseDocuments", Access.write());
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
                "/contract/v1/health",
                "/contract/v1/openapi.yaml",
                "/contract/v1/asyncapi.yaml",
                "/actuator/health/**",
                "/actuator/prometheus");
    }

    @Bean
    public NeighbourFactory neighbourFactory(
            RestClient.Builder builder,
            ObservationRegistry observations,
            ObjectProvider<Tracer> tracer,
            ObjectProvider<Propagator> propagator,
            CmProperties p) {
        return new NeighbourFactory(
                builder,
                observations,
                p.connectTimeout(),
                p.readTimeout(),
                p.circuitOpen(),
                traceInterceptors(tracer, propagator));
    }

    /** Bounded pool for notifications and validation work (Q3, NFR-05). */
    @Bean(name = {"applicationTaskExecutor", "taskExecutor"})
    public TaskExecutor applicationTaskExecutor(ObjectProvider<Tracer> tracer) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(4);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(1000);
        executor.setThreadNamePrefix("cm-async-");
        executor.setTaskDecorator(new MdcTaskDecorator(tracer.getIfAvailable()));
        // Backpressure under overload: a full queue runs the task on the calling thread instead of failing a
        // request whose change is already committed.
        executor.setRejectedExecutionHandler(new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy());
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(25);
        executor.initialize();
        return executor;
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
