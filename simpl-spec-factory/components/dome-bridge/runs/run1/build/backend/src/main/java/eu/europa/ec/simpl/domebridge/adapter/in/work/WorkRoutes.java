package eu.europa.ec.simpl.domebridge.adapter.in.work;

import eu.europa.ec.simpl.domebridge.application.SchemaService;
import eu.europa.ec.simpl.domebridge.application.WorkRunner;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import eu.europa.ec.simpl.domebridge.config.SchemaManagerProperties;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;

/** The clocks of the Bridge: the workers that take due work items, and the check of the schema versions. */
@Component
class WorkRoutes extends RouteBuilder {

    private static final long MILLIS = 1000L;

    private final WorkRunner runner;
    private final SchemaService schemas;
    private final DomeProperties properties;
    private final SchemaManagerProperties schemaManager;

    WorkRoutes(
            WorkRunner runner,
            SchemaService schemas,
            DomeProperties properties,
            SchemaManagerProperties schemaManager) {
        this.runner = runner;
        this.schemas = schemas;
        this.properties = properties;
        this.schemaManager = schemaManager;
    }

    @Override
    public void configure() {
        onException(Exception.class)
                .handled(true)
                .log(LoggingLevel.WARN, "A round of ${routeId} failed: ${exception.message}");
        for (int worker = 1; worker <= properties.publication().workers(); worker++) {
            from("timer:work-" + worker + "?delay=" + properties.publication().pollMs() + "&fixedRate=false&period="
                            + properties.publication().pollMs())
                    .routeId("work-" + worker)
                    .process(exchange -> runner.runDueItems());
        }
        from("timer:schema-versions?delay=0&period=" + schemaManager.versionCheckSeconds() * MILLIS)
                .routeId("schema-versions")
                .process(exchange -> schemas.checkVersions());
    }
}
