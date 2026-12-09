package eu.simpl.onboarding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.onboarding.domain.TimeUnitValue;
import eu.simpl.onboarding.error.ApiException;
import eu.simpl.onboarding.error.ProblemTypes;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class HelpersTest {

    @Test
    void base58RoundTripAndSha384Check() throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-384").digest("x".getBytes(StandardCharsets.UTF_8));
        String id = Base58.encode(digest);
        assertThat(Base58.decode(id)).isEqualTo(digest);
        assertThat(Base58.isSha384Id(id)).isTrue();
        assertThat(Base58.isSha384Id("0OIl")).isFalse();
        assertThat(Base58.isSha384Id("")).isFalse();
        assertThat(Base58.isSha384Id(null)).isFalse();
        assertThat(Base58.isSha384Id(Base58.encode(new byte[32]))).isFalse();
        byte[] withZeros = new byte[] {0, 0, 1, 2};
        assertThat(Base58.decode(Base58.encode(withZeros))).isEqualTo(withZeros);
        assertThat(Base58.decode("1")).isEqualTo(new byte[] {0});
    }

    @Test
    void textChecks() {
        assertThat(Checks.text("  a  ", "f", 3)).isEqualTo("a");
        assertThatThrownBy(() -> Checks.text(" ", "f", 3)).isInstanceOf(ApiException.class)
                .hasMessage("The field f is required");
        assertThatThrownBy(() -> Checks.text("abcd", "f", 3)).hasMessageContaining("at most 3");
        assertThat(Checks.optionalText(null, "f", 3)).isNull();
        assertThatThrownBy(() -> Checks.optionalText("abcd", "f", 3)).isInstanceOf(ApiException.class);
        assertThat(Checks.email("a@b.eu", "e")).isEqualTo("a@b.eu");
        assertThatThrownBy(() -> Checks.email("not-an-email", "e")).hasMessageContaining("valid e-mail");
        assertThatThrownBy(() -> Checks.required(null, "x")).hasMessage("The field x is required");
    }

    @Test
    void enumTimeframeUuidAndPageChecks() {
        assertThat(Checks.enumValue(TimeUnitValue.class, "DAY", "u")).isEqualTo(TimeUnitValue.DAY);
        assertThatThrownBy(() -> Checks.enumValue(TimeUnitValue.class, "WEEK", "u")).hasMessage("Invalid value for u");
        assertThatThrownBy(() -> Checks.enumValue(TimeUnitValue.class, null, "u")).hasMessage("The field u is required");
        assertThat(Checks.optionalEnum(TimeUnitValue.class, null, "u")).isNull();
        assertThat(Checks.timeframe(0L, "t")).isZero();
        assertThat(Checks.timeframe(1000L, "t")).isEqualTo(1000);
        assertThatThrownBy(() -> Checks.timeframe(1001L, "t")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Checks.timeframe(-1L, "t")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Checks.timeframe(null, "t")).isInstanceOf(ApiException.class);
        UUID u = UUID.randomUUID();
        assertThat(Checks.uuid(u.toString(), "id")).isEqualTo(u);
        assertThatThrownBy(() -> Checks.uuid("nope", "id")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Checks.pageArgs(-1, 1)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Checks.pageArgs(0, 0)).isInstanceOf(ApiException.class);
        Checks.pageArgs(null, null);
    }

    @Test
    void instantsInTheFormatsOfTheContract() {
        Instant expected = Instant.parse("2024-12-16T17:31:27Z");
        assertThat(Checks.instant("2024-12-16T17:31:27Z", "d")).isEqualTo(expected);
        assertThat(Checks.instant("2024-12-16T17:31:27+00:00", "d")).isEqualTo(expected);
        assertThat(Checks.instant("2024-12-16 17:31:27+00:00", "d")).isEqualTo(expected);
        assertThat(Checks.instant("2024-12-16T17:31:27", "d")).isEqualTo(expected);
        assertThat(Checks.instant("2024-12-16", "d")).isEqualTo(Instant.parse("2024-12-16T00:00:00Z"));
        assertThat(Checks.instant(null, "d")).isNull();
        assertThatThrownBy(() -> Checks.instant("yesterday", "d")).hasMessage("Invalid value for d");
    }

    @Test
    void timeUnits() {
        Duration hour = Duration.ofSeconds(1);
        assertThat(TimeUnitValue.HOUR.of(2, hour)).isEqualTo(Duration.ofSeconds(2));
        assertThat(TimeUnitValue.DAY.of(1, hour)).isEqualTo(Duration.ofSeconds(24));
        assertThat(TimeUnitValue.YEAR.of(1, Duration.ofHours(1)).toDays()).isEqualTo(365);
    }

    @Test
    void contentTypesUseTika() {
        byte[] pdf = "%PDF-1.4\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
        byte[] png = new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0d, 0x0a, 0x1a, 0x0a, 0, 0, 0, 0};
        assertThat(ContentTypes.isSupported("application/pdf")).isTrue();
        assertThat(ContentTypes.isSupported("application/x-not-a-type")).isFalse();
        assertThat(ContentTypes.isSupported(null)).isFalse();
        assertThat(ContentTypes.supported("pdf")).contains("application/pdf");
        assertThat(ContentTypes.matches(pdf, "application/pdf")).isTrue();
        assertThat(ContentTypes.matches(png, "application/pdf")).isFalse();
        assertThat(ContentTypes.matches(png, "image/png")).isTrue();
        assertThat(ContentTypes.matches("a,b\n1,2\n".getBytes(StandardCharsets.UTF_8), "text/csv")).isTrue();
        assertThat(ContentTypes.matches("{\"a\":1}".getBytes(StandardCharsets.UTF_8), "application/json")).isTrue();
        assertThat(ContentTypes.matches(pdf, "application/octet-stream")).isTrue();
        assertThat(ContentTypes.matches(pdf, null)).isTrue();
    }

    @Test
    void eidasCatalogueHasStableIds() {
        List<EidasCatalogue.Entry> all = EidasCatalogue.all();
        assertThat(all).hasSizeGreaterThan(20);
        EidasCatalogue.Entry legal = EidasCatalogue.byName("LegalName").orElseThrow();
        assertThat(legal.personType()).isEqualTo("LEGAL_PERSON");
        assertThat(EidasCatalogue.byId(legal.id())).contains(legal);
        assertThat(EidasCatalogue.byName("http://eidas.europa.eu/attributes/legalperson/LegalName")).contains(legal);
        assertThat(EidasCatalogue.byName(null)).isEmpty();
        assertThat(UUID.nameUUIDFromBytes(legal.uri().getBytes(StandardCharsets.UTF_8))).isEqualTo(legal.id());
    }

    @Test
    void ruleValidity() {
        RuleDef r = new RuleDef(UUID.randomUUID(), RuleDef.PRESENCE, "n", "d", "2020-01-01", "2020-12-31", true,
                null, false, true, null, null, null, null, null, null, null, null, null);
        assertThat(r.isActiveAt(Instant.parse("2020-06-01T00:00:00Z"))).isTrue();
        assertThat(r.isActiveAt(Instant.parse("2021-06-01T00:00:00Z"))).isFalse();
        RuleDef off = new RuleDef(UUID.randomUUID(), RuleDef.PRESENCE, "n", "d", "2020-01-01", null, false,
                null, false, true, null, null, null, null, null, null, null, null, null);
        assertThat(off.isActiveAt(Instant.now())).isFalse();
        RuleDef composite = new RuleDef(UUID.randomUUID(), RuleDef.COMPOSITE, "c", "d", "2020-01-01", null, true,
                null, false, true, null, List.of(r, new RuleDef(UUID.randomUUID(), RuleDef.EIDAS, "e", "d",
                "2020-01-01", null, true, UUID.randomUUID(), null, null, null, null, null, null, null, null, null,
                null, null)), "ALL", null, null, null, null, null, null);
        assertThat(composite.containsEidas()).isTrue();
        assertThat(r.containsEidas()).isFalse();
    }

    @Test
    void problemTypes() {
        assertThat(ProblemTypes.typeFor(400)).isEqualTo("urn:problem-type:simpl:badRequest");
        assertThat(ProblemTypes.typeFor(422)).isEqualTo("urn:problem-type:simpl:unprocessableEntity");
        assertThat(ProblemTypes.typeFor(405)).isNull();
        assertThat(ProblemTypes.typeFor(418)).isEqualTo("urn:problem-type:simpl:badRequest");
        assertThat(ProblemTypes.typeFor(599)).isEqualTo("urn:problem-type:simpl:internalServerError");
        assertThat(ProblemTypes.titleFor(404)).isEqualTo("Not Found");
    }
}
