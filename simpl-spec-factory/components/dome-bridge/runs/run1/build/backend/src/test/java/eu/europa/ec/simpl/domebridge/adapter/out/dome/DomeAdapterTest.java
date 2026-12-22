package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.europa.ec.simpl.domebridge.application.port.DomeException;
import eu.europa.ec.simpl.domebridge.config.DomeProperties;
import eu.europa.ec.simpl.domebridge.domain.DomeSchema;
import eu.europa.ec.simpl.domebridge.domain.DomeSchemaType;
import eu.europa.ec.simpl.domebridge.support.TraceContext;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import javax.net.ssl.SSLHandshakeException;
import okhttp3.Request;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class DomeAdapterTest {

    @Test
    @DisplayName("AD-05, V23: five failures in a row open a circuit, for that channel only")
    void circuit() {
        Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
        DomeCircuits circuits = new DomeCircuits(new DomeProperties.Circuit(5, 30), clock);
        assertThat(circuits.retryAfterSeconds(DomeChannel.WRITE)).isEqualTo(1);
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> circuits.of(DomeChannel.WRITE).executeRunnable(() -> {
                        throw new DomeException.Technical(503, "down");
                    }))
                    .isInstanceOf(DomeException.Technical.class);
        }
        assertThatThrownBy(() -> circuits.of(DomeChannel.WRITE).executeRunnable(() -> {}))
                .isInstanceOf(CallNotPermittedException.class);
        assertThat(circuits.retryAfterSeconds(DomeChannel.WRITE)).isEqualTo(30);
        circuits.of(DomeChannel.SEARCH).executeRunnable(() -> {});
    }

    @Test
    @DisplayName("D10: the reason of a DOME error is short and has no control characters")
    void reasons() {
        assertThat(DomeErrors.reason("{\"code\":\"400\",\"reason\":\"category missing\",\"message\":\"add\\none\"}"))
                .isEqualTo("category missing: addone");
        assertThat(DomeErrors.reason("{\"message\":\"only this\"}")).isEqualTo("only this");
        assertThat(DomeErrors.reason("{\"a\":1}")).isEqualTo("{\"a\":1}");
        assertThat(DomeErrors.reason("<html>\u0000</html>")).isEqualTo("<html></html>");
        assertThat(DomeErrors.reason(null)).isEmpty();
        assertThat(DomeErrors.excerpt("a".repeat(500))).hasSize(500);
        assertThat(DomeErrors.excerpt("a" + "\uD83D\uDE00".repeat(501))).isEqualTo("a" + "\uD83D\uDE00".repeat(499));
        assertThat(DomeErrors.excerpt(null)).isEmpty();
    }

    @Test
    @DisplayName("DOME-R07, V4: the properties are the fields of the search schema, as text")
    void translation() {
        var json = JsonMapper.shared();
        var fields = List.of("category", "name", "price", "tags", "missing", "nested").stream()
                .map(name -> new DomeSchema.Field(name, "string"))
                .toList();
        var offerings = new Tmf620Translator(json)
                .toOfferings(
                        json.readTree("""
                                [{"id":"a/b","name":"N","category":[{"id":"1","name":"AI"},{"id":"2","name":"Data"}],
                                  "price":5,"tags":["x","y"],"nested":{"deep":true},"providerContacts":[{"email":"e"},3]}]"""),
                        new DomeProperties.Environment("s", URI.create("https://dome.example/base/"), null),
                        new DomeSchema(DomeSchemaType.DOME_SEARCH, "1.0", fields),
                        10);
        assertThat(offerings).hasSize(1);
        var offering = offerings.getFirst();
        assertThat(offering.href())
                .isEqualTo("https://dome.example/base/tmf-api/productCatalogManagement/v4/productOffering/a%2Fb");
        assertThat(offering.properties())
                .containsEntry("category", "AI, Data")
                .containsEntry("price", "5")
                .containsEntry("tags", "x, y")
                .containsEntry("nested", "{\"deep\":true}")
                .doesNotContainKey("missing");
        assertThat(offering.providerContacts()).hasSize(1);
        assertThat(offering.description()).isNull();
    }

    @Test
    @DisplayName("NFR security: DOME must show a certificate that a public authority signed")
    void untrustedCertificate() throws Exception {
        try (var server = SelfSigned.start()) {
            Request request = new Request.Builder()
                    .url("https://127.0.0.1:" + server.port() + "/")
                    .build();
            assertThatThrownBy(() -> DomeHttpClient.create().newCall(request).execute())
                    .isInstanceOf(SSLHandshakeException.class);
        }
    }

    @Test
    @DisplayName("D31: a valid traceparent is continued, another one replaced")
    void trace() {
        String id = "0af7651916cd43dd8448eb211c80319c";
        assertThat(TraceContext.open("00-" + id + "-b7ad6b7169203331-01")).isEqualTo(id);
        assertThat(TraceContext.outgoing()).matches("00-" + id + "-[0-9a-f]{16}-01");
        for (String wrong : new String[] {
            null, "", "x", "ff-" + id + "-b7ad6b7169203331-01", "00-" + "0".repeat(32) + "-b7ad6b7169203331-01"
        }) {
            assertThat(TraceContext.open(wrong)).matches("[0-9a-f]{32}").isNotEqualTo(id);
        }
        TraceContext.close();
        assertThat(TraceContext.correlationId()).matches("[0-9a-f]{32}");
        TraceContext.close();
    }
}
