package eu.europa.ec.simpl.offboarding.web;

import eu.europa.ec.simpl.offboarding.domain.AttemptRecord;
import eu.europa.ec.simpl.offboarding.domain.CheckOutcome;
import eu.europa.ec.simpl.offboarding.domain.ForcedRequest;
import java.time.Instant;
import java.util.UUID;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** Maps domain records to answer bodies (MapStruct, as the technology stack asks). */
@Mapper(componentModel = "spring")
public interface ApiMapper {

    @Mapping(
            target = "participant",
            expression =
                    "java(new Dtos.ParticipantState(r.participantId().toString(), String.valueOf(r.participantStatus())))")
    @Mapping(target = "disabledAccounts", expression = "java(r.disabledUserIds().size())")
    @Mapping(target = "recovered", expression = "java(r.recovered() ? Boolean.TRUE : null)")
    Dtos.Offboarding toDto(AttemptRecord r);

    Dtos.Check toDto(CheckOutcome c);

    Dtos.ForcedRequestSummary toDto(AttemptRecord.ForcedSummary s);

    Dtos.ForcedOffboardingRequest toDto(ForcedRequest r);

    default String text(Instant instant) {
        return instant == null ? null : instant.toString();
    }

    default String text(UUID id) {
        return id == null ? null : id.toString();
    }
}
