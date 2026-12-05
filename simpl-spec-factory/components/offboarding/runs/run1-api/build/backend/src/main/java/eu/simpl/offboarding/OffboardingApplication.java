package eu.simpl.offboarding;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Offboarding service offboarding-be (D102). */
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class OffboardingApplication {
    public static void main(String[] args) {
        SpringApplication.run(OffboardingApplication.class, args);
    }
}
