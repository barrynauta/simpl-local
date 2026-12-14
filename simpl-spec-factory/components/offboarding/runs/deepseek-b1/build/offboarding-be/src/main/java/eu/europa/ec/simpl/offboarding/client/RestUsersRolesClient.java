package eu.europa.ec.simpl.offboarding.client;

import eu.europa.ec.simpl.offboarding.client.NeighbourModels.UserRecord;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** RestClient implementation of the Users and Roles account disabling (I13), with the service token. */
@Component
public class RestUsersRolesClient implements UsersRolesClient {

    private static final String SCOPE_USER_DISABLE = "user:disable";

    private final NeighbourHttpClient http;
    private final RestClient client;
    private final RequestContext ctx;
    private final TokenService tokens;

    public RestUsersRolesClient(
            NeighbourHttpClient http, OffboardingProperties props, RequestContext ctx, TokenService tokens) {
        this.http = http;
        this.client = http.client(props.getUsersRolesBaseUrl());
        this.ctx = ctx;
        this.tokens = tokens;
    }

    @Override
    public UserRecord getUserById(UUID userId) {
        return http.call(() -> {
            RestClient.RequestHeadersSpec<?> spec = client.get().uri("/users/{userId}", userId);
            http.addHeaders(spec, tokens.serviceToken(SCOPE_USER_DISABLE));
            spec.header("X-Simpl-Operator-Id", ctx.operatorId() == null ? "" : ctx.operatorId());
            return spec.retrieve().body(UserRecord.class);
        });
    }

    @Override
    public void updateUserById(UUID userId, UserRecord user, boolean enabled) {
        http.call(() -> {
            RestClient.RequestBodySpec spec = client.put().uri("/users/{userId}", userId);
            http.addHeaders(spec, tokens.serviceToken(SCOPE_USER_DISABLE));
            spec.header("X-Simpl-Operator-Id", ctx.operatorId() == null ? "" : ctx.operatorId());
            spec.body(Map.of(
                    "username", user.username() == null ? "" : user.username(),
                    "firstName", user.firstName() == null ? "" : user.firstName(),
                    "lastName", user.lastName() == null ? "" : user.lastName(),
                    "email", user.email() == null ? "" : user.email(),
                    "roles", user.roles() == null ? List.of() : user.roles(),
                    "enabled", enabled));
            spec.retrieve().toBodilessEntity();
            return null;
        });
    }
}
