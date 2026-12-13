package eu.europa.ec.simpl.schemamanager.store;

import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import java.time.Instant;
import org.apache.jena.datatypes.xsd.XSDDatatype;
import org.apache.jena.graph.Node;
import org.apache.jena.graph.NodeFactory;
import org.apache.jena.graph.Triple;
import org.apache.jena.query.QuerySolution;
import org.apache.jena.rdf.model.Literal;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.riot.out.NodeFmtLib;

/**
 * SPARQL terms of the store layout. Every value from a request is written with {@link NodeFmtLib},
 * which escapes it, so no request value is ever interpreted as SPARQL (OWASP-04).
 */
final class Sparql {

    static final String NS = "https://w3id.org/simpl/schema-manager#";
    static final String CATALOG = "urn:simpl:schema-manager:catalog";
    static final String PREFIXES = "PREFIX sm: <" + NS + ">\nPREFIX xsd: <http://www.w3.org/2001/XMLSchema#>\n";
    static final String SCHEMA_IRI_PREFIX = "urn:simpl:schema-manager:schema:";
    static final String WEBHOOK_IRI_PREFIX = "urn:simpl:schema-manager:webhook:";

    private Sparql() {}

    static String schemaIri(SchemaKey key) {
        return SCHEMA_IRI_PREFIX + key.schemaType().name() + ":" + key.name();
    }

    static String versionIri(SchemaKey key, long version) {
        return schemaIri(key) + "/version/" + version;
    }

    static String iri(String iri) {
        return NodeFmtLib.strNT(NodeFactory.createURI(iri));
    }

    static String lit(String value) {
        return NodeFmtLib.strNT(NodeFactory.createLiteralString(value));
    }

    static String integer(long value) {
        return NodeFmtLib.strNT(NodeFactory.createLiteralDT(Long.toString(value), XSDDatatype.XSDinteger));
    }

    static String dateTime(Instant instant) {
        return NodeFmtLib.strNT(NodeFactory.createLiteralDT(instant.toString(), XSDDatatype.XSDdateTime));
    }

    /**
     * Writes the triples of a graph as an INSERT template body; blank nodes keep their labels so they
     * become fresh blank nodes of the stored graph.
     *
     * @param model the graph
     * @return the triples, one per line
     */
    static String triples(Model model) {
        StringBuilder builder = new StringBuilder();
        model.getGraph().find().forEachRemaining(triple -> builder.append(triple(triple))
                .append(" .\n"));
        return builder.toString();
    }

    private static String triple(Triple triple) {
        return node(triple.getSubject()) + " " + node(triple.getPredicate()) + " " + node(triple.getObject());
    }

    private static String node(Node node) {
        if (node.isBlank()) {
            return "_:b" + Integer.toHexString(node.getBlankNodeLabel().hashCode()) + "x"
                    + sanitiseLabel(node.getBlankNodeLabel());
        }
        return NodeFmtLib.strNT(node);
    }

    private static String sanitiseLabel(String label) {
        return label.replaceAll("[^A-Za-z0-9]", "");
    }

    static String string(QuerySolution row, String name) {
        RDFNode node = row.get(name);
        return node == null ? null : node.asLiteral().getLexicalForm();
    }

    static long number(QuerySolution row, String name) {
        Literal literal = row.getLiteral(name);
        return literal == null ? 0 : literal.getLong();
    }

    static Instant instant(QuerySolution row, String name) {
        RDFNode node = row.get(name);
        return node == null ? null : Instant.parse(node.asLiteral().getLexicalForm());
    }
}
