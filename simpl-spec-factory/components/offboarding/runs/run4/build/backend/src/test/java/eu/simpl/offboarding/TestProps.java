package eu.simpl.offboarding;

import eu.simpl.offboarding.config.OffboardingProperties;
import java.time.Duration;
import java.util.List;

/** Builds OffboardingProperties for unit tests. */
public final class TestProps {

    private TestProps() {
    }

    public static OffboardingProperties of(String base) {
        return new OffboardingProperties(base + "/idp", base + "/cat", base + "/onb", base + "/ur", base + "/token",
                "offboarding-be", "secret", "http://issuer.test/realms/simpl", "offboarding-be", "identity-provider",
                Duration.ofSeconds(3), List.of(Duration.ofMillis(20), Duration.ofMillis(20)), Duration.ofSeconds(30),
                Duration.ofSeconds(60), Duration.ofSeconds(120), 5, Duration.ofSeconds(60), 20, 3, null, "Europe/Brussels",
                Duration.ofMinutes(1), Duration.ofMinutes(1), Duration.ofSeconds(5), Duration.ofHours(1), "P10Y",
                "DS", "Authority", "contact@x.example", List.of(".example"), List.of("10.0.0.0/8"), List.of(),
                "/contract/v1/activeContractSummary", 16384, false, "notifications", "offboarding_retention", "offboarding_retention");
    }
}
