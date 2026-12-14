package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.offboarding.client.AgentContractClient;
import eu.europa.ec.simpl.offboarding.client.CatalogueClient;
import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.KeycloakTokenService;
import eu.europa.ec.simpl.offboarding.client.NeighbourHttp;
import eu.europa.ec.simpl.offboarding.client.OnboardingClient;
import eu.europa.ec.simpl.offboarding.client.PinnedDnsResolver;
import eu.europa.ec.simpl.offboarding.client.RestCatalogueClient;
import eu.europa.ec.simpl.offboarding.client.RestIdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.RestOnboardingClient;
import eu.europa.ec.simpl.offboarding.client.RestUsersRolesClient;
import eu.europa.ec.simpl.offboarding.client.RetryPolicy;
import eu.europa.ec.simpl.offboarding.client.SimplHttpClientAdapter;
import eu.europa.ec.simpl.offboarding.client.TokenService;
import eu.europa.ec.simpl.offboarding.client.UsersRolesClient;
import eu.europa.ec.simpl.offboarding.domain.AddressGuard;
import eu.europa.ec.simpl.offboarding.domain.CircuitBreaker;
import eu.europa.ec.simpl.offboarding.domain.EmailRenderer;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestExpiry;
import eu.europa.ec.simpl.offboarding.store.RetentionStore;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;
import javax.net.ssl.SSLContext;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.client5.http.ssl.DefaultClientTlsStrategy;
import org.apache.hc.core5.util.Timeout;
import org.apache.logging.log4j.ThreadContext;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Beans of the clients, the clocks and the jobs. */
@Configuration
@EnableScheduling
@EnableSchedulerLock(defaultLockAtMostFor = "PT30S")
public class AppConfig {

    @Bean
    Clock systemClock() {
        return Clock.systemUTC();
    }

    @Bean
    DomainClock domainClock(Clock systemClock, OffboardingProperties properties) {
        return new DomainClock(systemClock, properties.testClock());
    }

    @Bean
    EmailRenderer emailRenderer(OffboardingProperties p) {
        return new EmailRenderer(p.dataSpaceName(), p.authorityName(), p.authorityContact(), p.timeZone());
    }

    @Bean
    ForcedRequestExpiry forcedRequestExpiry(OffboardingProperties p) {
        return new ForcedRequestExpiry(p.forcedRequestExpiryWorkingDays(), p.timeZone(), p.forcedRequestExpiry());
    }

    @Bean
    RetryPolicy retryPolicy(OffboardingProperties p) {
        return new RetryPolicy(p.callTimeout(), p.retryWaits(), d -> Thread.sleep(d.toMillis()));
    }

    @Bean
    NeighbourHttp neighbourHttp(OffboardingProperties p) {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(p.callTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        return new NeighbourHttp(client, 1024 * 1024);
    }

    @Bean
    TokenService tokenService(OffboardingProperties p, Clock systemClock) {
        return new KeycloakTokenService(
                p.tokenUri(), p.clientId(), p.clientSecret(), p.exchangeAudience(), systemClock);
    }

    @Bean
    IdentityProviderClient identityProviderClient(
            OffboardingProperties p, NeighbourHttp http, RetryPolicy retry, TokenService tokens) {
        return new RestIdentityProviderClient(p.idpBaseUrl(), http, retry, tokens);
    }

    @Bean
    CatalogueClient catalogueClient(OffboardingProperties p, NeighbourHttp http, RetryPolicy retry, TokenService t) {
        return new RestCatalogueClient(p.catalogueBaseUrl(), http, retry, t);
    }

    @Bean
    OnboardingClient onboardingClient(OffboardingProperties p, NeighbourHttp http, RetryPolicy retry, TokenService t) {
        return new RestOnboardingClient(p.onboardingBaseUrl(), http, retry, t);
    }

    @Bean
    UsersRolesClient usersRolesClient(OffboardingProperties p, NeighbourHttp http, RetryPolicy retry, TokenService t) {
        return new RestUsersRolesClient(p.usersrolesBaseUrl(), http, retry, t);
    }

    @Bean
    PinnedDnsResolver pinnedDnsResolver() {
        return new PinnedDnsResolver();
    }

    /** mTLS client of the agents with the GA client certificate and the trust of the SSL bundle "agents" (I5). */
    @Bean(destroyMethod = "close")
    CloseableHttpClient agentHttpClient(SslBundles bundles, PinnedDnsResolver dns, OffboardingProperties p) {
        SSLContext ssl = bundles.getBundle("agents").createSslContext();
        Timeout timeout = Timeout.of(p.callTimeout());
        return HttpClients.custom()
                .setConnectionManager(PoolingHttpClientConnectionManagerBuilder.create()
                        .setDnsResolver(dns)
                        .setTlsSocketStrategy(new DefaultClientTlsStrategy(ssl))
                        .setDefaultConnectionConfig(ConnectionConfig.custom()
                                .setConnectTimeout(timeout)
                                .setSocketTimeout(timeout)
                                .build())
                        .setMaxConnTotal(40)
                        .setMaxConnPerRoute(4)
                        .build())
                .setDefaultRequestConfig(RequestConfig.custom()
                        .setResponseTimeout(timeout)
                        .setRedirectsEnabled(false)
                        .build())
                .disableAutomaticRetries()
                .disableCookieManagement()
                .disableAuthCaching()
                .build();
    }

    @Bean
    SimplHttpClientAdapter agentContractClient(
            @Qualifier("agentHttpClient") CloseableHttpClient client,
            PinnedDnsResolver dns,
            OffboardingProperties p,
            RetryPolicy retry,
            Clock systemClock) {
        return new AgentContractClient(
                client,
                dns,
                new AddressGuard(p.allowedAgentSuffixes(), p.allBlockedRanges()),
                new CircuitBreaker(p.breakerFailures(), p.breakerOpen(), systemClock),
                retry,
                p.agentPort(),
                p.agentContractPath(),
                d -> Thread.sleep(d.toMillis()));
    }

    /** Bounded pool for the parallel checks (D152); the log context goes with each task. */
    @Bean(destroyMethod = "shutdownNow")
    ExecutorService checkExecutor() {
        AtomicInteger n = new AtomicInteger();
        ThreadFactory threads = r -> {
            Thread t = new Thread(r, "check-" + n.incrementAndGet());
            t.setDaemon(true);
            return t;
        };
        ExecutorService pool = Executors.newFixedThreadPool(32, threads);
        return new ContextExecutor(pool);
    }

    @Bean
    LockProvider lockProvider(JdbcTemplate jdbc) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(jdbc)
                .usingDbTime()
                .build());
    }

    /** The retention job connects as offboarding_retention, which may only run purge_attempts (D123). */
    @Bean
    RetentionStore retentionStore(
            @Value("${offboarding.retention.url}") String url,
            @Value("${offboarding.retention.username}") String username,
            @Value("${offboarding.retention.password}") String password) {
        DriverManagerDataSource ds = new DriverManagerDataSource(url, username, password);
        JdbcTemplate jdbc = new JdbcTemplate(ds);
        jdbc.setQueryTimeout((int) Duration.ofSeconds(10).toSeconds());
        return new RetentionStore(jdbc);
    }

    /** Copies the log context to each task. */
    static final class ContextExecutor extends java.util.concurrent.AbstractExecutorService {
        private final ExecutorService delegate;

        ContextExecutor(ExecutorService delegate) {
            this.delegate = delegate;
        }

        @Override
        public void execute(Runnable command) {
            var context = ThreadContext.getImmutableContext();
            delegate.execute(() -> {
                ThreadContext.putAll(context);
                try {
                    command.run();
                } finally {
                    ThreadContext.clearMap();
                }
            });
        }

        @Override
        public void shutdown() {
            delegate.shutdown();
        }

        @Override
        public java.util.List<Runnable> shutdownNow() {
            return delegate.shutdownNow();
        }

        @Override
        public boolean isShutdown() {
            return delegate.isShutdown();
        }

        @Override
        public boolean isTerminated() {
            return delegate.isTerminated();
        }

        @Override
        public boolean awaitTermination(long timeout, java.util.concurrent.TimeUnit unit) throws InterruptedException {
            return delegate.awaitTermination(timeout, unit);
        }
    }
}
