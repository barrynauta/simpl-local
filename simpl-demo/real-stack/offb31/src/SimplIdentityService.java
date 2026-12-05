package eu.europa.ec.simpl.iam.service;

import com.fasterxml.jackson.core.type.TypeReference;
import eu.europa.ec.simpl.iam.jwt.IdentityAttribute;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.SneakyThrows;
import lombok.ToString;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import org.eclipse.edc.spi.iam.ClaimToken;
import org.eclipse.edc.spi.iam.IdentityService;
import org.eclipse.edc.spi.iam.TokenParameters;
import org.eclipse.edc.spi.iam.TokenRepresentation;
import org.eclipse.edc.spi.iam.VerificationContext;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.types.TypeManager;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

public class SimplIdentityService implements IdentityService {

    private final TypeManager typeManager;
    private final OkHttpClient client;
    private final IamExtension.IamExtensionContext extensionContext;
    private final MembershipGuard membershipGuard;

    public SimplIdentityService(final TypeManager typeManager,
                                final OkHttpClient client,
                                final IamExtension.IamExtensionContext extensionContext) {
        this(typeManager, client, extensionContext, null);
    }

    public SimplIdentityService(final TypeManager typeManager,
                                final OkHttpClient client,
                                final IamExtension.IamExtensionContext extensionContext,
                                final MembershipGuard membershipGuard) {
        this.typeManager = typeManager;
        this.client = client;
        this.extensionContext = extensionContext;
        this.membershipGuard = membershipGuard;
    }

    @Override
    @SneakyThrows
    public Result<TokenRepresentation> obtainClientCredentials(TokenParameters parameters) {
        // OFFB-31 (AD-26 b): refuse before sending anything to a counterparty that is not Active.
        if (membershipGuard != null && membershipGuard.enabled()) {
            final var audience = parameters.getStringClaim("aud");
            final var counterparty = membershipGuard.participantForAddress(audience);
            if (counterparty != null) {
                final var verdict = membershipGuard.check(counterparty);
                if (!verdict.allowed()) {
                    extensionContext.getMonitor().info("OFFB-31: outgoing message to " + audience
                            + " refused: " + verdict.reason());
                    return Result.failure("Counterparty is not an active participant: " + verdict.reason());
                }
            }
        }
        final var isMockedIdentityAttributes = !extensionContext.getMockedAgentIdentityAttributes().isEmpty();

        if(isMockedIdentityAttributes) {
            extensionContext.getMonitor().debug("SimplIdentityService obtainClientCredentials is disabled, "
                    + "using mocked identity attributes");
        }

        final var identityAttributesFromAuthProvider = isMockedIdentityAttributes
                ? typeManager.readValue(typeManager.getMapper().
                        readTree(extensionContext.getMockedAgentIdentityAttributes()).toString(),
                new TypeReference<List<AgentIdentityAttribute>>() {})
                : getParticipantIdentityAttributesFromAuthenticationProvider();

        final var token = new Token();
        if (!identityAttributesFromAuthProvider.isEmpty()) {
            extensionContext.getMonitor().debug("SimplIdentityService::obtainClientCredentials "
                    + "-> identity attributes from auth provider = " + identityAttributesFromAuthProvider);
            
            token.setIdentityAttributes(identityAttributesFromAuthProvider
                    .stream()
                    .map(SimplIdentityService::toIdentityAttribute)
                    .toList());
        }
        token.setAudience(parameters.getStringClaim("aud"));
        token.setRegion(extensionContext.getRegion());
        token.setClientId(extensionContext.getParticipantId());
        final var tokenAsString = typeManager.writeValueAsString(token);
        extensionContext.getMonitor().debug("SimplIdentityService::obtainClientCredentials -> token = "
                + tokenAsString);
        return Result.success(TokenRepresentation.Builder.newInstance()
                .token(tokenAsString)
                .build());
    }

    @Override
    public Result<ClaimToken> verifyJwtToken(TokenRepresentation tokenRepresentation, VerificationContext context) {
        var token = typeManager.readValue(tokenRepresentation.getToken(), Token.class);

        extensionContext.getMonitor().debug("SimplIdentityService::verifyJwtToken -> token = " + token.toString());
        // OFFB-31 (AD-26 b): refuse a counterparty that is not Active.
        if (membershipGuard != null && membershipGuard.enabled()) {
            final var verdict = membershipGuard.check(token.clientId);
            if (!verdict.allowed()) {
                extensionContext.getMonitor().info("OFFB-31: incoming message from " + token.clientId
                        + " refused: " + verdict.reason());
                return Result.failure("Counterparty is not an active participant: " + verdict.reason());
            }
        }
        // An empty or missing attribute set is a valid answer, never a null claim (demo finding of 5 Dec 2026).
        final List<IdentityAttribute> attributes = token.identityAttributes == null ? List.of() : token.identityAttributes;
        return Result.success(ClaimToken.Builder.newInstance()
                .claim("region", token.region)
                .claim("client_id", token.clientId)
                .claim("identity_attributes", attributes)
                .build());
    }

    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    private static class Token {
        private String region;
        private String audience;
        private String clientId;
        private List<IdentityAttribute> identityAttributes;
    }

    private static IdentityAttribute toIdentityAttribute(final AgentIdentityAttribute agentIdentityAttribute) {
        final var formatter = DateTimeFormatter.ISO_DATE_TIME;
        return IdentityAttribute.builder()
                .id(agentIdentityAttribute.getId())
                .code(agentIdentityAttribute.getCode())
                .name(agentIdentityAttribute.getName())
                .assignableToRoles(agentIdentityAttribute.isAssignableToRoles())
                .enabled(agentIdentityAttribute.isEnabled())
                .creationTimestamp(LocalDateTime.parse(agentIdentityAttribute.getCreationTimestamp(), formatter))
                .updateTimestamp(LocalDateTime.parse(agentIdentityAttribute.getUpdateTimestamp(), formatter))
                .build();
    }

    @SneakyThrows
    private  List<AgentIdentityAttribute> getParticipantIdentityAttributesFromAuthenticationProvider() {

        final var url = extensionContext.getAuthenticationProviderUrl() + "/participant/identityAttributes";
        final var request = new Request.Builder().get().url(url).build();
        try (final var response = client.newCall(request).execute()) {
            final var responseBody = Objects.requireNonNull(response.body()).string();
            if(!response.isSuccessful()) {
                extensionContext.getMonitor()
                        .debug("SimplIdentityService::getParticipantIdentityAttributesFromAuthenticationProvider "
                                + "-> unsuccessful call to auth provider. Returned body: " + responseBody);
            }

            final var jsonNode = typeManager.getMapper().readTree(responseBody).toString();
            return typeManager.readValue(jsonNode, new TypeReference<List<AgentIdentityAttribute>>() {
            });
        }
    }
}
