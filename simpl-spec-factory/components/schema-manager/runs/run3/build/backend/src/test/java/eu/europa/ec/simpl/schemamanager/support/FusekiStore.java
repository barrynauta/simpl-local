package eu.europa.ec.simpl.schemamanager.support;

import java.nio.file.Path;
import java.time.Duration;
import org.apache.jena.rdfconnection.RDFConnection;
import org.apache.jena.rdfconnection.RDFConnectionFuseki;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;

/** One Fuseki 6.3.0 container for the whole test run, built from the same Dockerfile as the stack. */
public final class FusekiStore {

    public static final String USER = "schema-manager";
    public static final String PASSWORD = "test-secret";

    private static final GenericContainer<?> CONTAINER = new GenericContainer<>(
                    new ImageFromDockerfile("sm-factory-run2/fuseki-test", false)
                            .withFileFromPath(".", Path.of("src/test/resources/fuseki")))
            .withEnv("FUSEKI_USERNAME", USER)
            .withEnv("FUSEKI_PASSWORD", PASSWORD)
            .withExposedPorts(3030)
            .waitingFor(Wait.forHttp("/$/ping").forStatusCode(200))
            .withStartupTimeout(Duration.ofMinutes(3));

    private FusekiStore() {}

    /** @return the dataset URL of the running container */
    public static synchronized String datasetUrl() {
        if (!CONTAINER.isRunning()) {
            CONTAINER.start();
        }
        return "http://" + CONTAINER.getHost() + ":" + CONTAINER.getMappedPort(3030) + "/schemas";
    }

    /** Removes every graph and triple, so a test starts from an empty dataset. */
    public static void clear() {
        try (RDFConnection connection = RDFConnectionFuseki.service(datasetUrl())
                .httpClient(java.net.http.HttpClient.newBuilder()
                        .authenticator(new java.net.Authenticator() {
                            @Override
                            protected java.net.PasswordAuthentication getPasswordAuthentication() {
                                return new java.net.PasswordAuthentication(USER, PASSWORD.toCharArray());
                            }
                        })
                        .build())
                .build()) {
            connection.update("DROP ALL");
        }
    }
}
