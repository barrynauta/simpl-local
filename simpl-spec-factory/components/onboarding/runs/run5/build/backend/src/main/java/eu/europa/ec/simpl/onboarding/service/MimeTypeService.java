package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.persistence.MimeTypeEntity;
import eu.europa.ec.simpl.onboarding.persistence.MimeTypeRepository;
import eu.europa.ec.simpl.onboarding.web.ApiException;
import eu.europa.ec.simpl.onboarding.web.dto.Dtos;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.UUID;
import org.apache.tika.mime.MediaType;
import org.apache.tika.mime.MediaTypeRegistry;
import org.apache.tika.mime.MimeTypes;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The managed MIME type list (SIMPL-5115, D11, D63 as settled: exact-value uniqueness; CORRECTIONS: an unsupported value
 * answers 422; PUT replaces the whole resource).
 */
@Service
public class MimeTypeService {

    public static final Map<String, String> SORT_FIELDS = Map.of(
            "value", "value",
            "description", "description",
            "id", "id",
            "creationTimestamp", "creationTimestamp",
            "updateTimestamp", "updateTimestamp");

    private final MimeTypeRepository repository;
    private final Clock clock;
    private final SortedSet<String> supported;

    public MimeTypeService(MimeTypeRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
        MediaTypeRegistry registry = MimeTypes.getDefaultMimeTypes().getMediaTypeRegistry();
        SortedSet<String> all = new TreeSet<>();
        for (MediaType t : registry.getTypes()) {
            all.add(t.toString());
        }
        for (MediaType t : registry.getTypes()) {
            for (MediaType alias : registry.getAliases(t)) {
                all.add(alias.toString());
            }
        }
        this.supported = all;
    }

    public List<String> supported(String search) {
        if (search == null || search.isBlank()) {
            return List.copyOf(supported);
        }
        String s = search.trim().toLowerCase(Locale.ROOT);
        return supported.stream()
                .filter(v -> v.toLowerCase(Locale.ROOT).contains(s))
                .toList();
    }

    public boolean isSupported(String value) {
        return value != null && supported.contains(value.trim().toLowerCase(Locale.ROOT));
    }

    @Transactional(readOnly = true)
    public Page<MimeTypeEntity> list(Pageable pageable) {
        return repository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public MimeTypeEntity get(UUID id) {
        return repository.findById(id).orElseThrow(() -> ApiException.notFound("Mime type not found"));
    }

    @Transactional
    public MimeTypeEntity create(Dtos.MimeTypeRef body) {
        String value = checkedValue(body);
        String description = checkedDescription(body.description());
        if (repository.findByValue(value).isPresent()) {
            throw ApiException.conflict("A mime type with value '" + value + "' already exists");
        }
        return repository.save(new MimeTypeEntity(UUID.randomUUID(), value, description, clock.instant()));
    }

    @Transactional
    public MimeTypeEntity update(UUID id, Dtos.MimeTypeRef body) {
        MimeTypeEntity entity = get(id);
        String value = checkedValue(body);
        String description = checkedDescription(body.description());
        repository.findByValue(value).filter(other -> !other.getId().equals(id)).ifPresent(other -> {
            throw ApiException.conflict("A mime type with value '" + value + "' already exists");
        });
        entity.update(value, description, clock.instant());
        return entity;
    }

    @Transactional
    public void delete(UUID id) {
        MimeTypeEntity entity = get(id);
        if (repository.isUsedByDocumentTemplate(id) || repository.isUsedByRequestDocument(id)) {
            throw ApiException.conflict("The mime type is in use");
        }
        repository.delete(entity);
    }

    private String checkedValue(Dtos.MimeTypeRef body) {
        if (body == null || body.value() == null || body.value().isBlank()) {
            throw ApiException.badRequest("The mime type value is required");
        }
        String value = body.value().trim();
        if (value.length() > 255) {
            throw ApiException.badRequest("The mime type value must be at most 255 characters");
        }
        if (!isSupported(value)) {
            throw ApiException.unprocessable("The mime type '" + value + "' is not supported");
        }
        return value;
    }

    private static String checkedDescription(String description) {
        if (description != null && description.length() > 255) {
            throw ApiException.badRequest("The description must be at most 255 characters");
        }
        return description;
    }

    public static Sort defaultSort() {
        return Sort.by("value");
    }
}
