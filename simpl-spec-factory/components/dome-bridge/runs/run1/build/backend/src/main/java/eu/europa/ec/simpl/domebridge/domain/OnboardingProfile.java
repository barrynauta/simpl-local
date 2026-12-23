package eu.europa.ec.simpl.domebridge.domain;

import java.util.Map;
import java.util.Objects;

/** How the data space presents itself in DOME; also the content of the prepared onboarding request (D33). */
public record OnboardingProfile(String displayName, String description, String contactEmail, String website) {

    public static final String DISPLAY_NAME = "displayName";
    public static final String DESCRIPTION = "description";
    public static final String CONTACT_EMAIL = "contactEmail";
    public static final String WEBSITE = "website";

    /** The profile after a merge patch: a named property is replaced, a null clears it. */
    public OnboardingProfile merge(Map<String, String> patch) {
        return new OnboardingProfile(
                patch.getOrDefault(DISPLAY_NAME, displayName),
                patch.containsKey(DESCRIPTION) ? patch.get(DESCRIPTION) : description,
                patch.getOrDefault(CONTACT_EMAIL, contactEmail),
                patch.containsKey(WEBSITE) ? patch.get(WEBSITE) : website);
    }

    /** True when the patch would change nothing (D29). */
    public boolean isUnchangedBy(Map<String, String> patch) {
        return Objects.equals(this, merge(patch));
    }
}
