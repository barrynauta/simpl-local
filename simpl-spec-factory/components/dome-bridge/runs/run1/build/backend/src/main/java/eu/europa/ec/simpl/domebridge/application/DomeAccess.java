package eu.europa.ec.simpl.domebridge.application;

import eu.europa.ec.simpl.domebridge.application.port.DomeCatalogue;
import eu.europa.ec.simpl.domebridge.application.port.DomeCatalogue.Caller;
import eu.europa.ec.simpl.domebridge.application.port.DomeCredentials;
import eu.europa.ec.simpl.domebridge.application.port.SecretStore;
import eu.europa.ec.simpl.domebridge.application.port.SecretStore.SecretStoreException;
import eu.europa.ec.simpl.domebridge.config.DomeProperties.Environment;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Gets the access token for writes on DOME from the credential secret (D4). */
@Component
class DomeAccess {

    private static final String CLIENT_ID = "clientId";
    private static final String CLIENT_SECRET = "clientSecret";
    private static final String ACCESS_TOKEN = "accessToken";

    private final SecretStore secrets;
    private final DomeCatalogue dome;

    DomeAccess(SecretStore secrets, DomeCatalogue dome) {
        this.secrets = secrets;
        this.dome = dome;
    }

    /** The credential secret is missing, cannot be read or lacks the keys the environment needs. */
    static class CredentialsUnavailableException extends RuntimeException {
        CredentialsUnavailableException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    /**
     * Reads the secret and gets a token for one try of a work item.
     *
     * @throws CredentialsUnavailableException without a usable secret; DOME is then not called
     */
    String accessToken(Environment environment, String secretName) {
        Map<String, String> secret = readSecret(secretName);
        if (environment.tokenUrl() == null) {
            return requireKey(secret, ACCESS_TOKEN);
        }
        return requestToken(environment, secret, Caller.WORK_ITEM);
    }

    /**
     * Requests a token with the content of a secret.
     *
     * @throws CredentialsUnavailableException when the secret lacks clientId or clientSecret
     */
    String requestToken(Environment environment, Map<String, String> secret, Caller caller) {
        DomeCredentials credentials =
                new DomeCredentials(requireKey(secret, CLIENT_ID), requireKey(secret, CLIENT_SECRET));
        return dome.requestToken(environment, credentials, caller);
    }

    private Map<String, String> readSecret(String secretName) {
        if (secretName == null) {
            throw new CredentialsUnavailableException("no publication connection holds DOME credentials", null);
        }
        try {
            return secrets.read(secretName)
                    .orElseThrow(() -> new CredentialsUnavailableException(
                            "the DOME credentials secret " + secretName + " is missing", null));
        } catch (SecretStoreException e) {
            throw new CredentialsUnavailableException(
                    "the DOME credentials secret " + secretName + " cannot be read", e);
        }
    }

    private static String requireKey(Map<String, String> secret, String key) {
        String value = secret.get(key);
        if (value == null || value.isEmpty()) {
            throw new CredentialsUnavailableException("the DOME credentials secret has no key " + key, null);
        }
        return value;
    }
}
