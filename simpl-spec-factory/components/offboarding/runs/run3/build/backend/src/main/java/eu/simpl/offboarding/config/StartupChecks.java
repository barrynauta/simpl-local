package eu.simpl.offboarding.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;

/** OFFB-12/AC11: the service refuses to start when an e-mail configuration value is missing. */
public final class StartupChecks {
    private static final Logger LOG = LoggerFactory.getLogger(StartupChecks.class);

    private StartupChecks() {
    }

    public static void requireMailConfiguration(OffboardingProperties p) {
        Map<String, String> required = new LinkedHashMap<>();
        required.put("OFFBOARDING_DATA_SPACE_NAME", p.dataSpaceName());
        required.put("OFFBOARDING_AUTHORITY_NAME", p.authorityName());
        required.put("OFFBOARDING_AUTHORITY_CONTACT", p.authorityContact());
        for (Map.Entry<String, String> e : required.entrySet()) {
            if (e.getValue() == null || e.getValue().isBlank()) {
                LOG.error("Missing configuration value {}; the service does not start", e.getKey());
                throw new IllegalStateException("Missing configuration value " + e.getKey());
            }
        }
    }
}
