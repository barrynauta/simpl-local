package eu.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.simpl.offboarding.domain.Enums.Check;
import eu.simpl.offboarding.domain.Enums.Outcome;
import java.net.InetAddress;
import java.security.KeyPairGenerator;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DomainRulesTest {
  private static final ZoneId BRU = ZoneId.of("Europe/Brussels");

  private static Instant at(int y, int m, int d, int h, int min) {
    return ZonedDateTime.of(LocalDateTime.of(y, m, d, h, min), BRU).toInstant();
  }

  // ---- WorkingDays ----
  @Test
  void weekdayRequestKeepsTimeOfDayOnThirdWorkingDay() {
    // Thursday 3 Dec 2026 10:30 -> Fri, Mon, Tue
    assertThat(WorkingDays.expiry(at(2026, 12, 3, 10, 30), BRU, 3, null)).isEqualTo(at(2026, 12, 8, 10, 30));
  }

  @Test
  void mondayRequestExpiresOnThursday() {
    assertThat(WorkingDays.expiry(at(2026, 12, 7, 9, 0), BRU, 3, null)).isEqualTo(at(2026, 12, 10, 9, 0));
  }

  @Test
  void saturdayAndSundayCountFromMondayMidnight() {
    Instant expected = at(2026, 12, 10, 0, 0);
    assertThat(WorkingDays.expiry(at(2026, 12, 5, 15, 20), BRU, 3, null)).isEqualTo(expected);
    assertThat(WorkingDays.expiry(at(2026, 12, 6, 23, 59), BRU, 3, null)).isEqualTo(expected);
  }

  @Test
  void localTimeOfDayIsKeptAcrossDaylightSavingChange() {
    // Thursday 22 Oct 2026 12:00 -> Fri, Mon, Tue 27 Oct (clocks change on 25 Oct)
    assertThat(WorkingDays.expiry(at(2026, 10, 22, 12, 0), BRU, 3, null)).isEqualTo(at(2026, 10, 27, 12, 0));
  }

  @Test
  void fixedPeriodWinsOverWorkingDays() {
    Instant now = at(2026, 12, 5, 10, 0);
    assertThat(WorkingDays.expiry(now, BRU, 3, Duration.ofHours(5))).isEqualTo(now.plus(Duration.ofHours(5)));
  }

  @Test
  void weekendDetection() {
    assertThat(WorkingDays.isWeekend(DayOfWeek.SATURDAY)).isTrue();
    assertThat(WorkingDays.isWeekend(DayOfWeek.SUNDAY)).isTrue();
    assertThat(WorkingDays.isWeekend(DayOfWeek.FRIDAY)).isFalse();
  }

  // ---- CredentialIdFunction ----
  @Test
  void base58KnownVectors() {
    assertThat(CredentialIdFunction.base58("Hello World!".getBytes())).isEqualTo("2NEpo7TZRRrLZSi2U");
    assertThat(CredentialIdFunction.base58(new byte[] {0, 0, 1})).isEqualTo("112");
    assertThat(CredentialIdFunction.base58(new byte[0])).isEmpty();
  }

  @Test
  void credentialIdHasPrefixShapeAndIsDeterministic() throws Exception {
    KeyPairGenerator g = KeyPairGenerator.getInstance("RSA");
    g.initialize(2048);
    byte[] spki = g.generateKeyPair().getPublic().getEncoded();
    String id = CredentialIdFunction.ofSubjectPublicKeyInfo(spki);
    assertThat(id).startsWith("zQm").hasSize(1 + 46).matches("z[1-9A-HJ-NP-Za-km-z]+");
    assertThat(id.length()).isLessThanOrEqualTo(CredentialIdFunction.MAX_LENGTH);
    assertThat(CredentialIdFunction.ofSubjectPublicKeyInfo(spki)).isEqualTo(id);
    assertThat(CredentialIdFunction.ofSubjectPublicKeyInfo(new byte[] {1})).isNotEqualTo(id);
  }

  // ---- CheckOutcome / CheckRules ----
  @Test
  void checkOutcomeInvariants() {
    assertThatThrownBy(() -> new CheckOutcome(Check.ACTIVE_CONTRACTS, Outcome.FAILED, null))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> CheckOutcome.failed(Check.ACTIVE_CONTRACTS, 0))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(new CheckOutcome(Check.ACTIVE_CONTRACTS, Outcome.PASSED, 7).activeCount()).isNull();
    assertThat(CheckOutcome.failed(Check.ACTIVE_CONTRACTS, 2).activeCount()).isEqualTo(2);
    assertThat(CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.PASSED).passed()).isTrue();
    assertThat(CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_APPLICABLE).passed()).isTrue();
    assertThat(CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.NOT_POSSIBLE).passed()).isFalse();
    assertThat(CheckOutcome.failed(Check.ACTIVE_CONTRACTS, 1).passed()).isFalse();
  }

  @Test
  void contractsRules() {
    assertThat(CheckRules.contracts(List.of(AgentAnswer.count(1, 1), AgentAnswer.count(0, 0)), false).activeCount())
        .isEqualTo(2);
    assertThat(CheckRules.contracts(List.of(AgentAnswer.count(0, 0)), false).outcome()).isEqualTo(Outcome.PASSED);
    assertThat(CheckRules.contracts(List.of(AgentAnswer.count(0, 0)), true).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
    assertThat(CheckRules.contracts(List.of(), false).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
    assertThat(CheckRules.contracts(List.of(AgentAnswer.count(3, 0), AgentAnswer.notPossible()), false).outcome())
        .isEqualTo(Outcome.NOT_POSSIBLE);
    assertThat(AgentAnswer.notPossible().possible()).isFalse();
  }

  @Test
  void contractsWithoutAgentsRules() {
    assertThat(CheckRules.contractsWithoutAgents(null).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
    assertThat(CheckRules.contractsWithoutAgents(true).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
    assertThat(CheckRules.contractsWithoutAgents(false).outcome()).isEqualTo(Outcome.NOT_APPLICABLE);
  }

  @Test
  void resourceDescriptionRules() {
    assertThat(CheckRules.resourceDescriptions(null).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
    assertThat(CheckRules.resourceDescriptions(-1).outcome()).isEqualTo(Outcome.NOT_POSSIBLE);
    assertThat(CheckRules.resourceDescriptions(0).outcome()).isEqualTo(Outcome.PASSED);
    CheckOutcome f = CheckRules.resourceDescriptions(4);
    assertThat(f.outcome()).isEqualTo(Outcome.FAILED);
    assertThat(f.activeCount()).isEqualTo(4);
    assertThat(f.check()).isEqualTo(Check.ACTIVE_RESOURCE_DESCRIPTIONS);
  }

  @Test
  void aggregates() {
    CheckOutcome pass = CheckOutcome.of(Check.ACTIVE_CONTRACTS, Outcome.PASSED);
    CheckOutcome np = CheckOutcome.of(Check.ACTIVE_RESOURCE_DESCRIPTIONS, Outcome.NOT_POSSIBLE);
    CheckOutcome fail = CheckOutcome.failed(Check.ACTIVE_CONTRACTS, 1);
    assertThat(CheckRules.allPassed(List.of(pass, pass))).isTrue();
    assertThat(CheckRules.allPassed(List.of(pass, np))).isFalse();
    assertThat(CheckRules.anyFailed(List.of(pass, fail))).isTrue();
    assertThat(CheckRules.anyFailed(List.of(pass, np))).isFalse();
    assertThat(CheckRules.forceable(List.of(pass, np))).isTrue();
    assertThat(CheckRules.forceable(List.of(fail, np))).isFalse();
    assertThat(CheckRules.forceable(List.of(pass, pass))).isFalse();
  }

  // ---- ReasonRule ----
  @Test
  void reasonRule() {
    assertThat(ReasonRule.violation(null)).contains("required");
    assertThat(ReasonRule.violation("a".repeat(19))).contains("at least 20");
    assertThat(ReasonRule.violation("a".repeat(20))).isNull();
    assertThat(ReasonRule.violation("a".repeat(2000))).isNull();
    assertThat(ReasonRule.violation("a".repeat(2001))).contains("at most 2000");
    assertThat(ReasonRule.violation(" ".repeat(30))).contains("white space");
    assertThat(ReasonRule.violation("\t\n ".repeat(10))).contains("white space");
    // 10 emoji = 20 chars but only 10 code points
    assertThat(ReasonRule.violation("😀".repeat(10))).contains("at least 20");
    assertThat(ReasonRule.violation("😀".repeat(20))).isNull();
    assertThat(ReasonRule.violation("😀".repeat(2000))).isNull();
  }

  // ---- EmailRenderer ----
  @Test
  void cleanStripsControlCharsAndCuts() {
    assertThat(EmailRenderer.clean(null)).isEmpty();
    assertThat(EmailRenderer.clean("a\r\nb\u0000c d e\tf")).isEqualTo("abcdef");
    assertThat(EmailRenderer.clean("x".repeat(300))).hasSize(255);
    String emoji = "😀".repeat(300);
    assertThat(EmailRenderer.clean(emoji).codePointCount(0, EmailRenderer.clean(emoji).length())).isEqualTo(255);
  }

  @Test
  void rendersEmail() {
    Map<String, String> texts = Map.of(
        "offb.email.subject", "{organization} leaves {dataSpaceName}",
        "offb.email.body.greeting", "Dear {organization}",
        "offb.email.body.what", "Participant {participantId} on {offboardedAt}",
        "offb.email.body.effects", "Effects",
        "offb.email.body.final", "Final {governanceAuthorityName}",
        "offb.email.body.contact", "Contact {governanceAuthorityContact}",
        "offb.email.body.reference", "Ref {offboardingId}");
    EmailRenderer r = new EmailRenderer(texts, "Space", "Authority", "a@b.eu", BRU);
    EmailRenderer.Email e = r.render("Acme\r\nBcc: x", "p-1", "o-1", at(2026, 12, 5, 12, 0));
    assertThat(e.subject()).isEqualTo("AcmeBcc: x leaves Space");
    assertThat(e.message()).contains("Dear AcmeBcc: x", "Participant p-1 on 5 December 2026", "Final Authority",
        "Contact a@b.eu", "Ref o-1").contains("\n\n");
    assertThat(e.subject()).doesNotContain("\n");
  }

  @Test
  void missingTextFails() {
    EmailRenderer r = new EmailRenderer(Map.of(), "S", "A", "c", BRU);
    assertThatThrownBy(() -> r.render("o", "p", "i", Instant.now())).isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("offb.email.subject");
  }

  @Test
  void dateIsRenderedInConfiguredZone() {
    Map<String, String> texts = Map.of(
        "offb.email.subject", "{offboardedAt}", "offb.email.body.greeting", "g", "offb.email.body.what", "w",
        "offb.email.body.effects", "e", "offb.email.body.final", "f", "offb.email.body.contact", "c",
        "offb.email.body.reference", "r");
    Instant i = Instant.parse("2026-12-05T23:30:00Z");
    assertThat(new EmailRenderer(texts, "S", "A", "c", BRU).render("o", "p", "i", i).subject())
        .isEqualTo("6 December 2026");
    assertThat(new EmailRenderer(texts, "S", "A", "c", ZoneId.of("UTC")).render("o", "p", "i", i).subject())
        .isEqualTo("5 December 2026");
  }

  // ---- AddressPolicy ----
  @Test
  void hostPolicy() {
    AddressPolicy p = new AddressPolicy(List.of(".example", " Corp.EU "), List.of("10.0.0.0/8"), List.of());
    assertThat(p.hostAllowed("agent.example")).isTrue();
    assertThat(p.hostAllowed("AGENT.Example")).isTrue();
    assertThat(p.hostAllowed("a.corp.eu")).isTrue();
    assertThat(p.hostAllowed(".example")).isFalse();
    assertThat(p.hostAllowed("example")).isFalse();
    assertThat(p.hostAllowed("agent.other")).isFalse();
    assertThat(p.hostAllowed("10.0.0.1")).isFalse();
    assertThat(p.hostAllowed("localhost")).isFalse();
    assertThat(p.hostAllowed("[::1]")).isFalse();
    assertThat(p.hostAllowed("::1")).isFalse();
    assertThat(p.hostAllowed("bad_host.example")).isFalse();
    assertThat(p.hostAllowed(null)).isFalse();
    assertThat(new AddressPolicy(List.of(), List.of(), List.of()).hostAllowed("a.example")).isFalse();
  }

  @Test
  void addressPolicy() throws Exception {
    AddressPolicy p = new AddressPolicy(List.of(".example"), List.of("10.0.0.0/8", " "), List.of("203.0.113.0/24"));
    assertThat(p.addressAllowed(InetAddress.getByName("8.8.8.8"))).isTrue();
    assertThat(p.addressAllowed(InetAddress.getByName("10.1.2.3"))).isFalse();
    assertThat(p.addressAllowed(InetAddress.getByName("203.0.113.9"))).isFalse();
    assertThat(p.addressAllowed(InetAddress.getByName("127.0.0.1"))).isFalse();
    assertThat(p.addressAllowed(InetAddress.getByName("0.0.0.0"))).isFalse();
    assertThat(p.addressAllowed(InetAddress.getByName("169.254.1.1"))).isFalse();
    assertThat(p.addressAllowed(InetAddress.getByName("224.0.0.1"))).isFalse();
    assertThat(p.addressAllowed(InetAddress.getByName("2001:4860:4860::8888"))).isTrue();
    assertThat(p.addressAllowed(InetAddress.getByName("::1"))).isFalse();
  }

  // ---- Enums ----
  @Test
  void enumsKeepTheirContractValues() {
    assertThat(Enums.Result.values()).extracting(Enum::name)
        .containsExactly("COMPLETED", "FORCED", "STOPPED", "INTERRUPTED");
    assertThat(Enums.Outcome.valueOf("NOT_POSSIBLE")).isEqualTo(Outcome.NOT_POSSIBLE);
    assertThat(Enums.ParticipantStatus.values()).hasSize(3);
    assertThat(Enums.CredentialStatus.values()).hasSize(4);
    assertThat(Enums.RequestState.values()).hasSize(4);
    assertThat(Enums.NotificationState.values()).hasSize(4);
    assertThat(Enums.ParticipantRole.values()).hasSize(2);
    assertThat(Enums.Check.values()).hasSize(2);
  }
}
