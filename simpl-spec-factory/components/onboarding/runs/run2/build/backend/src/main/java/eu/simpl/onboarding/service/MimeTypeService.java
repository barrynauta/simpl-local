package eu.simpl.onboarding.service;

import eu.simpl.onboarding.api.Dtos.MimeTypeDto;
import eu.simpl.onboarding.api.Dtos.MimeTypePageDto;
import eu.simpl.onboarding.api.Dtos.PageDto;
import eu.simpl.onboarding.persistence.MimeTypeEntity;
import eu.simpl.onboarding.persistence.Repositories;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Body;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.ProblemType;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;

/** The managed MIME type list (D11, D63). */
@Service
public class MimeTypeService {

    static final Pattern VALUE = Pattern.compile(
            "^[A-Za-z0-9][A-Za-z0-9!#$&^_.+-]{0,126}/[A-Za-z0-9][A-Za-z0-9!#$&^_.+-]{0,126}$");
    private static final Map<String, String> SORT = Map.of("id", "id", "value", "value", "description",
            "description", "creationTimestamp", "createdAt", "updateTimestamp", "updatedAt");

    private final Repositories.MimeTypes mimeTypes;
    private final Repositories.DocumentTemplates documentTemplates;
    private final Repositories.Documents documents;
    private final BusinessLog log;

    public MimeTypeService(Repositories.MimeTypes mimeTypes, Repositories.DocumentTemplates documentTemplates,
                           Repositories.Documents documents, BusinessLog log) {
        this.mimeTypes = mimeTypes;
        this.documentTemplates = documentTemplates;
        this.documents = documents;
        this.log = log;
    }

    @Transactional(readOnly = true)
    public MimeTypePageDto list(String page, String size, String[] sort) {
        Paging paging = Paging.of(page, size, sort, "id,ASC", SORT);
        Page<MimeTypeEntity> result = mimeTypes.findAll(paging.pageRequest());
        return new MimeTypePageDto(result.getContent().stream().map(Views::mimeType).toList(),
                new PageDto(paging.size(), paging.page(), result.getTotalElements(), result.getTotalPages()));
    }

    @Transactional(readOnly = true)
    public MimeTypeDto get(String id) {
        return Views.mimeType(find(Body.parseUuid(id, "mimeTypeId")));
    }

    @Transactional
    public MimeTypeDto create(JsonNode json, Caller caller) {
        Body body = Body.object(json).allow(Set.of("value", "description"), Set.of("id"));
        String value = value(body);
        String description = body.str("description", true, 0, 255);
        mimeTypes.findByValueIgnoreCase(value).ifPresent(m -> {
            throw duplicate();
        });
        MimeTypeEntity m = new MimeTypeEntity();
        Instant now = now();
        m.setId(UUID.randomUUID());
        m.setValue(value);
        m.setDescription(description);
        m.setCreatedAt(now);
        m.setUpdatedAt(now);
        mimeTypes.saveAndFlush(m);
        log.event(BusinessLog.MIME_TYPE_CHANGED, caller.username()).put("change", "created")
                .put("mimeTypeId", m.getId()).log();
        return Views.mimeType(m);
    }

    @Transactional
    public MimeTypeDto update(String id, JsonNode json, Caller caller) {
        UUID mimeTypeId = Body.parseUuid(id, "mimeTypeId");
        Body body = Body.object(json).allow(Set.of("id", "value", "description"), Set.of());
        UUID bodyId = body.uuid("id", true);
        String value = value(body);
        String description = body.str("description", false, 0, 255);
        if (!bodyId.equals(mimeTypeId)) {
            throw ApiException.invalid("Property 'id' must equal the mimeTypeId of the path");
        }
        MimeTypeEntity m = find(mimeTypeId);
        mimeTypes.findByValueIgnoreCase(value).filter(o -> !o.getId().equals(mimeTypeId)).ifPresent(o -> {
            throw duplicate();
        });
        m.setValue(value);
        if (description != null) {
            m.setDescription(description);
        }
        m.setUpdatedAt(now());
        mimeTypes.saveAndFlush(m);
        log.event(BusinessLog.MIME_TYPE_CHANGED, caller.username()).put("change", "updated")
                .put("mimeTypeId", m.getId()).log();
        return Views.mimeType(m);
    }

    @Transactional
    public void delete(String id, Caller caller) {
        MimeTypeEntity m = find(Body.parseUuid(id, "mimeTypeId"));
        if (documentTemplates.existsByMimeTypeId(m.getId()) || documents.existsByMimeTypeId(m.getId())) {
            throw new ApiException(ProblemType.RESOURCE_IN_USE, "The MIME type is used by a document template or a document");
        }
        mimeTypes.delete(m);
        log.event(BusinessLog.MIME_TYPE_CHANGED, caller.username()).put("change", "deleted")
                .put("mimeTypeId", m.getId()).log();
    }

    MimeTypeEntity find(UUID id) {
        return mimeTypes.findById(id).orElseThrow(() -> ApiException.notFound("MIME type not found"));
    }

    private static String value(Body body) {
        String value = body.str("value", true, 1, 255);
        if (!VALUE.matcher(value).matches()) {
            throw ApiException.invalid("Property 'value' must be a MIME type of the form type/subtype");
        }
        return value;
    }

    private static ApiException duplicate() {
        return new ApiException(ProblemType.DUPLICATE_RESOURCE, "A MIME type with this value already exists");
    }

    static Instant now() {
        return Instant.now().truncatedTo(ChronoUnit.MICROS);
    }
}
