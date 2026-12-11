package eu.simpl.offboarding.clients;

import eu.simpl.offboarding.domain.Enums.CredentialStatus;
import eu.simpl.offboarding.domain.Enums.ParticipantRole;
import eu.simpl.offboarding.domain.Enums.ParticipantStatus;
import eu.simpl.offboarding.support.Json;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/** The participant as the Identity Provider answers it (getParticipant, Tier 1 changes file). */
public record Participant(String id, String organization, String applicantEmail, boolean authority,
    ParticipantStatus status, Set<ParticipantRole> roles, List<Agent> agents) {

  /** One agent: tier2Fqdn and the status of its latest credential (AD-19, m15). */
  public record Agent(String tier2Fqdn, String credentialId, CredentialStatus credentialStatus) {}

  public boolean provider() {
    return roles.contains(ParticipantRole.PROVIDER);
  }

  public boolean hasAddress() {
    return applicantEmail != null && !applicantEmail.isBlank();
  }

  /** Parses the answer; null when it is not a usable participant. */
  public static Participant parse(JsonNode n) {
    if (n == null || !n.isObject() || !n.path("status").isString()) {
      return null;
    }
    ParticipantStatus status;
    try {
      status = ParticipantStatus.valueOf(n.get("status").asString());
    } catch (IllegalArgumentException e) {
      return null;
    }
    Set<ParticipantRole> roles = EnumSet.noneOf(ParticipantRole.class);
    for (JsonNode r : n.path("participantRoles")) {
      if ("PROVIDER".equals(r.asString())) {
        roles.add(ParticipantRole.PROVIDER);
      } else if ("CONSUMER".equals(r.asString())) {
        roles.add(ParticipantRole.CONSUMER);
      }
    }
    if (roles.isEmpty()) {
      roles = EnumSet.allOf(ParticipantRole.class);
    }
    List<Agent> agents = new ArrayList<>();
    for (JsonNode a : n.path("agents")) {
      String fqdn = Json.text(a, "tier2Fqdn");
      CredentialStatus cs = credentialStatus(Json.text(a, "credentialStatus"));
      if (fqdn != null) {
        agents.add(new Agent(fqdn.toLowerCase(Locale.ROOT), Json.text(a, "credentialId"), cs));
      }
    }
    return new Participant(Json.text(n, "id"), Json.text(n, "organization"), Json.text(n, "applicantEmail"),
        n.path("isAuthority").asBoolean(false), status, roles, agents);
  }

  static CredentialStatus credentialStatus(String s) {
    try {
      return s == null ? null : CredentialStatus.valueOf(s);
    } catch (IllegalArgumentException e) {
      return null;
    }
  }
}
