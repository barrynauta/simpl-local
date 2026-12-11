package eu.europa.ec.simpl.onboarding.client;

import eu.europa.ec.simpl.onboarding.error.ApiException;
import eu.europa.ec.simpl.onboarding.error.ProblemType;

/** A failed call to a dependency: 503 when it is unreachable, otherwise its own status (D17). */
public class DependencyException extends ApiException {

    public DependencyException(String dependency, int status) {
        super(
                ProblemType.forStatus(status),
                status,
                ProblemType.forStatus(status).defaultTitle(),
                dependency + " answered with status " + status);
    }

    public DependencyException(String dependency) {
        super(ProblemType.SERVICE_UNAVAILABLE, 503, "Service Unavailable", dependency + " is not available");
    }
}
