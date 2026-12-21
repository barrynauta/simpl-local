package eu.simpl.contract.ui.config;

import eu.simpl.contract.common.client.NeighbourClient;
import eu.simpl.contract.common.client.NeighbourClientFactory;
import eu.simpl.contract.common.security.ApiKeyRegistry;
import eu.simpl.contract.common.security.JwtTokenAuthenticator;
import eu.simpl.contract.common.security.TokenAuthenticator;
import java.time.Clock;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Beans of the Contract UI backend. */
@Configuration
public class UiConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public ApiKeyRegistry apiKeyRegistry(
            @Value("${UI_API_KEY:}") String inbound, @Value("${UI_API_KEY_MONITORING:}") String monitoring) {
        Map<String, String> keys = new LinkedHashMap<>();
        keys.put(UiRoutes.CONTRACT_MANAGER, inbound);
        keys.put(UiRoutes.MONITORING, monitoring);
        return new ApiKeyRegistry(keys);
    }

    @Bean
    public TokenAuthenticator tokenAuthenticator(
            @Value("${JWT_JWKS_URI}") String jwks,
            @Value("${JWT_ISSUER}") String issuer,
            @Value("${JWT_AUDIENCE:contract-manager}") String audience) {
        return JwtTokenAuthenticator.forRealm(jwks, issuer, audience);
    }

    /** The UI backend's own key towards the Contract Manager (SEC-X01: never one of its inbound keys). */
    @Bean
    public NeighbourClient contractManagerClient(
            NeighbourClientFactory factory,
            ApiKeyRegistry inbound,
            @Value("${CONTRACT_MANAGER_URL}") String url,
            @Value("${CM_API_KEY_UI_BACKEND}") String key,
            @Value("${CONTRACT_MANAGER_READ_TIMEOUT:PT30S}") Duration readTimeout) {
        if (key.isBlank() || inbound.contains(key)) {
            throw new IllegalStateException("CM_API_KEY_UI_BACKEND must be set and differ from the inbound keys");
        }
        return factory.create("contract-manager", url, readTimeout, Map.of("X-Api-Key", key));
    }
}
