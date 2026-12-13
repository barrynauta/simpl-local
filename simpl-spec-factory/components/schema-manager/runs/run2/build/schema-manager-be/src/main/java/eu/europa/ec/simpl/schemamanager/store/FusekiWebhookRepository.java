package eu.europa.ec.simpl.schemamanager.store;

import static eu.europa.ec.simpl.schemamanager.store.StoreVocabulary.*;

import eu.europa.ec.simpl.schemamanager.domain.SchemaEventType;
import eu.europa.ec.simpl.schemamanager.domain.Webhook;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.apache.jena.graph.Node;
import org.apache.jena.graph.NodeFactory;
import org.apache.jena.graph.Triple;
import org.apache.jena.query.ParameterizedSparqlString;
import org.apache.jena.query.QuerySolution;
import org.apache.jena.sparql.core.Quad;
import org.apache.jena.sparql.modify.request.QuadDataAcc;
import org.apache.jena.sparql.modify.request.UpdateDataInsert;
import org.apache.jena.update.UpdateRequest;

/** {@link WebhookRepository} on Apache Jena Fuseki, in its own named graph. */
public class FusekiWebhookRepository implements WebhookRepository {

    private static final String PATTERN =
            "GRAPH ?hooks { ?w a sm:Webhook ; sm:webhookId ?id ; sm:targetUrl ?url ; sm:events ?events ;"
                    + " sm:failureCount ?failures ; sm:created ?created }";

    private final FusekiClient client;

    /** @param client the Fuseki client */
    public FusekiWebhookRepository(FusekiClient client) {
        this.client = client;
    }

    @Override
    public List<Webhook> findAll() {
        ParameterizedSparqlString query = query("SELECT ?id ?url ?events ?failures WHERE { " + PATTERN
                + " } ORDER BY ?created ?id LIMIT " + MAX_SUBSCRIPTIONS);
        return client.select(query).stream()
                .map(FusekiWebhookRepository::toWebhook)
                .toList();
    }

    @Override
    public Optional<Webhook> find(UUID webhookId) {
        ParameterizedSparqlString query = query("SELECT ?id ?url ?events ?failures WHERE { " + PATTERN + " }");
        query.setIri("w", webhookIri(webhookId.toString()));
        List<QuerySolution> rows = client.select(query);
        return rows.isEmpty() ? Optional.empty() : Optional.of(toWebhook(rows.get(0)));
    }

    @Override
    public void insert(Webhook webhook) {
        QuadDataAcc data = new QuadDataAcc();
        Node w = NodeFactory.createURI(webhookIri(webhook.webhookId().toString()));
        add(data, w, RDF_TYPE, WEBHOOK_CLASS);
        add(data, w, WEBHOOK_ID, literal(webhook.webhookId().toString()));
        add(data, w, TARGET_URL, literal(webhook.targetUrl()));
        add(
                data,
                w,
                EVENTS,
                literal(String.join(
                        ",",
                        webhook.events().stream().map(SchemaEventType::wireName).toList())));
        add(data, w, FAILURE_COUNT, integer(webhook.failureCount()));
        add(data, w, CREATED, dateTime(Instant.now()));
        UpdateRequest request = new UpdateRequest();
        request.add(new UpdateDataInsert(data));
        client.update(request);
    }

    @Override
    public boolean delete(UUID webhookId) {
        if (find(webhookId).isEmpty()) {
            return false;
        }
        ParameterizedSparqlString update = query("DELETE WHERE { GRAPH ?hooks { ?w ?p ?o } }");
        update.setIri("w", webhookIri(webhookId.toString()));
        client.update(update.asUpdate());
        return true;
    }

    @Override
    public void updateFailureCount(UUID webhookId, int failureCount) {
        ParameterizedSparqlString update = query(
                "DELETE { GRAPH ?hooks { ?w sm:failureCount ?old } } INSERT { GRAPH ?hooks { ?w sm:failureCount ?new } }"
                        + " WHERE { GRAPH ?hooks { ?w sm:failureCount ?old } }");
        update.setIri("w", webhookIri(webhookId.toString()));
        update.setParam("new", integer(failureCount));
        client.update(update.asUpdate());
    }

    private static void add(QuadDataAcc data, Node s, Node p, Node o) {
        data.addQuad(Quad.create(WEBHOOK_GRAPH, Triple.create(s, p, o)));
    }

    private static ParameterizedSparqlString query(String text) {
        ParameterizedSparqlString query = new ParameterizedSparqlString(SPARQL_PREFIX + text);
        query.setParam("hooks", WEBHOOK_GRAPH);
        return query;
    }

    private static Webhook toWebhook(QuerySolution row) {
        List<SchemaEventType> events = Arrays.stream(
                        row.getLiteral("events").getString().split(","))
                .map(name -> SchemaEventType.fromWireName(name).orElseThrow())
                .toList();
        return new Webhook(
                UUID.fromString(row.getLiteral("id").getString()),
                row.getLiteral("url").getString(),
                events,
                row.getLiteral("failures").getInt());
    }
}
