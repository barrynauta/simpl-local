package eu.simpl.onboarding.web;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The route table of the decided OpenAPI (D65): every declared path, method, operation id, the roles of D26 and
 * whether the operation has a request body. One source for authorisation (D5 step 2), 405 handling (D62),
 * the body checks (413, 415) and 406.
 */
public final class ApiRoutes {

    /** Who may call a route. */
    public enum Access {
        /** Any authenticated end user (D26: getParticipantTypes, version). */
        AUTHENTICATED,
        /** One of the listed roles. */
        ROLES,
        /** POST /tier1/v2/onboardingRequests: no Simpl role, or APPLICANT and no other Simpl role (D14). */
        CREATE_REQUEST,
        /** Not built (D26, D28): the declared method answers 404. */
        NOT_BUILT
    }

    public record Route(String method, String template, Pattern pattern, String operationId, Access access,
                        Set<String> roles, boolean hasBody) {
    }

    private static final String SEG = "[^/]+";
    private static final List<Route> ROUTES = new ArrayList<>();

    static {
        String tpl = "/v1/onboardingProcedureTemplates/{t}";
        add("GET", tpl + "/validationRules", "getValidationRules", Access.ROLES, false, "T2IAA_M");
        add("PUT", tpl + "/validationRules", "updateValidationRules", Access.ROLES, true, "T2IAA_M");
        add("POST", tpl + "/validationRules", "createValidationRule", Access.ROLES, true, "T2IAA_M");
        add("GET", tpl + "/validationRules/{r}", "getValidationRule", Access.ROLES, false, "T2IAA_M");
        add("PUT", tpl + "/validationRules/{r}", "updateValidationRule", Access.ROLES, true, "T2IAA_M");
        add("DELETE", tpl + "/validationRules/{r}", "deleteValidationRule", Access.ROLES, false, "T2IAA_M");
        add("GET", tpl, "getOnboardingTemplate", Access.ROLES, false, "T2IAA_M");
        add("PUT", tpl, "updateOnboardingTemplate", Access.ROLES, true, "T2IAA_M");
        add("DELETE", tpl, "deleteOnboardingTemplate", Access.ROLES, false, "T2IAA_M");
        add("GET", tpl + "/identityAttributes", "getOnboardingProcedureTemplateIdentityAttributes", Access.ROLES, false,
                "T2IAA_M");
        add("PUT", tpl + "/identityAttributes", "updateOnboardingProcedureTemplateIdentityAttributes", Access.ROLES,
                true, "T2IAA_M");
        add("GET", "/v1/mimeTypes/{m}", "getMimeType", Access.ROLES, false, "T2IAA_M", "NOTARY");
        add("PUT", "/v1/mimeTypes/{m}", "updateMimeType", Access.ROLES, true, "T2IAA_M");
        add("DELETE", "/v1/mimeTypes/{m}", "deleteMimeType", Access.ROLES, false, "T2IAA_M");
        String req = "/v1/onboardingRequests/{o}";
        add("GET", "/v1/onboardingRequests", "search", Access.ROLES, false, "APPLICANT", "NOTARY");
        add("POST", req + "/submit", "submit", Access.ROLES, false, "APPLICANT");
        add("POST", req + "/requestRevision", "requestRevision", Access.ROLES, false, "NOTARY");
        add("POST", req + "/reject", "reject", Access.ROLES, true, "NOTARY");
        add("POST", req + "/documents", "requestAdditionalDocument", Access.ROLES, true, "NOTARY");
        add("PATCH", req + "/documents", "uploadDocument", Access.ROLES, true, "APPLICANT");
        add("POST", req + "/approve", "approve", Access.ROLES, false, "NOTARY");
        add("GET", req + "/identityAttributes", "getOnboardingRequestIdentityAttributes", Access.ROLES, false, "NOTARY");
        add("PUT", req + "/identityAttributes", "updateOnboardingRequestIdentityAttributes", Access.ROLES, true,
                "NOTARY");
        add("PATCH", "/v1/onboardingStatus/{s}", "setLabel", Access.NOT_BUILT, false);
        add("POST", req + "/comments", "addComment", Access.ROLES, true, "APPLICANT", "NOTARY");
        add("POST", req + "/evaluateFaultRules", "evaluateFaultRules", Access.ROLES, false, "NOTARY");
        add("GET", "/v1/participantTypes", "getParticipantTypes", Access.AUTHENTICATED, false);
        add("GET", "/v1/onboardingProcedureTemplates", "getOnboardingTemplates", Access.ROLES, false, "T2IAA_M",
                "APPLICANT");
        add("POST", "/v1/onboardingProcedureTemplates", "createOnboardingTemplate", Access.ROLES, true, "T2IAA_M");
        add("GET", "/v1/onboardingStatus", "getStatus", Access.ROLES, false, "APPLICANT", "NOTARY", "T2IAA_M");
        add("GET", req, "getOnboardingRequest", Access.ROLES, false, "APPLICANT", "NOTARY");
        add("DELETE", req, "deleteOnboardingRequest", Access.ROLES, false, "APPLICANT", "NOTARY");
        add("PATCH", req, "updateOnboardingRequest", Access.ROLES, true, "APPLICANT", "NOTARY");
        add("GET", req + "/documents/{d}", "getDocument", Access.ROLES, false, "APPLICANT", "NOTARY");
        add("DELETE", req + "/documents/{d}", "deleteDocument", Access.ROLES, false, "APPLICANT");
        add("GET", req + "/documents/{d}/eidasAttributes", "getEidasDocumentAttributes", Access.ROLES, false,
                "APPLICANT", "NOTARY");
        add("POST", req + "/documents/{d}/eidasAttributes", "fetchEidasAttributes", Access.ROLES, false, "APPLICANT");
        add("GET", "/v1/mimeTypes", "getAllMimeTypes", Access.ROLES, false, "T2IAA_M", "NOTARY");
        add("POST", "/v1/mimeTypes", "createMimeType", Access.ROLES, true, "T2IAA_M");
        add("GET", "/v1/mimeTypes/supported", "getAllAvailableMimeTypes", Access.ROLES, false, "T2IAA_M");
        add("GET", "/v1/eidasAttributes", "getEidasAttributes", Access.ROLES, false, "T2IAA_M");
        add("GET", "/v1/user/onboardingData", "getUserOnboardingData", Access.NOT_BUILT, false);
        add("GET", "/v1/info/version", "version", Access.AUTHENTICATED, false);
        add("POST", "/tier1/v2/onboardingRequests", "createOnboardingRequest", Access.CREATE_REQUEST, true);
        add("GET", "/tier1/v2/user", "getUserSessionData", Access.ROLES, false, "APPLICANT");
        add("DELETE", "/tier1/v2/user", "deleteApplicantUser", Access.ROLES, false, "APPLICANT");
    }

    private ApiRoutes() {
    }

    private static void add(String method, String template, String operationId, Access access, boolean hasBody,
                            String... roles) {
        String regex = template.replaceAll("\\{[^}]+}", SEG);
        ROUTES.add(new Route(method, template, Pattern.compile("^" + regex + "$"), operationId, access,
                Set.of(roles), hasBody));
    }

    public static List<Route> all() {
        return List.copyOf(ROUTES);
    }

    /** The declared route for this method and path; literal paths win over templated ones (mimeTypes/supported). */
    public static Optional<Route> find(String method, String path) {
        return candidates(path).stream().filter(r -> r.method().equals(method)).findFirst();
    }

    /** True when some route declares this path, whatever the method. */
    public static boolean pathKnown(String path) {
        return !candidates(path).isEmpty();
    }

    /** The methods declared for the path (Allow header of D62). */
    public static Set<String> allowed(String path) {
        return candidates(path).stream().map(Route::method).collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static List<Route> candidates(String path) {
        boolean supported = "/v1/mimeTypes/supported".equals(path);
        // /v1/mimeTypes/supported is declared literally; it hides the templated /v1/mimeTypes/{m}.
        return ROUTES.stream()
                .filter(r -> r.pattern().matcher(path).matches())
                .filter(r -> !(supported && "/v1/mimeTypes/{m}".equals(r.template())))
                .toList();
    }
}
