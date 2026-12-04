package eu.simpl.onboarding.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import eu.simpl.onboarding.domain.CompositeStrategy;
import eu.simpl.onboarding.domain.DocumentType;
import eu.simpl.onboarding.domain.EidasAttributeCondition;
import eu.simpl.onboarding.domain.EidasPersonType;
import eu.simpl.onboarding.domain.ExpirationTimeUnit;
import eu.simpl.onboarding.domain.RuleType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Request bodies. Unknown properties are refused with 400 (decision D31, FAIL_ON_UNKNOWN_PROPERTIES); properties the
 * server owns are listed in {@link JsonIgnoreProperties} and ignored when sent.
 */
public final class Bodies {

    private Bodies() {}

    /** ParticipantType in a create request: only value is read (decision D14). */
    @JsonIgnoreProperties({"label"})
    public record ParticipantTypeValue(UUID id, @NotNull String value) {}

    /** POST /tier1/v2/onboardingRequests (decision D14). */
    @JsonIgnoreProperties({"applicant", "onboardingProcedureTemplate"})
    public record CreateRequestBody(
            @NotNull @Size(max = 255) String organization,
            @NotNull @Size(max = 255) @Email(regexp = ".+@.+\\..+") String contactEmail,
            @NotNull @Valid ParticipantTypeValue participantType) {}

    /** PATCH /onboardingRequests/{onboardingRequestId} (decisions D6, D12, D18). */
    public record UpdateRequestBody(
            Long expirationTimeframe,
            ExpirationTimeUnit expirationTimeframeTimeUnit,
            @Size(max = 255) String credentialId) {}

    /** POST .../reject (decision D7). */
    public record RejectBody(@NotNull @NotBlank @Size(min = 1, max = 255) String rejectionCause) {}

    /** POST .../comments (decisions D16, D25). */
    @JsonIgnoreProperties({"id", "author", "creationTimestamp", "updateTimestamp"})
    public record CommentBody(@NotNull @NotBlank @Size(min = 1, max = 5000) String content) {}

    /** PATCH .../documents (decision D11): the slot id, a file name and base64 content. */
    @JsonIgnoreProperties({
        "documentTemplate",
        "mimeType",
        "description",
        "filesize",
        "hasContent",
        "mandatory",
        "ruleExecutions",
        "type",
        "creationTimestamp",
        "updateTimestamp"
    })
    public record UploadBody(
            @NotNull UUID id, @NotNull @Size(min = 1, max = 255) String filename, @NotNull String content) {}

    /** A reference to a managed mime type by id. */
    @JsonIgnoreProperties({"value", "description"})
    public record MimeTypeRef(@NotNull UUID id) {}

    /** POST .../documents by the NOTARY (decision D11). */
    @JsonIgnoreProperties({
        "id",
        "documentTemplate",
        "filename",
        "filesize",
        "hasContent",
        "mandatory",
        "content",
        "ruleExecutions",
        "type",
        "creationTimestamp",
        "updateTimestamp"
    })
    public record AdditionalDocumentBody(
            @NotNull @NotBlank @Size(min = 1, max = 255) String description, @NotNull @Valid MimeTypeRef mimeType) {}

    /** One identity attribute by code. */
    public record IdentityAttributeBody(@NotNull @NotBlank @Size(max = 255) String code) {}

    /** ParticipantType in a template: referenced by id (published UpdateOnboardingTemplateRequest). */
    @JsonIgnoreProperties({"label"})
    public record ParticipantTypeRef(@NotNull UUID id, String value) {}

    /** A document template inside a template body (decision D21). */
    @JsonIgnoreProperties({"creationTimestamp", "updateTimestamp"})
    public record DocumentTemplateBody(
            UUID id,
            @NotNull @Size(min = 1, max = 50) @Pattern(regexp = "^[a-zA-Z0-9 _\\-.@+,=]{1,255}$") String name,
            @NotNull @Size(max = 255) String description,
            @NotNull Boolean mandatory,
            @NotNull @Valid MimeTypeRef mimeType,
            DocumentType type) {}

    /** POST and PUT of an onboarding procedure template. */
    @JsonIgnoreProperties({"id", "creationTimestamp", "updateTimestamp"})
    public record TemplateBody(
            @NotNull @Valid ParticipantTypeRef participantType,
            @NotNull @Size(max = 255) String description,
            @NotNull @Size(max = 50) List<@NotNull @Valid DocumentTemplateBody> documentTemplates,
            @NotNull @Size(max = 100) List<@NotNull @Valid IdentityAttributeBody> identityAttributes,
            @NotNull @Min(1) @Max(1000) Long expirationTimeframe,
            @NotNull ExpirationTimeUnit expirationTimeframeTimeUnit,
            @Size(max = 2000) String applicationInstructions) {}

    /** POST /mimeTypes. */
    @JsonIgnoreProperties({"id"})
    public record CreateMimeTypeBody(
            @NotNull @Size(max = 255) @Pattern(regexp = MIME_PATTERN) String value,
            @NotNull @NotBlank @Size(max = 255) String description) {}

    /** PUT /mimeTypes/{mimeTypeId}. 'label' is required by the published schema but not defined; it is ignored. */
    @JsonIgnoreProperties({"label"})
    public record UpdateMimeTypeBody(
            UUID id,
            @Size(max = 255) @Pattern(regexp = MIME_PATTERN) String value,
            @Size(min = 1, max = 255) String description) {}

    public static final String MIME_PATTERN =
            "^[A-Za-z0-9][A-Za-z0-9!#$&^_.+-]{0,126}/[A-Za-z0-9][A-Za-z0-9!#$&^_.+-]{0,126}$";

    /** A reference to a document template by id (rules). */
    @JsonIgnoreProperties({
        "name",
        "description",
        "mandatory",
        "mimeType",
        "type",
        "creationTimestamp",
        "updateTimestamp"
    })
    public record DocumentTemplateRef(@NotNull UUID id) {}

    /** A reference to an eIDAS attribute by id (rules). */
    @JsonIgnoreProperties({"uri", "friendlyName", "humanReadableName", "category", "personType"})
    public record EidasAttributeRef(@NotNull UUID id) {}

    /**
     * A validation rule (published OnboardingValidationRule, one schema for the four rule types). The type-specific
     * checks are done by the rule validator.
     */
    @JsonIgnoreProperties({"used", "creationTimestamp", "updateTimestamp"})
    public record RuleBody(
            UUID id,
            @NotNull RuleType ruleType,
            @NotNull @NotBlank @Size(max = 255) String name,
            @NotNull @Size(max = 500) String description,
            @NotNull Instant validSince,
            Instant validTo,
            Boolean active,
            @Valid DocumentTemplateRef documentTemplate,
            Boolean forApproval,
            Boolean required,
            @Size(max = 2048) String validationUri,
            @Size(max = 10) List<@NotNull @Valid RuleBody> rules,
            CompositeStrategy strategy,
            EidasPersonType eidasPersonType,
            @Valid EidasAttributeRef eidasAttribute,
            EidasAttributeCondition eidasAttributeCondition,
            @Size(max = 255) String eidasAttributeValue) {}

    /** PUT .../validationRules (bulk). */
    public record RuleListBody(@NotNull @Size(max = 100) List<@NotNull @Valid RuleBody> content) {}
}
