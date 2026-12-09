package eu.simpl.offboarding.web;

/** An answer in the problem format (D4 of the Onboarding API). */
public class ApiException extends RuntimeException {
  public final ProblemType type;
  public final String detail;
  public final String allow;

  public ApiException(ProblemType type, String detail) {
    this(type, detail, null);
  }

  public ApiException(ProblemType type, String detail, String allow) {
    super(type.suffix + ": " + detail, null, false, false);
    this.type = type;
    this.detail = detail;
    this.allow = allow;
  }
}
