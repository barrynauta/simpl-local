package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.InvalidRequestException;
import eu.europa.ec.simpl.schemamanager.domain.ResourceType;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.vocabulary.RDF;
import org.springframework.stereotype.Component;

/**
 * Stage 4 of schema validation for resource description schemas (D19, check not enrich): the
 * prefixes, exactly one offering shape of the expected resource type, its target class, its five
 * links and the default properties of its sub-shapes.
 */
@Component
public class DefaultPropertiesValidator {

    /** Detail prefix of default property errors (D22). */
    public static final String PREFIX = "Default Properties Error: ";

    static final String CODE = "defaultPropertyMissing";

    /** Prefixes that must be declared; a null namespace means any namespace is accepted. */
    static final Map<String, Set<String>> REQUIRED_PREFIXES = requiredPrefixes();

    static final List<String> OFFERING_LINKS = List.of(
            "generalServiceProperties", "providerInformation", "servicePolicy", "edcRegistration", "edcConnector");

    private static Map<String, Set<String>> requiredPrefixes() {
        Map<String, Set<String>> prefixes = new LinkedHashMap<>();
        prefixes.put("gax-validation", null);
        prefixes.put("rdf", Set.of("http://www.w3.org/1999/02/22-rdf-syntax-ns#"));
        prefixes.put("sh", Set.of("http://www.w3.org/ns/shacl#"));
        prefixes.put("simpl", null);
        prefixes.put("skos", Set.of("http://www.w3.org/2004/02/skos/core#"));
        prefixes.put("xsd", Set.of("http://www.w3.org/2001/XMLSchema#"));
        prefixes.put("dcterms", Set.of("http://purl.org/dc/terms/"));
        prefixes.put("schema", Set.of("http://schema.org/", "https://schema.org/"));
        return prefixes;
    }

    /**
     * @param model the parsed schema definition with its prefixes
     * @param expected the resource type of the request (create) or of the stored schema (new version)
     * @throws InvalidRequestException with detail 'Default Properties Error: ...' on the first failing step
     */
    public void validate(Model model, ResourceType expected) {
        failIfAny(checkPrefixes(model));
        Resource shape = findOfferingShape(model, expected);
        failIfAny(checkOfferingShape(model, shape, expected));
        failIfAny(checkDefaultProperties(model));
    }

    private static void failIfAny(List<ValidationIssue> issues) {
        if (!issues.isEmpty()) {
            throw new InvalidRequestException(PREFIX + issues.get(0).description(), issues);
        }
    }

    List<ValidationIssue> checkPrefixes(Model model) {
        List<ValidationIssue> issues = new ArrayList<>();
        Map<String, String> declared = model.getNsPrefixMap();
        REQUIRED_PREFIXES.forEach((prefix, namespaces) -> {
            String namespace = declared.get(prefix);
            if (namespace == null) {
                issues.add(issue("the prefix '" + prefix + "' is not declared", "prefix '" + prefix + "'"));
            } else if (namespaces != null && !namespaces.contains(namespace)) {
                issues.add(issue(
                        "the prefix '" + prefix + "' must be bound to " + String.join(" or ", namespaces),
                        "prefix '" + prefix + "' -> '" + namespace + "'"));
            }
        });
        return issues;
    }

    private Resource findOfferingShape(Model model, ResourceType expected) {
        Set<Resource> shapes = new HashSet<>();
        model.listSubjects().forEachRemaining(subject -> {
            if (subject.isURIResource()
                    && ResourceType.fromOfferingShapeName(localName(subject.getURI()))
                            .isPresent()) {
                shapes.add(subject);
            }
        });
        if (shapes.size() != 1) {
            String text = shapes.isEmpty()
                    ? "the schema definition declares no offering shape (" + expected.offeringShapeName() + ")"
                    : "the schema definition declares " + shapes.size() + " offering shapes, exactly one is allowed";
            failIfAny(List.of(issue(text, "offering shape")));
        }
        Resource shape = shapes.iterator().next();
        ResourceType declared =
                ResourceType.fromOfferingShapeName(localName(shape.getURI())).orElseThrow();
        if (declared != expected) {
            failIfAny(List.of(issue(
                    "the offering shape " + localName(shape.getURI()) + " does not match the resource type "
                            + expected.value(),
                    localName(shape.getURI()))));
        }
        return shape;
    }

    List<ValidationIssue> checkOfferingShape(Model model, Resource shape, ResourceType expected) {
        List<ValidationIssue> issues = new ArrayList<>();
        String shapeName = localName(shape.getURI());
        if (!model.contains(shape, RDF.type, ShaclTerms.NODE_SHAPE)) {
            issues.add(issue("the offering shape " + shapeName + " is not a sh:NodeShape", shapeName));
        }
        String simplNs = model.getNsPrefixURI("simpl");
        boolean targetsOffering = model.listObjectsOfProperty(shape, ShaclTerms.TARGET_CLASS).toList().stream()
                .filter(RDFNode::isURIResource)
                .map(node -> node.asResource().getURI())
                .anyMatch(uri -> uri.equals(simplNs + expected.offeringClassName()));
        if (!targetsOffering) {
            issues.add(issue(
                    "the offering shape " + shapeName + " does not target simpl:" + expected.offeringClassName(),
                    shapeName + " sh:targetClass"));
        }
        Set<String> links = new HashSet<>();
        model.listObjectsOfProperty(shape, ShaclTerms.PROPERTY).forEachRemaining(property -> {
            if (property.isResource()) {
                pathsOf(model, property.asResource()).forEach(path -> links.add(lower(localName(path))));
            }
        });
        for (String link : OFFERING_LINKS) {
            if (!links.contains(lower(link))) {
                issues.add(issue(
                        "the offering shape " + shapeName + " lacks the default property " + link,
                        shapeName + " sh:property " + link));
            }
        }
        return issues;
    }

    List<ValidationIssue> checkDefaultProperties(Model model) {
        Set<String> paths = new HashSet<>();
        model.listStatements(null, ShaclTerms.PATH, (RDFNode) null)
                .mapWith(Statement::getObject)
                .filterKeep(RDFNode::isURIResource)
                .forEachRemaining(node -> paths.add(node.asResource().getURI()));
        Set<String> localNames = new HashSet<>();
        paths.forEach(path -> localNames.add(lower(localName(path))));
        List<ValidationIssue> issues = new ArrayList<>();
        if (!localNames.contains("offeringtype")) {
            issues.add(issue("the default property offeringType is missing", "sh:path offeringType"));
        }
        String schemaNs = model.getNsPrefixURI("schema");
        if (!paths.contains(schemaNs + "version")) {
            issues.add(issue("the default property schema:version is missing", "sh:path schema:version"));
        }
        String dctermsNs = model.getNsPrefixURI("dcterms");
        if (!paths.contains(dctermsNs + "identifier")) {
            issues.add(issue("the default property dcterms:identifier is missing", "sh:path dcterms:identifier"));
        }
        return issues;
    }

    private static List<String> pathsOf(Model model, Resource propertyShape) {
        return model.listObjectsOfProperty(propertyShape, ShaclTerms.PATH).toList().stream()
                .filter(RDFNode::isURIResource)
                .map(node -> node.asResource().getURI())
                .toList();
    }

    static String localName(String uri) {
        int cut = Math.max(uri.lastIndexOf('#'), Math.max(uri.lastIndexOf('/'), uri.lastIndexOf(':')));
        return cut >= 0 ? uri.substring(cut + 1) : uri;
    }

    private static String lower(String value) {
        return value.toLowerCase(Locale.ROOT);
    }

    private static ValidationIssue issue(String description, String location) {
        return new ValidationIssue(CODE, description, location);
    }
}
