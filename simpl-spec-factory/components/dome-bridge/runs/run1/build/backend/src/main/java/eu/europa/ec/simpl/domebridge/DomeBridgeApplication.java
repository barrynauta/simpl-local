package eu.europa.ec.simpl.domebridge;

import java.time.Clock;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

/** The DOME Marketplace Bridge, a component of the Governance Authority agent. */
@SpringBootApplication
@ConfigurationPropertiesScan
public class DomeBridgeApplication {

    public static void main(String[] args) {
        SpringApplication.run(DomeBridgeApplication.class, args);
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
