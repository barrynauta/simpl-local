package eu.europa.ec.simpl.onboarding.unit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.eidas.EidasCatalogue;
import eu.europa.ec.simpl.onboarding.eidas.EidasDocumentParser;
import eu.europa.ec.simpl.onboarding.notification.MailComposer;
import eu.europa.ec.simpl.onboarding.notification.MailEvent;
import eu.europa.ec.simpl.onboarding.service.Paging;
import eu.europa.ec.simpl.onboarding.service.RequestService;
import eu.europa.ec.simpl.onboarding.web.ApiException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import tools.jackson.databind.json.JsonMapper;

class PureLogicTest {

    final EidasCatalogue catalogue = new EidasCatalogue();
    final EidasDocumentParser parser =
            new EidasDocumentParser(JsonMapper.builder().build(), catalogue);

    @Test
    void pagingClampsAndWhitelistsSort() {
        Map<String, String> fields = Map.of("organization", "organization");
        Pageable p = Paging.of("-3", "1000", List.of("organization,desc", "secret,asc"), fields, Sort.by("id"));
        assertThat(p.getPageNumber()).isZero();
        assertThat(p.getPageSize()).isEqualTo(100);
        assertThat(p.getSort().getOrderFor("organization").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(p.getSort().getOrderFor("secret")).isNull();
        Pageable d = Paging.of("x", "0", null, fields, Sort.by("id"));
        assertThat(d.getPageSize()).isEqualTo(20);
        assertThat(d.getSort()).isEqualTo(Sort.by("id"));
    }

    @Test
    void credentialIdMustDecodeTo48Bytes() {
        String good = "8xtUs4eNBzu1eEkDdVLCYktyH5PS2YchwD5C8RYaYN8Q1wjjb5qGPszX1TJYxt9fa1";
        assertThat(RequestService.credentialId(" " + good + " ")).isEqualTo(good);
        assertThatThrownBy(() -> RequestService.credentialId("0OIl")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> RequestService.credentialId("abc")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> RequestService.credentialId("  ")).isInstanceOf(ApiException.class);
    }

    @Test
    void eidasParserUnwrapsEveryEncoding() {
        String attrs = "{\"CurrentFamilyName\":[\"Tester\",\"Other\"],\"LegalName\":\"ACME\",\"unknown\":1}";
        UUID family = catalogue.byName("CurrentFamilyName").orElseThrow().id();
        UUID legal = catalogue.byName("LegalName").orElseThrow().id();
        for (String doc : List.of(
                "{\"smssp_response\":" + attrs + "}",
                "{\"smssp_response\":" + JsonMapper.builder().build().writeValueAsString(attrs) + "}",
                "{\"smssp_response\":\"" + Base64.getEncoder().encodeToString(attrs.getBytes(StandardCharsets.UTF_8))
                        + "\"}",
                attrs,
                "{\"attributes\":[{\"name\":\"CurrentFamilyName\",\"value\":\"Tester\"},"
                        + "{\"name\":\"LegalName\",\"value\":\"ACME\"}]}")) {
            Map<UUID, String> values = parser.values(doc.getBytes(StandardCharsets.UTF_8));
            assertThat(values).as(doc).containsEntry(family, "Tester").containsEntry(legal, "ACME");
        }
        assertThat(parser.values("not json".getBytes())).isEmpty();
        assertThat(parser.values(new byte[0])).isEmpty();
        assertThat(parser.values("[1,2]".getBytes())).isEmpty();
        assertThat(catalogue.all()).hasSize(18);
        assertThat(catalogue.byId(family)).isPresent();
    }

    @Test
    void mailsFollowTheTemplates() {
        MailEvent e = new MailEvent(
                MailEvent.Kind.APPLICANT_STATUS,
                UUID.randomUUID(),
                "ACME",
                "Ann",
                "ann@example.org",
                Instant.parse("2026-01-02T10:00:00Z"),
                RequestStatus.REJECTED,
                "Incomplete");
        MailComposer.Mail status = MailComposer.applicantStatus(e, "REJECTED", "http://ui/x");
        assertThat(status.subject()).isEqualTo("ACME - Onboarding Request REJECTED");
        assertThat(status.body()).contains("Dear Ann", "Rejection cause: Incomplete", "http://ui/x");
        assertThat(MailComposer.applicantExpired(e, "REJECTED", "l").subject())
                .isEqualTo("ACME - Onboarding Request Deleted");
        assertThat(MailComposer.notaryReview(e, "IN REVIEW", "l").subject())
                .isEqualTo("ACME - Onboarding Request Ready for Review");
        assertThat(MailComposer.notaryAutoApproved(e, "APPROVED", "l").subject())
                .isEqualTo("ACME - Onboarding Request Automatically Approved");
    }
}
