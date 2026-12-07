package eu.europa.ec.simpl.iam.service;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;

import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import okhttp3.OkHttpClient;
import org.eclipse.edc.runtime.metamodel.annotation.Extension;
import org.eclipse.edc.runtime.metamodel.annotation.Inject;
import org.eclipse.edc.runtime.metamodel.annotation.Provider;
import org.eclipse.edc.runtime.metamodel.annotation.Provides;
import org.eclipse.edc.spi.iam.AudienceResolver;
import org.eclipse.edc.spi.iam.IdentityService;
import org.eclipse.edc.spi.monitor.Monitor;
import org.eclipse.edc.spi.result.Result;
import org.eclipse.edc.spi.system.ServiceExtension;
import org.eclipse.edc.spi.system.ServiceExtensionContext;
import org.eclipse.edc.spi.types.TypeManager;
import org.eclipse.edc.validator.spi.JsonObjectValidatorRegistry;
import org.eclipse.edc.validator.spi.ValidationResult;
import org.eclipse.edc.validator.spi.Validator;
import org.eclipse.edc.validator.spi.Violation;
import jakarta.json.JsonObject;
import java.util.Map;

@Provides(IdentityService.class)
@Extension(value = IamExtension.EXTENSION_NAME)
@NoArgsConstructor
public class IamExtension implements ServiceExtension {

    public static final String EXTENSION_NAME = "IAM";

    @Inject
    private TypeManager typeManager;

    @Inject
    private OkHttpClient client;

    @Inject
    private JsonObjectValidatorRegistry validatorRegistry;

    private MembershipGuard membershipGuard;
    private Monitor monitor;

    private static final String EDC_NS = "https://w3id.org/edc/v0.0.1/ns/";

    @Override
    public String name() {
        return EXTENSION_NAME;
    }

    @Override
    public void initialize(ServiceExtensionContext context) {
        final var iamExtensionContext = IamExtensionContext.builder()
                .region(context.getSetting("edc.mock.region", "eu"))
                .participantId(context.getParticipantId())
                .mockedAgentIdentityAttributes(new String(Base64.getDecoder()
                        .decode(context.getSetting("mocked.agent.identity.attributes", "")), StandardCharsets.UTF_8))
                .monitor(context.getMonitor())
                .authenticationProviderUrl(context.getSetting("client.authenticationprovider.url", ""))
                .build();

        monitor = context.getMonitor();
        membershipGuard = new MembershipGuard(
                context.getSetting("simpl.membership.status.url", ""),
                Long.parseLong(context.getSetting("simpl.membership.cache.seconds", "300")),
                Long.parseLong(context.getSetting("simpl.membership.timeout.millis", "2000")),
                context.getSetting("simpl.membership.address.map", ""),
                client, typeManager, context.getMonitor());
        if (membershipGuard.enabled()) {
            context.getMonitor().info("OFFB-31 membership check enabled");
        }

        context.registerService(IdentityService.class,
                new SimplIdentityService(typeManager, client, iamExtensionContext, membershipGuard));
    }

    /**
     * OFFB-31 (AD-26 b): a transfer or negotiation started through the management API toward a counterparty that is not
     * Active is refused at once (400, a validation violation), instead of being created and then retried until EDC gives up.
     * EDC 0.10 keeps one validator per type and register() replaces it, so the existing validator is read and wrapped.
     */
    @Override
    @SuppressWarnings("unchecked")
    public void start() {
        if (membershipGuard == null || !membershipGuard.enabled()) {
            return;
        }
        try {
            final var field = validatorRegistry.getClass().getDeclaredField("validators");
            field.setAccessible(true);
            final var validators = (Map<String, Validator<JsonObject>>) field.get(validatorRegistry);
            for (final var type : new String[] {EDC_NS + "TransferRequest", EDC_NS + "ContractRequest"}) {
                final Validator<JsonObject> original = validators.get(type);
                validatorRegistry.register(type, input -> {
                    final var refusal = refuseIfNotActive(input);
                    if (refusal != null) {
                        return refusal;
                    }
                    return original == null ? ValidationResult.success() : original.validate(input);
                });
            }
            monitor.info("OFFB-31 start-time check registered for TransferRequest and ContractRequest");
        } catch (Exception e) {
            monitor.warning("OFFB-31 start-time check not registered: " + e.getMessage());
        }
    }

    private ValidationResult refuseIfNotActive(final JsonObject input) {
        final var values = input.getJsonArray(EDC_NS + "counterPartyAddress");
        if (values == null || values.isEmpty()) {
            return null;
        }
        final var address = values.getJsonObject(0).getString("@value", null);
        final var counterparty = membershipGuard.participantForAddress(address);
        if (counterparty == null) {
            return null;
        }
        final var verdict = membershipGuard.check(counterparty);
        if (verdict.allowed()) {
            return null;
        }
        monitor.info("OFFB-31: start of a transfer or negotiation with " + address + " refused: " + verdict.reason());
        return ValidationResult.failure(Violation.violation(
                "Counterparty is not an active participant: " + verdict.reason(), "counterPartyAddress", address));
    }

    @Provider
    public AudienceResolver audienceResolver() {
        return (msg) -> Result.success(msg.getCounterPartyAddress());
    }

    @Builder
    @Getter
    public static class IamExtensionContext {
        private final String region;
        private final String participantId;
        private final String mockedAgentIdentityAttributes;
        private final Monitor monitor;
        private final String authenticationProviderUrl;
    }
}
