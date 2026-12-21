package eu.simpl.contract.manager.config;

import java.time.Duration;
import java.util.Set;

/** Settings of the Contract Manager, all from environment variables (E1, E5, E9). */
public record ManagerSettings(
        String participantId,
        Set<String> trustedIssuers,
        Duration establishmentTimeout,
        Duration decisionMarkerAge,
        String consentUiUrl,
        String notificationTopic) {}
