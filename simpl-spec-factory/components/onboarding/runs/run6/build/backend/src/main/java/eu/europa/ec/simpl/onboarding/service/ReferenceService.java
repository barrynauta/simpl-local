package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.EidasAttributeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.MimeTypeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.MimeTypePageDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.PageMetadata;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.ParticipantTypeDto;
import eu.europa.ec.simpl.onboarding.api.dto.Dtos.StatusDto;
import eu.europa.ec.simpl.onboarding.api.dto.Requests.MimeTypeBody;
import eu.europa.ec.simpl.onboarding.config.OnboardingProperties;
import eu.europa.ec.simpl.onboarding.domain.MimeTypeEntity;
import eu.europa.ec.simpl.onboarding.domain.StatusEntity;
import eu.europa.ec.simpl.onboarding.error.ApiException;
import eu.europa.ec.simpl.onboarding.error.Messages;
import eu.europa.ec.simpl.onboarding.error.ProblemType;
import eu.europa.ec.simpl.onboarding.repo.MimeTypeRepository;
import eu.europa.ec.simpl.onboarding.repo.StatusRepository;
import eu.europa.ec.simpl.onboarding.repo.TemplateRepository;
import eu.europa.ec.simpl.onboarding.util.Check;
import eu.europa.ec.simpl.onboarding.util.MimeCheck;
import eu.europa.ec.simpl.onboarding.util.Paging;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Participant types, statuses (D28), MIME types (D11, D63) and the eIDAS catalogue (D24). */
@Service
public class ReferenceService {

    private static final Map<String, String> MIME_SORT =
            Map.of("id", "id", "value", "value", "description", "description");

    private final ParticipantTypes participantTypes;
    private final StatusRepository statuses;
    private final MimeTypeRepository mimeTypes;
    private final TemplateRepository templates;
    private final MimeCheck mimeCheck;
    private final EidasCatalogue eidas;
    private final Mapper mapper;
    private final OnboardingProperties props;

    public ReferenceService(
            ParticipantTypes participantTypes,
            StatusRepository statuses,
            MimeTypeRepository mimeTypes,
            TemplateRepository templates,
            MimeCheck mimeCheck,
            EidasCatalogue eidas,
            Mapper mapper,
            OnboardingProperties props) {
        this.participantTypes = participantTypes;
        this.statuses = statuses;
        this.mimeTypes = mimeTypes;
        this.templates = templates;
        this.mimeCheck = mimeCheck;
        this.eidas = eidas;
        this.mapper = mapper;
        this.props = props;
    }

    @Transactional(readOnly = true)
    public List<ParticipantTypeDto> participantTypes() {
        return participantTypes.all().stream()
                .map(p -> new ParticipantTypeDto(p.id, p.label, p.value))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StatusDto> statuses() {
        return statuses.findAll().stream()
                .sorted(Comparator.comparing(s -> s.value.ordinal()))
                .map(mapper::status)
                .toList();
    }

    @Transactional
    public void setLabel(UUID id, String label) {
        String l = Check.text(label, "label", 255);
        StatusEntity s = statuses.findById(id).orElseThrow(() -> ApiException.notFound("Onboarding status"));
        s.label = l;
    }

    // ---------- MIME types ----------

    @Transactional(readOnly = true)
    public MimeTypePageDto mimeTypes(Integer page, Integer size, String[] sort) {
        var pr = Paging.of(page, size, sort, MIME_SORT, Sort.by("id"), props.maxPageSize());
        Page<MimeTypeEntity> p = mimeTypes.findAll(pr);
        return new MimeTypePageDto(
                p.getContent().stream().map(mapper::mime).toList(),
                new PageMetadata(pr.getPageSize(), pr.getPageNumber(), p.getTotalElements(), p.getTotalPages()));
    }

    @Transactional(readOnly = true)
    public MimeTypeDto mimeType(UUID id) {
        return mimeTypes.findById(id).map(mapper::mime).orElseThrow(() -> ApiException.notFound("Mime type"));
    }

    @Transactional
    public MimeTypeDto createMimeType(MimeTypeBody body) {
        Check.present(body, "body");
        String value = Check.text(body.value(), "value", 255).trim();
        String description = Check.text(body.description(), "description", 255);
        if (!mimeCheck.isSupported(value)) {
            throw new ApiException(
                    ProblemType.MIME_TYPE_NOT_SUPPORTED, Messages.MIME_NOT_SUPPORTED, Messages.MIME_NOT_SUPPORTED);
        }
        if (mimeTypes.existsByValue(value)) {
            throw ApiException.conflict("A mime type with this value already exists");
        }
        MimeTypeEntity m = new MimeTypeEntity();
        m.id = UUID.randomUUID();
        m.value = value;
        m.description = description;
        mimeTypes.save(m);
        return mapper.mime(m);
    }

    @Transactional
    public MimeTypeDto updateMimeType(UUID id, MimeTypeBody body) {
        Check.present(body, "body");
        // CORRECTIONS.md: PUT replaces the whole resource, so an absent value is refused (400).
        String value = Check.text(body.value(), "value", 255).trim();
        String description = body.description() == null ? null : Check.text(body.description(), "description", 255);
        MimeTypeEntity m = mimeTypes.findById(id).orElseThrow(() -> ApiException.notFound("Mime type"));
        if (!value.equals(m.value)) {
            if (!mimeCheck.isSupported(value)) {
                throw new ApiException(
                        ProblemType.MIME_TYPE_NOT_SUPPORTED, Messages.MIME_NOT_SUPPORTED, Messages.MIME_NOT_SUPPORTED);
            }
            if (mimeTypes.existsByValueAndIdNot(value, id)) {
                throw ApiException.conflict("A mime type with this value already exists");
            }
            m.value = value;
        }
        if (description != null) {
            m.description = description;
        }
        return mapper.mime(m);
    }

    @Transactional
    public void deleteMimeType(UUID id) {
        MimeTypeEntity m = mimeTypes.findById(id).orElseThrow(() -> ApiException.notFound("Mime type"));
        if (templates.mimeTypeUsed(id)) {
            throw ApiException.conflict("The mime type is used by a document template");
        }
        mimeTypes.delete(m);
    }

    public List<String> supportedMimeTypes(String search) {
        return mimeCheck.supported(search);
    }

    // ---------- eIDAS ----------

    public List<EidasAttributeDto> eidasAttributes() {
        if (!props.eidasEnabled()) {
            throw ApiException.forbidden(Messages.EIDAS_DISABLED);
        }
        return eidas.all();
    }
}
