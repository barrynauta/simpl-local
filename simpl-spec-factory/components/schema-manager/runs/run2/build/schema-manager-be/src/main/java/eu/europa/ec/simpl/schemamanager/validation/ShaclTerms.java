package eu.europa.ec.simpl.schemamanager.validation;

import org.apache.jena.rdf.model.Property;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.ResourceFactory;

/** SHACL terms used by the checks. */
final class ShaclTerms {

    static final String NS = "http://www.w3.org/ns/shacl#";
    static final Resource NODE_SHAPE = ResourceFactory.createResource(NS + "NodeShape");
    static final Property TARGET_CLASS = ResourceFactory.createProperty(NS, "targetClass");
    static final Property PROPERTY = ResourceFactory.createProperty(NS, "property");
    static final Property PATH = ResourceFactory.createProperty(NS, "path");

    private ShaclTerms() {}
}
