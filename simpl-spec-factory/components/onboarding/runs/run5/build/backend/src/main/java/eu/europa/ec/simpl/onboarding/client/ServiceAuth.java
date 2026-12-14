package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import org.springframework.stereotype.Component;

/** Bearer tokens for server-to-server calls: the caller's own token when there is one, else onboarding-sa. */
@Component
public class ServiceAuth {

    private final ServiceTokenProvider tokens;
    private final OnboardingProperties.Dependencies deps;

    public ServiceAuth(ServiceTokenProvider tokens, OnboardingProperties properties) {
        this.tokens = tokens;
        this.deps = properties.dependencies();
    }

    public String serviceToken() {
        return tokens.token(deps.applicantRealm(), deps.serviceAccountClientId(), deps.serviceAccountClientSecret());
    }

    public String authorityToken() {
        return tokens.token(deps.authorityRealm(), deps.authorityClientId(), deps.authorityClientSecret());
    }

    public String bearer(String callerToken) {
        return "Bearer " + (callerToken != null && !callerToken.isBlank() ? callerToken : serviceToken());
    }
}
