package eu.europa.ec.simpl.onboarding;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Onboarding back end (onboarding v1 1.7.2, tier1 v2 2.2.2, applicationinfo v1). */
@SpringBootApplication
public class OnboardingApplication {

    public static void main(String[] args) {
        SpringApplication.run(OnboardingApplication.class, args);
    }
}
