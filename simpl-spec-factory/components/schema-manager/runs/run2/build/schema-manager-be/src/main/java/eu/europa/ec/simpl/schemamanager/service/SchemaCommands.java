package eu.europa.ec.simpl.schemamanager.service;

import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaKey;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import eu.europa.ec.simpl.schemamanager.domain.ValidationIssue;
import java.util.List;

/** Commands and results of the schema service. */
public final class SchemaCommands {

    private SchemaCommands() {}

    /**
     * POST /schemas, after the request parameter checks.
     *
     * @param name schema name
     * @param title title
     * @param description description
     * @param schemaType schema type
     * @param resourceType resource type as sent; null for SEARCH
     * @param fileName original file name
     * @param content file content
     */
    public record CreateSchema(
            String name,
            String title,
            String description,
            SchemaType schemaType,
            String resourceType,
            String fileName,
            byte[] content) {}

    /**
     * POST /schemas/{schemaName}/versions, after the request parameter checks.
     *
     * @param key the schema key
     * @param changelog changelog
     * @param fileName original file name
     * @param content file content
     */
    public record CreateVersion(SchemaKey key, String changelog, String fileName, byte[] content) {}

    /**
     * Result of a create or a new version.
     *
     * @param schema the schema after the write
     * @param version the created version
     * @param warnings semantic validation warnings
     */
    public record WriteResult(Schema schema, SchemaVersion version, List<ValidationIssue> warnings) {}

    /**
     * The Turtle content of a version.
     *
     * @param version the version
     * @param turtle serialised schema definition
     */
    public record VersionContent(SchemaVersion version, byte[] turtle) {}
}
