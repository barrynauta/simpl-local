package eu.europa.ec.simpl.schemamanager.store;

import static eu.europa.ec.simpl.schemamanager.store.Sparql.CATALOG;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.PREFIXES;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.dateTime;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.instant;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.integer;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.iri;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.lit;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.number;
import static eu.europa.ec.simpl.schemamanager.store.Sparql.string;

import eu.europa.ec.simpl.schemamanager.domain.PageResult;
import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import eu.europa.ec.simpl.schemamanager.domain.SchemaLifecycle;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.apache.jena.query.QuerySolution;
import org.apache.jena.rdf.model.Model;
import org.springframework.stereotype.Repository;

/**
 * The schemas in Apache Jena Fuseki. Layout: the catalog graph holds one sm:Schema and one
 * sm:SchemaVersion resource per version; each version's schema definition is a named graph whose
 * name is the version URI (glossary, named graph).
 */
@Repository
public class FusekiSchemaRepository implements SchemaRepository {

    private static final String SCHEMA_COLUMNS = "?name ?type ?rt ?title ?desc ?status ?lv ?cl ?created ?modified";
    private static final String PREFIX_SEPARATOR = "\t";

    private final StoreClient store;

    public FusekiSchemaRepository(StoreClient store) {
        this.store = store;
    }

    @Override
    public Optional<Schema> find(SchemaKey key) {
        String query = PREFIXES + "SELECT " + SCHEMA_COLUMNS + " WHERE { GRAPH " + iri(CATALOG) + " { " + "BIND("
                + iri(Sparql.schemaIri(key)) + " AS ?s) " + schemaPattern() + " } }";
        return store.select(query, FusekiSchemaRepository::toSchema).stream().findFirst();
    }

    private static String schemaPattern() {
        return "?s a sm:Schema ; sm:name ?name ; sm:schemaType ?type ; sm:title ?title ; sm:description ?desc ; "
                + "sm:status ?status ; sm:latestVersion ?lv ; sm:created ?created ; sm:modified ?modified . "
                + "OPTIONAL { ?s sm:resourceType ?rt } "
                + "OPTIONAL { ?lvr sm:ofSchema ?s ; sm:versionNumber ?lv ; sm:changelog ?cl } ";
    }

    private static Schema toSchema(QuerySolution row) {
        return new Schema(
                string(row, "name"),
                SchemaType.valueOf(string(row, "type")),
                string(row, "rt"),
                string(row, "title"),
                string(row, "desc"),
                SchemaStatus.valueOf(string(row, "status")),
                number(row, "lv"),
                string(row, "cl"),
                instant(row, "created"),
                instant(row, "modified"));
    }

    @Override
    public boolean isPublishedInScope(String scope, SchemaKey exclude) {
        String excluded = exclude == null ? "" : " FILTER(?o != " + iri(Sparql.schemaIri(exclude)) + ")";
        return store.ask(PREFIXES + "ASK { GRAPH " + iri(CATALOG) + " { ?o sm:scope " + lit(scope)
                + " ; sm:status \"PUBLISHED\" ." + excluded + " } }");
    }

    @Override
    public PageResult<Schema> list(
            SchemaType schemaType, SchemaStatus status, String resourceType, int page, int pageSize) {
        StringBuilder filter = new StringBuilder("?s sm:schemaType " + lit(schemaType.name()) + " . ");
        if (status != null) {
            filter.append("?s sm:status ").append(lit(status.name())).append(" . ");
        }
        if (resourceType != null) {
            filter.append("?s sm:resourceType ?frt . FILTER(LCASE(STR(?frt)) = ")
                    .append(lit(resourceType.toLowerCase(Locale.ROOT)))
                    .append(") ");
        }
        String where = " WHERE { GRAPH " + iri(CATALOG) + " { " + schemaPattern() + filter + " } }";
        long total = count(PREFIXES + "SELECT (COUNT(DISTINCT ?s) AS ?n)" + where);
        long offset = (long) (page - 1) * pageSize;
        List<Schema> items = offset >= total
                ? List.of()
                : store.select(
                        PREFIXES + "SELECT " + SCHEMA_COLUMNS + where + " ORDER BY ?name LIMIT " + pageSize + " OFFSET "
                                + offset,
                        FusekiSchemaRepository::toSchema);
        return new PageResult<>(items, page, pageSize, total);
    }

    private long count(String query) {
        return store.select(query, row -> number(row, "n")).stream().findFirst().orElse(0L);
    }

    @Override
    public PageResult<SchemaVersion> listVersions(SchemaKey key, int page, int pageSize) {
        String where = " WHERE { GRAPH " + iri(CATALOG) + " { ?v sm:ofSchema " + iri(Sparql.schemaIri(key))
                + " ; sm:versionNumber ?vn ; sm:created ?created . OPTIONAL { ?v sm:changelog ?cl } } }";
        long total = count(PREFIXES + "SELECT (COUNT(DISTINCT ?v) AS ?n)" + where);
        long offset = (long) (page - 1) * pageSize;
        List<SchemaVersion> items = offset >= total
                ? List.of()
                : store.select(
                        PREFIXES + "SELECT ?v ?vn ?cl ?created" + where + " ORDER BY STR(?v) LIMIT " + pageSize
                                + " OFFSET " + offset,
                        row -> toVersion(key, row));
        return new PageResult<>(items, page, pageSize, total);
    }

    private static SchemaVersion toVersion(SchemaKey key, QuerySolution row) {
        return new SchemaVersion(
                key.name(),
                key.schemaType(),
                number(row, "vn"),
                string(row, "cl"),
                instant(row, "created"),
                row.getResource("v").getURI());
    }

    @Override
    public Optional<SchemaVersion> findVersion(SchemaKey key, String version) {
        String query = PREFIXES + "SELECT ?v ?vn ?cl ?created WHERE { GRAPH " + iri(CATALOG) + " { ?v sm:ofSchema "
                + iri(Sparql.schemaIri(key)) + " ; sm:version " + lit(version)
                + " ; sm:versionNumber ?vn ; sm:created ?created . OPTIONAL { ?v sm:changelog ?cl } } }";
        return store.select(query, row -> toVersion(key, row)).stream().findFirst();
    }

    @Override
    public Model content(SchemaVersion version) {
        Model model =
                store.construct("CONSTRUCT { ?s ?p ?o } WHERE { GRAPH " + iri(version.graphName()) + " { ?s ?p ?o } }");
        List<String> prefixes = store.select(
                PREFIXES + "SELECT ?p WHERE { GRAPH " + iri(CATALOG) + " { " + iri(version.graphName())
                        + " sm:prefix ?p } }",
                row -> string(row, "p"));
        for (String mapping : prefixes) {
            int cut = mapping.indexOf(PREFIX_SEPARATOR);
            if (cut >= 0) {
                model.setNsPrefix(mapping.substring(0, cut), mapping.substring(cut + 1));
            }
        }
        return model;
    }

    @Override
    public Schema create(Schema schema, String changelog, Model content, Instant now) {
        SchemaKey key = schema.key();
        String schemaIri = iri(Sparql.schemaIri(key));
        String versionIri = iri(Sparql.versionIri(key, 1));
        String token = UUID.randomUUID().toString();
        String resourceType = schema.resourceType() == null
                ? ""
                : schemaIri + " sm:resourceType " + lit(schema.resourceType()) + " .\n";
        String searchCondition = key.schemaType() == SchemaType.SEARCH
                ? "FILTER NOT EXISTS { GRAPH " + iri(CATALOG)
                        + " { ?other sm:scope \"SEARCH\" ; sm:status \"PUBLISHED\" } }\n"
                : "";
        String update = PREFIXES + "INSERT {\n GRAPH " + iri(CATALOG) + " {\n"
                + schemaIri + " a sm:Schema ; sm:name " + lit(schema.name()) + " ; sm:schemaType "
                + lit(key.schemaType().name()) + " ; sm:scope " + lit(schema.scope()) + " ; sm:title "
                + lit(schema.title()) + " ; sm:description " + lit(schema.description())
                + " ; sm:status ?status ; sm:latestVersion " + integer(1) + " ; sm:created " + dateTime(now)
                + " ; sm:modified " + dateTime(now) + " ; sm:createToken " + lit(token) + " .\n"
                + resourceType
                + versionResource(schemaIri, versionIri, 1, changelog, content, now, token)
                + " }\n GRAPH " + versionIri + " {\n" + Sparql.triples(content) + " }\n}\nWHERE {\n"
                + "FILTER NOT EXISTS { GRAPH " + iri(CATALOG) + " { " + schemaIri + " a sm:Schema } }\n"
                + searchCondition
                + "BIND(IF(EXISTS { GRAPH " + iri(CATALOG) + " { ?o sm:scope " + lit(schema.scope())
                + " ; sm:status \"PUBLISHED\" } }, \"REVOKED\", \"PUBLISHED\") AS ?status)\n}";
        store.update(update);
        Optional<String> storedToken = token(Sparql.schemaIri(key));
        if (storedToken.isEmpty()) {
            if (find(key).isPresent()) {
                throw nameConflict(schema.name());
            }
            throw ProblemException.conflict(SchemaLifecycle.SEARCH_PUBLISHED_CONFLICT);
        }
        if (!storedToken.get().equals(token)) {
            throw nameConflict(schema.name());
        }
        return find(key).orElseThrow(() -> new IllegalStateException("Created schema not found"));
    }

    static ProblemException nameConflict(String name) {
        return ProblemException.conflict("Schema with name '" + name + "' already exists");
    }

    private Optional<String> token(String subjectIri) {
        return store
                .select(
                        PREFIXES + "SELECT ?t WHERE { GRAPH " + iri(CATALOG) + " { " + iri(subjectIri)
                                + " sm:createToken ?t } }",
                        row -> string(row, "t"))
                .stream()
                .findFirst();
    }

    private static String versionResource(
            String schemaIri,
            String versionIri,
            long version,
            String changelog,
            Model content,
            Instant now,
            String token) {
        StringBuilder builder = new StringBuilder();
        builder.append(versionIri)
                .append(" a sm:SchemaVersion ; sm:ofSchema ")
                .append(schemaIri)
                .append(" ; sm:versionNumber ")
                .append(integer(version))
                .append(" ; sm:version ")
                .append(lit(Long.toString(version)))
                .append(" ; sm:changelog ")
                .append(lit(changelog))
                .append(" ; sm:created ")
                .append(dateTime(now))
                .append(" ; sm:createToken ")
                .append(lit(token));
        for (Map.Entry<String, String> prefix : content.getNsPrefixMap().entrySet()) {
            builder.append(" ; sm:prefix ").append(lit(prefix.getKey() + PREFIX_SEPARATOR + prefix.getValue()));
        }
        return builder.append(" .\n").toString();
    }

    @Override
    public Schema addVersion(Schema schema, long nextVersion, String changelog, Model content, Instant now) {
        SchemaKey key = schema.key();
        String schemaIri = iri(Sparql.schemaIri(key));
        String versionIri = iri(Sparql.versionIri(key, nextVersion));
        String token = UUID.randomUUID().toString();
        String searchCondition = key.schemaType() == SchemaType.SEARCH ? "FILTER(?new = \"PUBLISHED\")\n" : "";
        String update = PREFIXES + "DELETE { GRAPH " + iri(CATALOG) + " { " + schemaIri
                + " sm:latestVersion ?lv ; sm:status ?old ; sm:modified ?mod } }\n"
                + "INSERT {\n GRAPH " + iri(CATALOG) + " {\n" + schemaIri + " sm:latestVersion " + integer(nextVersion)
                + " ; sm:status ?new ; sm:modified " + dateTime(now) + " .\n"
                + versionResource(schemaIri, versionIri, nextVersion, changelog, content, now, token)
                + " }\n GRAPH " + versionIri + " {\n" + Sparql.triples(content) + " }\n}\nWHERE {\n"
                + "GRAPH " + iri(CATALOG) + " { " + schemaIri
                + " sm:latestVersion ?lv ; sm:status ?old ; sm:modified ?mod ; sm:scope ?scope . FILTER(?lv = "
                + integer(schema.latestVersion()) + ") }\n"
                + "FILTER NOT EXISTS { GRAPH " + iri(CATALOG) + " { " + versionIri + " a sm:SchemaVersion } }\n"
                + "BIND(EXISTS { GRAPH " + iri(CATALOG)
                + " { ?o sm:scope ?scope ; sm:status \"PUBLISHED\" . FILTER(?o != "
                + schemaIri + ") } } AS ?otherPublished)\n"
                + "BIND(IF(?old = \"PUBLISHED\" || !?otherPublished, \"PUBLISHED\", \"REVOKED\") AS ?new)\n"
                + searchCondition
                + "}";
        store.update(update);
        Optional<String> storedToken = token(Sparql.versionIri(key, nextVersion));
        if (storedToken.isPresent() && storedToken.get().equals(token)) {
            return find(key).orElseThrow(() -> new IllegalStateException("Versioned schema not found"));
        }
        Schema current = find(key).orElseThrow(() -> ProblemException.notFound(notFoundDetail(key.name())));
        if (current.latestVersion() != schema.latestVersion()) {
            throw ProblemException.conflict("Schema with version '" + nextVersion + "' already exists.");
        }
        throw ProblemException.conflict(SchemaLifecycle.SEARCH_PUBLISHED_CONFLICT);
    }

    static String notFoundDetail(String name) {
        return "Schema with name '" + name + "' was not found";
    }

    @Override
    public Schema revoke(SchemaKey key, Instant now) {
        String schemaIri = iri(Sparql.schemaIri(key));
        String token = UUID.randomUUID().toString();
        String update = PREFIXES + "DELETE { GRAPH " + iri(CATALOG) + " { " + schemaIri
                + " sm:status \"PUBLISHED\" ; sm:modified ?m ; sm:revokeToken ?t } }\n"
                + "INSERT { GRAPH " + iri(CATALOG) + " { " + schemaIri + " sm:status \"REVOKED\" ; sm:modified "
                + dateTime(now) + " ; sm:revokeToken " + lit(token) + " } }\n"
                + "WHERE { GRAPH " + iri(CATALOG) + " { " + schemaIri
                + " sm:status \"PUBLISHED\" ; sm:modified ?m . OPTIONAL { " + schemaIri + " sm:revokeToken ?t } } }";
        store.update(update);
        boolean mine = store.ask(PREFIXES + "ASK { GRAPH " + iri(CATALOG) + " { " + schemaIri + " sm:revokeToken "
                + lit(token) + " } }");
        Schema current = find(key).orElseThrow(() -> ProblemException.notFound(notFoundDetail(key.name())));
        if (!mine) {
            SchemaLifecycle.checkRevoke(current.status());
        }
        return current;
    }
}
