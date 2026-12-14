package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Response shapes of the neighbour APIs the service calls (I3, I4, I8, I13, I14). */
public final class NeighbourModels {

    private NeighbourModels() {}

    public record AgentRecord(
            String credentialId, String credentialStatus, String tier2Fqdn, Instant registrationTimestamp) {}

    public record ParticipantRecord(
            UUID id,
            String organization,
            String applicantEmail,
            Boolean isAuthority,
            ParticipantStatus status,
            List<String> participantRoles,
            List<AgentRecord> agents) {}

    public record ParticipantStatusRecord(UUID id, ParticipantStatus status) {}

    public record CredentialRecord(String credentialId, String status) {}

    public record ActiveResourceDescriptionSummary(UUID participantId, int active, Instant countedAt) {}

    public record Tier1UsersResponse(UUID participantId, List<UUID> userIds, String recordedBy) {}

    public record UserRecord(
            UUID id,
            String username,
            String firstName,
            String lastName,
            String email,
            List<String> roles,
            Boolean enabled,
            Boolean federated) {}

    public record ActiveContractSummary(int agreements, int negotiations, Instant countedAt) {}
}
