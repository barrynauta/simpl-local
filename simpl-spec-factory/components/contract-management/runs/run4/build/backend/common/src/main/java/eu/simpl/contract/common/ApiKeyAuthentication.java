package eu.simpl.contract.common;

import java.util.List;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/** A service caller identified by its API key name (E3, D50); the key itself is never kept. */
public class ApiKeyAuthentication extends AbstractAuthenticationToken {

    private final String keyName;

    public ApiKeyAuthentication(String keyName) {
        super(List.of(new SimpleGrantedAuthority("KEY_" + keyName)));
        this.keyName = keyName;
        setAuthenticated(true);
    }

    public String keyName() {
        return keyName;
    }

    @Override
    public Object getCredentials() {
        return "";
    }

    @Override
    public Object getPrincipal() {
        return keyName;
    }
}
