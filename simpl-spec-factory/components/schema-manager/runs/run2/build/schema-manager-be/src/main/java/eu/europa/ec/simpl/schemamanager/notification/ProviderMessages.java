package eu.europa.ec.simpl.schemamanager.notification;

import eu.europa.ec.simpl.schemamanager.domain.Schema;
import eu.europa.ec.simpl.schemamanager.domain.SchemaVersion;
import java.time.Instant;

/** The plain-text Provider e-mails of D25. */
public final class ProviderMessages {

    /** Subject of the e-mail about a new schema. */
    public static final String NEW_SCHEMA_SUBJECT = "SIMPL New Schema Published";

    /** Subject of the e-mail about a new version. */
    public static final String NEW_VERSION_SUBJECT = "SIMPL New Schema Version Published";

    /** Subject of the e-mail about a revoked schema. */
    public static final String REVOKED_SUBJECT = "SIMPL Schema Revoked";

    private ProviderMessages() {}

    /**
     * @param subject e-mail subject
     * @param body e-mail body
     */
    public record Message(String subject, String body) {}

    /**
     * @param schema the new schema
     * @param version its first version
     * @param at event time
     * @param followUp follow-up actions text
     * @return the e-mail about a new schema
     */
    public static Message newSchema(Schema schema, SchemaVersion version, Instant at, String followUp) {
        String body = line("Name", schema.name())
                + line("Title", schema.title())
                + line("Version", version.versionString())
                + line("Description", schema.description())
                + line("Resource Type", schema.resourceType())
                + line("Event occurrence date", at.toString())
                + line("Follow-up actions", followUp);
        return new Message(NEW_SCHEMA_SUBJECT, body);
    }

    /**
     * @param schema the schema after the new version
     * @param version the new version
     * @param at event time
     * @param followUp follow-up actions text
     * @return the e-mail about a new version
     */
    public static Message newVersion(Schema schema, SchemaVersion version, Instant at, String followUp) {
        String body = line("Name", schema.name())
                + line("Title", schema.title())
                + line("Version", version.versionString())
                + line("Description", schema.description())
                + line("Resource Type", schema.resourceType())
                + line("Changelog", version.changelog())
                + line("Event occurrence date", at.toString())
                + line("Follow-up actions", followUp);
        return new Message(NEW_VERSION_SUBJECT, body);
    }

    /**
     * @param schema the revoked schema
     * @param at event time
     * @param followUp follow-up actions text
     * @return the e-mail about a revoked schema
     */
    public static Message revoked(Schema schema, Instant at, String followUp) {
        String body = line("Name", schema.name())
                + line("Event occurrence date", at.toString())
                + line("Follow-up actions", followUp);
        return new Message(REVOKED_SUBJECT, body);
    }

    private static String line(String label, String value) {
        return label + ": " + (value == null ? "" : value) + "\n";
    }
}
