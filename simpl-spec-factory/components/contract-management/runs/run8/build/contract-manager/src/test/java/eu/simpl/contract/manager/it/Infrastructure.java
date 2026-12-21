package eu.simpl.contract.manager.it;

import java.nio.file.Path;
import java.time.Duration;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.images.builder.ImageFromDockerfile;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/** The containers shared by all integration tests of the JVM: the same images as the stack. */
public final class Infrastructure {

    public static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse(
                            "postgres:16-alpine@sha256:e7642ac3e515e24afb33f63eb6a21f3326e4c0ae6110129f5ef206ee48502c93")
                    .asCompatibleSubstituteFor("postgres"))
            .withDatabaseName("contract_manager");
    public static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse(
                    "apache/kafka:4.2.0@sha256:9516fb7634bad307d17c33b589fde9023003b0cb761374f500002b980a3149b9")
            .asCompatibleSubstituteFor("apache/kafka"));
    public static final GenericContainer<?> MINIO = new GenericContainer<>(
                    DockerImageName.parse(
                            "cgr.dev/chainguard/minio:latest@sha256:a9e0dbb756a51d4fdbf529f1b8918ef497578517cb964d9a1c57ab7978dacd4a"))
            .withCommand("server", "/data")
            .withEnv("MINIO_ROOT_USER", "test-minio")
            .withEnv("MINIO_ROOT_PASSWORD", "test-minio-secret")
            .withExposedPorts(9000)
            .waitingFor(Wait.forHttp("/minio/health/ready").forPort(9000).withStartupTimeout(Duration.ofMinutes(2)));
    public static final GenericContainer<?> STUBS = new GenericContainer<>(
                    new ImageFromDockerfile("cm-run8-test-stubs", false)
                            .withFileFromPath(
                                    ".", Path.of("..", "stubs").toAbsolutePath().normalize()))
            .withEnv("STUB_TIMEOUT_SECONDS", "3")
            .withExposedPorts(8080)
            .waitingFor(Wait.forHttp("/connector/__calls").forPort(8080));

    static {
        POSTGRES.start();
        KAFKA.start();
        MINIO.start();
        STUBS.start();
    }

    private Infrastructure() {}

    public static String stubs() {
        return "http://" + STUBS.getHost() + ":" + STUBS.getMappedPort(8080);
    }

    public static String minio() {
        return "http://" + MINIO.getHost() + ":" + MINIO.getMappedPort(9000);
    }
}
