package eu.europa.ec.simpl.schemamanager.domain;

import java.util.List;

/**
 * A schema, version or webhook subscription that does not exist: 404. The two content reads use
 * the IANA not-found problem type, the other operations the Simpl one (D47).
 */
public class NotFoundException extends SchemaManagerException {

    private final boolean ianaType;

    private NotFoundException(String detail, boolean ianaType) {
        super(detail, List.of());
        this.ianaType = ianaType;
    }

    /**
     * @param detail detail text
     * @return a not-found with the type urn:problem-type:simpl:notFound
     */
    public static NotFoundException simpl(String detail) {
        return new NotFoundException(detail, false);
    }

    /**
     * @param detail detail text
     * @return a not-found with the type urn:problem-type:iana:notFound
     */
    public static NotFoundException iana(String detail) {
        return new NotFoundException(detail, true);
    }

    /** @return true when the IANA problem type applies */
    public boolean isIanaType() {
        return ianaType;
    }

    /**
     * @param name schema name
     * @return the detail text of a missing schema (OpenAPI example)
     */
    public static String schemaDetail(String name) {
        return "Schema with name '" + name + "' was not found";
    }
}
