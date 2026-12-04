package eu.simpl.onboarding.api;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Response bodies of the decided OpenAPI (D65). Absent values are omitted, never null. */
public final class Dtos {

    private Dtos() {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record StatusDto(UUID id, String label, String value) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ParticipantTypeDto(UUID id, String label, String value) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ApplicantDto(String username, String firstName, String lastName, String email) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TemplateDataDto(String applicationInstructions) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MimeTypeDto(UUID id, String value, String description) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DocumentTemplateDto(UUID id, String name, String description, Boolean mandatory,
                                      MimeTypeDto mimeType, String type, Instant creationTimestamp,
                                      Instant updateTimestamp) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RemarkDto(String code, String message, String ruleName) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ExecutionDto(UUID id, String ruleType, String name, String description, String status,
                               List<RemarkDto> remarks, Instant executionStart, Instant executionEnd) {
    }

    /** eidasSignatureVerified is an addition to the contract (D69: the NOTARY sees the verification result). */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record DocumentDto(UUID id, DocumentTemplateDto documentTemplate, MimeTypeDto mimeType,
                              String description, String filename, Long filesize, boolean hasContent,
                              boolean mandatory, String content, List<ExecutionDto> ruleExecutions, String type,
                              Instant creationTimestamp, Instant updateTimestamp, Boolean eidasSignatureVerified) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CommentDto(UUID id, String author, String content, Instant creationTimestamp,
                             Instant updateTimestamp) {
    }

    public record IdentityAttributeDto(String code) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RequestDto(UUID id, UUID participantId, StatusDto status, ApplicantDto applicant,
                             ParticipantTypeDto participantType, TemplateDataDto onboardingTemplate,
                             String organization, String contactEmail, List<DocumentDto> documents,
                             List<CommentDto> comments, List<IdentityAttributeDto> identityAttributes,
                             String rejectionCause, long expirationTimeframe, String expirationTimeframeTimeUnit,
                             Instant creationTimestamp, Instant updateTimestamp, Instant lastStatusUpdateTimestamp,
                             String credentialId) {
    }

    public record PageDto(long size, long number, long totalElements, long totalPages) {
    }

    public record RequestPageDto(List<RequestDto> content, PageDto page, boolean empty) {
    }

    public record MimeTypePageDto(List<MimeTypeDto> content, PageDto page) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record TemplateDto(UUID id, ParticipantTypeDto participantType, String description,
                              Instant creationTimestamp, Instant updateTimestamp,
                              List<DocumentTemplateDto> documentTemplates, List<IdentityAttributeDto> identityAttributes,
                              long expirationTimeframe, String expirationTimeframeTimeUnit,
                              String applicationInstructions) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record EidasAttributeDto(UUID id, String uri, String friendlyName, String humanReadableName,
                                    String category, String personType, String value) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RuleDto(UUID id, String ruleType, String name, String description, Instant validSince,
                          Instant validTo, Boolean active, DocumentTemplateDto documentTemplate, Boolean forApproval,
                          Boolean required, Boolean used, String validationUri, List<RuleDto> rules,
                          String strategy, String eidasPersonType, EidasAttributeDto eidasAttribute,
                          String eidasAttributeCondition, String eidasAttributeValue, Instant creationTimestamp,
                          Instant updateTimestamp) {
    }

    public record RuleListDto(List<RuleDto> content) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record UserSessionDto(String username, String firstName, String lastName, String email,
                                 String authProvider, List<String> roles) {
    }
}
