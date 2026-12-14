package eu.europa.ec.simpl.offboarding;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/** The Offboarding service of the governance authority agent (BP-OB). */
@SpringBootApplication
@ConfigurationPropertiesScan
public class OffboardingApplication {

    public static void main(String[] args) {
        SpringApplication.run(OffboardingApplication.class, args);
    }
}
