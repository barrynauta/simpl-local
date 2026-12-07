package eu.simpl.onboarding.service;

import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.store.Db;
import eu.simpl.onboarding.store.MimeTypeStore;
import eu.simpl.onboarding.store.MimeTypeStore.MimeTypeRow;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.JsonBody;
import eu.simpl.onboarding.web.Params;
import eu.simpl.onboarding.web.ProblemType;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The managed MIME type list (SIMPL-5115, D11, D63). */
@Service
public class MimeTypeService {

    public static final Pattern VALUE =
            Pattern.compile("^[A-Za-z0-9][A-Za-z0-9!#$&^_.+-]{0,126}/[A-Za-z0-9][A-Za-z0-9!#$&^_.+-]{0,126}$");
    public static final Map<String, String> SORT =
            Map.of("id", "id", "value", "value_key", "description", "description");
    private static final String DUPLICATE = "A MIME type with this value already exists";

    private final MimeTypeStore store;
    private final BusinessLog log;

    public MimeTypeService(MimeTypeStore store, BusinessLog log) {
        this.store = store;
        this.log = log;
    }

    public Obj page(Params.Page page) {
        long total = store.count();
        List<Obj> content = store.page(page.orderBy(), page.size(), page.offset()).stream()
                .map(Views::mimeType)
                .toList();
        return new Obj().with("content", content).with("page", Pages.metadata(page, total));
    }

    public Obj get(UUID id) {
        return Views.mimeType(find(id));
    }

    private MimeTypeRow find(UUID id) {
        return store.find(id).orElseThrow(() -> ApiException.notFound("MIME type not found"));
    }

    @Transactional
    public Obj create(Caller caller, byte[] body) {
        JsonBody json = JsonBody.object(body).only("id", "value", "description");
        json.uuid("id");
        String value = json.pattern("value", 1, 255, VALUE).orElseThrow(() -> json.missing("value"));
        String description = json.requiredString("description", 0, 255);
        if (store.findByValue(value).isPresent()) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, DUPLICATE);
        }
        Instant now = Db.now();
        MimeTypeRow row = new MimeTypeRow(UUID.randomUUID(), value, description, now, now);
        try {
            store.insert(row);
        } catch (DuplicateKeyException e) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, DUPLICATE);
        }
        log.adminChange(
                "mime_type_changed", BusinessLog.Actor.user(caller.username()), "mimeType", row.id(), "created");
        return Views.mimeType(row);
    }

    @Transactional
    public Obj update(Caller caller, UUID id, byte[] body) {
        JsonBody json = JsonBody.object(body).only("id", "value", "description");
        UUID bodyId = json.requiredUuid("id");
        String value = json.pattern("value", 1, 255, VALUE).orElseThrow(() -> json.missing("value"));
        String description = json.string("description", 0, 255).orElse(null);
        if (!bodyId.equals(id)) {
            throw ApiException.invalid("Property id must match the path parameter mimeTypeId");
        }
        MimeTypeRow current = find(id);
        store.findByValue(value).filter(other -> !other.id().equals(id)).ifPresent(other -> {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, DUPLICATE);
        });
        MimeTypeRow row = new MimeTypeRow(
                id, value, description == null ? current.description() : description, current.createdAt(), Db.now());
        try {
            store.update(row);
        } catch (DuplicateKeyException e) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, DUPLICATE);
        }
        log.adminChange("mime_type_changed", BusinessLog.Actor.user(caller.username()), "mimeType", id, "updated");
        return Views.mimeType(row);
    }

    @Transactional
    public void delete(Caller caller, UUID id) {
        find(id);
        if (store.inUse(id)) {
            throw new ApiException(ProblemType.RESOURCE_IN_USE, "The MIME type is used by a document template");
        }
        store.delete(id);
        log.adminChange("mime_type_changed", BusinessLog.Actor.user(caller.username()), "mimeType", id, "deleted");
    }

    public MimeTypeRow require(UUID id, String property) {
        return store.find(id)
                .orElseThrow(() -> ApiException.invalid("Property " + property + " names an unknown MIME type"));
    }
}
