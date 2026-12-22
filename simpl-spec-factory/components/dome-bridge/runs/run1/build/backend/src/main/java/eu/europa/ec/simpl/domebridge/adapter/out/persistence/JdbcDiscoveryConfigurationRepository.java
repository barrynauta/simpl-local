package eu.europa.ec.simpl.domebridge.adapter.out.persistence;

import eu.europa.ec.simpl.domebridge.application.port.DiscoveryConfigurationRepository;
import eu.europa.ec.simpl.domebridge.domain.DiscoveryConfiguration;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcDiscoveryConfigurationRepository implements DiscoveryConfigurationRepository {

    private final JdbcClient jdbc;

    JdbcDiscoveryConfigurationRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<DiscoveryConfiguration> find() {
        return jdbc.sql("SELECT * FROM discovery_configuration WHERE id = 1")
                .query((row, number) -> map(row))
                .optional();
    }

    @Override
    public boolean insert(DiscoveryConfiguration configuration) {
        return bind(jdbc.sql("""
                        INSERT INTO discovery_configuration
                            (environment, version, search_schema_version, updated_at, updated_by)
                        VALUES (:environment, :version, :schemaVersion, :updatedAt, :updatedBy)
                        ON CONFLICT DO NOTHING"""), configuration).update() == 1;
    }

    @Override
    public boolean update(DiscoveryConfiguration configuration) {
        return bind(jdbc.sql("""
                        UPDATE discovery_configuration
                        SET environment = :environment, version = :version, search_schema_version = :schemaVersion,
                            updated_at = :updatedAt, updated_by = :updatedBy
                        WHERE id = 1 AND version = :version - 1"""), configuration).update() == 1;
    }

    @Override
    public boolean delete(int version) {
        return jdbc.sql("DELETE FROM discovery_configuration WHERE id = 1 AND version = :version")
                        .param("version", version)
                        .update()
                == 1;
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec sql, DiscoveryConfiguration configuration) {
        return sql.param("environment", configuration.environment())
                .param("version", configuration.version())
                .param("schemaVersion", configuration.searchSchemaVersion())
                .param("updatedAt", Timestamp.from(configuration.updatedAt()))
                .param("updatedBy", configuration.updatedBy());
    }

    private static DiscoveryConfiguration map(ResultSet row) throws SQLException {
        return new DiscoveryConfiguration(
                row.getString("environment"),
                row.getInt("version"),
                row.getString("search_schema_version"),
                row.getTimestamp("updated_at").toInstant(),
                row.getString("updated_by"));
    }
}
