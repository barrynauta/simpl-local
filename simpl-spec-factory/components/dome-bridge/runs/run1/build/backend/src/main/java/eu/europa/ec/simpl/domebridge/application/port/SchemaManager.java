package eu.europa.ec.simpl.domebridge.application.port;

import eu.europa.ec.simpl.domebridge.domain.DomeSchema;
import eu.europa.ec.simpl.domebridge.domain.DomeSchemaType;

/** The Schema Manager of the agent (I7). */
public interface SchemaManager {

    /**
     * Reads the schema of a type.
     *
     * @throws SchemaManagerException for every answer other than a readable schema (D13)
     */
    DomeSchema read(DomeSchemaType type);

    /**
     * Loads a schema and returns it as the Schema Manager holds it.
     *
     * @throws SchemaManagerException for every answer other than a readable schema (D13)
     */
    DomeSchema load(DomeSchema schema);

    /** The Schema Manager could not provide or take a schema. */
    class SchemaManagerException extends RuntimeException {
        public SchemaManagerException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
