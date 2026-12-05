package eu.simpl.onboarding.domain;

import java.util.EnumSet;
import java.util.Set;

/** Actions allowed per status without a status change (D10, D12, D13, D17, D18; glossary). */
public final class StatusPolicy {

    private static final Set<RequestStatus> OPEN =
            EnumSet.of(RequestStatus.IN_PROGRESS, RequestStatus.EVALUATING, RequestStatus.IN_REVIEW);

    private StatusPolicy() {}

    public static boolean applicantMayEditContent(RequestStatus s) {
        return s == RequestStatus.IN_PROGRESS;
    }

    public static boolean notaryMayComment(RequestStatus s) {
        return s == RequestStatus.IN_REVIEW;
    }

    public static boolean notaryMayRequestDocument(RequestStatus s) {
        return s == RequestStatus.IN_REVIEW;
    }

    public static boolean notaryMayReplaceIdentityAttributes(RequestStatus s) {
        return s == RequestStatus.IN_REVIEW;
    }

    public static boolean notaryMaySetTimeframe(RequestStatus s) {
        return OPEN.contains(s);
    }

    public static boolean mayStoreCredentialId(RequestStatus s) {
        return s == RequestStatus.APPROVED;
    }

    public static boolean applicantMayDelete(RequestStatus s) {
        return OPEN.contains(s);
    }

    public static boolean notaryMayDelete(RequestStatus s) {
        return s.isFinal();
    }
}
