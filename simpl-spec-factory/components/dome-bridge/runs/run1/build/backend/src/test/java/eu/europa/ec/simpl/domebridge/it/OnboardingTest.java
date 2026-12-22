package eu.europa.ec.simpl.domebridge.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class OnboardingTest extends BridgeTest {

    private static final String PATH = "/onboarding";
    private static final String VALID = REQUEST.formatted("sandbox");
    private static final String EU = "{\"displayName\":\"Energy Data Space EU\"}";
    private static final String CONFIRMED = "{\"decision\":\"CONFIRMED\"}";
    private static final String CONNECTION = "{\"credentialsSecretRef\":\"credentials\"}";

    // ---- DOME-10: the request

    @Test
    @DisplayName("DOME-10/AC1, AC15: a first request")
    void request() {
        fm("GET", PATH, null).isProblem(404, "notFound");
        Answer answer = fm("POST", PATH, VALID).is(201);
        assertThat(answer.etag()).isEqualTo("\"1\"");
        assertThat(answer.text("state")).isEqualTo("REQUESTED");
        assertThat(answer.text("version")).isEqualTo("1");
        assertThat(answer.text("secretRemovalRequired")).isEqualTo("false");
        assertThat(onboarding().text("profile.displayName")).isEqualTo("Energy Data Space");
    }

    @ParameterizedTest
    @ValueSource(strings = {"REJECTED", "WITHDRAWN", "DEACTIVATED"})
    @DisplayName("DOME-10/AC3, AC8, AC11, DOME-18/AC7, D24: a new request after the former one ended")
    void requestAgain(String state) {
        onboardingIn(state);
        int version = Integer.parseInt(onboarding().text("version"));
        Answer answer = fm("POST", PATH, VALID).is(201);
        assertThat(answer.text("state")).isEqualTo("REQUESTED");
        assertThat(answer.text("version")).isEqualTo(Integer.toString(version + 1));
        assertThat(answer.text("publicationSchemaVersion")).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"REQUESTED", "CLARIFICATION_REQUESTED", "APPROVED", "CONNECTED", "DEACTIVATING"})
    @DisplayName("DOME-10/AC2, AC6, AC7, AC12, AC13: no second request while one is running")
    void requestWhileRunning(String state) {
        onboardingIn(state);
        fm("POST", PATH, VALID).isProblem(409, "invalidState");
        assertThat(onboarding().text("state")).isEqualTo(state);
    }

    @Test
    @DisplayName("DOME-10/AC4, AC5, AC9, AC10, AC14, D27: refused requests store nothing")
    void refusedRequests() {
        call("norole1", "POST", PATH, VALID).isProblem(403, "forbidden");
        fm("POST", PATH, VALID.replace("support@energy-space.example", "not-an-address"))
                .names("contactEmail");
        fm("POST", PATH, "{\"environment\":\"sandbox\",\"displayName\":\"a\"}").names("contactEmail");
        fm("POST", PATH, "{}").names("environment", "displayName", "contactEmail");
        fm("POST", PATH, REQUEST.formatted("unknown-env")).isProblem(422, "unknownEnvironment");
        fm("POST", PATH, VALID.replace("Energy Data Space", "a".repeat(201))).names("displayName");
        String more = VALID.replace("}", ",\"website\":\"%s\",\"description\":\"%s\"}");
        fm("POST", PATH, more.formatted("no uri", "a".repeat(4001))).names("website", "description");
        fm("GET", PATH, null).isProblem(404, "notFound");
        fm("POST", PATH, more.formatted("https://energy.example", "a".repeat(4000)))
                .is(201);
        assertThat(onboarding().text("profile.website")).isEqualTo("https://energy.example");
    }

    // ---- DOME-11: the decision

    @Test
    @DisplayName("DOME-11/AC1, AC6, AC7, AC8: decisions of DOME, one version up each")
    void decisions() {
        onboardingIn("REQUESTED");
        assertThat(decide("CLARIFICATION_REQUESTED").is(200).etag()).isEqualTo("\"2\"");
        assertThat(decide("CLARIFICATION_REQUESTED").is(200).etag()).isEqualTo("\"3\"");
        Answer approved = fm(
                        "POST",
                        "/onboarding/decision",
                        "{\"decision\":\"APPROVED\",\"domeReference\":\"DOME-42\"}",
                        "\"3\"")
                .is(200);
        assertThat(approved.text("state")).isEqualTo("APPROVED");
        assertThat(approved.text("version")).isEqualTo("4");
        assertThat(approved.text("domeReference")).isEqualTo("DOME-42");
    }

    @Test
    @DisplayName("DOME-11/AC2, AC9: a rejection with its note")
    void rejection() {
        onboardingIn("REQUESTED");
        Answer rejected = fm(
                        "POST",
                        "/onboarding/decision",
                        "{\"decision\":\"REJECTED\",\"note\":\"Missing legal entity\"}",
                        "\"1\"")
                .is(200);
        assertThat(rejected.text("state")).isEqualTo("REJECTED");
        assertThat(rejected.text("decisionNote")).isEqualTo("Missing legal entity");
    }

    @Test
    @DisplayName("DOME-11/AC3, AC4, AC5, AC10 to AC13: refused decisions change nothing")
    void refusedDecisions() {
        String approve = "{\"decision\":\"APPROVED\"}";
        String path = "/onboarding/decision";
        fm("POST", path, approve, "\"1\"").isProblem(404, "notFound");
        onboardingIn("REQUESTED");
        fm("POST", path, approve, "\"9\"").isProblem(412, "versionMismatch");
        fm("POST", path, approve).isProblem(428, "versionRequired");
        fm("POST", path, "{\"decision\":\"MAYBE\"}", "\"1\"").names("decision");
        fm("POST", path, "{}", "\"1\"").names("decision");
        call("qma1", "POST", path, approve, "If-Match", "\"1\"").isProblem(403, "forbidden");
        call("qma1", "GET", PATH, null).isProblem(403, "forbidden");
        assertThat(onboarding().text("state")).isEqualTo("REQUESTED");
        decide("APPROVED").is(200);
        connectWith("credentials").is(200);
        fm("POST", path, approve, etag()).isProblem(409, "invalidState");
    }

    // ---- DOME-12: the publication connection

    @Test
    @DisplayName("DOME-12/AC1, AC5, AC8: connecting checks the credentials, loads the schema and shows no secret")
    void connect() {
        onboardingIn("APPROVED");
        LOGS.clear();
        Answer answer = connectWith("credentials").is(200);

        assertThat(answer.text("state")).isEqualTo("CONNECTED");
        assertThat(state(SCHEMAS)
                        .valueStream()
                        .filter(s -> "DOME_PUBLICATION".equals(s.path("type").stringValue()))
                        .map(s -> s.path("version").stringValue()))
                .containsExactly(answer.text("publicationSchemaVersion"));
        assertThat(domeCalls("POST", "/oauth2/token")).isEqualTo(1);
        assertThat(audit()).containsExactly("fm1 putPublicationConnection onboarding success");
        assertThat(answer.http().body() + onboarding().http().body()).doesNotContain("s3cr3t-value", "credentials");
        assertThat(LOGS).noneMatch(event -> event.toString().contains("s3cr3t-value"));
    }

    @Test
    @DisplayName("DOME-12/AC2, AC3, AC9, AC10, AC11: a failed check leaves APPROVED")
    void failedConnect() {
        onboardingIn("APPROVED");
        fault("token", 1, "\"status\":401");
        connectWith("credentials").isProblem(422, "credentialsRefused");
        connectWith("missing-secret").isProblem(422, "unknownSecretReference");
        secret("no-keys", "{\"other\":\"x\"}");
        connectWith("no-keys").isProblem(422, "credentialsRefused");
        fault("token", 1, "\"delayMs\":700");
        connectWith("credentials").isProblem(503, "domeUnavailable");
        fault("token", 1, "\"drop\":true");
        connectWith("credentials").isProblem(503, "domeUnavailable");
        fault("token", 1, "\"status\":500");
        connectWith("credentials").isProblem(502, "domeError");
        schemaFault("\"status\":400");
        connectWith("credentials").isProblem(502, "schemaNotLoaded");
        assertThat(onboarding().text("state")).isEqualTo("APPROVED");
        assertThat(onboarding().text("version")).isEqualTo("2");
    }

    @Test
    @DisplayName("DOME-12/AC7, AC14: a new secret replaces the old one, a refused one does not")
    void replaceSecret() {
        connected();
        secret("credentials-2", "{\"clientId\":\"second\",\"clientSecret\":\"x\"}");
        fault("token", 1, "\"status\":401");
        connectWith("credentials-2").isProblem(422, "credentialsRefused");
        published("svc-1");
        assertThat(lastTokenRequest()).isEqualTo(basic("energy-ds:s3cr3t-value"));

        assertThat(connectWith("credentials-2").is(200).text("state")).isEqualTo("CONNECTED");
        published("svc-2");
        assertThat(lastTokenRequest()).isEqualTo(basic("second:x"));
    }

    private static String lastTokenRequest() {
        return domeRequests("POST", "/oauth2/token").getLast().getHeader("Authorization");
    }

    private static String basic(String credentials) {
        return "Basic " + java.util.Base64.getEncoder().encodeToString(credentials.getBytes());
    }

    @Test
    @DisplayName("DOME-12/AC12, D4: without a token endpoint nothing is checked and accessToken is the bearer")
    void noTokenEndpoint() {
        connected("notoken");
        published("svc-1");
        assertThat(domeCalls("POST", "/oauth2/token")).isZero();
        assertThat(domeRequests("POST", OFFERINGS).getFirst().getHeader("Authorization"))
                .isEqualTo("Bearer fixed");
    }

    @Test
    @DisplayName("DOME-12/AC4, AC6, AC13, AC15, AC16, AC17, D5: refused connections")
    void refusedConnections() {
        String path = "/onboarding/publicationConnection";
        fm("PUT", path, CONNECTION, "\"1\"").isProblem(404, "notFound");
        onboardingIn("REQUESTED");
        fm("PUT", path, CONNECTION, etag()).isProblem(409, "invalidState");
        decide("APPROVED").is(200);
        fm("PUT", path, "{}", etag()).names("credentialsSecretRef");
        fm("PUT", path, "{\"credentialsSecretRef\":\"../other\"}", etag()).names("credentialsSecretRef");
        fm("PUT", path, CONNECTION, "\"1\"").isProblem(412, "versionMismatch");
        fm("PUT", path, CONNECTION).isProblem(428, "versionRequired");
        call("norole1", "PUT", path, CONNECTION, "If-Match", etag()).isProblem(403, "forbidden");
        assertThat(onboarding().text("state")).isEqualTo("APPROVED");
        assertThat(domeCalls("POST", "/oauth2/token")).isZero();
    }

    // ---- DOME-13: the profile

    private Answer patchProfile(String body) {
        return fm("PATCH", "/onboarding/profile", body, etag());
    }

    private Answer profileDecision(String body) {
        return fm("POST", "/onboarding/profileDecision", body, etag());
    }

    @Test
    @DisplayName("DOME-13/AC1, AC6, AC7, AC14: a change is pending until DOME answers")
    void profileChange() {
        connected();
        Answer pending = patchProfile(EU).is(200);
        assertThat(pending.text("version")).isEqualTo("4");
        assertThat(pending.text("profileChange.state")).isEqualTo("PENDING");
        assertThat(pending.text("profile.displayName")).isEqualTo("Energy Data Space");
        patchProfile("{\"displayName\":\"Energy Data Space Europe\"}").isProblem(409, "invalidState");
        assertThat(onboarding().text("profileChange.profile.displayName")).isEqualTo("Energy Data Space EU");

        Answer refused = profileDecision("{\"decision\":\"REFUSED\",\"note\":\"Name taken\"}")
                .is(200);
        assertThat(refused.text("version")).isEqualTo("5");
        assertThat(refused.text("profileChange.state")).isEqualTo("REFUSED");
        assertThat(refused.text("profileChange.note")).isEqualTo("Name taken");
        assertThat(refused.text("profile.displayName")).isEqualTo("Energy Data Space");

        patchProfile(EU).is(200);
        Answer confirmed = profileDecision(CONFIRMED).is(200);
        assertThat(confirmed.text("profile.displayName")).isEqualTo("Energy Data Space EU");
        assertThat(confirmed.text("profileChange.state")).isEqualTo("CONFIRMED");
        assertThat(domeCalls("POST", OFFERINGS)).isZero();
    }

    @Test
    @DisplayName("DOME-13, D29: null clears an optional property; a patch that changes nothing is refused")
    void mergePatch() {
        connected();
        patchProfile("{\"website\":\"https://energy.example\"}").is(200);
        profileDecision(CONFIRMED).is(200);
        Answer pending = patchProfile("{\"website\":null}").is(200);
        assertThat(pending.body().at("/profileChange/profile").has("website")).isTrue();
        assertThat(profileDecision(CONFIRMED).is(200).text("profile.website")).isNull();

        patchProfile("{}").isProblem(400, "badRequest");
        patchProfile("{\"colour\":\"red\"}").isProblem(400, "badRequest");
        patchProfile("{\"displayName\":\"Energy Data Space\"}").isProblem(400, "badRequest");
        patchProfile("{\"displayName\":null,\"contactEmail\":null}").names("displayName", "contactEmail");
    }

    @Test
    @DisplayName("DOME-13/AC2 to AC5, AC8 to AC13, AC15 to AC17: refused changes and answers")
    void refusedProfileChanges() {
        String patch = "/onboarding/profile";
        String answer = "/onboarding/profileDecision";
        fm("PATCH", patch, EU, "\"1\"").isProblem(404, "notFound");
        fm("POST", answer, CONFIRMED, "\"1\"").isProblem(404, "notFound");
        onboardingIn("APPROVED");
        patchProfile(EU).isProblem(409, "invalidState");
        connectWith("credentials").is(200);
        profileDecision(CONFIRMED).isProblem(409, "invalidState");
        fm("PATCH", patch, EU, "\"1\"").isProblem(412, "versionMismatch");
        fm("PATCH", patch, EU).isProblem(428, "versionRequired");
        patchProfile("{\"contactEmail\":\"not-an-address\"}").names("contactEmail");
        call("norole1", "PATCH", patch, EU, "If-Match", etag()).isProblem(403, "forbidden");
        assertThat(onboarding().body().has("profileChange")).isFalse();
        patchProfile(EU).is(200);
        fm("POST", answer, CONFIRMED, "\"1\"").isProblem(412, "versionMismatch");
        fm("POST", answer, CONFIRMED).isProblem(428, "versionRequired");
        profileDecision("{\"decision\":\"MAYBE\"}").names("decision");
        call("norole1", "POST", answer, CONFIRMED, "If-Match", etag()).isProblem(403, "forbidden");
        assertThat(onboarding().text("profileChange.state")).isEqualTo("PENDING");
    }

    @Test
    @DisplayName(
            "DOME-13/AC2, AC18, AC19: a pending change is read only after a deactivation and gone after a new request")
    void pendingAfterDeactivation() {
        connected();
        patchProfile(EU).is(200);
        deactivate().is(202);
        awaitOnboarding("DEACTIVATED");
        profileDecision(CONFIRMED).isProblem(409, "invalidState");
        patchProfile(EU).isProblem(409, "invalidState");
        assertThat(onboarding().text("profileChange.state")).isEqualTo("PENDING");
        assertThat(fm("POST", PATH, VALID).is(201).body().has("profileChange")).isFalse();
    }

    // ---- DOME-18: withdrawal, DOME-19: correction

    @ParameterizedTest
    @CsvSource({"REQUESTED,2", "CLARIFICATION_REQUESTED,3"})
    @DisplayName("DOME-18/AC1, AC2: a request DOME has not decided can be withdrawn")
    void withdrawRequest(String state, String version) {
        onboardingIn(state);
        Answer answer = fm("POST", "/onboarding/withdrawal", null, etag()).is(200);
        assertThat(answer.text("state")).isEqualTo("WITHDRAWN");
        assertThat(answer.text("onboardingVersion")).isEqualTo(version);
        assertThat(answer.text("profile.displayName")).isEqualTo("Energy Data Space");
        assertThat(DOME.getAllServeEvents()).isEmpty();
    }

    @Test
    @DisplayName("DOME-18/AC3 to AC6, AC8: refused withdrawals")
    void refusedWithdrawals() {
        String path = "/onboarding/withdrawal";
        fm("POST", path, null, "\"1\"").isProblem(404, "notFound");
        onboardingIn("REQUESTED");
        fm("POST", path, null, "\"2\"").isProblem(412, "versionMismatch");
        fm("POST", path, null).isProblem(428, "versionRequired");
        call("norole1", "POST", path, null, "If-Match", "\"1\"").isProblem(403, "forbidden");
        assertThat(decide("APPROVED").is(200).text("state")).isEqualTo("APPROVED");
        fm("POST", path, null, etag()).isProblem(409, "invalidState");
    }

    @Test
    @DisplayName("DOME-19/AC1 to AC7, D27: a prepared correction")
    void correction() {
        String path = "/onboarding/correction";
        String message = "{\"message\":\"Our contact point is new\",\"documentRefs\":[\"doc-1\"]}";
        fm("POST", path, message).isProblem(404, "notFound");
        onboardingIn("CLARIFICATION_REQUESTED");
        Answer answer = fm("POST", path, message).is(200);
        assertThat(answer.text("message")).isEqualTo("Our contact point is new");
        assertThat(answer.text("onboardingVersion")).isEqualTo("2");
        assertThat(answer.text("documentRefs.0")).isEqualTo("doc-1");
        assertThat(answer.text("preparedAt")).isNotNull();
        fm("POST", path, "{}").names("message");
        fm("POST", path, "{\"message\":\"" + "a".repeat(4001) + "\"}").names("message");
        fm("POST", path, "{\"message\":\"a\",\"documentRefs\":" + repeat(21, i -> "\"d\"") + "}")
                .names("documentRefs");
        fm("POST", path, "{\"message\":\"a\",\"documentRefs\":[\"a\",5]}").names("documentRefs[1]");
        call("norole1", "POST", path, message).isProblem(403, "forbidden");
        assertThat(DOME.getAllServeEvents()).isEmpty();
        decide("APPROVED").is(200);
        fm("POST", path, message).isProblem(409, "invalidState");
    }

    @Test
    @DisplayName("DOME-2/AC9, AC10: every synchronous change of the onboarding is audited, done or refused")
    void audited() {
        onboardingIn("CLARIFICATION_REQUESTED");
        fm("POST", "/onboarding/correction", "{\"message\":\"a\"}").is(200);
        fm("POST", "/onboarding/correction", "{}").is(400);
        connectWith("credentials").is(409);
        decide("APPROVED").is(200);
        connectWith("credentials").is(200);
        patchProfile(EU).is(200);
        profileDecision(CONFIRMED).is(200);
        assertThat(audit())
                .containsExactlyElementsOf(List.of(
                        "fm1 requestOnboarding onboarding success",
                        "fm1 recordOnboardingDecision onboarding success",
                        "fm1 prepareOnboardingCorrection onboarding success",
                        "fm1 prepareOnboardingCorrection onboarding failure",
                        "fm1 putPublicationConnection onboarding failure",
                        "fm1 recordOnboardingDecision onboarding success",
                        "fm1 putPublicationConnection onboarding success",
                        "fm1 patchOnboardingProfile onboarding success",
                        "fm1 recordProfileDecision onboarding success"));
    }
}
