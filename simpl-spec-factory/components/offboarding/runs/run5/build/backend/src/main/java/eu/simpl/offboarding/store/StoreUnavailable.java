package eu.simpl.offboarding.store;

/** The service's own store cannot be used (503 dependencyUnavailable). */
public class StoreUnavailable extends RuntimeException {
  public StoreUnavailable(Throwable cause) {
    super("store unavailable", cause, false, false);
  }
}
