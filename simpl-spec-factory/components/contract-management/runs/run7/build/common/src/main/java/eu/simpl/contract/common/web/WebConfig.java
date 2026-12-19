package eu.simpl.contract.common.web;

import eu.simpl.contract.common.security.ApiKeys;
import eu.simpl.contract.common.security.GateFilter;
import eu.simpl.contract.common.security.RouteTable;
import eu.simpl.contract.common.security.TokenVerifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import tools.jackson.databind.ObjectMapper;

/** Wires the shared filters: correlation first, then the gate of D60. */
@Configuration
public class WebConfig {
    @Bean
    public ProblemWriter problemWriter(ObjectMapper mapper) {
        return new ProblemWriter(mapper);
    }

    @Bean
    public TokenVerifier tokenVerifier(
            @Value("${app.security.jwk-set-uri}") String jwkSetUri,
            @Value("${app.security.issuer}") String issuer,
            @Value("${app.security.audience}") String audience) {
        return TokenVerifier.create(jwkSetUri, issuer, audience);
    }

    @Bean
    public org.springframework.boot.web.server.WebServerFactoryCustomizer<
                    org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory>
            jsonErrorValve() {
        return factory -> {
            factory.addContextCustomizers(context -> {
                if (context.getParent() instanceof org.apache.catalina.core.StandardHost host) {
                    host.setErrorReportValveClass(JsonErrorReportValve.class.getName());
                }
            });
            factory.addConnectorCustomizers(connector -> connector.setEncodedSolidusHandling("passthrough"));
        };
    }

    @Bean
    public FilterRegistrationBean<CorrelationFilter> correlationFilter() {
        FilterRegistrationBean<CorrelationFilter> reg = new FilterRegistrationBean<>(new CorrelationFilter());
        reg.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return reg;
    }

    @Bean
    public FilterRegistrationBean<GateFilter> gateFilter(
            RouteTable routes, ApiKeys keys, TokenVerifier tokens, ProblemWriter problems) {
        FilterRegistrationBean<GateFilter> reg =
                new FilterRegistrationBean<>(new GateFilter(routes, keys, tokens, problems));
        reg.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return reg;
    }
}
