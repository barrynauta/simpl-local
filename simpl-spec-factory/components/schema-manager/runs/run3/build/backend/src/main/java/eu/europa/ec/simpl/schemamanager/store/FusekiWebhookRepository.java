package eu.europa.ec.simpl.schemamanager.store;

import static eu.europa.ec.simpl.schemamanager.store.Sparql.CATALOG;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.PREFIXES;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.dateTime;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.integer;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.iri;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.lit;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.number;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.string;

import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

/** Webhook subscriptions in the catalog graph of the Fuseki dataset. */
@Repository
public class FusekiWebhookRepository implements WebhookRepository {

    private final StoreClient store;

    public FusekiWebhookRepository(StoreClient store) {
        this.store = store;
    }

    private static String webhookIri(String webhookId) {
        return iri(Sparql.WEBHOOK_IRI_PREFIX + webhookId);
    }

    @Override
    public boolean create(Webhook webhook, Instant now) {
        String subject = webhookIri(webhook.webhookId());
        String token = UUID.randomUUID().toString();
        StringBuilder events = new StringBuilder();
        for (SchemaEventType event : webhook.events()) {
            events.append(" ; sm:event ").append(lit(event.name()));
        }
        store.update(PREFIXES + "INSERT { GRAPH " + iri(CATALOG) + " { " + subject + " a sm:Webhook ; sm:webhookId "
                + lit(webhook.webhookId()) + " ; sm:targetUrl " + lit(webhook.targetUrl()) + " ; sm:eventList "
                + lit(String.join(",", webhook.events().stream().map(Enum::name).toList())) + events
                + " ; sm:failureCount " + integer(0) + " ; sm:created " + dateTime(now) + " ; sm:createToken "
                + lit(token) + " } } WHERE { FILTER NOT EXISTS { GRAPH " + iri(CATALOG) + " { " + subject
                + " a sm:Webhook } } }");
        return store.ask(
                PREFIXES + "ASK { GRAPH " + iri(CATALOG) + " { " + subject + " sm:createToken " + lit(token) + " } }");
    }

    @Override
    public List<Webhook> findAll() {
        return query("");
    }

    @Override
    public Optional<Webhook> find(String webhookId) {
        return query("FILTER(?w = " + webhookIri(webhookId) + ")").stream().findFirst();
    }

    private List<Webhook> query(String filter) {
        List<Webhook> rows = store.select(
                PREFIXES + "SELECT ?w ?id ?url ?events ?fc ?created WHERE { GRAPH " + iri(CATALOG)
                        + " { ?w a sm:Webhook ; sm:webhookId ?id ; sm:targetUrl ?url ; sm:eventList ?events ; "
                        + "sm:failureCount ?fc ; sm:created ?created . " + filter + " } } ORDER BY ?created ?id",
                row -> new Webhook(string(row, "id"), string(row, "url"), parseEvents(string(row, "events")), (int)
                        number(row, "fc")));
        Map<String, Webhook> unique = new LinkedHashMap<>();
        rows.forEach(webhook -> unique.putIfAbsent(webhook.webhookId(), webhook));
        return new ArrayList<>(unique.values());
    }

    private static List<SchemaEventType> parseEvents(String value) {
        return Arrays.stream(value.split(","))
                .map(SchemaEventType::parse)
                .flatMap(Optional::stream)
                .toList();
    }

    @Override
    public boolean delete(String webhookId) {
        String subject = webhookIri(webhookId);
        boolean existed = find(webhookId).isPresent();
        store.update(PREFIXES + "DELETE WHERE { GRAPH " + iri(CATALOG) + " { " + subject + " ?p ?o } }");
        return existed;
    }

    @Override
    public int recordFailure(String webhookId) {
        String subject = webhookIri(webhookId);
        store.update(PREFIXES + "DELETE { GRAPH " + iri(CATALOG) + " { " + subject + " sm:failureCount ?n } } "
                + "INSERT { GRAPH " + iri(CATALOG) + " { " + subject + " sm:failureCount ?next } } WHERE { GRAPH "
                + iri(CATALOG) + " { " + subject + " sm:failureCount ?n } BIND(?n + 1 AS ?next) }");
        return find(webhookId).map(Webhook::failureCount).orElse(0);
    }

    @Override
    public void recordSuccess(String webhookId) {
        String subject = webhookIri(webhookId);
        store.update(PREFIXES + "DELETE { GRAPH " + iri(CATALOG) + " { " + subject + " sm:failureCount ?n } } "
                + "INSERT { GRAPH " + iri(CATALOG) + " { " + subject + " sm:failureCount " + integer(0)
                + " } } WHERE { GRAPH " + iri(CATALOG) + " { " + subject + " sm:failureCount ?n } }");
    }
}
