package eu.simpl.onboarding.web;

import java.util.Set;

/** Who may call an operation (D26, D14). */
public record Access(Kind kind, Set<String> roles) {

    public enum Kind {
        /** Any valid end-user token. */
        AUTHENTICATED,
        /** A token holding at least one of the roles. */
        ROLES,
        /** A token with no Simpl role, or with APPLICANT and no other Simpl role (D14). */
        CREATE_REQUEST
    }

    public static final String APPLICANT = "APPLICANT";
    public static final String NOTARY = "NOTARY";
    public static final String MANAGER = "T2IAA_M";

    public static Access authenticated() {
        return new Access(Kind.AUTHENTICATED, Set.of());
    }

    public static Access roles(String... roles) {
        return new Access(Kind.ROLES, Set.of(roles));
    }

    public static Access createRequest() {
        return new Access(Kind.CREATE_REQUEST, Set.of());
    }

    /** True when a caller with the given Simpl roles may call the operation. */
    public boolean permits(Set<String> simplRoles) {
        return switch (kind) {
            case AUTHENTICATED -> true;
            case ROLES -> simplRoles.stream().anyMatch(roles::contains);
            case CREATE_REQUEST -> simplRoles.isEmpty() || simplRoles.equals(Set.of(APPLICANT));
        };
    }
}
