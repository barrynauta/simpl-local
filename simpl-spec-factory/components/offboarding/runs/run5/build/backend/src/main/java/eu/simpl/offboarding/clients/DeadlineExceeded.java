package eu.simpl.offboarding.clients;

/** The call deadline of the attempt has passed (M6, AD-16). */
public class DeadlineExceeded extends Unavailable {
  public DeadlineExceeded() {
    super("deadline reached");
  }
}
