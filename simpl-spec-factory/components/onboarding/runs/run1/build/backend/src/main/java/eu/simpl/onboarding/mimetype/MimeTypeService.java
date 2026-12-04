package eu.simpl.onboarding.mimetype;

import eu.simpl.onboarding.api.Bodies.CreateMimeTypeBody;
import eu.simpl.onboarding.api.Bodies.UpdateMimeTypeBody;
import eu.simpl.onboarding.api.Dtos.MimeTypeDto;
import eu.simpl.onboarding.api.Dtos.MimeTypePageDto;
import eu.simpl.onboarding.api.Dtos.PageMetadataDto;
import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.common.ProblemType;
import eu.simpl.onboarding.domain.PlainText;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.persistence.MimeTypeEntity;
import eu.simpl.onboarding.persistence.MimeTypeRepository;
import eu.simpl.onboarding.security.CurrentUser;
import eu.simpl.onboarding.template.TemplateMapper;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The managed list of mime types (decision D24) and the supported-type suggestions (D16). */
@Service
public class MimeTypeService {

    static final Map<String, String> SORTABLE = Map.of("id", "id", "value", "value", "description", "description");

    private final MimeTypeRepository mimeTypes;
    private final BusinessLog businessLog;
    private final Clock clock;

    public MimeTypeService(MimeTypeRepository mimeTypes, BusinessLog businessLog, Clock clock) {
        this.mimeTypes = mimeTypes;
        this.businessLog = businessLog;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public MimeTypePageDto page(int page, int size, List<String> sort) {
        if (page < 0 || size < 1 || size > 100) {
            throw ApiException.invalid("'page' must be 0 or more and 'size' 1 to 100");
        }
        PageRequest request = PageRequest.of(page, size, sort(sort));
        Page<MimeTypeEntity> result = request.getOffset() > Integer.MAX_VALUE
                ? new PageImpl<>(List.of(), request, mimeTypes.count())
                : mimeTypes.findAll(request);
        return new MimeTypePageDto(
                result.getContent().stream().map(TemplateMapper::mimeType).toList(),
                new PageMetadataDto(
                        result.getSize(), result.getNumber(), result.getTotalElements(), result.getTotalPages()));
    }

    static Sort sort(List<String> criteria) {
        if (criteria == null || criteria.isEmpty()) {
            return Sort.by("id");
        }
        List<Sort.Order> orders = new ArrayList<>();
        for (String criterion : criteria) {
            String[] parts = criterion.split(",");
            String property = parts.length >= 1 && parts.length <= 2 ? SORTABLE.get(parts[0].trim()) : null;
            if (property == null) {
                throw ApiException.invalid("'sort' must be property,(asc|desc) with a supported property");
            }
            Sort.Direction direction = parts.length == 2
                    ? Sort.Direction.fromOptionalString(parts[1].trim())
                            .orElseThrow(() -> ApiException.invalid("'sort' direction must be asc or desc"))
                    : Sort.Direction.ASC;
            orders.add(new Sort.Order(direction, property));
        }
        orders.add(Sort.Order.asc("id"));
        return Sort.by(orders);
    }

    @Transactional(readOnly = true)
    public MimeTypeDto get(UUID id) {
        return TemplateMapper.mimeType(load(id));
    }

    private MimeTypeEntity load(UUID id) {
        return mimeTypes.findById(id).orElseThrow(() -> ApiException.notFound("The mime type does not exist"));
    }

    @Transactional
    public MimeTypeDto create(CreateMimeTypeBody body, CurrentUser user) {
        checkDescription(body.description());
        MimeTypeEntity entity = new MimeTypeEntity(
                UUID.randomUUID(),
                body.value().toLowerCase(Locale.ROOT),
                body.description().trim(),
                clock.instant());
        mimeTypes.save(entity);
        log(entity, user, "created");
        return TemplateMapper.mimeType(entity);
    }

    @Transactional
    public MimeTypeDto update(UUID id, UpdateMimeTypeBody body, CurrentUser user) {
        if (body.description() != null) {
            checkDescription(body.description());
        }
        MimeTypeEntity entity = load(id);
        Instant now = clock.instant();
        entity.update(
                body.value() == null ? entity.getValue() : body.value().toLowerCase(Locale.ROOT),
                body.description() == null
                        ? entity.getDescription()
                        : body.description().trim(),
                now);
        log(entity, user, "updated");
        return TemplateMapper.mimeType(entity);
    }

    private static void checkDescription(String description) {
        if (!PlainText.hasText(description) || !PlainText.isPlainText(description)) {
            throw ApiException.invalid("'description' must be 1 to 255 characters of plain text");
        }
    }

    @Transactional
    public void delete(UUID id, CurrentUser user) {
        MimeTypeEntity entity = load(id);
        if (mimeTypes.usedByDocumentTemplate(id) || mimeTypes.usedByDocument(id)) {
            throw new ApiException(ProblemType.RESOURCE_IN_USE, "The mime type is still used");
        }
        mimeTypes.delete(entity);
        log(entity, user, "deleted");
    }

    /**
     * Suggestions for the mime type form: well-known types whose value contains the search text.
     *
     * @param search the text, may be empty
     * @return at most 500 values
     */
    public List<String> supported(String search) {
        String needle = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        return SupportedMimeTypes.VALUES.stream()
                .filter(v -> v.contains(needle))
                .limit(500)
                .toList();
    }

    private void log(MimeTypeEntity entity, CurrentUser user, String change) {
        businessLog
                .entry(BusinessLog.MIME_TYPE_CHANGED, BusinessLog.Actor.user(user.username()))
                .with("mimeTypeId", entity.getId())
                .with("mimeType", entity.getValue())
                .with("change", change)
                .log();
    }
}
