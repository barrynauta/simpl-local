package eu.simpl.onboarding.service;

import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.ExpirationTimeUnit;
import eu.simpl.onboarding.domain.ParticipantType;
import eu.simpl.onboarding.integration.Dependencies;
import eu.simpl.onboarding.logging.BusinessLog;
import eu.simpl.onboarding.store.Db;
import eu.simpl.onboarding.store.MimeTypeStore.MimeTypeRow;
import eu.simpl.onboarding.store.TemplateStore;
import eu.simpl.onboarding.store.TemplateStore.DocTemplateRow;
import eu.simpl.onboarding.store.TemplateStore.TemplateRow;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Caller;
import eu.simpl.onboarding.web.JsonBody;
import eu.simpl.onboarding.web.ProblemType;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Onboarding procedure templates (D21, D24, D73). */
@Service
public class TemplateService {

    public static final Pattern DOCUMENT_NAME =
            Pattern.compile("^[a-zA-Z0-9 _\\-.@+,=]*[a-zA-Z0-9_\\-.@+,=][a-zA-Z0-9 _\\-.@+,=]*$");
    public static final Pattern PLAIN_TEXT = Pattern.compile("^[^\\x00-\\x08\\x0B-\\x1F\\x7F]*$");
    static final String ONE_EIDAS =
            "There can be only one document template of type eIDAS for each onboarding template";
    static final String FEATURE_DISABLED = "eIDAS Login feature disabled";

    private final TemplateStore store;
    private final MimeTypeService mimeTypes;
    private final Dependencies dependencies;
    private final BusinessLog log;
    private final boolean eidasEnabled;

    public TemplateService(
            TemplateStore store,
            MimeTypeService mimeTypes,
            Dependencies dependencies,
            BusinessLog log,
            OnboardingProperties props) {
        this.store = store;
        this.mimeTypes = mimeTypes;
        this.dependencies = dependencies;
        this.log = log;
        this.eidasEnabled = props.eidasEnabled();
    }

    /** A parsed document template of a create or update body. */
    record DocInput(
            UUID id, String name, String description, boolean mandatory, MimeTypeRow mimeType, DocumentType type) {}

    /** A parsed template body. */
    record TemplateInput(
            ParticipantType participantType,
            String description,
            List<DocInput> documents,
            List<String> identityAttributes,
            int timeframe,
            ExpirationTimeUnit unit,
            String instructions) {}

    public List<Obj> list() {
        return store.all().stream().map(this::view).toList();
    }

    public Obj get(UUID id) {
        return view(find(id));
    }

    TemplateRow find(UUID id) {
        return store.find(id).orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
    }

    private Obj view(TemplateRow t) {
        return Views.template(t, store.documents(t.id()), store.identityAttributes(t.id()));
    }

    @Transactional
    public Obj create(Caller caller, byte[] body) {
        TemplateInput input = parse(body, true);
        dependencies.requireKnownIdentityAttributes(input.identityAttributes());
        long eidas = input.documents().stream()
                .filter(d -> d.type() == DocumentType.EIDAS)
                .count();
        if (eidas > 0 && !eidasEnabled) {
            throw new ApiException(ProblemType.FEATURE_DISABLED, FEATURE_DISABLED);
        }
        if (eidas > 1) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, ONE_EIDAS);
        }
        if (store.findByType(input.participantType()).isPresent()) {
            throw duplicateType();
        }
        Instant now = Db.now();
        TemplateRow row = new TemplateRow(
                UUID.randomUUID(),
                input.participantType(),
                input.description(),
                input.timeframe(),
                input.unit(),
                input.instructions(),
                now,
                now);
        try {
            store.insert(row);
        } catch (DuplicateKeyException e) {
            throw duplicateType();
        }
        int position = 0;
        for (DocInput d : input.documents()) {
            store.insertDocument(new DocTemplateRow(
                    UUID.randomUUID(),
                    row.id(),
                    position++,
                    d.name(),
                    d.description(),
                    d.mandatory(),
                    d.mimeType().id(),
                    d.mimeType().value(),
                    d.mimeType().description(),
                    d.type() == null ? DocumentType.UPLOAD : d.type(),
                    now,
                    now));
        }
        store.replaceIdentityAttributes(row.id(), input.identityAttributes());
        log.adminChange(
                "template_changed",
                BusinessLog.Actor.user(caller.username()),
                "onboardingProcedureTemplate",
                row.id(),
                "created");
        return view(row);
    }

    private static ApiException duplicateType() {
        return new ApiException(
                ProblemType.DUPLICATE_RESOURCE,
                "An onboarding procedure template already exists for this participant type");
    }

    @Transactional
    public Obj update(Caller caller, UUID id, byte[] body) {
        TemplateInput input = parse(body, false);
        dependencies.requireKnownIdentityAttributes(input.identityAttributes());
        TemplateRow current = store.findForUpdate(id)
                .orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
        Map<UUID, DocTemplateRow> existing = new HashMap<>();
        store.documents(id).forEach(d -> existing.put(d.id(), d));
        List<DocInput> documents = resolveTypes(input.documents(), existing);
        checkEidasDocuments(documents, existing);
        if (input.participantType() != current.participantType()) {
            store.findByType(input.participantType()).ifPresent(other -> {
                throw duplicateType();
            });
        }
        LinkedHashSet<UUID> kept = new LinkedHashSet<>();
        documents.forEach(d -> {
            if (d.id() != null) {
                kept.add(d.id());
            }
        });
        for (UUID removed : existing.keySet()) {
            if (!kept.contains(removed) && store.documentUsedByRule(removed)) {
                throw new ApiException(
                        ProblemType.RESOURCE_IN_USE,
                        "A document template that a validation rule uses cannot be removed");
            }
        }
        Instant now = Db.now();
        TemplateRow row = new TemplateRow(
                id,
                input.participantType(),
                input.description(),
                input.timeframe(),
                input.unit(),
                input.instructions(),
                current.createdAt(),
                now);
        try {
            store.update(row);
        } catch (DuplicateKeyException e) {
            throw duplicateType();
        }
        existing.keySet().stream().filter(k -> !kept.contains(k)).forEach(store::deleteDocument);
        int position = 0;
        for (DocInput d : documents) {
            if (d.id() != null) {
                DocTemplateRow old = existing.get(d.id());
                store.updateDocument(new DocTemplateRow(
                        d.id(),
                        id,
                        position++,
                        d.name(),
                        d.description(),
                        d.mandatory(),
                        d.mimeType().id(),
                        d.mimeType().value(),
                        d.mimeType().description(),
                        old.type(),
                        old.createdAt(),
                        now));
            } else {
                store.insertDocument(new DocTemplateRow(
                        UUID.randomUUID(),
                        id,
                        position++,
                        d.name(),
                        d.description(),
                        d.mandatory(),
                        d.mimeType().id(),
                        d.mimeType().value(),
                        d.mimeType().description(),
                        d.type(),
                        now,
                        now));
            }
        }
        store.replaceIdentityAttributes(id, input.identityAttributes());
        log.adminChange(
                "template_changed",
                BusinessLog.Actor.user(caller.username()),
                "onboardingProcedureTemplate",
                id,
                "updated");
        return view(row);
    }

    /** D21 and SIMPL-20532: existing documents keep their type, new ones must name one on PUT. */
    private static List<DocInput> resolveTypes(List<DocInput> documents, Map<UUID, DocTemplateRow> existing) {
        List<DocInput> resolved = new ArrayList<>();
        for (DocInput d : documents) {
            if (d.id() != null) {
                DocTemplateRow old = existing.get(d.id());
                if (old == null) {
                    throw ApiException.invalid("Document template " + d.id() + " is not part of this template");
                }
                if (d.type() != null && d.type() != old.type()) {
                    throw ApiException.invalid("The document template type cannot be updated");
                }
                resolved.add(new DocInput(d.id(), d.name(), d.description(), d.mandatory(), d.mimeType(), old.type()));
            } else {
                if (d.type() == null) {
                    throw ApiException.invalid("The document template type is missing");
                }
                resolved.add(d);
            }
        }
        return resolved;
    }

    private void checkEidasDocuments(List<DocInput> documents, Map<UUID, DocTemplateRow> existing) {
        boolean newEidas = documents.stream().anyMatch(d -> d.id() == null && d.type() == DocumentType.EIDAS);
        if (newEidas && !eidasEnabled) {
            throw new ApiException(ProblemType.FEATURE_DISABLED, FEATURE_DISABLED);
        }
        if (documents.stream().filter(d -> d.type() == DocumentType.EIDAS).count() > 1) {
            throw new ApiException(ProblemType.DUPLICATE_RESOURCE, ONE_EIDAS);
        }
    }

    @Transactional
    public void delete(Caller caller, UUID id) {
        find(id);
        if (store.referencedByRequest(id)) {
            throw new ApiException(
                    ProblemType.RESOURCE_IN_USE, "The onboarding procedure template is used by an onboarding request");
        }
        store.delete(id);
        log.adminChange(
                "template_changed",
                BusinessLog.Actor.user(caller.username()),
                "onboardingProcedureTemplate",
                id,
                "deleted");
    }

    public List<Obj> identityAttributes(UUID id) {
        find(id);
        return Views.identityAttributes(store.identityAttributes(id));
    }

    @Transactional
    public void replaceIdentityAttributes(Caller caller, UUID id, byte[] body) {
        List<String> codes = identityAttributeCodes(JsonBody.array(body, 100));
        dependencies.requireKnownIdentityAttributes(codes);
        store.findForUpdate(id).orElseThrow(() -> ApiException.notFound("Onboarding procedure template not found"));
        store.replaceIdentityAttributes(id, codes);
        store.touch(id, Db.now());
        log.identityAttributesChanged(
                BusinessLog.Actor.user(caller.username()), "onboardingProcedureTemplate", id, codes.size());
    }

    /** Parses identity attribute items {code}; duplicates are kept once. */
    public static List<String> identityAttributeCodes(List<JsonBody> items) {
        LinkedHashSet<String> codes = new LinkedHashSet<>();
        for (JsonBody item : items) {
            item.only("code");
            codes.add(item.requiredString("code", 1, 255));
        }
        return List.copyOf(codes);
    }

    private TemplateInput parse(byte[] body, boolean create) {
        JsonBody json = JsonBody.object(body)
                .only(
                        "id",
                        "participantType",
                        "description",
                        "creationTimestamp",
                        "updateTimestamp",
                        "documentTemplates",
                        "identityAttributes",
                        "expirationTimeframe",
                        "expirationTimeframeTimeUnit",
                        "applicationInstructions");
        json.uuid("id");
        json.dateTime("creationTimestamp");
        json.dateTime("updateTimestamp");
        JsonBody type = json.requiredObject("participantType").only("id", "label", "value");
        UUID typeId = type.requiredUuid("id");
        type.string("label", 0, 255);
        type.enumValue("value", ParticipantType.class);
        ParticipantType participantType = ParticipantType.byId(typeId)
                .orElseThrow(
                        () -> ApiException.invalid("Property participantType.id names an unknown participant type"));
        String description = json.string("description", 0, 255).orElse(null);
        List<DocInput> documents = new ArrayList<>();
        for (JsonBody d : json.requiredArray("documentTemplates", 50)) {
            documents.add(parseDocument(d, create));
        }
        List<String> codes = identityAttributeCodes(json.requiredArray("identityAttributes", 100));
        int timeframe = json.integer("expirationTimeframe", 1, 1000)
                .orElseThrow(() -> json.missing("expirationTimeframe"))
                .intValue();
        ExpirationTimeUnit unit = json.requiredEnum("expirationTimeframeTimeUnit", ExpirationTimeUnit.class);
        String instructions = json.pattern("applicationInstructions", 0, 2000, PLAIN_TEXT)
                .filter(s -> !s.isBlank())
                .orElse(null);
        return new TemplateInput(participantType, description, documents, codes, timeframe, unit, instructions);
    }

    private DocInput parseDocument(JsonBody d, boolean create) {
        d.only("id", "name", "description", "mandatory", "mimeType", "type", "creationTimestamp", "updateTimestamp");
        Optional<UUID> id = d.uuid("id");
        d.dateTime("creationTimestamp");
        d.dateTime("updateTimestamp");
        String name = d.pattern("name", 1, 50, DOCUMENT_NAME).orElseThrow(() -> d.missing("name"));
        String description = d.requiredString("description", 0, 255);
        boolean mandatory = d.requiredBool("mandatory");
        JsonBody mime = d.requiredObject("mimeType").only("id", "value", "description");
        UUID mimeId = mime.requiredUuid("id");
        mime.string("value", 0, 255);
        mime.string("description", 0, 255);
        DocumentType type = d.enumValue("type", DocumentType.class).orElse(null);
        MimeTypeRow mimeType = mimeTypes.require(mimeId, d.name("mimeType.id"));
        return new DocInput(create ? null : id.orElse(null), name, description, mandatory, mimeType, type);
    }
}
