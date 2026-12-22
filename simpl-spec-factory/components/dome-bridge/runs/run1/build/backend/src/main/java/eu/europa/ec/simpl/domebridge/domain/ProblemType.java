package eu.europa.ec.simpl.domebridge.domain;

/** The problem types of the contract, with their title and HTTP status (AD-10). */
public enum ProblemType {
    BAD_REQUEST("badRequest", "Malformed request", 400),
    UNAUTHORIZED("unauthorized", "No valid bearer token", 401),
    FORBIDDEN("forbidden", "Role missing", 403),
    NOT_FOUND("notFound", "No such resource", 404),
    METHOD_NOT_ALLOWED("methodNotAllowed", "The method is not allowed for this resource", 405),
    NOT_ACCEPTABLE("notAcceptable", "The Accept header cannot be served", 406),
    INVALID_STATE("invalidState", "Not allowed in the current state", 409),
    DISCOVERY_NOT_ENABLED("discoveryNotEnabled", "DOME discovery is not enabled", 409),
    NOT_ONBOARDED("notOnboarded", "No connected onboarding", 409),
    OFFERINGS_STILL_PUBLISHED("offeringsStillPublished", "Offerings are still published", 409),
    VERSION_MISMATCH("versionMismatch", "The resource changed since it was read", 412),
    PAYLOAD_TOO_LARGE("payloadTooLarge", "The request body is too large", 413),
    UNSUPPORTED_MEDIA_TYPE("unsupportedMediaType", "Unsupported request media type", 415),
    UNKNOWN_ENVIRONMENT("unknownEnvironment", "The environment is not declared", 422),
    UNKNOWN_SECRET_REFERENCE("unknownSecretReference", "No secret with that name", 422),
    CREDENTIALS_REFUSED("credentialsRefused", "DOME refused the credentials", 422),
    MAPPING_FAILED("mappingFailed", "The description does not satisfy the DOME publication schema", 422),
    VERSION_REQUIRED("versionRequired", "If-Match is missing", 428),
    INTERNAL_ERROR("internalError", "Internal error", 500),
    SCHEMA_NOT_LOADED("schemaNotLoaded", "The DOME schema could not be loaded", 502),
    DOME_ERROR("domeError", "DOME answered with an error", 502),
    DOME_UNAVAILABLE("domeUnavailable", "DOME is not available", 503);

    private static final String PREFIX = "urn:problem-type:simpl:domeBridge:";

    private final String urn;
    private final String title;
    private final int status;

    ProblemType(String name, String title, int status) {
        this.urn = PREFIX + name;
        this.title = title;
        this.status = status;
    }

    public String urn() {
        return urn;
    }

    public String title() {
        return title;
    }

    public int status() {
        return status;
    }
}
