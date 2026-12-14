package eu.europa.ec.simpl.offboarding.store;

import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.TransactionException;

/** Maps every way the store can fail to one exception (REG-006): data access and transaction errors alike. */
final class StoreGuard {

    private StoreGuard() {}

    static <T> T call(String what, Supplier<T> action) {
        try {
            return action.get();
        } catch (DuplicateKeyException e) {
            throw e;
        } catch (DataAccessException | TransactionException e) {
            throw new StoreUnavailableException("Store unavailable while " + what, e);
        }
    }

    static void run(String what, Runnable action) {
        call(what, () -> {
            action.run();
            return null;
        });
    }
}
