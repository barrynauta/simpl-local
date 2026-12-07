package eu.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import eu.simpl.offboarding.domain.Participant.Agent;
import eu.simpl.offboarding.domain.Types.CredentialStatus;
import eu.simpl.offboarding.domain.Types.ParticipantRole;
import eu.simpl.offboarding.domain.Types.ParticipantStatus;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ParticipantTest {

    private static Participant of(Set<ParticipantRole> roles, List<Agent> agents) {
        return new Participant(UUID.randomUUID(), "Org", "a@b.example", false, ParticipantStatus.ACTIVE, roles, agents);
    }

    @Test
    void defaultsRolesAndAgents() {
        Participant p = of(null, null);
        assertThat(p.roles()).containsExactlyInAnyOrder(ParticipantRole.PROVIDER, ParticipantRole.CONSUMER);
        assertThat(p.agents()).isEmpty();
        assertThat(p.isProvider()).isTrue();
        assertThat(of(Set.of(), List.of()).roles()).hasSize(2);
    }

    @Test
    void consumerOnlyIsNotProvider() {
        assertThat(of(Set.of(ParticipantRole.CONSUMER), List.of()).isProvider()).isFalse();
        assertThat(of(Set.of(ParticipantRole.PROVIDER), List.of()).isProvider()).isTrue();
    }

    @Test
    void copiesAgents() {
        Agent agent = new Agent("a.example", "id", CredentialStatus.VALID);
        assertThat(of(null, List.of(agent)).agents()).containsExactly(agent);
    }
}
