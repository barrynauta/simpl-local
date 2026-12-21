package eu.simpl.contract.ui.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings of the Contract UI backend, from environment variables (E3, E5, E9).
 *
 * @param uiApiKey inbound key of the Contract Manager (UI_API_KEY)
 * @param managerApiKey key sent to the Contract Manager (CM_API_KEY_UI_BACKEND)
 * @param managerUrl Contract Manager base URL including /contract/v1
 * @param frontendUrl front end base URL for offerUrl (D56)
 * @param offerTimeout offer timeout (D15)
 */
@ConfigurationProperties("contract")
public record UiProperties(
        String uiApiKey, String managerApiKey, String managerUrl, String frontendUrl, Duration offerTimeout) {}
