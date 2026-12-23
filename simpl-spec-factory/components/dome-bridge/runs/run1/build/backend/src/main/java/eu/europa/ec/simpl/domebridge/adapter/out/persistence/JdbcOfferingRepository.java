package eu.europa.ec.simpl.domebridge.adapter.out.persistence;

import eu.europa.ec.simpl.domebridge.application.port.OfferingRepository;
import eu.europa.ec.simpl.domebridge.domain.Offering;
import eu.europa.ec.simpl.domebridge.domain.OfferingState;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcOfferingRepository implements OfferingRepository {

    private static final String SELECT = "SELECT * FROM offering WHERE ai_service_id = :id";

    private final JdbcClient jdbc;

    JdbcOfferingRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Offering> find(String aiServiceId) {
        return one(SELECT, aiServiceId);
    }

    @Override
    public Optional<Offering> findForUpdate(String aiServiceId) {
        return one(SELECT + " FOR UPDATE", aiServiceId);
    }

    @Override
    public boolean insert(Offering offering) {
        return bind(jdbc.sql("""
                        INSERT INTO offering (ai_service_id, ai_service_version, state, environment, dome_offering_id,
                            create_uncertain, failure_reason, attempts, updated_at)
                        VALUES (:id, :version, :state, :environment, :domeOfferingId,
                            :uncertain, :failureReason, :attempts, :updatedAt)
                        ON CONFLICT DO NOTHING"""), offering).update() == 1;
    }

    @Override
    public void update(Offering offering) {
        bind(jdbc.sql("""
                        UPDATE offering
                        SET ai_service_version = :version, state = :state, environment = :environment,
                            dome_offering_id = :domeOfferingId, create_uncertain = :uncertain,
                            failure_reason = :failureReason, attempts = :attempts, updated_at = :updatedAt
                        WHERE ai_service_id = :id"""), offering).update();
    }

    @Override
    public List<Offering> findNotWithdrawnForUpdate() {
        return jdbc.sql("SELECT * FROM offering WHERE state <> 'WITHDRAWN' ORDER BY ai_service_id FOR UPDATE")
                .query((row, number) -> map(row))
                .list();
    }

    private Optional<Offering> one(String sql, String aiServiceId) {
        return jdbc.sql(sql)
                .param("id", aiServiceId)
                .query((row, number) -> map(row))
                .optional();
    }

    private static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec sql, Offering offering) {
        return sql.param("id", offering.aiServiceId())
                .param("version", offering.aiServiceVersion())
                .param("state", offering.state().name())
                .param("environment", offering.environment())
                .param("domeOfferingId", offering.domeOfferingId())
                .param("uncertain", offering.createUncertain())
                .param("failureReason", offering.failureReason())
                .param("attempts", offering.attempts())
                .param("updatedAt", Timestamp.from(offering.updatedAt()));
    }

    private static Offering map(ResultSet row) throws SQLException {
        return new Offering(
                row.getString("ai_service_id"),
                row.getString("ai_service_version"),
                OfferingState.valueOf(row.getString("state")),
                row.getString("environment"),
                row.getString("dome_offering_id"),
                row.getBoolean("create_uncertain"),
                row.getString("failure_reason"),
                row.getInt("attempts"),
                row.getTimestamp("updated_at").toInstant());
    }
}
