package eu.simpl.onboarding.service;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.DocumentTemplateRepository;
import eu.simpl.onboarding.domain.MimeType;
import eu.simpl.onboarding.domain.MimeTypeRepository;
import eu.simpl.onboarding.domain.ParticipantTypeRepository;
import eu.simpl.onboarding.domain.RequestDocumentRepository;
import eu.simpl.onboarding.domain.StatusLabel;
import eu.simpl.onboarding.domain.StatusLabelRepository;
import eu.simpl.onboarding.error.ApiException;
import eu.simpl.onboarding.web.Dtos.EidasAttributeDto;
import eu.simpl.onboarding.web.Dtos.MimeTypeDto;
import eu.simpl.onboarding.web.Dtos.MimeTypeInput;
import eu.simpl.onboarding.web.Dtos.MimeTypePage;
import eu.simpl.onboarding.web.Dtos.PageMeta;
import eu.simpl.onboarding.web.Dtos.ParticipantTypeDto;
import eu.simpl.onboarding.web.Dtos.StatusDto;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Participant types, status labels, MIME types and the eIDAS attribute catalogue. */
@Service
public class ReferenceService {

    public static final int MAX_PAGE_SIZE = 100;
    /** Largest row offset a page may start at; beyond it the page is empty. */
    public static final long MAX_OFFSET = 1_000_000_000L;
    private static final String EIDAS_DISABLED = "eIDAS Login feature disabled";

    private final ParticipantTypeRepository participantTypes;
    private final StatusLabelRepository statuses;
    private final MimeTypeRepository mimeTypes;
    private final DocumentTemplateRepository documentTemplates;
    private final RequestDocumentRepository requestDocuments;
    private final Mapper mapper;
    private final OnboardingProperties props;

    public ReferenceService(ParticipantTypeRepository participantTypes, StatusLabelRepository statuses,
                            MimeTypeRepository mimeTypes, DocumentTemplateRepository documentTemplates,
                            RequestDocumentRepository requestDocuments, Mapper mapper, OnboardingProperties props) {
        this.participantTypes = participantTypes;
        this.statuses = statuses;
        this.mimeTypes = mimeTypes;
        this.documentTemplates = documentTemplates;
        this.requestDocuments = requestDocuments;
        this.mapper = mapper;
        this.props = props;
    }

    public void requireEidasEnabled() {
        if (!props.eidasEnabled()) {
            throw ApiException.forbidden(EIDAS_DISABLED);
        }
    }

    @Transactional(readOnly = true)
    public List<ParticipantTypeDto> participantTypes() {
        return participantTypes.findAll().stream().sorted(Comparator.comparing(p -> p.id))
                .map(mapper::participantType).toList();
    }

    @Transactional(readOnly = true)
    public List<StatusDto> statuses() {
        return statuses.findAll().stream().sorted(Comparator.comparing(s -> s.value.ordinal()))
                .map(mapper::status).toList();
    }

    @Transactional
    public void setLabel(UUID statusId, String label) {
        String value = Checks.text(label, "label", 255);
        StatusLabel s = statuses.findById(statusId)
                .orElseThrow(() -> ApiException.notFound("Onboarding status not found"));
        s.label = value;
    }

    // ---------- MIME types ----------

    @Transactional(readOnly = true)
    public MimeTypePage mimeTypes(Integer page, Integer size, List<String> sort) {
        Checks.pageArgs(page, size);
        int p = page == null ? 0 : page;
        int s = Math.min(size == null ? 10 : size, MAX_PAGE_SIZE);
        Sort order = sort(sort, List.of("id", "value", "description", "createdAt", "updatedAt"));
        if ((long) p * s > MAX_OFFSET) {
            // D64: a page past the last one is an empty page, also for offsets no database can skip to.
            long total = mimeTypes.count();
            return new MimeTypePage(List.of(), new PageMeta(s, p, total, (total + s - 1) / s));
        }
        Page<MimeType> result = mimeTypes.findAll(PageRequest.of(p, s, order));
        return new MimeTypePage(result.getContent().stream().map(mapper::mimeType).toList(),
                new PageMeta(s, p, result.getTotalElements(), result.getTotalPages()));
    }

    @Transactional(readOnly = true)
    public MimeTypeDto mimeType(UUID id) {
        return mapper.mimeType(find(id));
    }

    @Transactional
    public MimeTypeDto createMimeType(MimeTypeInput in) {
        if (in == null) {
            throw ApiException.badRequest("The request body is required");
        }
        String value = Checks.text(in.value(), "value", 255);
        String description = Checks.text(in.description(), "description", 255);
        if (!ContentTypes.isSupported(value)) {
            throw new ApiException(org.springframework.http.HttpStatus.UNPROCESSABLE_CONTENT,
                    "The MIME type " + value + " is not supported");
        }
        if (mimeTypes.findByValue(value).isPresent()) {
            throw ApiException.conflict("A MIME type with value " + value + " already exists");
        }
        MimeType m = new MimeType();
        m.id = UUID.randomUUID();
        m.value = value;
        m.description = description;
        m.createdAt = Instant.now();
        m.updatedAt = m.createdAt;
        return mapper.mimeType(mimeTypes.save(m));
    }

    @Transactional
    public MimeTypeDto updateMimeType(UUID id, MimeTypeInput in) {
        if (in == null) {
            throw ApiException.badRequest("The request body is required");
        }
        MimeType m = find(id);
        if (in.value() != null) {
            String value = Checks.text(in.value(), "value", 255);
            if (!ContentTypes.isSupported(value)) {
                throw ApiException.badRequest("The MIME type " + value + " is not supported");
            }
            mimeTypes.findByValue(value).filter(o -> !o.id.equals(id)).ifPresent(o -> {
                throw ApiException.conflict("A MIME type with value " + value + " already exists");
            });
            m.value = value;
        }
        if (in.description() != null) {
            m.description = Checks.text(in.description(), "description", 255);
        }
        if (in.value() == null && in.description() == null) {
            throw ApiException.badRequest("The field value is required");
        }
        m.updatedAt = Instant.now();
        return mapper.mimeType(m);
    }

    @Transactional
    public void deleteMimeType(UUID id) {
        MimeType m = find(id);
        if (documentTemplates.existsByMimeTypeId(id) || requestDocuments.existsByMimeTypeId(id)) {
            throw ApiException.conflict("The MIME type is in use and cannot be deleted");
        }
        mimeTypes.delete(m);
    }

    public List<String> supportedMimeTypes(String search) {
        return ContentTypes.supported(search);
    }

    private MimeType find(UUID id) {
        return mimeTypes.findById(id).orElseThrow(() -> ApiException.notFound("MIME type not found"));
    }

    // ---------- eIDAS ----------

    public List<EidasAttributeDto> eidasAttributes() {
        requireEidasEnabled();
        return EidasCatalogue.all().stream().map(e -> mapper.eidasAttribute(e, null)).toList();
    }

    /** Parses sort parameters "field,ASC|DESC"; unknown fields answer 400. */
    public static Sort sort(List<String> sort, List<String> allowed) {
        if (sort == null || sort.isEmpty()) {
            return Sort.by(allowed.getFirst());
        }
        Sort result = Sort.unsorted();
        // Spring splits "a,ASC" into two values when one parameter is sent; join them back.
        List<String> parts = sort.size() == 2 && isDirection(sort.get(1)) ? List.of(sort.get(0) + "," + sort.get(1)) : sort;
        for (String s : parts) {
            String[] p = s.split(",");
            String field = p[0].trim();
            if (!allowed.contains(field)) {
                throw ApiException.badRequest("Invalid value for sort");
            }
            Sort.Direction dir = Sort.Direction.ASC;
            if (p.length > 1) {
                if (!isDirection(p[1])) {
                    throw ApiException.badRequest("Invalid value for sort");
                }
                dir = Sort.Direction.valueOf(p[1].trim().toUpperCase(Locale.ROOT));
            }
            result = result.and(Sort.by(dir, field));
        }
        return result;
    }

    private static boolean isDirection(String s) {
        String v = s.trim().toUpperCase(Locale.ROOT);
        return v.equals("ASC") || v.equals("DESC");
    }
}
