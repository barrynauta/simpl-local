package eu.europa.ec.simpl.domebridge.adapter.out.persistence;

import eu.europa.ec.simpl.domebridge.application.port.OnboardingRepository;
import eu.europa.ec.simpl.domebridge.domain.Onboarding;
import eu.europa.ec.simpl.domebridge.domain.OnboardingProfile;
import eu.europa.ec.simpl.domebridge.domain.OnboardingState;
import eu.europa.ec.simpl.domebridge.domain.ProfileChange;
import eu.europa.ec.simpl.domebridge.domain.PublicationConnection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Repository
class JdbcOnboardingRepository implements OnboardingRepository {

    private static final String SELECT = "SELECT * FROM onboarding WHERE id = 1";

    private final JdbcClient jdbc;
    private final JsonMapper json;

    JdbcOnboardingRepository(JdbcClient jdbc, JsonMapper json) {
        this.jdbc = jdbc;
        this.json = json;
    }

    @Override
    public Optional<Onboarding> find() {
        return jdbc.sql(SELECT).query((row, number) -> map(row)).optional();
    }

    @Override
    public Optional<Onboarding> findAndHold() {
        return jdbc.sql(SELECT + " FOR SHARE").query((row, number) -> map(row)).optional();
    }

    @Override
    public boolean insert(Onboarding onboarding) {
        return bind(jdbc.sql("""
                        INSERT INTO onboarding (state, version, environment, display_name, description, contact_email,
                            website, dome_reference, decision_note, credential_secret_name, publication_schema_version,
                            profile_change_state, profile_change_patch, profile_change_note, remaining_offerings,
                            secret_removal_required, updated_at)
                        VALUES (:state, :version, :environment, :displayName, :description, :contactEmail,
                            :website, :domeReference, :decisionNote, :secretName, :schemaVersion,
                            :changeState, :changePatch, :changeNote, :remaining,
                            :secretRemovalRequired, :updatedAt)
                        ON CONFLICT DO NOTHING"""), onboarding).update() == 1;
    }

    @Override
    public boolean update(Onboarding onboarding) {
        return bind(jdbc.sql("""
                        UPDATE onboarding
                        SET state = :state, version = :version, environment = :environment,
                            display_name = :displayName, description = :description, contact_email = :contactEmail,
                            website = :website, dome_reference = :domeReference, decision_note = :decisionNote,
                            credential_secret_name = :secretName, publication_schema_version = :schemaVersion,
                            profile_change_state = :changeState, profile_change_patch = :changePatch,
                            profile_change_note = :changeNote, remaining_offerings = :remaining,
                            secret_removal_required = :secretRemovalRequired, updated_at = :updatedAt
                        WHERE id = 1 AND version = :version - 1"""), onboarding).update() == 1;
    }

    private JdbcClient.StatementSpec bind(JdbcClient.StatementSpec sql, Onboarding onboarding) {
        OnboardingProfile profile = onboarding.profile();
        PublicationConnection connection = onboarding.connection();
        ProfileChange change = onboarding.profileChange();
        return sql.param("state", onboarding.state().name())
                .param("version", onboarding.version())
                .param("environment", onboarding.environment())
                .param("displayName", profile.displayName())
                .param("description", profile.description())
                .param("contactEmail", profile.contactEmail())
                .param("website", profile.website())
                .param("domeReference", onboarding.domeReference())
                .param("decisionNote", onboarding.decisionNote())
                .param("secretName", connection == null ? null : connection.credentialSecretName())
                .param("schemaVersion", connection == null ? null : connection.publicationSchemaVersion())
                .param("changeState", change == null ? null : change.state().name())
                .param("changePatch", change == null ? null : write(change.profile()))
                .param("changeNote", change == null ? null : change.note())
                .param("remaining", write(onboarding.remainingOfferings()))
                .param("secretRemovalRequired", onboarding.secretRemovalRequired())
                .param("updatedAt", Timestamp.from(onboarding.updatedAt()));
    }

    private Onboarding map(ResultSet row) throws SQLException {
        String secretName = row.getString("credential_secret_name");
        String changeState = row.getString("profile_change_state");
        String remaining = row.getString("remaining_offerings");
        return new Onboarding(
                OnboardingState.valueOf(row.getString("state")),
                row.getInt("version"),
                row.getString("environment"),
                new OnboardingProfile(
                        row.getString("display_name"),
                        row.getString("description"),
                        row.getString("contact_email"),
                        row.getString("website")),
                row.getString("dome_reference"),
                row.getString("decision_note"),
                secretName == null
                        ? null
                        : new PublicationConnection(secretName, row.getString("publication_schema_version")),
                changeState == null
                        ? null
                        : new ProfileChange(
                                ProfileChange.State.valueOf(changeState),
                                json.readValue(
                                        row.getString("profile_change_patch"),
                                        new TypeReference<Map<String, String>>() {}),
                                row.getString("profile_change_note")),
                remaining == null ? null : json.readValue(remaining, new TypeReference<List<String>>() {}),
                row.getBoolean("secret_removal_required"),
                row.getTimestamp("updated_at").toInstant());
    }

    private String write(Object value) {
        return value == null ? null : json.writeValueAsString(value);
    }
}
