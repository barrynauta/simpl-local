package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.offboarding.observability.RefusalLog;
import eu.europa.ec.simpl.offboarding.web.CorrelationFilter;
import eu.europa.ec.simpl.offboarding.web.OperationObservationConvention;
import eu.europa.ec.simpl.offboarding.web.ProblemWriter;
import eu.europa.ec.simpl.offboarding.web.RequestGuardFilter;
import org.apache.catalina.connector.Connector;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/** Filters, the management connector and the container settings of the API (D153, E106). */
@Configuration(proxyBeanMethods = false)
public class WebConfig {

    @Bean
    ProblemWriter problemWriter(RefusalLog refusals) {
        return new ProblemWriter(refusals);
    }

    @Bean
    FilterRegistrationBean<CorrelationFilter> correlationFilter() {
        FilterRegistrationBean<CorrelationFilter> bean = new FilterRegistrationBean<>(new CorrelationFilter());
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return bean;
    }

    /** After Spring Security (order -100), so token and role come first. */
    @Bean
    FilterRegistrationBean<RequestGuardFilter> requestGuardFilter(
            ProblemWriter problems,
            OffboardingProperties p,
            @Value("${offboarding.management-port}") int managementPort) {
        FilterRegistrationBean<RequestGuardFilter> bean =
                new FilterRegistrationBean<>(new RequestGuardFilter(problems, managementPort, p.maxBodyBytes()));
        bean.setOrder(0);
        return bean;
    }

    @Bean
    OperationObservationConvention operationObservationConvention() {
        return new OperationObservationConvention();
    }

    /** A second connector for the management port; TRACE reaches the filters so it answers 405 in problem form. */
    @Bean
    WebServerFactoryCustomizer<TomcatServletWebServerFactory> connectors(
            @Value("${offboarding.management-port}") int managementPort) {
        return factory -> {
            Connector management = new Connector(TomcatServletWebServerFactory.DEFAULT_PROTOCOL);
            management.setPort(managementPort);
            factory.addAdditionalConnectors(management);
            factory.addConnectorCustomizers(connector -> {
                connector.setAllowTrace(true);
                connector.setProperty("relaxedQueryChars", "[]|{}^\\`\"<>");
                connector.setProperty("relaxedPathChars", "[]|{}^\\`\"<>");
                connector.setMaxPostSize(32 * 1024);
            });
        };
    }
}
