package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.server.PathContainer;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;

/** The operations of the contract, with the role each one needs (D2), its body and whether it changes something (D25). */
enum ApiOperation {
    LIST_DOME_ENVIRONMENTS("listDomeEnvironments", "GET", Paths.ENVIRONMENTS, Roles.FEDERATION_MANAGER),
    GET_DISCOVERY_CONFIGURATION("getDiscoveryConfiguration", "GET", Paths.DISCOVERY, Roles.FEDERATION_MANAGER),
    PUT_DISCOVERY_CONFIGURATION(
            "putDiscoveryConfiguration", "PUT", Paths.DISCOVERY, Roles.FEDERATION_MANAGER, Bodies.JSON),
    DELETE_DISCOVERY_CONFIGURATION("deleteDiscoveryConfiguration", "DELETE", Paths.DISCOVERY, Roles.FEDERATION_MANAGER),
    SEARCH_DOME("searchDome", "POST", Paths.SEARCHES, Roles.QUERY_MAPPER_ADAPTER, Bodies.JSON),
    GET_SEARCH_SCOPE_STATUS("getSearchScopeStatus", "GET", Paths.SEARCH_SCOPE, Roles.QUERY_MAPPER_ADAPTER),
    GET_ONBOARDING("getOnboarding", "GET", Paths.ONBOARDING, Roles.FEDERATION_MANAGER),
    REQUEST_ONBOARDING("requestOnboarding", "POST", Paths.ONBOARDING, Roles.FEDERATION_MANAGER, Bodies.JSON),
    PREPARE_ONBOARDING_CORRECTION(
            "prepareOnboardingCorrection", "POST", Paths.CORRECTION, Roles.FEDERATION_MANAGER, Bodies.JSON),
    WITHDRAW_ONBOARDING_REQUEST("withdrawOnboardingRequest", "POST", Paths.WITHDRAWAL, Roles.FEDERATION_MANAGER),
    RECORD_ONBOARDING_DECISION(
            "recordOnboardingDecision", "POST", Paths.DECISION, Roles.FEDERATION_MANAGER, Bodies.JSON),
    PUT_PUBLICATION_CONNECTION(
            "putPublicationConnection", "PUT", Paths.CONNECTION, Roles.FEDERATION_MANAGER, Bodies.JSON),
    PATCH_ONBOARDING_PROFILE(
            "patchOnboardingProfile", "PATCH", Paths.PROFILE, Roles.FEDERATION_MANAGER, Bodies.MERGE_PATCH),
    RECORD_PROFILE_DECISION(
            "recordProfileDecision", "POST", Paths.PROFILE_DECISION, Roles.FEDERATION_MANAGER, Bodies.JSON),
    DEACTIVATE_ONBOARDING("deactivateOnboarding", "POST", Paths.DEACTIVATION, Roles.FEDERATION_MANAGER),
    PUBLISH_OFFERING("publishOffering", "POST", Paths.OFFERINGS, Roles.DOME_PUBLISHER, Bodies.JSON),
    GET_OFFERING("getOffering", "GET", Paths.OFFERING, Roles.DOME_PUBLISHER),
    ALIGN_OFFERING("alignOffering", "PUT", Paths.OFFERING, Roles.DOME_PUBLISHER, Bodies.JSON),
    WITHDRAW_OFFERING("withdrawOffering", "DELETE", Paths.OFFERING, Roles.DOME_PUBLISHER);

    private final String operationId;
    private final HttpMethod method;
    private final PathPattern path;
    private final String role;
    private final MediaType body;

    ApiOperation(String operationId, String method, String path, String role) {
        this(operationId, method, path, role, null);
    }

    ApiOperation(String operationId, String method, String path, String role, String body) {
        this.operationId = operationId;
        this.method = HttpMethod.valueOf(method);
        this.path = PathPatternParser.defaultInstance.parse(Paths.BASE + path);
        this.role = role;
        this.body = body == null ? null : MediaType.valueOf(body);
    }

    /** The paths of the contract. */
    static final class Paths {
        static final String BASE = "/domeBridge/v1";
        static final String ENVIRONMENTS = "/domeEnvironments";
        static final String DISCOVERY = "/discoveryConfiguration";
        static final String SEARCHES = "/searches";
        static final String SEARCH_SCOPE = "/searchScope";
        static final String ONBOARDING = "/onboarding";
        static final String CORRECTION = "/onboarding/correction";
        static final String WITHDRAWAL = "/onboarding/withdrawal";
        static final String DECISION = "/onboarding/decision";
        static final String CONNECTION = "/onboarding/publicationConnection";
        static final String PROFILE = "/onboarding/profile";
        static final String PROFILE_DECISION = "/onboarding/profileDecision";
        static final String DEACTIVATION = "/onboarding/deactivation";
        static final String OFFERINGS = "/offerings";
        static final String OFFERING = "/offerings/{aiServiceId}";

        private Paths() {}
    }

    private static final class Roles {
        static final String FEDERATION_MANAGER = "FEDERATION_MANAGER";
        static final String QUERY_MAPPER_ADAPTER = "QUERY_MAPPER_ADAPTER";
        static final String DOME_PUBLISHER = "dome-publisher";

        private Roles() {}
    }

    private static final class Bodies {
        static final String JSON = MediaType.APPLICATION_JSON_VALUE;
        static final String MERGE_PATCH = "application/merge-patch+json";

        private Bodies() {}
    }

    /** The operation a request asks for, if the contract has it. */
    static Optional<ApiOperation> of(String method, String path) {
        return at(path).stream()
                .filter(operation -> operation.method.matches(method))
                .findFirst();
    }

    /** The operations the contract has at a path. */
    static List<ApiOperation> at(String path) {
        PathContainer parsed = PathContainer.parsePath(path);
        return Arrays.stream(values())
                .filter(operation -> operation.path.matches(parsed))
                .toList();
    }

    String operationId() {
        return operationId;
    }

    HttpMethod method() {
        return method;
    }

    String path() {
        return path.getPatternString();
    }

    String role() {
        return role;
    }

    /** The media type of the request body, or null when the operation takes none. */
    MediaType body() {
        return body;
    }

    /** True for the changing operations; a search only reads, although it is a POST. */
    boolean isChanging() {
        return method != HttpMethod.GET && this != SEARCH_DOME;
    }

    /** The target of an audit entry when the body or path names no AI service. */
    String resource() {
        String resource = path().substring(Paths.BASE.length() + 1);
        int end = resource.indexOf('/');
        return end < 0 ? resource : resource.substring(0, end);
    }
}
