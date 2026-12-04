package eu.simpl.onboarding.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Response representations, named and shaped as in the published OpenAPI (decision D1). Absent values are left out
 * (Belgif BLG-jsn-null).
 */
@SuppressWarnings("PMD.MissingStaticMethodInNonInstantiatableClass") // a holder of nested records only
public final class Dtos {

    private Dtos() {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ParticipantTypeDto(UUID id, String label, String value) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record StatusDto(UUID id, String label, String value) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MimeTypeDto(UUID id, String value, String description) {}

    public record IdentityAttributeDto(String code) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DocumentTemplateDto(
            UUID id,
            String name,
            String description,
            Boolean mandatory,
            MimeTypeDto mimeType,
            String type,
            Instant creationTimestamp,
            Instant updateTimestamp) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TemplateDto(
            UUID id,
            ParticipantTypeDto participantType,
            String description,
            Instant creationTimestamp,
            Instant updateTimestamp,
            List<DocumentTemplateDto> documentTemplates,
            List<IdentityAttributeDto> identityAttributes,
            Integer expirationTimeframe,
            String expirationTimeframeTimeUnit,
            String applicationInstructions) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record EidasAttributeDto(
            UUID id, String uri, String friendlyName, String humanReadableName, String category, String personType) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record EidasAttributeWithValueDto(
            UUID id,
            String uri,
            String friendlyName,
            String humanReadableName,
            String category,
            String personType,
            String value) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RuleDto(
            UUID id,
            String ruleType,
            String name,
            String description,
            Instant validSince,
            Instant validTo,
            Boolean active,
            DocumentTemplateDto documentTemplate,
            Boolean forApproval,
            Boolean required,
            Boolean used,
            String validationUri,
            List<RuleDto> rules,
            String strategy,
            String eidasPersonType,
            EidasAttributeDto eidasAttribute,
            String eidasAttributeCondition,
            String eidasAttributeValue,
            Instant creationTimestamp,
            Instant updateTimestamp) {}

    public record RuleListDto(List<RuleDto> content) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ApplicantDto(String username, String firstName, String lastName, String email) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RemarkDto(String code, String message, String ruleName) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ExecutionDto(
            UUID id,
            String ruleType,
            String name,
            String description,
            String status,
            List<RemarkDto> remarks,
            Instant executionStart,
            Instant executionEnd) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DocumentDto(
            UUID id,
            DocumentTemplateDto documentTemplate,
            MimeTypeDto mimeType,
            String description,
            String filename,
            Long filesize,
            Boolean hasContent,
            Boolean mandatory,
            String content,
            List<ExecutionDto> ruleExecutions,
            String type,
            Instant creationTimestamp,
            Instant updateTimestamp) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CommentDto(
            UUID id, String author, String content, Instant creationTimestamp, Instant updateTimestamp) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TemplateDataDto(String applicationInstructions) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RequestDto(
            UUID id,
            UUID participantId,
            StatusDto status,
            ApplicantDto applicant,
            ParticipantTypeDto participantType,
            TemplateDataDto onboardingTemplate,
            String organization,
            String contactEmail,
            List<DocumentDto> documents,
            List<CommentDto> comments,
            List<IdentityAttributeDto> identityAttributes,
            String rejectionCause,
            Integer expirationTimeframe,
            String expirationTimeframeTimeUnit,
            Instant creationTimestamp,
            Instant updateTimestamp,
            Instant lastStatusUpdateTimestamp,
            String credentialId) {}

    public record PageMetadataDto(long size, long number, long totalElements, long totalPages) {}

    public record RequestPageDto(List<RequestDto> content, PageMetadataDto page, boolean empty) {}

    public record MimeTypePageDto(List<MimeTypeDto> content, PageMetadataDto page) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record UserSessionDto(
            String username,
            String firstName,
            String lastName,
            String email,
            String authProvider,
            List<String> roles) {}

    public record VersionDto(GitDto git, BuildDto build) {}

    public record GitDto(String branch, CommitDto commit) {}

    public record CommitDto(String id, String time) {}

    public record BuildDto(String artifact, String name, String time, String version, String group) {}
}
