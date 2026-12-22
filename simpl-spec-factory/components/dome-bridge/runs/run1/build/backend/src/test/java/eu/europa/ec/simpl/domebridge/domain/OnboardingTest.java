package eu.europa.ec.simpl.domebridge.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class OnboardingTest {

    private static final Instant BEFORE = Instant.parse("2026-12-01T00:00:00Z");
    private static final Instant NOW = Instant.parse("2026-12-22T00:00:00Z");
    private static final OnboardingProfile PROFILE =
            new OnboardingProfile("Energy", "About", "a@energy.example", "https://energy.example");
    private static final PublicationConnection CONNECTION = new PublicationConnection("secret", "1.0");
    private static final Map<String, String> PATCH = Map.of("displayName", "Energy EU");
    private static final ProfileChange PENDING = new ProfileChange(ProfileChange.State.PENDING, PATCH, null);

    /** The operations on an onboarding and the states that allow them (section 3.2). */
    private enum Operation {
        REQUEST_AGAIN("WITHDRAWN,REJECTED,DEACTIVATED", o -> o.requestAgain("other", PROFILE, NOW)),
        WITHDRAW("REQUESTED,CLARIFICATION_REQUESTED", o -> o.withdraw(NOW)),
        DECIDE("REQUESTED,CLARIFICATION_REQUESTED", o -> o.decide(decision("APPROVED", null, null), NOW)),
        CORRECT("CLARIFICATION_REQUESTED", o -> {
            o.requireClarificationRequested();
            return o;
        }),
        CONNECT("APPROVED,CONNECTED", o -> o.connect(CONNECTION, NOW)),
        CHANGE_PROFILE("CONNECTED", o -> o.prepareProfileChange(PATCH, NOW)),
        START_DEACTIVATION("APPROVED,CONNECTED", o -> o.startDeactivation(NOW)),
        END_DEACTIVATION("DEACTIVATING", o -> o.endDeactivation(false, NOW)),
        FAIL_DEACTIVATION("DEACTIVATING", o -> o.failDeactivation(List.of("svc-1"), NOW));

        private final Set<OnboardingState> allowed = EnumSet.noneOf(OnboardingState.class);
        private final Function<Onboarding, Onboarding> call;

        Operation(String allowed, Function<Onboarding, Onboarding> call) {
            for (String state : allowed.split(",")) {
                this.allowed.add(OnboardingState.valueOf(state));
            }
            this.call = call;
        }
    }

    private static OnboardingDecision decision(String verdict, String reference, String note) {
        return new OnboardingDecision(OnboardingDecision.Verdict.valueOf(verdict), reference, note);
    }

    private static Onboarding in(OnboardingState state) {
        return in(state, null, false);
    }

    private static Onboarding in(OnboardingState state, ProfileChange change, boolean secretRemovalRequired) {
        return new Onboarding(
                state,
                4,
                "sandbox",
                PROFILE,
                "ref",
                "note",
                CONNECTION,
                change,
                List.of("svc-9"),
                secretRemovalRequired,
                BEFORE);
    }

    @ParameterizedTest
    @EnumSource(Operation.class)
    @DisplayName("Section 3.2: each operation only in the states that allow it")
    void transitions(Operation operation) {
        for (OnboardingState state : OnboardingState.values()) {
            Onboarding onboarding = in(state);
            if (operation.allowed.contains(state)) {
                Onboarding after = operation.call.apply(onboarding);
                if (operation != Operation.CORRECT) {
                    assertThat(after.version()).isEqualTo(5);
                    assertThat(after.updatedAt()).isEqualTo(NOW);
                }
            } else {
                assertThatThrownBy(() -> operation.call.apply(onboarding))
                        .as("%s in %s", operation, state)
                        .isInstanceOfSatisfying(
                                ProblemException.class,
                                e -> assertThat(e.type()).isEqualTo(ProblemType.INVALID_STATE))
                        .hasMessageContaining(state.name());
            }
        }
    }

    @Test
    @DisplayName("DOME-R12, D24: a request, and a new one that clears what belonged to the former")
    void request() {
        Onboarding first = Onboarding.request("sandbox", PROFILE, NOW);
        assertThat(first.state()).isEqualTo(OnboardingState.REQUESTED);
        assertThat(first.version()).isEqualTo(1);

        Onboarding again = in(OnboardingState.DEACTIVATED, PENDING, true).requestAgain("other", PROFILE, NOW);
        assertThat(again)
                .isEqualTo(new Onboarding(
                        OnboardingState.REQUESTED, 5, "other", PROFILE, null, null, null, null, null, true, NOW));
    }

    @Test
    @DisplayName("DOME-R13: a decision leads to its state and keeps a reference that is not given again")
    void decisions() {
        Onboarding requested = in(OnboardingState.REQUESTED);
        Onboarding rejected = requested.decide(decision("REJECTED", null, "why"), NOW);
        assertThat(rejected.state()).isEqualTo(OnboardingState.REJECTED);
        assertThat(rejected.decisionNote()).isEqualTo("why");
        assertThat(rejected.domeReference()).isEqualTo("ref");
        Onboarding approved = requested.decide(decision("APPROVED", "new", null), NOW);
        assertThat(approved.state()).isEqualTo(OnboardingState.APPROVED);
        assertThat(approved.domeReference()).isEqualTo("new");
        assertThat(requested
                        .decide(decision("CLARIFICATION_REQUESTED", null, null), NOW)
                        .state())
                .isEqualTo(OnboardingState.CLARIFICATION_REQUESTED);
    }

    @Test
    @DisplayName("DOME-R14, AD-08: connecting ends the reminder to remove an old secret")
    void connect() {
        PublicationConnection other = new PublicationConnection("other", "2.0");
        Onboarding connected = in(OnboardingState.APPROVED, null, true).connect(other, NOW);
        assertThat(connected.state()).isEqualTo(OnboardingState.CONNECTED);
        assertThat(connected.connection()).isEqualTo(other);
        assertThat(connected.secretRemovalRequired()).isFalse();
        assertThat(connected.remainingOfferings()).containsExactly("svc-9");
    }

    @Test
    @DisplayName("DOME-R16: a change is pending until it is confirmed or refused")
    void profileChange() {
        Onboarding pending = in(OnboardingState.CONNECTED).prepareProfileChange(PATCH, NOW);
        assertThat(pending.profile()).isEqualTo(PROFILE);
        assertThat(pending.profileChange()).isEqualTo(PENDING);
        assertThatThrownBy(() -> pending.prepareProfileChange(PATCH, NOW)).hasMessageContaining("already pending");

        Onboarding confirmed = pending.decideProfileChange(true, "ok", NOW);
        assertThat(confirmed.profile().displayName()).isEqualTo("Energy EU");
        assertThat(confirmed.version()).isEqualTo(6);
        assertThat(confirmed.profileChange()).isEqualTo(new ProfileChange(ProfileChange.State.CONFIRMED, PATCH, "ok"));
        assertThatThrownBy(() -> confirmed.decideProfileChange(true, null, NOW))
                .hasMessageContaining("No profile change");

        Onboarding refused = pending.decideProfileChange(false, null, NOW);
        assertThat(refused.profile()).isEqualTo(PROFILE);
        assertThat(refused.profileChange().state()).isEqualTo(ProfileChange.State.REFUSED);
        assertThatThrownBy(() -> in(OnboardingState.DEACTIVATED, PENDING, false).decideProfileChange(true, null, NOW))
                .hasMessageContaining("DEACTIVATED");
        assertThatThrownBy(() -> in(OnboardingState.CONNECTED).decideProfileChange(true, null, NOW))
                .hasMessageContaining("No profile change");
    }

    @Test
    @DisplayName("D29: a patch that changes nothing is a malformed request")
    void unchangedProfile() {
        assertThatThrownBy(
                        () -> in(OnboardingState.CONNECTED).prepareProfileChange(Map.of("displayName", "Energy"), NOW))
                .isInstanceOfSatisfying(ProblemException.class, e -> {
                    assertThat(e.type()).isEqualTo(ProblemType.BAD_REQUEST);
                    assertThat(e.invalidParams()).extracting(InvalidParam::name).containsExactly("displayName");
                });
    }

    @Test
    @DisplayName("RFC 7386: a merge replaces what is named and clears what is null")
    void merge() {
        assertThat(PROFILE.merge(Map.of("contactEmail", "b@energy.example", "website", "https://b.example")))
                .isEqualTo(new OnboardingProfile("Energy", "About", "b@energy.example", "https://b.example"));
        assertThat(PROFILE.merge(Collections.singletonMap("description", null)).description())
                .isNull();
        assertThat(PROFILE.merge(Collections.singletonMap("website", null)).website())
                .isNull();
        assertThat(PROFILE.isUnchangedBy(PATCH)).isFalse();
    }

    @Test
    @DisplayName("DOME-R17: the end of a deactivation, with or without what remains")
    void deactivation() {
        Onboarding running = in(OnboardingState.CONNECTED, PENDING, false).startDeactivation(NOW);
        assertThat(running.state()).isEqualTo(OnboardingState.DEACTIVATING);
        assertThat(running.remainingOfferings()).isNull();
        assertThat(running.connection()).isEqualTo(CONNECTION);

        Onboarding ended = running.endDeactivation(true, NOW);
        assertThat(ended.state()).isEqualTo(OnboardingState.DEACTIVATED);
        assertThat(ended.connection()).isNull();
        assertThat(ended.secretRemovalRequired()).isTrue();
        assertThat(ended.profileChange()).isEqualTo(PENDING);
        assertThat(running.endDeactivation(false, NOW).secretRemovalRequired()).isFalse();
        assertThat(in(OnboardingState.DEACTIVATING, null, true)
                        .endDeactivation(false, NOW)
                        .secretRemovalRequired())
                .isTrue();

        Onboarding stopped = running.failDeactivation(List.of("svc-1"), NOW);
        assertThat(stopped.state()).isEqualTo(OnboardingState.CONNECTED);
        assertThat(stopped.remainingOfferings()).containsExactly("svc-1");
        assertThat(stopped.connection()).isEqualTo(CONNECTION);
    }

    @Test
    @DisplayName("DOME-R12: a withdrawn request keeps its profile")
    void withdraw() {
        Onboarding withdrawn = in(OnboardingState.REQUESTED).withdraw(NOW);
        assertThat(withdrawn.state()).isEqualTo(OnboardingState.WITHDRAWN);
        assertThat(withdrawn.profile()).isEqualTo(PROFILE);
    }
}
