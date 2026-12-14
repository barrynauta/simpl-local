package eu.europa.ec.simpl.offboarding.dto;

import eu.europa.ec.simpl.offboarding.domain.ParticipantStatus;
import java.util.UUID;

/** The participant and its status when the attempt ended. */
public record ParticipantStateResponse(UUID id, ParticipantStatus status) {}
