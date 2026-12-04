package eu.simpl.onboarding.template;

import eu.simpl.onboarding.api.Bodies.RuleBody;
import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.common.Messages;
import eu.simpl.onboarding.common.ProblemType;
import eu.simpl.onboarding.config.OnboardingProperties;
import eu.simpl.onboarding.domain.CompositeStrategy;
import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.EidasAttributeCondition;
import eu.simpl.onboarding.domain.PlainText;
import eu.simpl.onboarding.domain.RuleDefinition;
import eu.simpl.onboarding.domain.RuleType;
import eu.simpl.onboarding.domain.ValidationUriPolicy;
import eu.simpl.onboarding.persistence.DocumentTemplateEntity;
import eu.simpl.onboarding.reference.EidasCatalogue;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Checks a rule body against decisions D8, D22 and D24 and turns it into the stored {@link RuleDefinition}. Body and
 * limit errors answer 400; an EIDAS rule while the eIDAS feature is off answers 403 featureDisabled.
 */
@Component
public class RuleValidator {

    private final OnboardingProperties properties;
    private final EidasCatalogue catalogue;

    public RuleValidator(OnboardingProperties properties, EidasCatalogue catalogue) {
        this.properties = properties;
        this.catalogue = catalogue;
    }

    /** Body checks that need no stored data; run before any lookup (decision D5 step 6). */
    public void checkShape(RuleBody body, boolean topLevel) {
        checkCommon(body, topLevel);
        switch (body.ruleType()) {
            case DOCUMENT_PRESENCE_CHECK -> requireDocument(body);
            case DOCUMENT_CONTENT_CHECK -> checkContent(body);
            case EIDAS -> checkEidas(body);
            case COMPOSITE -> checkComposite(body);
        }
    }

    private static void checkCommon(RuleBody body, boolean topLevel) {
        if (topLevel && (body.active() == null || body.forApproval() == null || body.required() == null)) {
            throw ApiException.invalid("'active', 'forApproval' and 'required' are required");
        }
        checkTexts(body);
        if (body.validTo() != null && !body.validTo().isAfter(body.validSince())) {
            throw ApiException.invalid("'validTo' must be after 'validSince'");
        }
    }

    private static void checkTexts(RuleBody body) {
        if (!PlainText.hasText(body.name())
                || !PlainText.isPlainText(body.name())
                || !PlainText.isPlainText(body.description())) {
            throw ApiException.invalid("'name' and 'description' must be plain text");
        }
    }

    private void checkContent(RuleBody body) {
        requireDocument(body);
        if (!ValidationUriPolicy.isAllowed(body.validationUri(), properties.allowedValidationHosts())) {
            throw ApiException.invalid(
                    "'validationUri' must be an https URL on the allowed host list, without user information");
        }
    }

    private void checkEidas(RuleBody body) {
        requireDocument(body);
        if (body.eidasAttribute() == null || body.eidasAttributeCondition() == null || body.eidasPersonType() == null) {
            throw ApiException.invalid(
                    "'eidasAttribute', 'eidasAttributeCondition' and 'eidasPersonType' are required");
        }
        if (catalogue.byId(body.eidasAttribute().id()).isEmpty()) {
            throw ApiException.invalid("'eidasAttribute.id' is not a known eIDAS attribute");
        }
        boolean noValue =
                body.eidasAttributeValue() == null || body.eidasAttributeValue().isEmpty();
        if (body.eidasAttributeCondition() == EidasAttributeCondition.CONTAINS && noValue) {
            throw ApiException.invalid("'eidasAttributeValue' is required for the condition CONTAINS");
        }
    }

    private static void requireDocument(RuleBody body) {
        if (body.documentTemplate() == null) {
            throw ApiException.invalid("'documentTemplate' is required for rule type " + body.ruleType());
        }
    }

    private void checkComposite(RuleBody body) {
        List<RuleBody> children = body.rules() == null ? List.of() : body.rules();
        if (children.size() < RuleDefinition.MIN_CHILDREN || children.size() > RuleDefinition.MAX_CHILDREN) {
            throw ApiException.invalid("A composite rule has 2 to 10 rules");
        }
        if (depth(body) > RuleDefinition.MAX_DEPTH) {
            throw ApiException.invalid("Composite rules are nested at most 3 levels deep");
        }
        for (RuleBody child : children) {
            checkShape(child, false);
        }
    }

    static int depth(RuleBody body) {
        if (body.ruleType() != RuleType.COMPOSITE || body.rules() == null) {
            return 1;
        }
        int deepest = 0;
        for (RuleBody child : body.rules()) {
            if (child.ruleType() == RuleType.COMPOSITE) {
                deepest = Math.max(deepest, depth(child));
            }
        }
        return 1 + deepest;
    }

    /** True when the tree holds an EIDAS rule. */
    public static boolean hasEidas(RuleBody body) {
        if (body.ruleType() == RuleType.EIDAS) {
            return true;
        }
        return body.rules() != null && body.rules().stream().anyMatch(RuleValidator::hasEidas);
    }

    /**
     * Checks the feature flag and the references into the template, then builds the definition.
     *
     * @param body the checked body
     * @param slots the document templates of the template, by id
     * @param id the rule id
     * @param created creation time (kept on update)
     * @param now the update time
     * @return the definition
     */
    public RuleDefinition toDefinition(
            RuleBody body, Map<UUID, DocumentTemplateEntity> slots, UUID id, Instant created, Instant now) {
        if (!properties.eidasEnabled() && hasEidas(body)) {
            throw new ApiException(ProblemType.FEATURE_DISABLED, Messages.EIDAS_DISABLED);
        }
        return build(body, slots, id, created, now);
    }

    private RuleDefinition build(
            RuleBody body, Map<UUID, DocumentTemplateEntity> slots, UUID id, Instant created, Instant now) {
        UUID slotId = slotId(body, slots);
        List<RuleDefinition> children = children(body, slots, created, now);
        boolean composite = body.ruleType() == RuleType.COMPOSITE;
        boolean content = body.ruleType() == RuleType.DOCUMENT_CONTENT_CHECK;
        boolean eidas = body.ruleType() == RuleType.EIDAS;
        return new RuleDefinition(
                id,
                body.ruleType(),
                body.name().trim(),
                body.description(),
                body.validSince(),
                body.validTo(),
                bool(body.active(), true),
                bool(body.forApproval(), false),
                bool(body.required(), false),
                composite ? null : slotId,
                content ? body.validationUri() : null,
                composite ? strategy(body) : null,
                children,
                eidas ? body.eidasPersonType() : null,
                eidas ? body.eidasAttribute().id() : null,
                eidas ? body.eidasAttributeCondition() : null,
                eidas ? body.eidasAttributeValue() : null,
                created,
                now);
    }

    private static UUID slotId(RuleBody body, Map<UUID, DocumentTemplateEntity> slots) {
        if (body.documentTemplate() == null) {
            return null;
        }
        DocumentTemplateEntity slot = slots.get(body.documentTemplate().id());
        if (slot == null) {
            throw ApiException.invalid("'documentTemplate.id' is not a document template of this template");
        }
        if (body.ruleType() == RuleType.EIDAS && slot.getType() != DocumentType.EIDAS) {
            throw ApiException.invalid("An eIDAS rule checks a document template of type EIDAS");
        }
        return slot.getId();
    }

    private List<RuleDefinition> children(
            RuleBody body, Map<UUID, DocumentTemplateEntity> slots, Instant created, Instant now) {
        if (body.ruleType() != RuleType.COMPOSITE) {
            return null;
        }
        List<RuleDefinition> children = new ArrayList<>();
        for (RuleBody child : body.rules()) {
            UUID childId = child.id() == null ? UUID.randomUUID() : child.id();
            children.add(build(child, slots, childId, created, now));
        }
        return children;
    }

    private static CompositeStrategy strategy(RuleBody body) {
        return body.strategy() == null ? CompositeStrategy.ALL : body.strategy();
    }

    private static boolean bool(Boolean value, boolean fallback) {
        return value == null ? fallback : value;
    }
}
