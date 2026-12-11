package eu.europa.ec.simpl.offboarding;

import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

/** The Offboarding service offboarding-be. */
@SpringBootApplication
@EnableConfigurationProperties(OffboardingProperties.class)
public class OffboardingApplication {
    public static void main(String[] args) {
        SpringApplication.run(OffboardingApplication.class, args);
    }
}
