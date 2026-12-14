package eu.europa.ec.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequestState;
import eu.europa.ec.simpl.offboarding.domain.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.dto.ForcedOffboardingRequestListResponse;
import eu.europa.ec.simpl.offboarding.dto.ForcedOffboardingRequestResponse;
import eu.europa.ec.simpl.offboarding.dto.OffboardingResponse;
import eu.europa.ec.simpl.offboarding.dto.ParticipantStateResponse;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import eu.europa.ec.simpl.offboarding.service.ForcedRequestService;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class ForcedOffboardingControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");

    @Mock
    private ForcedRequestService service;

    @Mock
    private Metrics metrics;

    @Mock
    private OperationResolver operations;

    private MockMvc mockMvc;
    private UUID participantId;
    private UUID requestId;
    private UUID offboardingId;

    @BeforeEach
    void setUp() {
        GlobalExceptionHandler handler =
                new GlobalExceptionHandler(new Problems(new ObjectMapper()), metrics, operations);
        mockMvc = MockMvcBuilders.standaloneSetup(new ForcedOffboardingController(service))
                .setControllerAdvice(handler)
                .build();
        participantId = UUID.randomUUID();
        requestId = UUID.randomUUID();
        offboardingId = UUID.randomUUID();
    }

    @Test
    void postCreateReturns201WithLocationAndBody() throws Exception {
        ForcedOffboardingRequestResponse response = new ForcedOffboardingRequestResponse(
                requestId,
                participantId,
                ForcedRequestState.PENDING,
                "A reason long enough for a forced offboarding",
                null,
                "requester",
                NOW,
                NOW.plusSeconds(259200),
                null,
                null,
                null);
        when(service.create(participantId, "A reason long enough for a forced offboarding"))
                .thenReturn(response);

        mockMvc.perform(post("/v1/participants/" + participantId + "/forcedOffboardingRequests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"A reason long enough for a forced offboarding\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                                "Location",
                                "/v1/participants/" + participantId + "/forcedOffboardingRequests/" + requestId))
                .andExpect(jsonPath("$.id").value(requestId.toString()));
    }

    @Test
    void getListReturns200WithItems() throws Exception {
        ForcedOffboardingRequestResponse item = new ForcedOffboardingRequestResponse(
                requestId,
                participantId,
                ForcedRequestState.PENDING,
                "A reason long enough for a forced offboarding",
                null,
                "requester",
                NOW,
                NOW.plusSeconds(259200),
                null,
                null,
                null);
        when(service.list(eq(participantId), any()))
                .thenReturn(new ForcedOffboardingRequestListResponse(List.of(item)));

        mockMvc.perform(get("/v1/participants/" + participantId + "/forcedOffboardingRequests"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].id").value(requestId.toString()));
    }

    @Test
    void getListMapsStatesFilter() throws Exception {
        when(service.list(eq(participantId), any())).thenReturn(new ForcedOffboardingRequestListResponse(List.of()));

        mockMvc.perform(get("/v1/participants/" + participantId + "/forcedOffboardingRequests")
                        .param("states", "PENDING", "CANCELLED"))
                .andExpect(status().isOk());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Set<ForcedRequestState>> captor = ArgumentCaptor.forClass(Set.class);
        verify(service).list(eq(participantId), captor.capture());
        assertThat(captor.getValue())
                .containsExactlyInAnyOrder(ForcedRequestState.PENDING, ForcedRequestState.CANCELLED);
    }

    @Test
    void postConfirmationReturns201WithOffboardingLocation() throws Exception {
        OffboardingResponse response = new OffboardingResponse(
                offboardingId,
                new ParticipantStateResponse(participantId, ParticipantStatus.OFFBOARDED),
                "confirmer",
                NOW,
                NOW.plusSeconds(1),
                "A reason long enough for a forced offboarding",
                OffboardingResult.FORCED,
                List.of(),
                0,
                0,
                0,
                List.of(),
                0,
                NotificationState.NO_ADDRESS,
                null,
                null,
                null);
        when(service.confirm(participantId, requestId)).thenReturn(response);

        mockMvc.perform(post("/v1/participants/"
                        + participantId
                        + "/forcedOffboardingRequests/"
                        + requestId
                        + "/confirmation"))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                                "Location", "/v1/participants/" + participantId + "/offboardings/" + offboardingId))
                .andExpect(jsonPath("$.id").value(offboardingId.toString()));
    }

    @Test
    void postCancellationReturns200WithBody() throws Exception {
        ForcedOffboardingRequestResponse response = new ForcedOffboardingRequestResponse(
                requestId,
                participantId,
                ForcedRequestState.CANCELLED,
                "A reason long enough for a forced offboarding",
                null,
                "requester",
                NOW,
                NOW.plusSeconds(259200),
                null,
                null,
                "canceller");
        when(service.cancel(participantId, requestId)).thenReturn(response);

        mockMvc.perform(post("/v1/participants/"
                        + participantId
                        + "/forcedOffboardingRequests/"
                        + requestId
                        + "/cancellation"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(requestId.toString()))
                .andExpect(jsonPath("$.state").value("CANCELLED"));
    }
}
