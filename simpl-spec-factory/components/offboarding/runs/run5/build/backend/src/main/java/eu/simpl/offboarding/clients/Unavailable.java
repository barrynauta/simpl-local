package eu.simpl.offboarding.clients;

/** A neighbour could not be reached or did not answer usefully after the retries (D133). */
public class Unavailable extends RuntimeException {
  public Unavailable(String message) {
    super(message, null, false, false);
  }
}
