package eu.simpl.contract.common.security;

import java.util.Set;

/** Who calls: a service with an API key (by key name) or a user with a token and realm roles (D26). */
public record Caller(Kind kind, String keyName, Set<String> roles) {

    public static final String CONTRACT_READ = "CONTRACT_READ";
    public static final String CONTRACT_WRITE = "CONTRACT_WRITE";

    public enum Kind {
        API_KEY,
        USER
    }

    public Caller {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }

    public static Caller apiKey(String keyName) {
        return new Caller(Kind.API_KEY, keyName, Set.of());
    }

    public static Caller user(Set<String> roles) {
        return new Caller(Kind.USER, null, roles);
    }

    public boolean isUser() {
        return kind == Kind.USER;
    }

    /** CONTRACT_WRITE includes reading (D26). */
    public boolean canRead() {
        return isUser() && (roles.contains(CONTRACT_READ) || roles.contains(CONTRACT_WRITE));
    }

    public boolean canWrite() {
        return isUser() && roles.contains(CONTRACT_WRITE);
    }
}
