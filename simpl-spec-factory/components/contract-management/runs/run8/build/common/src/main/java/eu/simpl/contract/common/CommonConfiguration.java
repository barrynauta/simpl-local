package eu.simpl.contract.common;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import tools.jackson.databind.json.JsonMapper;

/** Beans shared by both services: filters, problem writer, token decoder, outgoing HTTP settings. */
@Configuration
public class CommonConfiguration {

    @Bean
    public ProblemWriter problemWriter(JsonMapper mapper) {
        return new ProblemWriter(mapper);
    }

    @Bean
    public FilterRegistrationBean<CorrelationIdFilter> correlationIdFilter() {
        FilterRegistrationBean<CorrelationIdFilter> bean = new FilterRegistrationBean<>(new CorrelationIdFilter());
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE + 5);
        return bean;
    }

    @Bean
    public FilterRegistrationBean<GateFilter> gateFilter(
            List<Route> routes, ApiKeys apiKeys, JwtDecoder jwtDecoder, ProblemWriter problems) {
        FilterRegistrationBean<GateFilter> bean =
                new FilterRegistrationBean<>(new GateFilter(routes, apiKeys, jwtDecoder, problems));
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return bean;
    }

    /**
     * Validates user tokens on every call: signature (JWKS), issuer, audience and expiry without tolerance (OWT-A07,
     * E2).
     */
    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${contract.security.jwk-set-uri}") String jwkSetUri,
            @Value("${contract.security.issuer}") String issuer,
            @Value("${contract.security.audience}") String audience) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
        OAuth2TokenValidator<Jwt> audienceValidator =
                new JwtClaimValidator<List<String>>("aud", aud -> aud != null && aud.contains(audience));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ZERO), new JwtIssuerValidator(issuer), audienceValidator));
        return decoder;
    }

    @Bean
    public CircuitBreakers circuitBreakers(@Value("${contract.breaker.open-seconds:30}") long openSeconds) {
        return new CircuitBreakers(Duration.ofSeconds(openSeconds));
    }

    /** Connect timeout 2 s and read timeout 5 s on every outgoing call (D32); plain HTTP/1.1, no h2c upgrade. */
    @Bean
    public RestClientCustomizer timeouts(
            @Value("${contract.http.connect-timeout:PT2S}") Duration connect,
            @Value("${contract.http.read-timeout:PT5S}") Duration read) {
        return builder -> {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(connect)
                    .followRedirects(HttpClient.Redirect.NEVER)
                    .version(HttpClient.Version.HTTP_1_1)
                    .build();
            JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(client);
            factory.setReadTimeout(read);
            builder.requestFactory(factory);
        };
    }
}
