package eu.europa.ec.simpl.onboarding.api.dto;

import eu.europa.ec.simpl.onboarding.domain.CompositeStrategy;
import eu.europa.ec.simpl.onboarding.domain.DocumentType;
import eu.europa.ec.simpl.onboarding.domain.EidasCondition;
import eu.europa.ec.simpl.onboarding.domain.EidasPersonType;
import eu.europa.ec.simpl.onboarding.domain.RuleType;
import eu.europa.ec.simpl.onboarding.domain.TimeUnit;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Request bodies. Every field is optional at the parser level; the services check what each operation needs, so the
 * order of checks of D5 holds and the messages are ours. Unknown properties are ignored (D31 dropped).
 */
public final class Requests {

    private Requests() {}

    public record IdRef(UUID id, String value) {}

    public record MimeRef(UUID id, String value, String description) {}

    public record CreateRequestBody(
            String organization, String contactEmail, IdRef participantType, IdRef onboardingProcedureTemplate) {}

    public record UpdateRequestBody(
            Long expirationTimeframe, TimeUnit expirationTimeframeTimeUnit, String credentialId) {}

    public record RejectBody(String rejectionCause) {}

    public record CommentBody(String content) {}

    public record UploadBody(UUID id, String filename, String content) {}

    public record AdditionalDocumentBody(String description, MimeRef mimeType) {}

    public record IdentityAttributeBody(String code) {}

    public record MimeTypeBody(UUID id, String value, String description) {}

    public record DocumentTemplateBody(
            UUID id, String name, String description, Boolean mandatory, MimeRef mimeType, DocumentType type) {}

    public record TemplateBody(
            IdRef participantType,
            String description,
            List<DocumentTemplateBody> documentTemplates,
            List<IdentityAttributeBody> identityAttributes,
            Long expirationTimeframe,
            TimeUnit expirationTimeframeTimeUnit,
            String applicationInstructions) {}

    public record DocumentTemplateRef(UUID id) {}

    public record EidasAttributeRef(UUID id) {}

    public record RuleBody(
            UUID id,
            RuleType ruleType,
            String name,
            String description,
            Instant validSince,
            Instant validTo,
            Boolean active,
            DocumentTemplateRef documentTemplate,
            Boolean forApproval,
            Boolean required,
            String validationUri,
            List<RuleBody> rules,
            CompositeStrategy strategy,
            EidasPersonType eidasPersonType,
            EidasAttributeRef eidasAttribute,
            EidasCondition eidasAttributeCondition,
            String eidasAttributeValue) {}

    public record RulesBody(List<RuleBody> content) {}
}
