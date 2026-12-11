package eu.europa.ec.simpl.schemamanager.domain;

import java.util.List;

/** A webhook subscription with an unknown event type: 406 Not Acceptable (OpenAPI, D29). */
public class UnsupportedEventTypeException extends SchemaManagerException {

    /** @param eventType the unknown event type as sent */
    public UnsupportedEventTypeException(String eventType) {
        super(
                "'" + eventType + "' is not a valid event type. Valid event types are: "
                        + SchemaEventType.validWireNames(),
                List.of());
    }
}
