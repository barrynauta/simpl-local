package eu.simpl.offboarding.web;

import org.springframework.dao.DataAccessException;

import java.util.function.Supplier;

/** Store reads of the web layer: an unreachable store answers 503 (OFFB-11/AC10). */
final class OffboardingServiceAccess {
    private OffboardingServiceAccess() {
    }

    static <T> T db(Supplier<T> call) {
        try {
            return call.get();
        } catch (DataAccessException e) {
            throw ApiException.unavailable("The store of the Offboarding service is unavailable");
        }
    }
}
