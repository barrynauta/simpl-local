package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.offboarding.client.AddressGuard;
import eu.europa.ec.simpl.offboarding.client.AgentChecker;
import eu.europa.ec.simpl.offboarding.client.CircuitBreakers;
import eu.europa.ec.simpl.offboarding.client.HttpCaller;
import eu.europa.ec.simpl.offboarding.client.Neighbours;
import eu.europa.ec.simpl.offboarding.client.TokenProvider;
import eu.europa.ec.simpl.offboarding.domain.DomainClock;
import eu.europa.ec.simpl.offboarding.service.AttemptLog;
import eu.europa.ec.simpl.offboarding.service.CheckRunner;
import eu.europa.ec.simpl.offboarding.service.ForcedRequestService;
import eu.europa.ec.simpl.offboarding.service.OffboardingService;
import eu.europa.ec.simpl.offboarding.store.Store;
import java.io.ByteArrayInputStream;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.cert.Certificate;
import java.security.cert.CertificateFactory;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.Collection;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManagerFactory;
import javax.sql.DataSource;
import net.javacrumbs.shedlock.core.LockProvider;
import net.javacrumbs.shedlock.provider.jdbctemplate.JdbcTemplateLockProvider;
import net.javacrumbs.shedlock.spring.annotation.EnableSchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.client.AuthorizedClientServiceOAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.InMemoryOAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientProviderBuilder;
import org.springframework.security.oauth2.client.TokenExchangeOAuth2AuthorizedClientProvider;
import org.springframework.security.oauth2.client.endpoint.RestClientTokenExchangeTokenResponseClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

/** Wiring of the service; reuse choices in REUSE.md. */
@Configuration
@EnableSchedulerLock(defaultLockAtMostFor = "PT1M")
public class AppConfig {

    @Bean
    DomainClock domainClock(OffboardingProperties p) {
        return new DomainClock(Clock.systemUTC(), p.testClock());
    }

    @Bean(destroyMethod = "shutdown")
    ExecutorService checkExecutor() {
        return new ThreadPoolExecutor(32, 128, 60, TimeUnit.SECONDS, new LinkedBlockingQueue<>(1000), r -> {
            Thread t = new Thread(r, "checks");
            t.setDaemon(true);
            return t;
        });
    }

    @Bean
    OAuth2AuthorizedClientManager authorizedClientManager(
            @Value("${offboarding.token-uri}") String tokenUri,
            @Value("${offboarding.client-id}") String clientId,
            @Value("${offboarding.client-secret}") String secret,
            OffboardingProperties props) {
        ClientRegistration service = ClientRegistration.withRegistrationId(TokenProvider.SERVICE)
                .clientId(clientId)
                .clientSecret(secret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .scope(
                        "participant:read",
                        "participant:offboard",
                        "resourceDescription:read",
                        "user:disable",
                        "tier1Users:read")
                .tokenUri(tokenUri)
                .build();
        ClientRegistration exchange = ClientRegistration.withRegistrationId(TokenProvider.EXCHANGE)
                .clientId(clientId)
                .clientSecret(secret)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.TOKEN_EXCHANGE)
                .tokenUri(tokenUri)
                .build();
        InMemoryClientRegistrationRepository repo = new InMemoryClientRegistrationRepository(service, exchange);
        RestClientTokenExchangeTokenResponseClient exchangeClient = new RestClientTokenExchangeTokenResponseClient();
        exchangeClient.addParametersConverter(req -> {
            MultiValueMap<String, String> m = new LinkedMultiValueMap<>();
            m.add("audience", props.idpAudience());
            return m;
        });
        TokenExchangeOAuth2AuthorizedClientProvider exchangeProvider =
                new TokenExchangeOAuth2AuthorizedClientProvider();
        exchangeProvider.setAccessTokenResponseClient(exchangeClient);
        // Keycloak's standard token exchange takes the subject token as an access token, not as a JWT token type.
        exchangeProvider.setSubjectTokenResolver(context -> {
            if (context.getPrincipal()
                    instanceof
                    org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
                    t) {
                org.springframework.security.oauth2.jwt.Jwt jwt = t.getToken();
                return new org.springframework.security.oauth2.core.OAuth2AccessToken(
                        org.springframework.security.oauth2.core.OAuth2AccessToken.TokenType.BEARER,
                        jwt.getTokenValue(),
                        jwt.getIssuedAt(),
                        jwt.getExpiresAt());
            }
            return null;
        });
        AuthorizedClientServiceOAuth2AuthorizedClientManager manager =
                new AuthorizedClientServiceOAuth2AuthorizedClientManager(
                        repo, new InMemoryOAuth2AuthorizedClientService(repo));
        manager.setAuthorizedClientProvider(OAuth2AuthorizedClientProviderBuilder.builder()
                .clientCredentials()
                .provider(exchangeProvider)
                .build());
        return manager;
    }

    @Bean
    TokenProvider tokenProvider(OAuth2AuthorizedClientManager m) {
        return new TokenProvider(m);
    }

    @Bean
    Neighbours neighbours(OffboardingProperties p, TokenProvider tokens) {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(p.callTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        return new Neighbours(
                new HttpCaller(client, p.callTimeout(), p.retryWaits()),
                tokens,
                p.idpBaseUrl(),
                p.catalogueBaseUrl(),
                p.onboardingBaseUrl(),
                p.usersrolesBaseUrl());
    }

    @Bean
    AgentChecker agentChecker(OffboardingProperties p) throws Exception {
        SSLContext ssl = mtls(p);
        SSLParameters params = new SSLParameters();
        params.setEndpointIdentificationAlgorithm("HTTPS");
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(p.callTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .sslContext(ssl)
                .sslParameters(params)
                .build();
        return new AgentChecker(
                new HttpCaller(client, p.callTimeout(), p.retryWaits()),
                new AddressGuard(p.allowedSuffixList(), p.blockedRangeList(), p.ownRangeList()),
                new CircuitBreakers(p.breakerFailures(), p.breakerOpen()),
                p.agentPort());
    }

    /** mTLS material from files mounted at start (E110), never from the image. */
    static SSLContext mtls(OffboardingProperties p) throws Exception {
        SSLContext ctx = SSLContext.getInstance("TLS");
        if (p.tlsCa() == null || p.tlsCa().isBlank() || !Files.exists(Path.of(p.tlsCa()))) {
            ctx.init(null, null, new SecureRandom());
            return ctx;
        }
        CertificateFactory cf = CertificateFactory.getInstance("X.509");
        KeyStore trust = KeyStore.getInstance("PKCS12");
        trust.load(null, null);
        Collection<? extends Certificate> cas = cf.generateCertificates(Files.newInputStream(Path.of(p.tlsCa())));
        int i = 0;
        for (Certificate c : cas) {
            trust.setCertificateEntry("ca" + i++, c);
        }
        TrustManagerFactory tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        tmf.init(trust);
        KeyManagerFactory kmf = null;
        if (p.tlsClientCert() != null && Files.exists(Path.of(p.tlsClientCert()))) {
            Certificate[] chain = cf.generateCertificates(
                            new ByteArrayInputStream(Files.readAllBytes(Path.of(p.tlsClientCert()))))
                    .toArray(Certificate[]::new);
            PrivateKey key = key(Files.readString(Path.of(p.tlsClientKey())));
            KeyStore ks = KeyStore.getInstance("PKCS12");
            ks.load(null, null);
            ks.setKeyEntry("ga", key, new char[0], chain);
            kmf = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
            kmf.init(ks, new char[0]);
        }
        ctx.init(kmf == null ? null : kmf.getKeyManagers(), tmf.getTrustManagers(), new SecureRandom());
        return ctx;
    }

    static PrivateKey key(String pem) throws Exception {
        String b64 = pem.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
        PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(Base64.getDecoder().decode(b64));
        for (String alg : new String[] {"EC", "RSA", "Ed25519"}) {
            try {
                return KeyFactory.getInstance(alg).generatePrivate(spec);
            } catch (Exception e) {
                // try the next algorithm
            }
        }
        throw new IllegalStateException("unsupported client key");
    }

    @Bean
    CheckRunner checkRunner(
            Neighbours n, AgentChecker a, TokenProvider t, ExecutorService checkExecutor, OffboardingProperties p) {
        return new CheckRunner(n, a, t, checkExecutor, p.maxAgents());
    }

    @Bean
    OffboardingService offboardingService(
            Neighbours n,
            CheckRunner c,
            TokenProvider t,
            Store s,
            DomainClock clock,
            OffboardingProperties p,
            AttemptLog log) {
        return new OffboardingService(n, c, t, s, clock, p, log);
    }

    @Bean
    ForcedRequestService forcedRequestService(
            OffboardingService o, Store s, DomainClock clock, OffboardingProperties p) {
        return new ForcedRequestService(o, s, clock, p);
    }

    @Bean
    LockProvider lockProvider(DataSource ds) {
        return new JdbcTemplateLockProvider(JdbcTemplateLockProvider.Configuration.builder()
                .withJdbcTemplate(new JdbcTemplate(ds))
                .usingDbTime()
                .build());
    }

    static Duration orDefault(Duration d, Duration def) {
        return d == null ? def : d;
    }

    /** Lets TRACE reach the API filters so it gets the declared 405 with Allow (D153). */
    @Bean
    org.springframework.boot.web.server.WebServerFactoryCustomizer<
                    org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory>
            allowTraceToReachTheApp() {
        return f -> f.addConnectorCustomizers(c -> c.setAllowTrace(true));
    }
}
