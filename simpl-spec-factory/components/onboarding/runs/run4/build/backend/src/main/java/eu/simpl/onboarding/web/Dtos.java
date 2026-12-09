package eu.simpl.onboarding.web;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Wire shapes of the published OpenAPI (onboarding v1 1.7.2, tier1 v2 2.2.2). Field names bind (D1, D32).
 * Null members are left out of answers (spring.jackson default inclusion non_null).
 */
public final class Dtos {

    private Dtos() {
    }

    // ---------- answers ----------

    public record ParticipantTypeDto(UUID id, String label, String value) {
    }

    public record StatusDto(UUID id, String label, String value) {
    }

    public record MimeTypeDto(UUID id, String value, String description) {
    }

    public record PageMeta(long size, long number, long totalElements, long totalPages) {
    }

    public record MimeTypePage(List<MimeTypeDto> content, PageMeta page) {
    }

    public record DocumentTemplateDto(UUID id, String name, String description, Boolean mandatory,
                                      MimeTypeDto mimeType, String type, Instant creationTimestamp,
                                      Instant updateTimestamp) {
    }

    public record IdentityAttributeDto(String code) {
    }

    public record TemplateDto(UUID id, ParticipantTypeDto participantType, String description,
                              Instant creationTimestamp, Instant updateTimestamp,
                              List<DocumentTemplateDto> documentTemplates,
                              List<IdentityAttributeDto> identityAttributes, Long expirationTimeframe,
                              String expirationTimeframeTimeUnit, String applicationInstructions) {
    }

    public record ApplicantDto(String username, String firstName, String lastName, String email) {
    }

    public record RemarkDto(String code, String message, String ruleName) {
    }

    public record ExecutionDto(UUID id, String ruleType, String name, String description, String status,
                               List<RemarkDto> remarks,
                               Instant executionStart, Instant executionEnd) {
    }

    public record DocumentDto(UUID id, DocumentTemplateDto documentTemplate, MimeTypeDto mimeType,
                              String filename, Long filesize, Boolean hasContent, Boolean mandatory,
                              String content, List<ExecutionDto> ruleExecutions, String type,
                              String description, Instant creationTimestamp, Instant updateTimestamp) {
    }

    public record CommentDto(UUID id, String author, String content, Instant creationTimestamp,
                             Instant updateTimestamp) {
    }

    public record TemplateDataDto(String applicationInstructions) {
    }

    public record RequestDto(UUID id, UUID participantId, StatusDto status, ApplicantDto applicant,
                             ParticipantTypeDto participantType, TemplateDataDto onboardingTemplate,
                             String organization, String contactEmail, List<DocumentDto> documents,
                             List<CommentDto> comments, List<IdentityAttributeDto> identityAttributes,
                             String rejectionCause, Long expirationTimeframe, String expirationTimeframeTimeUnit,
                             Instant creationTimestamp, Instant updateTimestamp, Instant lastStatusUpdateTimestamp,
                             String credentialId) {
    }

    public record RequestPage(List<RequestDto> content, PageMeta page, boolean empty) {
    }

    public record EidasAttributeDto(UUID id, String uri, String friendlyName, String humanReadableName,
                                    String category, String personType, String value) {
    }

    public record RuleDto(UUID id, String ruleType, String name, String description, String validSince,
                          String validTo, Boolean active, DocumentTemplateDto documentTemplate, Boolean forApproval,
                          Boolean required, Boolean used, String validationUri, List<RuleDto> rules, String strategy,
                          String eidasPersonType, EidasAttributeDto eidasAttribute, String eidasAttributeCondition,
                          String eidasAttributeValue, Instant creationTimestamp, Instant updateTimestamp) {
    }

    public record RuleList(List<RuleDto> content) {
    }

    public record UserSessionDto(String username, String firstName, String lastName, String email,
                                 String authProvider, List<String> roles) {
    }

    public record UserOnboardingDataDto(String username, String firstName, String lastName, String email,
                                        String organizationName) {
    }

    // ---------- bodies ----------

    /** A reference by id (participant type, mime type, document template, eIDAS attribute, template). */
    public record Ref(UUID id, String value, String label) {
    }

    public record MimeTypeInput(UUID id, String value, String description, String label) {
    }

    public record DocumentTemplateInput(UUID id, String name, String description, Boolean mandatory, Ref mimeType,
                                        String type) {
    }

    public record IdentityAttributeInput(String code) {
    }

    public record TemplateInput(Ref participantType, String description, List<DocumentTemplateInput> documentTemplates,
                                List<IdentityAttributeInput> identityAttributes, Long expirationTimeframe,
                                String expirationTimeframeTimeUnit, String applicationInstructions) {
    }

    public record RuleInput(UUID id, String ruleType, String name, String description, String validSince,
                            String validTo, Boolean active, Ref documentTemplate, Boolean forApproval, Boolean required,
                            String validationUri, List<RuleInput> rules, String strategy, String eidasPersonType,
                            Ref eidasAttribute, String eidasAttributeCondition, String eidasAttributeValue) {
    }

    public record RulesInput(List<RuleInput> content) {
    }

    public record CreateRequestInput(Ref participantType, Ref onboardingProcedureTemplate, String organization,
                                     String contactEmail) {
    }

    public record UpdateRequestInput(Long expirationTimeframe, String expirationTimeframeTimeUnit,
                                     String credentialId) {
    }

    public record CommentInput(String content) {
    }

    public record AdditionalDocumentInput(String description, Ref mimeType, String name) {
    }

    public record UploadInput(UUID id, String filename, String content) {
    }

    public record RejectInput(String rejectionCause) {
    }
}
