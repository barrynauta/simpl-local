package eu.europa.ec.simpl.offboarding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.europa.ec.simpl.offboarding.client.AgentClient;
import eu.europa.ec.simpl.offboarding.client.CatalogueClient;
import eu.europa.ec.simpl.offboarding.client.IdentityProviderClient;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ActiveContractSummary;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ActiveResourceDescriptionSummary;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.AgentRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.CredentialRecord;
import eu.europa.ec.simpl.offboarding.client.NeighbourModels.ParticipantRecord;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.domain.Check;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.CheckResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.exception.NeighbourCallException;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CheckServiceTest {

    private static final UUID PARTICIPANT_ID = UUID.randomUUID();
    private static final Instant DEADLINE = Instant.now().plusSeconds(30);

    @Mock
    private AgentClient agentClient;

    @Mock
    private CatalogueClient catalogueClient;

    @Mock
    private IdentityProviderClient idp;

    private final OffboardingProperties props = new OffboardingProperties();
    private final ExecutorService executor = Executors.newFixedThreadPool(8);
    private final RequestContext ctx = new RequestContext();

    private CheckService service() {
        return new CheckService(agentClient, catalogueClient, idp, props, executor, ctx);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    private static ParticipantRecord participant(List<AgentRecord> agents) {
        return new ParticipantRecord(
                PARTICIPANT_ID, "Org", "a@example.com", false, ParticipantStatus.ACTIVE, List.of("PROVIDER"), agents);
    }

    @Test
    void holdsCredential_whenAgentsPresent_returnsTrue() {
        ParticipantRecord participant = participant(List.of(new AgentRecord("c1", "VALID", "host", Instant.now())));

        assertThat(service().holdsCredential(participant)).isTrue();
        verifyNoInteractions(idp);
    }

    @Test
    void holdsCredential_whenNoAgentsAndAllListsEmpty_returnsFalse() {
        ParticipantRecord participant = participant(List.of());
        when(idp.listCredentials(eq(PARTICIPANT_ID), anyString(), eq(0), eq(100)))
                .thenReturn(List.of());

        assertThat(service().holdsCredential(participant)).isFalse();
    }

    @Test
    void holdsCredential_whenNoAgentsButACredentialExists_returnsTrue() {
        ParticipantRecord participant = participant(List.of());
        when(idp.listCredentials(eq(PARTICIPANT_ID), eq("VALID"), eq(0), eq(100)))
                .thenReturn(List.of(new CredentialRecord("c1", "VALID")));

        assertThat(service().holdsCredential(participant)).isTrue();
    }

    @Test
    void holdsCredential_whenCredentialReadFails_returnsTrue() {
        ParticipantRecord participant = participant(List.of());
        when(idp.listCredentials(eq(PARTICIPANT_ID), anyString(), eq(0), eq(100)))
                .thenThrow(new NeighbourCallException(503, "down", new RuntimeException()));

        assertThat(service().holdsCredential(participant)).isTrue();
    }

    @Test
    void runContractCheck_withoutCredential_returnsNotApplicable() {
        CheckResult result = service().runContractCheck(participant(List.of()), false, DEADLINE);

        assertThat(result).isEqualTo(new CheckResult(Check.ACTIVE_CONTRACTS, CheckOutcome.NOT_APPLICABLE, null));
    }

    @Test
    void runContractCheck_withNoValidAgents_returnsNotPossible() {
        ParticipantRecord participant = participant(List.of(new AgentRecord("c1", "REVOKED", "host", Instant.now())));

        CheckResult result = service().runContractCheck(participant, true, DEADLINE);

        assertThat(result.check()).isEqualTo(Check.ACTIVE_CONTRACTS);
        assertThat(result.outcome()).isEqualTo(CheckOutcome.NOT_POSSIBLE);
        assertThat(result.activeCount()).isNull();
    }

    @Test
    void runContractCheck_withTooManyAgents_returnsNotPossible() {
        props.setMaxAgentsPerAttempt(1);
        ParticipantRecord participant = participant(List.of(
                new AgentRecord("c1", "VALID", "host1", Instant.now()),
                new AgentRecord("c2", "VALID", "host2", Instant.now())));
        when(agentClient.getActiveContractSummary(anyString(), any())).thenReturn(null);

        CheckResult result = service().runContractCheck(participant, true, DEADLINE);

        assertThat(result.outcome()).isEqualTo(CheckOutcome.NOT_POSSIBLE);
    }

    @Test
    void runContractCheck_withActiveContracts_returnsFailedWithCount() {
        ParticipantRecord participant = participant(List.of(new AgentRecord("c1", "VALID", "host1", Instant.now())));
        when(agentClient.getActiveContractSummary(eq("host1"), any()))
                .thenReturn(new ActiveContractSummary(1, 2, Instant.now()));

        CheckResult result = service().runContractCheck(participant, true, DEADLINE);

        assertThat(result.outcome()).isEqualTo(CheckOutcome.FAILED);
        assertThat(result.activeCount()).isEqualTo(3);
    }

    @Test
    void runContractCheck_withNoActiveContracts_returnsPassed() {
        ParticipantRecord participant = participant(List.of(new AgentRecord("c1", "VALID", "host1", Instant.now())));
        when(agentClient.getActiveContractSummary(eq("host1"), any()))
                .thenReturn(new ActiveContractSummary(0, 0, Instant.now()));

        CheckResult result = service().runContractCheck(participant, true, DEADLINE);

        assertThat(result.outcome()).isEqualTo(CheckOutcome.PASSED);
        assertThat(result.activeCount()).isNull();
    }

    @Test
    void runResourceDescriptionCheck_consumerOnly_returnsNotApplicable() {
        ParticipantRecord consumer = new ParticipantRecord(
                PARTICIPANT_ID,
                "Org",
                "a@example.com",
                false,
                ParticipantStatus.ACTIVE,
                List.of("CONSUMER"),
                List.of());

        CheckResult result = service().runResourceDescriptionCheck(consumer, true);

        assertThat(result)
                .isEqualTo(new CheckResult(Check.ACTIVE_RESOURCE_DESCRIPTIONS, CheckOutcome.NOT_APPLICABLE, null));
    }

    @Test
    void runResourceDescriptionCheck_withoutCredential_returnsNotApplicable() {
        CheckResult result = service().runResourceDescriptionCheck(participant(List.of()), false);

        assertThat(result)
                .isEqualTo(new CheckResult(Check.ACTIVE_RESOURCE_DESCRIPTIONS, CheckOutcome.NOT_APPLICABLE, null));
    }

    @Test
    void runResourceDescriptionCheck_noActive_returnsPassed() {
        when(catalogueClient.getActiveResourceDescriptionSummary(PARTICIPANT_ID))
                .thenReturn(new ActiveResourceDescriptionSummary(PARTICIPANT_ID, 0, Instant.now()));

        CheckResult result = service().runResourceDescriptionCheck(participant(List.of()), true);

        assertThat(result.outcome()).isEqualTo(CheckOutcome.PASSED);
        assertThat(result.activeCount()).isNull();
    }

    @Test
    void runResourceDescriptionCheck_active_returnsFailedWithCount() {
        when(catalogueClient.getActiveResourceDescriptionSummary(PARTICIPANT_ID))
                .thenReturn(new ActiveResourceDescriptionSummary(PARTICIPANT_ID, 5, Instant.now()));

        CheckResult result = service().runResourceDescriptionCheck(participant(List.of()), true);

        assertThat(result.outcome()).isEqualTo(CheckOutcome.FAILED);
        assertThat(result.activeCount()).isEqualTo(5);
    }

    @Test
    void runResourceDescriptionCheck_neighbourFails_returnsNotPossible() {
        when(catalogueClient.getActiveResourceDescriptionSummary(PARTICIPANT_ID))
                .thenThrow(new NeighbourCallException(503, "down", new RuntimeException()));

        CheckResult result = service().runResourceDescriptionCheck(participant(List.of()), true);

        assertThat(result.outcome()).isEqualTo(CheckOutcome.NOT_POSSIBLE);
    }

    @Test
    void runAll_returnsContractThenResourceChecks() {
        ParticipantRecord participant = participant(List.of(new AgentRecord("c1", "VALID", "host1", Instant.now())));
        when(agentClient.getActiveContractSummary(eq("host1"), any()))
                .thenReturn(new ActiveContractSummary(0, 0, Instant.now()));
        when(catalogueClient.getActiveResourceDescriptionSummary(PARTICIPANT_ID))
                .thenReturn(new ActiveResourceDescriptionSummary(PARTICIPANT_ID, 0, Instant.now()));

        List<CheckResult> results = service().runAll(participant, DEADLINE);

        assertThat(results).hasSize(2);
        assertThat(results.get(0).check()).isEqualTo(Check.ACTIVE_CONTRACTS);
        assertThat(results.get(0).outcome()).isEqualTo(CheckOutcome.PASSED);
        assertThat(results.get(1).check()).isEqualTo(Check.ACTIVE_RESOURCE_DESCRIPTIONS);
        assertThat(results.get(1).outcome()).isEqualTo(CheckOutcome.PASSED);
    }
}
