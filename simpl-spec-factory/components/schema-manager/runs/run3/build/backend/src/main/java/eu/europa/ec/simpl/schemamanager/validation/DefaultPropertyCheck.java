package eu.europa.ec.simpl.schemamanager.validation;

import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.ResourceType;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.RDFNode;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.shacl.vocabulary.SHACL;
import org.apache.jena.vocabulary.RDF;
import org.springframework.stereotype.Component;

/**
 * Check (4) of D22 for resource description schemas: the default property check of D19. Simpl-Open
 * checks, it does not enrich. The order of the sub-checks is the order of D19: prefixes, offering
 * shape, then the links and default properties of the offering shape.
 */
@Component
public class DefaultPropertyCheck {

    static final String PREFIX = "Default Properties Error: ";
    static final String ISSUE_CODE = "defaultPropertyMissing";

    /** Prefixes every resource description schema declares (D19 (1)); null = any namespace. */
    private static final Map<String, Set<String>> REQUIRED_PREFIXES = requiredPrefixes();

    /** The five links of the offering shape (D19 (3)). */
    static final List<String> OFFERING_LINKS = List.of(
            "generalServiceProperties", "providerInformation", "servicePolicy", "edcRegistration", "edcConnector");

    /** Default properties of the sub-shapes (D19 (3), SIMPL-26105 UUID and version). */
    static final List<String> DEFAULT_PROPERTIES = List.of("offeringType", "version", "identifier");

    private static Map<String, Set<String>> requiredPrefixes() {
        Map<String, Set<String>> prefixes = new LinkedHashMap<>();
        prefixes.put("gax-validation", Set.of());
        prefixes.put("rdf", Set.of("http://www.w3.org/1999/02/22-rdf-syntax-ns#"));
        prefixes.put("sh", Set.of("http://www.w3.org/ns/shacl#"));
        prefixes.put("simpl", Set.of());
        prefixes.put("skos", Set.of("http://www.w3.org/2004/02/skos/core#"));
        prefixes.put("xsd", Set.of("http://www.w3.org/2001/XMLSchema#"));
        prefixes.put("dcterms", Set.of("http://purl.org/dc/terms/", "https://purl.org/dc/terms/"));
        prefixes.put("schema", Set.of("http://schema.org/", "https://schema.org/"));
        return prefixes;
    }

    /**
     * Runs the default property check.
     *
     * @param model the parsed schema definition with its prefixes
     * @param expected the resource type of the request (create) or of the stored schema (new version)
     * @throws ProblemException 400 with detail 'Default Properties Error: ...'
     */
    public void check(Model model, ResourceType expected) {
        checkPrefixes(model);
        Resource shape = findOfferingShape(model, expected);
        checkOfferingShape(model, shape, expected);
    }

    private static void checkPrefixes(Model model) {
        Map<String, String> declared = model.getNsPrefixMap();
        List<String> missing = new ArrayList<>();
        REQUIRED_PREFIXES.forEach((prefix, namespaces) -> {
            String namespace = declared.get(prefix);
            if (namespace == null || !namespaces.isEmpty() && !namespaces.contains(namespace)) {
                missing.add(prefix);
            }
        });
        if (!missing.isEmpty()) {
            String message = "the schema definition does not declare the prefix(es) " + String.join(", ", missing)
                    + " with the expected namespace.";
            throw failure(message, "prefixes");
        }
    }

    private static Resource findOfferingShape(Model model, ResourceType expected) {
        List<Resource> offeringShapes = model.listSubjects().toList().stream()
                .filter(Resource::isURIResource)
                .filter(subject -> ResourceType.fromOfferingShapeName(localName(subject.getURI()))
                        .isPresent())
                .toList();
        if (offeringShapes.size() != 1) {
            throw failure(
                    "the schema definition must contain exactly one offering shape (DataOfferingShape, "
                            + "ApplicationOfferingShape or InfrastructureOfferingShape), found " + offeringShapes.size()
                            + ".",
                    "offering shape");
        }
        Resource shape = offeringShapes.get(0);
        Optional<ResourceType> declared = ResourceType.fromOfferingShapeName(localName(shape.getURI()));
        if (declared.orElseThrow() != expected) {
            throw failure(
                    "the offering shape " + localName(shape.getURI()) + " does not match the resource type "
                            + expected.label() + "; expected " + expected.offeringShapeName() + ".",
                    shape.getURI());
        }
        return shape;
    }

    private static void checkOfferingShape(Model model, Resource shape, ResourceType expected) {
        if (!shape.hasProperty(RDF.type, model.createResource(SHACL.NodeShape.getURI()))) {
            throw failure("the offering shape is not a sh:NodeShape.", shape.getURI());
        }
        boolean targetsOffering =
                shape.listProperties(model.createProperty(SHACL.targetClass.getURI())).toList().stream()
                        .map(Statement::getObject)
                        .filter(RDFNode::isURIResource)
                        .anyMatch(target -> expected.offeringClassName()
                                .equals(localName(target.asResource().getURI())));
        if (!targetsOffering) {
            throw failure(
                    "the offering shape does not target simpl:" + expected.offeringClassName() + ".", shape.getURI());
        }
        Set<String> shapeLinks = propertyPathNames(model, shape);
        List<String> missingLinks = OFFERING_LINKS.stream()
                .filter(link -> !shapeLinks.contains(link))
                .toList();
        if (!missingLinks.isEmpty()) {
            throw failure(
                    "the offering shape misses the default propert(ies) " + String.join(", ", missingLinks) + ".",
                    shape.getURI());
        }
        Set<String> allPaths = allPathNames(model);
        List<String> missingDefaults = DEFAULT_PROPERTIES.stream()
                .filter(property -> !allPaths.contains(property))
                .toList();
        if (!missingDefaults.isEmpty()) {
            throw failure(
                    "the schema definition misses the default propert(ies) " + String.join(", ", missingDefaults) + ".",
                    "sub-shapes");
        }
    }

    private static Set<String> propertyPathNames(Model model, Resource shape) {
        return shape.listProperties(model.createProperty(SHACL.property.getURI())).toList().stream()
                .map(Statement::getObject)
                .filter(RDFNode::isResource)
                .map(RDFNode::asResource)
                .flatMap(property ->
                        property.listProperties(model.createProperty(SHACL.path.getURI())).toList().stream())
                .map(Statement::getObject)
                .filter(RDFNode::isURIResource)
                .map(path -> localName(path.asResource().getURI()))
                .collect(Collectors.toSet());
    }

    private static Set<String> allPathNames(Model model) {
        return model.listObjectsOfProperty(model.createProperty(SHACL.path.getURI())).toList().stream()
                .filter(RDFNode::isURIResource)
                .map(path -> localName(path.asResource().getURI()))
                .collect(Collectors.toSet());
    }

    static String localName(String iri) {
        int cut = Math.max(iri.lastIndexOf('#'), Math.max(iri.lastIndexOf('/'), iri.lastIndexOf(':')));
        return cut < 0 ? iri : iri.substring(cut + 1);
    }

    private static ProblemException failure(String message, String location) {
        return ProblemException.badRequest(
                PREFIX + message, List.of(new ValidationIssue(ISSUE_CODE, message, location)));
    }
}
