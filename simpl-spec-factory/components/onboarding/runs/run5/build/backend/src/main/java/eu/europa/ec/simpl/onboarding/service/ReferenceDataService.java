package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.persistence.OnboardingStatusEntity;
import eu.europa.ec.simpl.onboarding.persistence.OnboardingStatusRepository;
import eu.europa.ec.simpl.onboarding.persistence.ParticipantTypeEntity;
import eu.europa.ec.simpl.onboarding.persistence.ParticipantTypeRepository;
import eu.europa.ec.simpl.onboarding.web.ApiException;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Participant types (D33) and onboarding statuses with their labels (D28, setLabel built as settled). */
@Service
public class ReferenceDataService {

    private final ParticipantTypeRepository participantTypes;
    private final OnboardingStatusRepository statuses;

    public ReferenceDataService(ParticipantTypeRepository participantTypes, OnboardingStatusRepository statuses) {
        this.participantTypes = participantTypes;
        this.statuses = statuses;
    }

    @Transactional(readOnly = true)
    public List<ParticipantTypeEntity> participantTypes() {
        return participantTypes.findAllByOrderByPositionAsc();
    }

    @Transactional(readOnly = true)
    public List<OnboardingStatusEntity> statuses() {
        return statuses.findAllByOrderByPositionAsc();
    }

    @Transactional
    public void setLabel(UUID id, String label) {
        if (label == null || label.isBlank()) {
            throw ApiException.badRequest("The label is required");
        }
        if (label.length() > 255) {
            throw ApiException.badRequest("The label must be at most 255 characters");
        }
        OnboardingStatusEntity status =
                statuses.findById(id).orElseThrow(() -> ApiException.notFound("Onboarding status not found"));
        status.setLabel(label.trim());
    }
}
