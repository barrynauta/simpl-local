package eu.simpl.onboarding;

import eu.simpl.onboarding.config.OnboardingProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Onboarding component: onboarding v1 (/v1), tier1 v2 (/tier1/v2) and applicationinfo v1 (D36). */
@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(OnboardingProperties.class)
@EnableJpaRepositories(considerNestedRepositories = true)
public class OnboardingApplication {

    public static void main(String[] args) {
        SpringApplication.run(OnboardingApplication.class, args);
    }
}
