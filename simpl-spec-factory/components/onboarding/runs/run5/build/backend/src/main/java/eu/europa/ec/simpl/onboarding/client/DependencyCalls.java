package eu.europa.ec.simpl.onboarding.client;

import java.util.function.Supplier;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Translates client failures into {@link DependencyException} (D17 as settled). */
final class DependencyCalls {

    private DependencyCalls() {}

    static <T> T call(String dependency, Supplier<T> call) {
        try {
            return call.get();
        } catch (DependencyException e) {
            throw e;
        } catch (RestClientResponseException e) {
            HttpStatus status = HttpStatus.resolve(e.getStatusCode().value());
            if (status == null || !status.isError()) {
                status = HttpStatus.BAD_GATEWAY;
            }
            throw new DependencyException(
                    dependency,
                    status,
                    dependency + " answered " + e.getStatusCode().value(),
                    e);
        } catch (ResourceAccessException e) {
            throw DependencyException.unreachable(dependency, e);
        } catch (RestClientException e) {
            throw new DependencyException(
                    dependency, HttpStatus.BAD_GATEWAY, dependency + " gave an invalid answer", e);
        }
    }

    static void run(String dependency, Runnable call) {
        call(dependency, () -> {
            call.run();
            return null;
        });
    }
}
