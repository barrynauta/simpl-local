package eu.europa.ec.simpl.offboarding;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Offboarding service of the governance authority agent. */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class OffboardingApplication {
    public static void main(String[] args) {
        SpringApplication.run(OffboardingApplication.class, args);
    }
}
