package eu.simpl.offboarding.domain;

/** The reason of an off-boarding or forced request (V1): 20 to 2000 characters, not only white space. */
public final class ReasonRule {
  public static final int MIN = 20;
  public static final int MAX = 2000;

  private ReasonRule() {}

  /** Returns null when valid, else the occurrence message. */
  public static String violation(String reason) {
    if (reason == null) {
      return "Member 'reason' is required";
    }
    int len = reason.codePointCount(0, reason.length());
    if (len < MIN) {
      return "Member 'reason' must have at least " + MIN + " characters";
    }
    if (len > MAX) {
      return "Member 'reason' must have at most " + MAX + " characters";
    }
    if (reason.codePoints().allMatch(Character::isWhitespace)) {
      return "Member 'reason' must not be only white space";
    }
    return null;
  }
}
