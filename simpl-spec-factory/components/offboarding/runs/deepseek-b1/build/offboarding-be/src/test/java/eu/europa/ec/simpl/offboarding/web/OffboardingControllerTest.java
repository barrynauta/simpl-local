package eu.europa.ec.simpl.offboarding.web;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.offboarding.domain.NotificationState;
import eu.europa.ec.simpl.offboarding.domain.OffboardingResult;
import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.dto.OffboardingResponse;
import eu.europa.ec.simpl.offboarding.dto.ParticipantStateResponse;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import eu.europa.ec.simpl.offboarding.service.OffboardingService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class OffboardingControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");

    @Mock
    private OffboardingService service;

    @Mock
    private Metrics metrics;

    @Mock
    private OperationResolver operations;

    private MockMvc mockMvc;
    private UUID participantId;
    private UUID offboardingId;

    @BeforeEach
    void setUp() {
        GlobalExceptionHandler handler =
                new GlobalExceptionHandler(new Problems(new ObjectMapper()), metrics, operations);
        mockMvc = MockMvcBuilders.standaloneSetup(new OffboardingController(service))
                .setControllerAdvice(handler)
                .build();
        participantId = UUID.randomUUID();
        offboardingId = UUID.randomUUID();
    }

    @Test
    void postOffboardingReturns201WithLocationAndBody() throws Exception {
        OffboardingResponse response = new OffboardingResponse(
                offboardingId,
                new ParticipantStateResponse(participantId, ParticipantStatus.OFFBOARDING),
                "operator-1",
                NOW,
                NOW.plusSeconds(1),
                "A reason long enough for offboarding",
                OffboardingResult.COMPLETED,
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
        when(service.offboard(participantId, "A reason long enough for offboarding"))
                .thenReturn(response);

        mockMvc.perform(post("/v1/participants/" + participantId + "/offboardings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"A reason long enough for offboarding\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                                "Location", "/v1/participants/" + participantId + "/offboardings/" + offboardingId))
                .andExpect(jsonPath("$.id").value(offboardingId.toString()));
    }

    @Test
    void getOffboardingReturns200WithBody() throws Exception {
        OffboardingResponse response = new OffboardingResponse(
                offboardingId,
                new ParticipantStateResponse(participantId, ParticipantStatus.OFFBOARDED),
                "operator-1",
                NOW,
                NOW.plusSeconds(1),
                "A reason long enough for offboarding",
                OffboardingResult.COMPLETED,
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
        when(service.get(participantId, offboardingId)).thenReturn(response);

        mockMvc.perform(get("/v1/participants/" + participantId + "/offboardings/" + offboardingId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(offboardingId.toString()))
                .andExpect(jsonPath("$.participant.id").value(participantId.toString()));
    }

    @Test
    void postOffboardingWithBlankReasonReturns400Problem() throws Exception {
        mockMvc.perform(post("/v1/participants/" + participantId + "/offboardings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value(ProblemType.INVALID_INPUT.urn()));
    }

    @Test
    void postOffboardingWithTooShortReasonReturns400Problem() throws Exception {
        mockMvc.perform(post("/v1/participants/" + participantId + "/offboardings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"short\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.type").value(ProblemType.INVALID_INPUT.urn()));
    }
}
