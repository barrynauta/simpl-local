package eu.simpl.offboarding.web;

import java.util.List;
import java.util.Map;

/** The paths and methods of offboarding-v1.yaml under /v1 (D142, D153). */
public final class Routes {
  /** A matched path with its raw path parameters. */
  public record Match(String allow, Map<String, String> operations, List<String> params) {
    public String operation(String method) {
      return operations.get(method);
    }
  }

  private Routes() {}

  public static Match match(String path) {
    if (path == null || !path.startsWith("/v1/participants/")) {
      return null;
    }
    String[] s = path.substring("/v1/participants/".length()).split("/", -1);
    for (String seg : s) {
      if (seg.isEmpty()) {
        return null;
      }
    }
    if (s.length == 2 && s[1].equals("offboardings")) {
      return new Match("POST", Map.of("POST", "offboardParticipant"), List.of(s[0]));
    }
    if (s.length == 3 && s[1].equals("offboardings")) {
      return new Match("GET", Map.of("GET", "getOffboarding"), List.of(s[0], s[2]));
    }
    if (s.length == 2 && s[1].equals("forcedOffboardingRequests")) {
      return new Match("GET, POST", Map.of("GET", "listForcedOffboardingRequests",
          "POST", "createForcedOffboardingRequest"), List.of(s[0]));
    }
    if (s.length == 4 && s[1].equals("forcedOffboardingRequests") && s[3].equals("confirmation")) {
      return new Match("POST", Map.of("POST", "confirmForcedOffboardingRequest"), List.of(s[0], s[2]));
    }
    if (s.length == 4 && s[1].equals("forcedOffboardingRequests") && s[3].equals("cancellation")) {
      return new Match("POST", Map.of("POST", "cancelForcedOffboardingRequest"), List.of(s[0], s[2]));
    }
    return null;
  }

  public static boolean hasBody(String operation) {
    return "offboardParticipant".equals(operation) || "createForcedOffboardingRequest".equals(operation);
  }
}
