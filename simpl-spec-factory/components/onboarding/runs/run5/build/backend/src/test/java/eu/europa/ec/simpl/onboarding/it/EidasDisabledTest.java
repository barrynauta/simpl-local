package eu.europa.ec.simpl.onboarding.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.TestPropertySource;

/** eidas.enabled=false (D68, SIMPL-20637): eIDAS operations answer 403 'eIDAS Login feature disabled'. */
@TestPropertySource(properties = {"eidas.enabled=false", "onboarding.jobs-enabled=false"})
class EidasDisabledTest extends IntegrationTestBase {

    @Value("${local.server.port}")
    int port;

    @Test
    void eidasOperationsAreRefused() {
        Http http = new Http(port);
        Http.Resp catalogue = http.call("GET", "/v1/eidasAttributes", Http.manager(), null);
        assertThat(catalogue.status()).isEqualTo(403);
        assertThat(catalogue.json().get("detail").asString()).isEqualTo("eIDAS Login feature disabled");
        String mime = http.call("GET", "/v1/mimeTypes", Http.manager(), null)
                .json()
                .get("content")
                .get(0)
                .get("id")
                .asString();
        Http.Resp template = http.call(
                "POST",
                "/v1/onboardingProcedureTemplates",
                Http.manager(),
                Map.of(
                        "participantType",
                        Map.of("value", "INFRASTRUCTURE_PROVIDER"),
                        "documentTemplates",
                        List.of(Map.of(
                                "name", "E", "mandatory", false, "mimeType", Map.of("id", mime), "type", "EIDAS")),
                        "identityAttributes",
                        List.of(),
                        "expirationTimeframe",
                        1,
                        "expirationTimeframeTimeUnit",
                        "DAY"));
        assertThat(template.status()).isIn(403, 409);
    }
}
