package eu.europa.ec.simpl.schemamanager.store;

import static eu.europa.ec.simpl.schemamanager.store.StoreVocabulary.*;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.schemamanager.domain.ResourceType;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import eu.europa.ec.simpl.schemamanager.domain.SchemaScope;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.apache.jena.graph.Node;
import org.apache.jena.graph.NodeFactory;
import org.apache.jena.graph.Triple;
import org.apache.jena.query.ParameterizedSparqlString;
import org.apache.jena.query.QuerySolution;
import org.apache.jena.rdf.model.Literal;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.ModelFactory;
import org.apache.jena.sparql.core.Quad;
import org.apache.jena.sparql.modify.request.QuadDataAcc;
import org.apache.jena.sparql.modify.request.UpdateDataInsert;
import org.apache.jena.update.UpdateRequest;

/** {@link SchemaRepository} on Apache Jena Fuseki. */
public class FusekiSchemaRepository implements SchemaRepository {

    private static final String SCHEMA_PATTERN =
            """
            GRAPH ?meta {
              ?s a sm:Schema ; sm:name ?name ; sm:schemaType ?type ; sm:title ?title ;
                 sm:description ?description ; sm:status ?status ; sm:latestVersion ?latest ;
                 sm:created ?created ; sm:modified ?modified .
              OPTIONAL { ?s sm:resourceType ?resourceType }
              OPTIONAL { ?s sm:resourceTypeKey ?resourceTypeKey }
            }
            """;

    private final FusekiClient client;
    private final ObjectMapper objectMapper;

    /**
     * @param client the Fuseki client
     * @param objectMapper JSON mapper for the stored prefix map
     */
    public FusekiSchemaRepository(FusekiClient client, ObjectMapper objectMapper) {
        this.client = client;
        this.objectMapper = objectMapper;
    }

    @Override
    public Optional<Schema> find(SchemaKey key) {
        ParameterizedSparqlString query = query("SELECT * WHERE { " + SCHEMA_PATTERN + " }");
        query.setIri("s", schemaIri(key));
        List<QuerySolution> rows = client.select(query);
        return rows.isEmpty() ? Optional.empty() : Optional.of(toSchema(rows.get(0)));
    }

    @Override
    public boolean isPublishedInScope(SchemaScope scope, SchemaKey excluding) {
        StringBuilder text = new StringBuilder(
                "ASK { GRAPH ?meta { ?s a sm:Schema ; sm:schemaType ?type ;" + " sm:status \"PUBLISHED\" .");
        if (scope.resourceTypeKey() != null) {
            text.append(" ?s sm:resourceTypeKey ?rtKey .");
        }
        if (excluding != null) {
            text.append(" FILTER(?s != ?excluded)");
        }
        text.append(" } }");
        ParameterizedSparqlString query = query(text.toString());
        query.setLiteral("type", scope.schemaType().name());
        if (scope.resourceTypeKey() != null) {
            query.setLiteral("rtKey", scope.resourceTypeKey());
        }
        if (excluding != null) {
            query.setIri("excluded", schemaIri(excluding));
        }
        return client.ask(query);
    }

    @Override
    public ResultPage<SchemaSummary> list(SchemaFilter filter, long offset, int limit) {
        String where = " WHERE { " + SCHEMA_PATTERN + filterClause(filter) + " }";
        ParameterizedSparqlString count = query("SELECT (COUNT(?s) AS ?total)" + where);
        bindFilter(count, filter);
        long total = client.select(count).get(0).getLiteral("total").getLong();
        ParameterizedSparqlString page = query("SELECT ?s ?name ?type ?title ?description ?status ?latest ?created"
                + " ?modified ?resourceType ?changelog WHERE { " + SCHEMA_PATTERN + filterClause(filter)
                + " OPTIONAL { GRAPH ?meta { ?v sm:schema ?s ; sm:versionNumber ?latest ; sm:changelog ?changelog } }"
                + " } ORDER BY ?name LIMIT " + limit + " OFFSET " + offset);
        bindFilter(page, filter);
        List<SchemaSummary> items = client.select(page).stream()
                .map(row -> new SchemaSummary(toSchema(row), stringOrNull(row, "changelog")))
                .toList();
        return new ResultPage<>(items, total);
    }

    private static String filterClause(SchemaFilter filter) {
        StringBuilder clause = new StringBuilder(" FILTER(?type = ?filterType)");
        if (filter.status() != null) {
            clause.append(" FILTER(?status = ?filterStatus)");
        }
        if (filter.resourceTypeKey() != null) {
            clause.append(" FILTER(BOUND(?resourceTypeKey) && ?resourceTypeKey = ?filterRtKey)");
        }
        return clause.toString();
    }

    private static void bindFilter(ParameterizedSparqlString query, SchemaFilter filter) {
        query.setLiteral("filterType", filter.schemaType().name());
        if (filter.status() != null) {
            query.setLiteral("filterStatus", filter.status().name());
        }
        if (filter.resourceTypeKey() != null) {
            query.setLiteral("filterRtKey", filter.resourceTypeKey());
        }
    }

    @Override
    public ResultPage<SchemaVersion> listVersions(SchemaKey key, long offset, int limit) {
        String pattern = " WHERE { GRAPH ?meta { ?v a sm:SchemaVersion ; sm:schema ?s ; sm:versionNumber ?number ;"
                + " sm:created ?created ; sm:graphName ?graph . OPTIONAL { ?v sm:changelog ?changelog } } }";
        ParameterizedSparqlString count = query("SELECT (COUNT(?v) AS ?total)" + pattern);
        count.setIri("s", schemaIri(key));
        long total = client.select(count).get(0).getLiteral("total").getLong();
        ParameterizedSparqlString page = query("SELECT ?v ?number ?created ?graph ?changelog" + pattern
                + " ORDER BY STR(?v) LIMIT " + limit + " OFFSET " + offset);
        page.setIri("s", schemaIri(key));
        List<SchemaVersion> items =
                client.select(page).stream().map(row -> toVersion(key, row)).toList();
        return new ResultPage<>(items, total);
    }

    @Override
    public Optional<SchemaVersion> findVersion(SchemaKey key, String version) {
        ParameterizedSparqlString query =
                query("SELECT ?number ?created ?graph ?changelog WHERE { GRAPH ?meta { ?v a sm:SchemaVersion ;"
                        + " sm:schema ?s ; sm:version ?version ; sm:versionNumber ?number ; sm:created ?created ;"
                        + " sm:graphName ?graph . OPTIONAL { ?v sm:changelog ?changelog } } }");
        query.setIri("s", schemaIri(key));
        query.setLiteral("version", version);
        List<QuerySolution> rows = client.select(query);
        return rows.isEmpty() ? Optional.empty() : Optional.of(toVersion(key, rows.get(0)));
    }

    @Override
    public Model loadDefinition(SchemaVersion version) {
        ParameterizedSparqlString content =
                new ParameterizedSparqlString("CONSTRUCT { ?s ?p ?o } WHERE { GRAPH ?g { ?s ?p ?o } }");
        content.setIri("g", version.graphName());
        Model model = ModelFactory.createDefaultModel();
        model.add(client.construct(content));
        ParameterizedSparqlString prefixes =
                query("SELECT ?prefixes WHERE { GRAPH ?meta { ?v sm:graphName ?g ; sm:prefixes ?prefixes } }");
        prefixes.setIri("g", version.graphName());
        List<QuerySolution> rows = client.select(prefixes);
        if (!rows.isEmpty()) {
            model.setNsPrefixes(readPrefixes(rows.get(0).getLiteral("prefixes").getString()));
        }
        return model;
    }

    @Override
    public void create(Schema schema, SchemaVersion version, Model definition) {
        QuadDataAcc data = new QuadDataAcc();
        Node s = NodeFactory.createURI(schemaIri(schema.key()));
        meta(data, s, RDF_TYPE, SCHEMA_CLASS);
        meta(data, s, NAME, literal(schema.name()));
        meta(data, s, SCHEMA_TYPE, literal(schema.schemaType().name()));
        if (schema.resourceType() != null) {
            meta(data, s, RESOURCE_TYPE, literal(schema.resourceType()));
            meta(data, s, RESOURCE_TYPE_KEY, literal(ResourceType.scopeKey(schema.resourceType())));
        }
        meta(data, s, TITLE, literal(schema.title()));
        meta(data, s, DESCRIPTION, literal(schema.description()));
        meta(data, s, STATUS, literal(schema.status().name()));
        meta(data, s, LATEST_VERSION, integer(schema.latestVersion()));
        meta(data, s, CREATED, dateTime(schema.created()));
        meta(data, s, MODIFIED, dateTime(schema.modified()));
        addVersionData(data, s, schema.key(), version, definition);
        UpdateRequest request = new UpdateRequest();
        request.add(new UpdateDataInsert(data));
        client.update(request);
    }

    @Override
    public void addVersion(Schema schema, SchemaVersion version, Model definition) {
        QuadDataAcc data = new QuadDataAcc();
        Node s = NodeFactory.createURI(schemaIri(schema.key()));
        addVersionData(data, s, schema.key(), version, definition);
        UpdateRequest request = new UpdateRequest();
        stateUpdate(schema).asUpdate().getOperations().forEach(request::add);
        request.add(new UpdateDataInsert(data));
        client.update(request);
    }

    @Override
    public void updateStatus(Schema schema) {
        client.update(stateUpdate(schema).asUpdate());
    }

    @Override
    public boolean isAvailable() {
        try {
            client.ask(new ParameterizedSparqlString("ASK {}"));
            return true;
        } catch (StoreException e) {
            return false;
        }
    }

    @Override
    public String graphName(SchemaKey key, long version) {
        return contentGraphIri(key, version);
    }

    private ParameterizedSparqlString stateUpdate(Schema schema) {
        ParameterizedSparqlString update = query(
                """
                DELETE { GRAPH ?meta { ?s sm:status ?oldStatus ; sm:modified ?oldModified ; sm:latestVersion ?oldLatest } }
                INSERT { GRAPH ?meta { ?s sm:status ?newStatus ; sm:modified ?newModified ; sm:latestVersion ?newLatest } }
                WHERE { GRAPH ?meta { ?s sm:status ?oldStatus ; sm:modified ?oldModified ; sm:latestVersion ?oldLatest } }
                """);
        update.setIri("s", schemaIri(schema.key()));
        update.setLiteral("newStatus", schema.status().name());
        update.setParam("newModified", dateTime(schema.modified()));
        update.setParam("newLatest", integer(schema.latestVersion()));
        return update;
    }

    private void addVersionData(
            QuadDataAcc data, Node schemaNode, SchemaKey key, SchemaVersion version, Model definition) {
        Node v = NodeFactory.createURI(versionIri(key, version.version()));
        Node graph = NodeFactory.createURI(version.graphName());
        meta(data, v, RDF_TYPE, VERSION_CLASS);
        meta(data, v, SCHEMA, schemaNode);
        meta(data, v, VERSION, literal(version.versionString()));
        meta(data, v, VERSION_NUMBER, integer(version.version()));
        meta(data, v, CHANGELOG, literal(version.changelog()));
        meta(data, v, CREATED, dateTime(version.created()));
        meta(data, v, GRAPH_NAME, graph);
        meta(data, v, PREFIXES, literal(writePrefixes(definition.getNsPrefixMap())));
        definition.getGraph().find().forEachRemaining(triple -> data.addQuad(Quad.create(graph, triple)));
    }

    private static void meta(QuadDataAcc data, Node s, Node p, Node o) {
        data.addQuad(Quad.create(METADATA_GRAPH, Triple.create(s, p, o)));
    }

    private static ParameterizedSparqlString query(String text) {
        ParameterizedSparqlString query = new ParameterizedSparqlString(SPARQL_PREFIX + text);
        query.setParam("meta", METADATA_GRAPH);
        return query;
    }

    private static Schema toSchema(QuerySolution row) {
        return new Schema(
                row.getLiteral("name").getString(),
                SchemaType.valueOf(row.getLiteral("type").getString()),
                stringOrNull(row, "resourceType"),
                row.getLiteral("title").getString(),
                row.getLiteral("description").getString(),
                SchemaStatus.valueOf(row.getLiteral("status").getString()),
                row.getLiteral("latest").getLong(),
                instant(row.getLiteral("created")),
                instant(row.getLiteral("modified")));
    }

    private static SchemaVersion toVersion(SchemaKey key, QuerySolution row) {
        return new SchemaVersion(
                key.name(),
                key.schemaType(),
                row.getLiteral("number").getLong(),
                stringOrNull(row, "changelog"),
                instant(row.getLiteral("created")),
                row.getResource("graph").getURI());
    }

    private static String stringOrNull(QuerySolution row, String variable) {
        return row.contains(variable) ? row.getLiteral(variable).getString() : null;
    }

    private static Instant instant(Literal literal) {
        return Instant.parse(literal.getLexicalForm());
    }

    private String writePrefixes(Map<String, String> prefixes) {
        try {
            return objectMapper.writeValueAsString(prefixes);
        } catch (JsonProcessingException e) {
            throw new StoreException("Could not write the prefixes", e);
        }
    }

    private Map<String, String> readPrefixes(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
        } catch (JsonProcessingException e) {
            throw new StoreException("Could not read the stored prefixes", e);
        }
    }
}
