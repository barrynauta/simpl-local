package eu.simpl.contract.ui.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configuration of the Contract UI backend, all from environment variables (E1, E3, E5, E9). */
@ConfigurationProperties("ui")
public record UiProperties(
        String contractManagerUrl,
        String contractManagerApiKey,
        String apiKey,
        String frontendUrl,
        Duration offerTimeout,
        Duration connectTimeout,
        Duration readTimeout,
        Duration circuitOpen,
        Duration lockAtMostFor) {}
