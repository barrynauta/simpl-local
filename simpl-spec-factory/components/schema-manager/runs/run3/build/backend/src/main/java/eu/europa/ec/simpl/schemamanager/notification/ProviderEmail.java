package eu.europa.ec.simpl.schemamanager.notification;

import eu.europa.ec.simpl.schemamanager.domain.Schema;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/**
 * The text of a Provider e-mail (D25): subject and plain-text body lines.
 *
 * @param subject subject
 * @param body plain-text body
 */
public record ProviderEmail(String subject, String body) {

    public static final String SUBJECT_PUBLISHED = "SIMPL New Schema Published";
    public static final String SUBJECT_VERSION = "SIMPL New Schema Version Published";
    public static final String SUBJECT_REVOKED = "SIMPL Schema Revoked";

    private static final DateTimeFormatter DATE = DateTimeFormatter.ISO_INSTANT.withZone(ZoneOffset.UTC);

    /**
     * E-mail for a new schema.
     *
     * @param schema the schema
     * @param occurredAt event time
     * @param followUp follow-up actions text
     * @return the e-mail
     */
    public static ProviderEmail published(Schema schema, Instant occurredAt, String followUp) {
        String body = line("Name", schema.name())
                + line("Title", schema.title())
                + line("Version", Long.toString(schema.latestVersion()))
                + line("Description", schema.description())
                + line("Resource Type", schema.resourceType())
                + line("Event occurrence date", DATE.format(occurredAt))
                + line("Follow-up actions", followUp);
        return new ProviderEmail(SUBJECT_PUBLISHED, body);
    }

    /**
     * E-mail for a new version.
     *
     * @param schema the schema
     * @param occurredAt event time
     * @param followUp follow-up actions text
     * @return the e-mail
     */
    public static ProviderEmail version(Schema schema, Instant occurredAt, String followUp) {
        String body = line("Name", schema.name())
                + line("Title", schema.title())
                + line("Version", Long.toString(schema.latestVersion()))
                + line("Description", schema.description())
                + line("Resource Type", schema.resourceType())
                + line("Changelog", schema.latestChangelog())
                + line("Event occurrence date", DATE.format(occurredAt))
                + line("Follow-up actions", followUp);
        return new ProviderEmail(SUBJECT_VERSION, body);
    }

    /**
     * E-mail for a revoked schema.
     *
     * @param schema the schema
     * @param occurredAt event time
     * @return the e-mail
     */
    public static ProviderEmail revoked(Schema schema, Instant occurredAt) {
        String body = line("Name", schema.name()) + line("Event occurrence date", DATE.format(occurredAt));
        return new ProviderEmail(SUBJECT_REVOKED, body);
    }

    private static String line(String label, String value) {
        return label + ": " + (value == null ? "" : value) + "\n";
    }
}
