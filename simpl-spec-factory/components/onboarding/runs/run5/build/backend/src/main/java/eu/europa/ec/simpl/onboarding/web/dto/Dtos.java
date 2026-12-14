package eu.europa.ec.simpl.onboarding.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Wire shapes of the published OpenAPI (onboarding v1, tier1 v2, applicationinfo v1). Response members that are null
 * are omitted (D57). Request records accept every member the schema declares; the services validate them.
 */
public final class Dtos {

    private Dtos() {}

    // ----- reference data -----

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record LabelledValue(UUID id, String label, String value) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MimeType(UUID id, String value, String description) {}

    public record PageMetadata(long size, long number, long totalElements, long totalPages) {}

    public record MimeTypePage(List<MimeType> content, PageMetadata page) {}

    public record IdentityAttribute(String code) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record EidasAttribute(
            UUID id, String uri, String friendlyName, String humanReadableName, String category, String personType) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record EidasAttributeWithValue(
            UUID id,
            String uri,
            String friendlyName,
            String humanReadableName,
            String category,
            String personType,
            String value) {}

    // ----- templates -----

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DocumentTemplate(
            UUID id,
            String name,
            String description,
            Boolean mandatory,
            MimeType mimeType,
            String type,
            Instant creationTimestamp,
            Instant updateTimestamp) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Template(
            UUID id,
            LabelledValue participantType,
            String description,
            Instant creationTimestamp,
            Instant updateTimestamp,
            List<DocumentTemplate> documentTemplates,
            List<IdentityAttribute> identityAttributes,
            Long expirationTimeframe,
            String expirationTimeframeTimeUnit,
            String applicationInstructions) {}

    public record IdRef(UUID id) {}

    public record ParticipantTypeRef(UUID id, String label, String value) {}

    public record MimeTypeRef(UUID id, String value, String description) {}

    public record DocumentTemplateInput(
            UUID id, String name, String description, Boolean mandatory, MimeTypeRef mimeType, String type) {}

    public record TemplateInput(
            UUID id,
            ParticipantTypeRef participantType,
            String description,
            List<DocumentTemplateInput> documentTemplates,
            List<IdentityAttribute> identityAttributes,
            Long expirationTimeframe,
            String expirationTimeframeTimeUnit,
            String applicationInstructions) {}

    // ----- validation rules -----

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Rule(
            UUID id,
            String ruleType,
            String name,
            String description,
            Instant validSince,
            Instant validTo,
            Boolean active,
            DocumentTemplate documentTemplate,
            Boolean forApproval,
            Boolean required,
            Boolean used,
            String validationUri,
            List<Rule> rules,
            String strategy,
            String eidasPersonType,
            EidasAttribute eidasAttribute,
            String eidasAttributeCondition,
            String eidasAttributeValue,
            Instant creationTimestamp,
            Instant updateTimestamp) {}

    public record RuleList(List<Rule> content) {}

    public record RuleInput(
            UUID id,
            String ruleType,
            String name,
            String description,
            Instant validSince,
            Instant validTo,
            Boolean active,
            IdRef documentTemplate,
            Boolean forApproval,
            Boolean required,
            String validationUri,
            List<RuleInput> rules,
            String strategy,
            String eidasPersonType,
            IdRef eidasAttribute,
            String eidasAttributeCondition,
            String eidasAttributeValue) {}

    public record RuleListInput(List<RuleInput> content) {}

    // ----- onboarding requests -----

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Remark(String code, String message, String ruleName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RuleExecution(
            UUID id,
            String ruleType,
            String name,
            String description,
            String status,
            List<Remark> remarks,
            Instant executionStart,
            Instant executionEnd) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Document(
            UUID id,
            DocumentTemplate documentTemplate,
            MimeType mimeType,
            String description,
            String filename,
            Long filesize,
            Boolean hasContent,
            Boolean mandatory,
            String content,
            List<RuleExecution> ruleExecutions,
            String type,
            Instant creationTimestamp,
            Instant updateTimestamp) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Comment(UUID id, String author, String content, Instant creationTimestamp, Instant updateTimestamp) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Applicant(String username, String firstName, String lastName, String email) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TemplateData(String applicationInstructions) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Request(
            UUID id,
            UUID participantId,
            LabelledValue status,
            Applicant applicant,
            LabelledValue participantType,
            TemplateData onboardingTemplate,
            String organization,
            String contactEmail,
            List<Document> documents,
            List<Comment> comments,
            List<IdentityAttribute> identityAttributes,
            String rejectionCause,
            Long expirationTimeframe,
            String expirationTimeframeTimeUnit,
            Instant creationTimestamp,
            Instant updateTimestamp,
            Instant lastStatusUpdateTimestamp,
            String credentialId) {}

    public record RequestPage(List<Request> content, PageMetadata page, boolean empty) {}

    public record CreateRequestInput(
            ParticipantTypeRef participantType,
            IdRef onboardingProcedureTemplate,
            String organization,
            String contactEmail) {}

    public record UpdateRequestInput(
            Long expirationTimeframe, String expirationTimeframeTimeUnit, String credentialId) {}

    public record RejectInput(String rejectionCause) {}

    public record CommentInput(String content) {}

    public record AdditionalDocumentInput(String description, MimeTypeRef mimeType) {}

    public record UploadInput(UUID id, String filename, String content) {}

    // ----- users and info -----

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record UserOnboardingData(
            String username, String firstName, String lastName, String email, String organizationName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record UserSessionData(
            String username,
            String firstName,
            String lastName,
            String email,
            String authProvider,
            List<String> roles) {}

    public record GitCommit(String id, String time) {}

    public record Git(String branch, GitCommit commit) {}

    public record Build(String artifact, String name, String time, String version, String group) {}

    public record ApplicationVersion(Git git, Build build) {}
}
