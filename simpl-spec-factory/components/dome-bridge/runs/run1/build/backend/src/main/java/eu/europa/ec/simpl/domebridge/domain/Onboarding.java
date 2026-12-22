package eu.europa.ec.simpl.domebridge.domain;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The onboarding of the data space into DOME: its state and the transitions of section 3.2. Every change gives a new
 * value, one version up. A transition that is not allowed in the current state is refused with {@code invalidState}.
 *
 * @param remainingOfferings the live offerings a deactivation could not withdraw, or null when there was no failure
 */
public record Onboarding(
        OnboardingState state,
        int version,
        String environment,
        OnboardingProfile profile,
        String domeReference,
        String decisionNote,
        PublicationConnection connection,
        ProfileChange profileChange,
        List<String> remainingOfferings,
        boolean secretRemovalRequired,
        Instant updatedAt) {

    private static final Set<OnboardingState> ENDED =
            Set.of(OnboardingState.WITHDRAWN, OnboardingState.REJECTED, OnboardingState.DEACTIVATED);
    private static final Set<OnboardingState> UNDECIDED =
            Set.of(OnboardingState.REQUESTED, OnboardingState.CLARIFICATION_REQUESTED);
    private static final Set<OnboardingState> CONNECTABLE = Set.of(OnboardingState.APPROVED, OnboardingState.CONNECTED);

    /** The first request of the data space. */
    public static Onboarding request(String environment, OnboardingProfile profile, Instant now) {
        return new Onboarding(
                OnboardingState.REQUESTED, 1, environment, profile, null, null, null, null, null, false, now);
    }

    /**
     * A new request after the former one ended. The version goes on, and what belonged to the former request is cleared,
     * except the note that a secret must still be removed by hand (D24).
     *
     * @throws ProblemException invalidState when the current onboarding has not ended
     */
    public Onboarding requestAgain(String newEnvironment, OnboardingProfile newProfile, Instant now) {
        require(ENDED);
        return new Onboarding(
                OnboardingState.REQUESTED,
                version + 1,
                newEnvironment,
                newProfile,
                null,
                null,
                null,
                null,
                null,
                secretRemovalRequired,
                now);
    }

    /**
     * Withdraws a request DOME has not decided.
     *
     * @throws ProblemException invalidState when DOME already decided
     */
    public Onboarding withdraw(Instant now) {
        require(UNDECIDED);
        return with(OnboardingState.WITHDRAWN, connection, profileChange, null, secretRemovalRequired, now);
    }

    /**
     * Records the decision of DOME.
     *
     * @throws ProblemException invalidState when no request is waiting for a decision
     */
    public Onboarding decide(OnboardingDecision decision, Instant now) {
        require(UNDECIDED);
        return new Onboarding(
                decision.decision().leadsTo(),
                version + 1,
                environment,
                profile,
                decision.domeReference() == null ? domeReference : decision.domeReference(),
                decision.note(),
                connection,
                profileChange,
                remainingOfferings,
                secretRemovalRequired,
                now);
    }

    /**
     * Checks that a correction may be prepared.
     *
     * @throws ProblemException invalidState when DOME did not ask for clarification
     */
    public void requireClarificationRequested() {
        require(Set.of(OnboardingState.CLARIFICATION_REQUESTED));
    }

    /**
     * Checks that a publication connection may be configured or replaced.
     *
     * @throws ProblemException invalidState outside APPROVED and CONNECTED
     */
    public void requireConnectable() {
        require(CONNECTABLE);
    }

    /**
     * Connects the data space, or replaces the credentials of a connected one.
     *
     * @throws ProblemException invalidState outside APPROVED and CONNECTED
     */
    public Onboarding connect(PublicationConnection newConnection, Instant now) {
        requireConnectable();
        return with(OnboardingState.CONNECTED, newConnection, profileChange, remainingOfferings, false, now);
    }

    /**
     * Prepares a change of the profile; it stays pending until DOME answers (A15).
     *
     * @throws ProblemException invalidState when not connected or when a change is already pending, badRequest when the
     *     patch changes nothing (D29)
     */
    public Onboarding prepareProfileChange(Map<String, String> patch, Instant now) {
        require(Set.of(OnboardingState.CONNECTED));
        if (hasPendingChange()) {
            throw new ProblemException(ProblemType.INVALID_STATE, "A profile change is already pending");
        }
        if (profile.isUnchangedBy(patch)) {
            throw ProblemException.badRequest(
                    patch.keySet().stream().findFirst().orElse("profile"), "the profile already has these values");
        }
        return with(
                state,
                connection,
                new ProfileChange(ProfileChange.State.PENDING, patch, null),
                remainingOfferings,
                secretRemovalRequired,
                now);
    }

    /**
     * Records the answer of DOME to the pending change; only a confirmed change is applied (DOME-R16).
     *
     * @throws ProblemException invalidState when not connected or when nothing is pending
     */
    public Onboarding decideProfileChange(boolean confirmed, String note, Instant now) {
        require(Set.of(OnboardingState.CONNECTED));
        if (!hasPendingChange()) {
            throw new ProblemException(ProblemType.INVALID_STATE, "No profile change is pending");
        }
        ProfileChange decided = new ProfileChange(
                confirmed ? ProfileChange.State.CONFIRMED : ProfileChange.State.REFUSED, profileChange.profile(), note);
        return new Onboarding(
                state,
                version + 1,
                environment,
                confirmed ? profile.merge(profileChange.profile()) : profile,
                domeReference,
                decisionNote,
                connection,
                decided,
                remainingOfferings,
                secretRemovalRequired,
                now);
    }

    /**
     * Starts the deactivation (D20).
     *
     * @throws ProblemException invalidState outside APPROVED and CONNECTED
     */
    public Onboarding startDeactivation(Instant now) {
        require(CONNECTABLE);
        return with(OnboardingState.DEACTIVATING, connection, profileChange, null, secretRemovalRequired, now);
    }

    /** Ends the deactivation: no live offering is left and the secret reference is removed (AD-08). */
    public Onboarding endDeactivation(boolean secretMustBeRemovedByHand, Instant now) {
        require(Set.of(OnboardingState.DEACTIVATING));
        return with(
                OnboardingState.DEACTIVATED,
                null,
                profileChange,
                null,
                secretMustBeRemovedByHand || secretRemovalRequired,
                now);
    }

    /** Goes back to CONNECTED because live offerings remain (DOME-R17). */
    public Onboarding failDeactivation(List<String> remaining, Instant now) {
        require(Set.of(OnboardingState.DEACTIVATING));
        return with(
                OnboardingState.CONNECTED,
                connection,
                profileChange,
                List.copyOf(remaining),
                secretRemovalRequired,
                now);
    }

    private boolean hasPendingChange() {
        return profileChange != null && profileChange.isPending();
    }

    private void require(Set<OnboardingState> allowed) {
        if (!allowed.contains(state)) {
            throw new ProblemException(
                    ProblemType.INVALID_STATE, "The operation is not allowed while the onboarding is " + state);
        }
    }

    private Onboarding with(
            OnboardingState newState,
            PublicationConnection newConnection,
            ProfileChange newChange,
            List<String> newRemaining,
            boolean newSecretRemovalRequired,
            Instant now) {
        return new Onboarding(
                newState,
                version + 1,
                environment,
                profile,
                domeReference,
                decisionNote,
                newConnection,
                newChange,
                newRemaining,
                newSecretRemovalRequired,
                now);
    }
}
