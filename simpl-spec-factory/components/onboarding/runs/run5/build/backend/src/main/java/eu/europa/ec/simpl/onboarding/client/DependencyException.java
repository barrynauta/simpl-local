package eu.europa.ec.simpl.onboarding.client;

import org.springframework.http.HttpStatus;

/**
 * A called service failed (D17 as settled): 503 when it is unreachable, otherwise the dependency's own status. The
 * message never carries the upstream body (D4).
 */
public class DependencyException extends RuntimeException {

    private final String dependency;
    private final HttpStatus status;

    public DependencyException(String dependency, HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.dependency = dependency;
        this.status = status;
    }

    public static DependencyException unreachable(String dependency, Throwable cause) {
        return new DependencyException(
                dependency, HttpStatus.SERVICE_UNAVAILABLE, dependency + " is not reachable", cause);
    }

    public String getDependency() {
        return dependency;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
