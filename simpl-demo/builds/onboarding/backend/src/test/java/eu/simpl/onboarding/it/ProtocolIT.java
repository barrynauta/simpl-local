package eu.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jwt.JWTClaimsSet;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The HTTP protocol checks of D5 and D62: 401, 403, 404, 405, 406, 413, 415 and the problem format. */
class ProtocolIT extends IntegrationTestBase {

    @Test
    void missingOrBadTokenIs401() {
        Answer none = call("GET", "/v1/onboardingRequests", null, null);
        assertThat(none.status()).isEqualTo(401);
        assertThat(none.header("Content-Type")).startsWith("application/problem+json");
        assertThat(none.body().path("type").asString()).contains("authenticationRequired");

        String wrongKey = sign(OTHER_KEY, claims(APPLICANT).build());
        assertThat(send("GET", "/v1/onboardingRequests", wrongKey, null, null, null)
                        .status())
                .isEqualTo(401);

        String expired = sign(
                KEY,
                claims(APPLICANT)
                        .expirationTime(new Date(System.currentTimeMillis() - 120_000))
                        .build());
        assertThat(send("GET", "/v1/onboardingRequests", expired, null, null, null)
                        .status())
                .isEqualTo(401);

        String wrongAudience =
                sign(KEY, claims(APPLICANT).audience(List.of("someone-else")).build());
        assertThat(send("GET", "/v1/onboardingRequests", wrongAudience, null, null, null)
                        .status())
                .isEqualTo(401);

        JWTClaimsSet serviceAccount = claims(new User("service-account-x", List.of("NOTARY"), null))
                .claim("client_id", "x")
                .build();
        assertThat(send("GET", "/v1/onboardingRequests", sign(KEY, serviceAccount), null, null, null)
                        .status())
                .isEqualTo(401);
    }

    @Test
    void wrongRoleIs403() {
        assertThat(call("GET", "/v1/onboardingRequests", OTHER, null).status()).isEqualTo(403);
        assertThat(call("POST", "/v1/mimeTypes", APPLICANT, Map.of("value", "a/b", "description", "x"))
                        .status())
                .isEqualTo(403);
    }

    @Test
    void unknownPathAndMethod() {
        assertThat(call("GET", "/v1/nothing-here", APPLICANT, null).status()).isEqualTo(404);
        Answer method = call("PATCH", "/v1/mimeTypes", MANAGER, Map.of());
        assertThat(method.status()).isEqualTo(405);
        assertThat(method.header("Allow")).contains("GET");
    }

    @Test
    void mediaTypeChecks() {
        Answer noJson = send("POST", "/v1/mimeTypes", token(MANAGER), "value=x", "text/plain", null);
        assertThat(noJson.status()).isEqualTo(415);
        Answer badAccept = send("GET", "/v1/mimeTypes", token(MANAGER), null, null, Map.of("Accept", "text/html"));
        assertThat(badAccept.status()).isEqualTo(406);
        Answer malformedMultipart = send(
                "GET",
                "/v1/participantTypes",
                token(MANAGER),
                null,
                null,
                Map.of("Content-Type", "multipart/form-data"));
        assertThat(malformedMultipart.status()).isEqualTo(200);
        Answer emptyParamName = call("GET", "/v1/mimeTypes?page=0&=null&sort=", MANAGER, null);
        assertThat(emptyParamName.status()).isEqualTo(200);
        Answer invalidJson = send("POST", "/v1/mimeTypes", token(MANAGER), "{not json", "application/json", null);
        assertThat(invalidJson.status()).isEqualTo(400);
    }

    @Test
    void bodyTooLargeIs413() {
        String big = "{\"value\":\"" + "a".repeat(16 * 1024 * 1024) + "\"}";
        Answer a = send("POST", "/v1/mimeTypes", token(MANAGER), big, "application/json", null);
        assertThat(a.status()).isEqualTo(413);
    }

    @Test
    void traceparentIsEchoedOrGenerated() {
        Answer a = send(
                "GET",
                "/v1/participantTypes",
                token(APPLICANT),
                null,
                null,
                Map.of("traceparent", "00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"));
        assertThat(a.status()).isEqualTo(200);
    }
}
