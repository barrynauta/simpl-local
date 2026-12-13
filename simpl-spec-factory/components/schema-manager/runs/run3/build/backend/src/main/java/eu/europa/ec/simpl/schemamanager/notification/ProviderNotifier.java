package eu.europa.ec.simpl.schemamanager.notification;

import eu.europa.ec.simpl.schemamanager.domain.Schema;
import java.time.Instant;

/**
 * Provider notification by e-mail (D25): one e-mail per event to every Provider, for resource
 * description schemas only, after the change is stored. Never blocks or changes the API answer.
 */
public interface ProviderNotifier {

    /**
     * A new schema was stored (subject 'SIMPL New Schema Published').
     *
     * @param schema the schema after the write
     * @param occurredAt event time
     */
    void schemaCreated(Schema schema, Instant occurredAt);

    /**
     * A new version was stored (subject 'SIMPL New Schema Version Published').
     *
     * @param schema the schema after the write
     * @param occurredAt event time
     */
    void versionCreated(Schema schema, Instant occurredAt);

    /**
     * A schema was revoked (subject 'SIMPL Schema Revoked').
     *
     * @param schema the schema after the write
     * @param occurredAt event time
     */
    void schemaRevoked(Schema schema, Instant occurredAt);
}
