package eu.simpl.onboarding.template;

import eu.simpl.onboarding.api.Dtos.DocumentTemplateDto;
import eu.simpl.onboarding.api.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.api.Dtos.MimeTypeDto;
import eu.simpl.onboarding.api.Dtos.RuleDto;
import eu.simpl.onboarding.api.Dtos.TemplateDto;
import eu.simpl.onboarding.domain.RuleDefinition;
import eu.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.simpl.onboarding.persistence.MimeTypeEntity;
import eu.simpl.onboarding.persistence.TemplateEntity;
import eu.simpl.onboarding.reference.EidasCatalogue;
import eu.simpl.onboarding.request.RequestMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Maps templates, document templates, rules and mime types to their published representations. */
@Component
public class TemplateMapper {

    private final EidasCatalogue catalogue;

    public TemplateMapper(EidasCatalogue catalogue) {
        this.catalogue = catalogue;
    }

    public static MimeTypeDto mimeType(MimeTypeEntity m) {
        return new MimeTypeDto(m.getId(), m.getValue(), m.getDescription());
    }

    public static DocumentTemplateDto documentTemplate(DocumentTemplateEntity d) {
        return new DocumentTemplateDto(
                d.getId(),
                d.getName(),
                d.getDescription(),
                d.isMandatory(),
                mimeType(d.getMimeType()),
                d.getType().name(),
                d.getCreatedAt(),
                d.getUpdatedAt());
    }

    public TemplateDto template(TemplateEntity t) {
        return new TemplateDto(
                t.getId(),
                RequestMapper.participantType(t.getParticipantType()),
                t.getDescription(),
                t.getCreatedAt(),
                t.getUpdatedAt(),
                t.getDocumentTemplates().stream()
                        .map(TemplateMapper::documentTemplate)
                        .toList(),
                t.getIdentityAttributes().stream()
                        .map(IdentityAttributeDto::new)
                        .toList(),
                t.getExpirationTimeframe(),
                t.getExpirationUnit().name(),
                t.getApplicationInstructions());
    }

    /**
     * Maps a stored rule definition.
     *
     * @param r the definition
     * @param slots the document templates of the template, by id
     * @param used whether a request holds a snapshot of the rule (top level only)
     * @return the representation
     */
    public RuleDto rule(RuleDefinition r, Map<UUID, DocumentTemplateEntity> slots, Boolean used) {
        DocumentTemplateEntity slot = r.documentTemplateId() == null ? null : slots.get(r.documentTemplateId());
        DocumentTemplateDto slotDto = slot == null
                ? (r.documentTemplateId() == null
                        ? null
                        : new DocumentTemplateDto(r.documentTemplateId(), null, null, null, null, null, null, null))
                : documentTemplate(slot);
        List<RuleDto> children = r.rules() == null
                ? null
                : r.rules().stream().map(c -> rule(c, slots, null)).toList();
        return new RuleDto(
                r.id(),
                r.ruleType().name(),
                r.name(),
                r.description(),
                r.validSince(),
                r.validTo(),
                r.active(),
                slotDto,
                r.forApproval(),
                r.required(),
                used,
                r.validationUri(),
                children,
                r.strategy() == null ? null : r.strategy().name(),
                r.eidasPersonType() == null ? null : r.eidasPersonType().name(),
                r.eidasAttributeId() == null
                        ? null
                        : catalogue.byId(r.eidasAttributeId()).orElse(null),
                r.eidasAttributeCondition() == null
                        ? null
                        : r.eidasAttributeCondition().name(),
                r.eidasAttributeValue(),
                r.creationTimestamp(),
                r.updateTimestamp());
    }
}
