package eu.europa.ec.simpl.onboarding.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.onboarding.domain.CompositeStrategy;
import eu.europa.ec.simpl.onboarding.domain.DocumentType;
import eu.europa.ec.simpl.onboarding.domain.EidasCondition;
import eu.europa.ec.simpl.onboarding.domain.EidasPersonType;
import eu.europa.ec.simpl.onboarding.domain.ExecutionStatus;
import eu.europa.ec.simpl.onboarding.domain.RequestStatus;
import eu.europa.ec.simpl.onboarding.domain.RuleType;
import eu.europa.ec.simpl.onboarding.domain.TimeUnit;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Wire shapes of the published OpenAPI (onboarding v1 1.7.2, tier1 v2 2.2.2, applicationinfo v1). */
public final class Dtos {

    private Dtos() {}

    // ---------- shared ----------

    public record ParticipantTypeDto(UUID id, String label, String value) {}

    public record MimeTypeDto(UUID id, String value, String description) {}

    public record StatusDto(UUID id, String label, RequestStatus value) {}

    public record IdentityAttributeDto(String code) {}

    public record PageMetadata(long size, long number, long totalElements, long totalPages) {}

    // ---------- templates ----------

    public record DocumentTemplateDto(
            UUID id,
            String name,
            String description,
            Boolean mandatory,
            MimeTypeDto mimeType,
            DocumentType type,
            Instant creationTimestamp,
            Instant updateTimestamp) {}

    public record TemplateDto(
            UUID id,
            ParticipantTypeDto participantType,
            String description,
            Instant creationTimestamp,
            Instant updateTimestamp,
            List<DocumentTemplateDto> documentTemplates,
            List<IdentityAttributeDto> identityAttributes,
            Long expirationTimeframe,
            TimeUnit expirationTimeframeTimeUnit,
            String applicationInstructions) {}

    // ---------- rules ----------

    public record EidasAttributeDto(
            UUID id,
            String uri,
            String friendlyName,
            String humanReadableName,
            String category,
            EidasPersonType personType) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record EidasAttributeWithValueDto(
            UUID id,
            String uri,
            String friendlyName,
            String humanReadableName,
            String category,
            EidasPersonType personType,
            String value) {}

    public record RuleDto(
            UUID id,
            RuleType ruleType,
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
            CompositeStrategy strategy,
            EidasPersonType eidasPersonType,
            EidasAttributeDto eidasAttribute,
            EidasCondition eidasAttributeCondition,
            String eidasAttributeValue,
            Instant creationTimestamp,
            Instant updateTimestamp) {}

    public record RuleListDto(List<RuleDto> content) {}

    // ---------- requests ----------

    public record ApplicantDto(String username, String firstName, String lastName, String email) {}

    public record RemarkDto(String code, String message, String ruleName) {}

    public record ExecutionDto(
            UUID id,
            RuleType ruleType,
            String name,
            String description,
            ExecutionStatus status,
            List<RemarkDto> remarks,
            Instant executionStart,
            Instant executionEnd) {}

    public record DocumentDto(
            UUID id,
            DocumentTemplateDto documentTemplate,
            MimeTypeDto mimeType,
            String description,
            String filename,
            Long filesize,
            boolean hasContent,
            boolean mandatory,
            byte[] content,
            List<ExecutionDto> ruleExecutions,
            DocumentType type,
            Instant creationTimestamp,
            Instant updateTimestamp) {}

    public record CommentDto(
            UUID id, String author, String content, Instant creationTimestamp, Instant updateTimestamp) {}

    public record TemplateDataDto(String applicationInstructions) {}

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
            long expirationTimeframe,
            TimeUnit expirationTimeframeTimeUnit,
            Instant creationTimestamp,
            Instant updateTimestamp,
            Instant lastStatusUpdateTimestamp,
            String credentialId) {}

    public record RequestPageDto(List<RequestDto> content, PageMetadata page, boolean empty) {}

    public record MimeTypePageDto(List<MimeTypeDto> content, PageMetadata page) {}

    // ---------- user ----------

    public record UserSessionDataDto(
            String username,
            String firstName,
            String lastName,
            String email,
            String authProvider,
            List<String> roles) {}

    public record UserOnboardingDataDto(
            String username, String firstName, String lastName, String email, String organizationName) {}

    // ---------- application info ----------

    public record VersionDto(Git git, Build build) {
        public record Git(String branch, Commit commit) {}

        public record Commit(String id, String time) {}

        public record Build(String artifact, String name, String time, String version, String group) {}
    }
}
