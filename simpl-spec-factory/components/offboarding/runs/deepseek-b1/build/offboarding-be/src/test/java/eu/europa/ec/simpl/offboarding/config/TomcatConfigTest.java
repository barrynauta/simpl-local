package eu.europa.ec.simpl.offboarding.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.apache.catalina.connector.Connector;
import org.junit.jupiter.api.Test;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;

class TomcatConfigTest {

    @Test
    void customizerEnablesTraceOnEveryConnector() {
        TomcatServletWebServerFactory factory = new TomcatServletWebServerFactory();
        new TomcatConfig().traceEnabled().customize(factory);

        assertThat(factory.getConnectorCustomizers()).hasSize(1);

        Connector connector = new Connector("HTTP/1.1");
        factory.getConnectorCustomizers().forEach(customizer -> customizer.customize(connector));
        assertThat(connector.getAllowTrace()).isTrue();
    }
}
