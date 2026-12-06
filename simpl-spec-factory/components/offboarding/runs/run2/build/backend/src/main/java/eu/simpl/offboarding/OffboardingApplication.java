package eu.simpl.offboarding;

import eu.simpl.offboarding.config.OffboardingProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

/** The Offboarding service offboarding-be (D102). */
@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(OffboardingProperties.class)
public class OffboardingApplication {

    public static void main(String[] args) {
        SpringApplication.run(OffboardingApplication.class, args);
    }
}
