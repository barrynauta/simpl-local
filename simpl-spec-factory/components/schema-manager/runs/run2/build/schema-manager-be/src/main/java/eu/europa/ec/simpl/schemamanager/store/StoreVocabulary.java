package eu.europa.ec.simpl.schemamanager.store;

import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import org.apache.jena.datatypes.xsd.XSDDatatype;
import org.apache.jena.graph.Node;
import org.apache.jena.graph.NodeFactory;

/**
 * The logical data model in the store (PDM): IRIs of the metadata graph, schemas, versions,
 * content graphs and webhooks, and the properties used. See docs/architecture.md.
 */
final class StoreVocabulary {

    static final String NS = "urn:simpl:sm:";
    static final String SPARQL_PREFIX = "PREFIX sm: <" + NS + ">\n";
    static final Node METADATA_GRAPH = NodeFactory.createURI(NS + "graph:metadata");
    static final Node WEBHOOK_GRAPH = NodeFactory.createURI(NS + "graph:webhooks");

    static final Node RDF_TYPE = NodeFactory.createURI("http://www.w3.org/1999/02/22-rdf-syntax-ns#type");
    static final Node SCHEMA_CLASS = term("Schema");
    static final Node VERSION_CLASS = term("SchemaVersion");
    static final Node WEBHOOK_CLASS = term("Webhook");

    static final Node NAME = term("name");
    static final Node SCHEMA_TYPE = term("schemaType");
    static final Node RESOURCE_TYPE = term("resourceType");
    static final Node RESOURCE_TYPE_KEY = term("resourceTypeKey");
    static final Node TITLE = term("title");
    static final Node DESCRIPTION = term("description");
    static final Node STATUS = term("status");
    static final Node LATEST_VERSION = term("latestVersion");
    static final Node CREATED = term("created");
    static final Node MODIFIED = term("modified");
    static final Node SCHEMA = term("schema");
    static final Node VERSION = term("version");
    static final Node VERSION_NUMBER = term("versionNumber");
    static final Node CHANGELOG = term("changelog");
    static final Node GRAPH_NAME = term("graphName");
    static final Node PREFIXES = term("prefixes");
    static final Node WEBHOOK_ID = term("webhookId");
    static final Node TARGET_URL = term("targetUrl");
    static final Node EVENTS = term("events");
    static final Node FAILURE_COUNT = term("failureCount");

    private StoreVocabulary() {}

    private static Node term(String localName) {
        return NodeFactory.createURI(NS + localName);
    }

    static String schemaIri(SchemaKey key) {
        return NS + "schema:" + key.schemaType().name() + ":" + encode(key.name());
    }

    static String versionIri(SchemaKey key, long version) {
        return schemaIri(key) + ":version:" + version;
    }

    static String contentGraphIri(SchemaKey key, long version) {
        return NS + "content:" + key.schemaType().name() + ":" + encode(key.name()) + ":" + version;
    }

    static String webhookIri(String webhookId) {
        return NS + "webhook:" + encode(webhookId);
    }

    static Node literal(String value) {
        return NodeFactory.createLiteralString(value);
    }

    static Node integer(long value) {
        return NodeFactory.createLiteralDT(Long.toString(value), XSDDatatype.XSDinteger);
    }

    static Node dateTime(java.time.Instant value) {
        return NodeFactory.createLiteralDT(value.toString(), XSDDatatype.XSDdateTime);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
