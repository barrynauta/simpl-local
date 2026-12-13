package eu.europa.ec.simpl.schemamanager.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class DomainTest {

    @Test
    void lifecycleOnCreate() {
        assertThat(SchemaLifecycle.statusOnCreate(SchemaType.RESOURCE, false)).isEqualTo(SchemaStatus.PUBLISHED);
        assertThat(SchemaLifecycle.statusOnCreate(SchemaType.RESOURCE, true)).isEqualTo(SchemaStatus.REVOKED);
        assertThat(SchemaLifecycle.statusOnCreate(SchemaType.SEARCH, false)).isEqualTo(SchemaStatus.PUBLISHED);
        assertThatThrownBy(() -> SchemaLifecycle.statusOnCreate(SchemaType.SEARCH, true))
                .isInstanceOf(ProblemException.class)
                .hasMessageContaining(SchemaLifecycle.SEARCH_PUBLISHED_CONFLICT);
    }

    @Test
    void lifecycleOnNewVersionAndRevoke() {
        assertThat(SchemaLifecycle.statusOnNewVersion(SchemaStatus.PUBLISHED, SchemaType.SEARCH, true))
                .isEqualTo(SchemaStatus.PUBLISHED);
        assertThat(SchemaLifecycle.statusOnNewVersion(SchemaStatus.REVOKED, SchemaType.RESOURCE, false))
                .isEqualTo(SchemaStatus.PUBLISHED);
        assertThat(SchemaLifecycle.statusOnNewVersion(SchemaStatus.REVOKED, SchemaType.RESOURCE, true))
                .isEqualTo(SchemaStatus.REVOKED);
        assertThatThrownBy(() -> SchemaLifecycle.statusOnNewVersion(SchemaStatus.REVOKED, SchemaType.SEARCH, true))
                .isInstanceOf(ProblemException.class);
        SchemaLifecycle.checkRevoke(SchemaStatus.PUBLISHED);
        assertThatThrownBy(() -> SchemaLifecycle.checkRevoke(SchemaStatus.REVOKED))
                .isInstanceOf(ProblemException.class)
                .hasMessageContaining(SchemaLifecycle.ALREADY_REVOKED);
    }

    @Test
    void parsing() {
        assertThat(ResourceType.fromValue("dAtA")).contains(ResourceType.DATA);
        assertThat(ResourceType.fromValue("Weather")).isEmpty();
        assertThat(ResourceType.fromValue(null)).isEmpty();
        assertThat(ResourceType.fromOfferingShapeName("InfrastructureOfferingShape"))
                .contains(ResourceType.INFRASTRUCTURE);
        assertThat(ResourceType.fromOfferingShapeName("Nothing")).isEmpty();
        assertThat(SchemaType.parseOrDefault(null)).contains(SchemaType.RESOURCE);
        assertThat(SchemaType.parseOrDefault("SEARCH")).contains(SchemaType.SEARCH);
        assertThat(SchemaType.parseOrDefault("search")).isNotNull();
        assertThat(SchemaType.parseOrDefault("OTHER")).isEmpty();
        assertThat(SchemaStatus.parse("REVOKED")).contains(SchemaStatus.REVOKED);
        assertThat(SchemaStatus.parse("DRAFT")).isEmpty();
        assertThat(SchemaEventType.parse("SchemaPublished")).contains(SchemaEventType.SchemaPublished);
        assertThat(SchemaEventType.parse("SchemaDeleted")).isEmpty();
        assertThat(SchemaEventType.forStatus(SchemaStatus.REVOKED)).isEqualTo(SchemaEventType.SchemaRevoked);
    }

    @Test
    void pagesAndScopes() {
        PageResult<String> page = new PageResult<>(List.of("a", "b"), 1, 2, 5);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.hasNext()).isTrue();
        assertThat(new PageResult<>(List.of(), 1, 20, 0).totalPages()).isZero();
        Schema schema = new Schema(
                "Name",
                SchemaType.RESOURCE,
                "DATA",
                "t",
                "d",
                SchemaStatus.PUBLISHED,
                1,
                "c",
                Instant.EPOCH,
                Instant.EPOCH);
        assertThat(schema.scope()).isEqualTo(Schema.scopeOf(SchemaType.RESOURCE, "data"));
        assertThat(Schema.scopeOf(SchemaType.SEARCH, null)).isEqualTo("SEARCH");
        assertThat(schema.key()).isEqualTo(new SchemaKey("Name", SchemaType.RESOURCE));
        Webhook webhook = new Webhook("id", "http://x", List.of(SchemaEventType.SchemaRevoked), 0);
        assertThat(webhook.receives(SchemaEventType.SchemaRevoked)).isTrue();
        assertThat(webhook.receives(SchemaEventType.SchemaPublished)).isFalse();
    }

    @Test
    void problemTypes() {
        for (ProblemType type : ProblemType.values()) {
            assertThat(type.type()).startsWith("urn:problem-type:");
            assertThat(type.title()).isNotBlank();
            assertThat(type.status()).isBetween(400, 599);
        }
        assertThat(ProblemType.IANA_NOT_FOUND.type()).isEqualTo("urn:problem-type:iana:notFound");
        assertThat(ProblemType.NOT_FOUND.title()).isEqualTo("Resource Not Found");
        assertThat(ProblemException.ianaNotFound("x").problemType()).isEqualTo(ProblemType.IANA_NOT_FOUND);
    }
}
