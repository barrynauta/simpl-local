package eu.simpl.onboarding.service;

import eu.simpl.onboarding.store.RequestStore;
import eu.simpl.onboarding.store.RequestStore.CommentRow;
import eu.simpl.onboarding.store.RequestStore.DocumentRow;
import eu.simpl.onboarding.store.RequestStore.ExecutionRow;
import eu.simpl.onboarding.store.RequestStore.RequestRow;
import eu.simpl.onboarding.store.RequestStore.SnapshotRule;
import eu.simpl.onboarding.store.TemplateStore;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Builds full request views for one request or a page, with a fixed number of queries. */
@Component
public class RequestViews {

    private final RequestStore requests;
    private final TemplateStore templates;

    public RequestViews(RequestStore requests, TemplateStore templates) {
        this.requests = requests;
        this.templates = templates;
    }

    public Obj one(RequestRow request) {
        return many(List.of(request)).get(0);
    }

    public List<Obj> many(List<RequestRow> rows) {
        List<UUID> ids = rows.stream().map(RequestRow::id).toList();
        Map<UUID, List<DocumentRow>> docs = group(requests.documents(ids), DocumentRow::requestId);
        Map<UUID, List<CommentRow>> comments = group(requests.comments(ids), CommentRow::requestId);
        Map<UUID, List<String>> codes = new HashMap<>();
        for (Object[] pair : requests.identityAttributes(ids)) {
            codes.computeIfAbsent((UUID) pair[0], k -> new ArrayList<>()).add((String) pair[1]);
        }
        Map<UUID, List<Obj>> executionsByDocument = executionsByDocument(ids);
        Map<UUID, String> instructions = new HashMap<>();
        List<Obj> views = new ArrayList<>();
        for (RequestRow r : rows) {
            List<Obj> documents = docs.getOrDefault(r.id(), List.of()).stream()
                    .map(d -> Views.document(d, executionsByDocument.getOrDefault(d.id(), List.of()), null))
                    .toList();
            List<Obj> commentViews = comments.getOrDefault(r.id(), List.of()).stream()
                    .map(Views::comment)
                    .toList();
            String instr = r.templateId() == null
                    ? null
                    : instructions.computeIfAbsent(
                            r.templateId(),
                            id -> templates
                                    .find(id)
                                    .map(TemplateStore.TemplateRow::applicationInstructions)
                                    .orElse(null));
            views.add(Views.request(r, documents, commentViews, codes.getOrDefault(r.id(), List.of()), instr));
        }
        return views;
    }

    /** The execution views shown on each document: a top-level rule's execution appears on every document its tree uses. */
    public Map<UUID, List<Obj>> executionsByDocument(List<UUID> requestIds) {
        List<SnapshotRule> rules = requests.rules(requestIds);
        Map<UUID, SnapshotRule> byId = new HashMap<>();
        rules.forEach(r -> byId.put(r.id(), r));
        Map<UUID, Set<UUID>> documentsOfRoot = new HashMap<>();
        for (SnapshotRule rule : rules) {
            if (rule.documentId() != null) {
                documentsOfRoot
                        .computeIfAbsent(rule.rootId(), k -> new LinkedHashSet<>())
                        .add(rule.documentId());
            }
        }
        Map<UUID, List<Obj>> result = new HashMap<>();
        for (ExecutionRow e : requests.executions(requestIds)) {
            SnapshotRule rule = byId.get(e.requestRuleId());
            if (rule == null) {
                continue;
            }
            Obj view = Views.execution(e, rule);
            for (UUID documentId : documentsOfRoot.getOrDefault(rule.id(), Set.of())) {
                result.computeIfAbsent(documentId, k -> new ArrayList<>()).add(view);
            }
        }
        return result;
    }

    private static <T> Map<UUID, List<T>> group(List<T> rows, java.util.function.Function<T, UUID> key) {
        Map<UUID, List<T>> map = new HashMap<>();
        rows.forEach(
                r -> map.computeIfAbsent(key.apply(r), k -> new ArrayList<>()).add(r));
        return map;
    }
}
