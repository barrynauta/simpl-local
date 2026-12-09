package eu.simpl.onboarding.client;

import eu.simpl.onboarding.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

/** Maps a failed call to another component onto the answer of D17: 503 when unreachable, its status otherwise. */
public final class DependencyException {

    private DependencyException() {
    }

    public static ApiException of(String component, RuntimeException e) {
        if (e instanceof RestClientResponseException r) {
            HttpStatus status = HttpStatus.resolve(r.getStatusCode().value());
            if (status == null || status.is2xxSuccessful() || status.is3xxRedirection()) {
                status = HttpStatus.BAD_GATEWAY;
            }
            return new ApiException(status, "The " + component + " answered with status " + r.getStatusCode().value());
        }
        if (e instanceof ResourceAccessException) {
            return ApiException.unavailable("The " + component + " is not available");
        }
        return new ApiException(HttpStatus.BAD_GATEWAY, "The " + component + " answered with an unexpected response");
    }
}
