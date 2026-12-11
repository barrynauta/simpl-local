package eu.europa.ec.simpl.schemamanager.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Unit tests of the domain rules: D4, D6, D7, D8, D10, D12, D29. */
class DomainRulesTest {

    private static Schema schema(SchemaType type, SchemaStatus status) {
        Instant now = Instant.parse("2026-12-01T10:00:00Z");
        return new Schema("DataOne", type, type == SchemaType.RESOURCE ? "Data" : null, "t", "d", status, 1, now, now);
    }

    @Test
    void lifecycle() {
        assertThat(SchemaLifecycle.statusOfNewSchema(SchemaType.RESOURCE, false))
                .isEqualTo(SchemaStatus.PUBLISHED);
        assertThat(SchemaLifecycle.statusOfNewSchema(SchemaType.RESOURCE, true)).isEqualTo(SchemaStatus.REVOKED);
        assertThat(SchemaLifecycle.statusOfNewSchema(SchemaType.SEARCH, false)).isEqualTo(SchemaStatus.PUBLISHED);
        assertThatThrownBy(() -> SchemaLifecycle.statusOfNewSchema(SchemaType.SEARCH, true))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("There exists already another published search schema.");
        Schema published = schema(SchemaType.RESOURCE, SchemaStatus.PUBLISHED);
        assertThat(SchemaLifecycle.statusAfterNewVersion(published, true)).isEqualTo(SchemaStatus.PUBLISHED);
        Schema revoked = schema(SchemaType.RESOURCE, SchemaStatus.REVOKED);
        assertThat(SchemaLifecycle.statusAfterNewVersion(revoked, false)).isEqualTo(SchemaStatus.PUBLISHED);
        assertThat(SchemaLifecycle.statusAfterNewVersion(revoked, true)).isEqualTo(SchemaStatus.REVOKED);
        Schema revokedSearch = schema(SchemaType.SEARCH, SchemaStatus.REVOKED);
        assertThatThrownBy(() -> SchemaLifecycle.statusAfterNewVersion(revokedSearch, true))
                .isInstanceOf(ConflictException.class);
        assertThat(SchemaLifecycle.statusAfterNewVersion(revokedSearch, false)).isEqualTo(SchemaStatus.PUBLISHED);
        SchemaLifecycle.checkRevocable(published);
        assertThatThrownBy(() -> SchemaLifecycle.checkRevocable(revoked))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("Schema is already in status REVOKED");
    }

    @Test
    void schemaChanges() {
        Schema published = schema(SchemaType.RESOURCE, SchemaStatus.PUBLISHED);
        Instant later = Instant.parse("2026-12-02T10:00:00Z");
        Schema next = published.withNewVersion(2, SchemaStatus.REVOKED, later);
        assertThat(next.latestVersion()).isEqualTo(2);
        assertThat(next.status()).isEqualTo(SchemaStatus.REVOKED);
        assertThat(next.modified()).isEqualTo(later);
        assertThat(next.created()).isEqualTo(published.created());
        assertThat(published.withStatus(SchemaStatus.REVOKED, later).status()).isEqualTo(SchemaStatus.REVOKED);
        assertThat(published.key()).isEqualTo(new SchemaKey("DataOne", SchemaType.RESOURCE));
        assertThat(published.scope()).isEqualTo(SchemaScope.of(SchemaType.RESOURCE, "DATA"));
        assertThat(schema(SchemaType.SEARCH, SchemaStatus.PUBLISHED).scope())
                .isEqualTo(SchemaScope.of(SchemaType.SEARCH, null));
    }

    @Test
    void enumsAndResourceTypes() {
        assertThat(SchemaType.parseOrDefault(null)).contains(SchemaType.RESOURCE);
        assertThat(SchemaType.parseOrDefault("SEARCH")).contains(SchemaType.SEARCH);
        assertThat(SchemaType.parseOrDefault("search")).isEmpty();
        assertThat(SchemaStatus.parse("REVOKED")).contains(SchemaStatus.REVOKED);
        assertThat(SchemaStatus.parse("x")).isEmpty();
        assertThat(ResourceType.fromValue("infrastructure")).contains(ResourceType.INFRASTRUCTURE);
        assertThat(ResourceType.fromValue("Legal")).isEmpty();
        assertThat(ResourceType.fromValue(null)).isEmpty();
        assertThat(ResourceType.fromOfferingShapeName("applicationofferingshape"))
                .contains(ResourceType.APPLICATION);
        assertThat(ResourceType.fromOfferingShapeName("Other")).isEmpty();
        assertThat(ResourceType.scopeKey("DaTa")).isEqualTo("data");
        assertThat(SchemaEventType.forStatus(SchemaStatus.PUBLISHED)).isEqualTo(SchemaEventType.SCHEMA_PUBLISHED);
        assertThat(SchemaEventType.forStatus(SchemaStatus.REVOKED)).isEqualTo(SchemaEventType.SCHEMA_REVOKED);
        assertThat(SchemaEventType.validWireNames()).isEqualTo("SchemaPublished, SchemaRevoked");
        assertThat(NotFoundException.simpl("x").isIanaType()).isFalse();
        assertThat(NotFoundException.iana("x").isIanaType()).isTrue();
        assertThat(ConflictException.versionExists(3).detail()).isEqualTo("Schema with version '3' already exists.");
    }

    @ParameterizedTest
    @CsvSource({
        "https://Catalogue.Example.COM/a?b=1,https://catalogue.example.com/a?b=1",
        "http://host:80,http://host/",
        "https://host:8443/x,https://host:8443/x",
        "HTTP://host.example/,http://host.example/"
    })
    void targetUrlsAreNormalised(String raw, String expected) {
        assertThat(WebhookRules.normaliseTargetUrl(raw)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "url",
                "not-a-url",
                "http://",
                "ftp://invalid.com",
                "mailto:a@b.c",
                "http://a b/",
                "https://user@/x"
            })
    void invalidTargetUrls(String raw) {
        assertThatThrownBy(() -> WebhookRules.normaliseTargetUrl(raw))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining(WebhookRules.INVALID_TARGET_URL);
    }

    @Test
    void tooLongOrNullTargetUrl() {
        assertThatThrownBy(() -> WebhookRules.normaliseTargetUrl("https://h.example/" + "a".repeat(2100)))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebhookRules.normaliseTargetUrl(null)).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void events() {
        assertThat(WebhookRules.parseEvents(List.of("SchemaRevoked", "SchemaPublished")))
                .containsExactlyInAnyOrder(SchemaEventType.SCHEMA_PUBLISHED, SchemaEventType.SCHEMA_REVOKED);
        assertThatThrownBy(() -> WebhookRules.parseEvents(List.of())).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebhookRules.parseEvents(null)).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> WebhookRules.parseEvents(Arrays.asList("SchemaPublished", null)))
                .isInstanceOf(SchemaManagerException.class);
        assertThatThrownBy(() -> WebhookRules.parseEvents(List.of("schemapublished")))
                .isInstanceOf(UnsupportedEventTypeException.class);
        assertThatThrownBy(() -> WebhookRules.parseEvents(List.of("SchemaRevoked", "SchemaRevoked")))
                .isInstanceOf(InvalidRequestException.class);
        var a = WebhookRules.webhookId(
                "https://h/", List.of(SchemaEventType.SCHEMA_PUBLISHED, SchemaEventType.SCHEMA_REVOKED));
        var b = WebhookRules.webhookId(
                "https://h/", List.of(SchemaEventType.SCHEMA_REVOKED, SchemaEventType.SCHEMA_PUBLISHED));
        var c = WebhookRules.webhookId("https://h/", List.of(SchemaEventType.SCHEMA_REVOKED));
        assertThat(a).isEqualTo(b).isNotEqualTo(c);
    }
}
