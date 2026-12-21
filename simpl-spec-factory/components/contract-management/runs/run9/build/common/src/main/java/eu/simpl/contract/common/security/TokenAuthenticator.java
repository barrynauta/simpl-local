package eu.simpl.contract.common.security;

import java.util.Optional;

/** Validates a user's bearer token and returns the caller, or empty when the token is not valid. */
public interface TokenAuthenticator {

    Optional<Caller> authenticate(String bearerToken);
}
