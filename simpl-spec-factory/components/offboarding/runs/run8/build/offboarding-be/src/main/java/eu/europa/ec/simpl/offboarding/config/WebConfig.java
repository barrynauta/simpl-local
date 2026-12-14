package eu.europa.ec.simpl.offboarding.config;

import eu.europa.ec.simpl.offboarding.web.ManagementPort;
import org.apache.catalina.connector.Connector;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * One Tomcat with two connectors: the API port and the management port (build profile). TRACE reaches the
 * filters so it answers 405 like any other method that is not allowed (D120).
 */
@Configuration
public class WebConfig {

    @Bean
    WebServerFactoryCustomizer<TomcatServletWebServerFactory> connectors(ManagementPort managementPort) {
        return factory -> {
            factory.addConnectorCustomizers(c -> c.setAllowTrace(true));
            Connector management = new Connector(TomcatServletWebServerFactory.DEFAULT_PROTOCOL);
            management.setPort(managementPort.port());
            management.setAllowTrace(true);
            factory.addAdditionalConnectors(management);
        };
    }
}
