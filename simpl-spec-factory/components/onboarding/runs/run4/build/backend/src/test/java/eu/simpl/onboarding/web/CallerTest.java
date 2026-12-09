package eu.simpl.onboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.onboarding.error.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class CallerTest {

    private final JsonMapper mapper = JsonMapper.builder().build();

    static String jwt(String payload) {
        Base64.Encoder e = Base64.getUrlEncoder().withoutPadding();
        return e.encodeToString("{\"alg\":\"RS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8)) + "."
                + e.encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + ".sig";
    }

    @Test
    void readsClaimsWithoutCheckingTheSignature() {
        Caller c = Caller.fromAuthorization("Bearer " + jwt("""
                {"sub":"u1","preferred_username":"applicant1","given_name":"A","family_name":"B",
                 "email":"a@b.eu","client-roles":["APPLICANT"],"realm_access":{"roles":["NOTARY"]},"idp":"eidas"}"""),
                mapper);
        assertThat(c.subject()).isEqualTo("u1");
        assertThat(c.isApplicant()).isTrue();
        assertThat(c.isNotary()).isTrue();
        assertThat(c.isEidasLogin()).isTrue();
        assertThat(c.authProvider()).isEqualTo("EIDAS");
        assertThat(c.summary()).containsKey("roles");
    }

    @Test
    void rolesAsStringAndNoEidas() {
        Caller c = Caller.fromAuthorization("bearer " + jwt("{\"sub\":\"u2\",\"client-roles\":\"APPLICANT T2IAA_M\"}"),
                mapper);
        assertThat(c.roles()).contains("APPLICANT", "T2IAA_M");
        assertThat(c.authProvider()).isEqualTo("SIMPL_AUTH");
    }

    @Test
    void missingOrBrokenTokensAre401() {
        for (String h : new String[] {null, "Basic x", "Bearer abc", "Bearer a.!!!.c", "Bearer " + jwt("{}"),
                "Bearer " + jwt("[1]")}) {
            assertThatThrownBy(() -> Caller.fromAuthorization(h, mapper)).isInstanceOf(ApiException.class)
                    .hasMessage("The user is not authenticated");
        }
    }
}
