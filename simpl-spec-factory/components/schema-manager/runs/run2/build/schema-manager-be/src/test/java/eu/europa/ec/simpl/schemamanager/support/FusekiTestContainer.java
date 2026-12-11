package eu.europa.ec.simpl.schemamanager.support;

import java.nio.file.Path;
import java.time.Duration;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;

/** One real Fuseki 6.3.0 for all integration tests, built from the stack's own Dockerfile. */
public final class FusekiTestContainer {

    private static GenericContainer<?> container;

    private FusekiTestContainer() {}

    /** @return the dataset URL of the shared, started container */
    public static synchronized String datasetUrl() {
        if (container == null) {
            container = new GenericContainer<>(new ImageFromDockerfile("sm-factory-run2-fuseki-test", false)
                            .withFileFromPath(".", Path.of("..", "infra", "fuseki")))
                    .withExposedPorts(3030)
                    .waitingFor(Wait.forHttp("/$/ping").forStatusCode(200).withStartupTimeout(Duration.ofMinutes(2)));
            container.start();
        }
        return "http://" + container.getHost() + ":" + container.getMappedPort(3030) + "/schemas";
    }
}
