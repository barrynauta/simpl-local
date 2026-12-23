package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.domebridge.domain.Onboarding;
import eu.europa.ec.simpl.domebridge.domain.OnboardingProfile;
import eu.europa.ec.simpl.domebridge.domain.OnboardingState;
import eu.europa.ec.simpl.domebridge.domain.ProblemType;
import eu.europa.ec.simpl.domebridge.domain.ProfileChange;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** The onboarding as the contract shows it. The name of the credential secret is not part of it. */
@JsonInclude(JsonInclude.Include.NON_NULL)
record OnboardingBody(
        OnboardingState state,
        int version,
        String environment,
        Profile profile,
        String domeReference,
        String publicationSchemaVersion,
        Change profileChange,
        String decisionNote,
        DeactivationFailure deactivationFailure,
        boolean secretRemovalRequired,
        Instant updatedAt) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Profile(String displayName, String description, String contactEmail, String website) {
        static Profile of(OnboardingProfile profile) {
            return new Profile(profile.displayName(), profile.description(), profile.contactEmail(), profile.website());
        }
    }

    /** A null in the profile of a change clears that value. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Change(ProfileChange.State state, Map<String, String> profile, String note) {}

    record DeactivationFailure(String type, String title, int status, List<String> remainingOfferings) {}

    static OnboardingBody of(Onboarding onboarding) {
        ProfileChange change = onboarding.profileChange();
        return new OnboardingBody(
                onboarding.state(),
                onboarding.version(),
                onboarding.environment(),
                Profile.of(onboarding.profile()),
                onboarding.domeReference(),
                onboarding.connection() == null ? null : onboarding.connection().publicationSchemaVersion(),
                change == null ? null : new Change(change.state(), change.profile(), change.note()),
                onboarding.decisionNote(),
                failure(onboarding.remainingOfferings()),
                onboarding.secretRemovalRequired(),
                onboarding.updatedAt());
    }

    private static DeactivationFailure failure(List<String> remainingOfferings) {
        ProblemType type = ProblemType.OFFERINGS_STILL_PUBLISHED;
        return remainingOfferings == null
                ? null
                : new DeactivationFailure(type.urn(), type.title(), type.status(), remainingOfferings);
    }
}
