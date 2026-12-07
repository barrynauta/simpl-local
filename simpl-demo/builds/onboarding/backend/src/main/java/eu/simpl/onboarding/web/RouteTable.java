package eu.simpl.onboarding.web;

import static eu.simpl.onboarding.web.Access.APPLICANT;
import static eu.simpl.onboarding.web.Access.MANAGER;
import static eu.simpl.onboarding.web.Access.NOTARY;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Every operation of the decided OpenAPI (D65): onboarding v1, tier1 v2 and applicationinfo v1, with the roles of
 * D26. Used for 404 and 405 answers (D62), the role check (D5 step 2) and the body checks (D5 steps 3 and 4).
 */
public final class RouteTable {

    private static final String V1 = "/v1";
    private static final String TEMPLATE = V1 + "/onboardingProcedureTemplates/{onboardingProcedureTemplateId}";
    private static final String REQUEST = V1 + "/onboardingRequests/{onboardingRequestId}";
    private static final String DOCUMENT = REQUEST + "/documents/{documentId}";

    private static final List<Route> ROUTES = new ArrayList<>();

    static {
        templates();
        mimeTypes();
        requests();
        referenceData();
        tier1();
    }

    private RouteTable() {}

    private static void templates() {
        add(
                "GET",
                V1 + "/onboardingProcedureTemplates",
                "getOnboardingTemplates",
                Access.roles(MANAGER, APPLICANT),
                false);
        add("POST", V1 + "/onboardingProcedureTemplates", "createOnboardingTemplate", Access.roles(MANAGER), true);
        add("GET", TEMPLATE, "getOnboardingTemplate", Access.roles(MANAGER), false);
        add("PUT", TEMPLATE, "updateOnboardingTemplate", Access.roles(MANAGER), true);
        add("DELETE", TEMPLATE, "deleteOnboardingTemplate", Access.roles(MANAGER), false);
        add("GET", TEMPLATE + "/validationRules", "getValidationRules", Access.roles(MANAGER), false);
        add("PUT", TEMPLATE + "/validationRules", "updateValidationRules", Access.roles(MANAGER), true);
        add("POST", TEMPLATE + "/validationRules", "createValidationRule", Access.roles(MANAGER), true);
        String rule = TEMPLATE + "/validationRules/{validationRuleId}";
        add("GET", rule, "getValidationRule", Access.roles(MANAGER), false);
        add("PUT", rule, "updateValidationRule", Access.roles(MANAGER), true);
        add("DELETE", rule, "deleteValidationRule", Access.roles(MANAGER), false);
        add(
                "GET",
                TEMPLATE + "/identityAttributes",
                "getOnboardingProcedureTemplateIdentityAttributes",
                Access.roles(MANAGER),
                false);
        add(
                "PUT",
                TEMPLATE + "/identityAttributes",
                "updateOnboardingProcedureTemplateIdentityAttributes",
                Access.roles(MANAGER),
                true);
    }

    private static void mimeTypes() {
        add("GET", V1 + "/mimeTypes", "getAllMimeTypes", Access.roles(MANAGER, NOTARY), false);
        add("POST", V1 + "/mimeTypes", "createMimeType", Access.roles(MANAGER), true);
        add("GET", V1 + "/mimeTypes/supported", "getAllAvailableMimeTypes", Access.roles(MANAGER), false);
        add("GET", V1 + "/mimeTypes/{mimeTypeId}", "getMimeType", Access.roles(MANAGER, NOTARY), false);
        add("PUT", V1 + "/mimeTypes/{mimeTypeId}", "updateMimeType", Access.roles(MANAGER), true);
        add("DELETE", V1 + "/mimeTypes/{mimeTypeId}", "deleteMimeType", Access.roles(MANAGER), false);
    }

    private static void requests() {
        add("GET", V1 + "/onboardingRequests", "search", Access.roles(APPLICANT, NOTARY), false);
        add("GET", REQUEST, "getOnboardingRequest", Access.roles(APPLICANT, NOTARY), false);
        add("DELETE", REQUEST, "deleteOnboardingRequest", Access.roles(NOTARY, APPLICANT), false);
        add("PATCH", REQUEST, "updateOnboardingRequest", Access.roles(NOTARY, APPLICANT), true);
        add("POST", REQUEST + "/submit", "submit", Access.roles(APPLICANT), false);
        add("POST", REQUEST + "/requestRevision", "requestRevision", Access.roles(NOTARY), false);
        add("POST", REQUEST + "/reject", "reject", Access.roles(NOTARY), true);
        add("POST", REQUEST + "/approve", "approve", Access.roles(NOTARY), false);
        add("POST", REQUEST + "/evaluateFaultRules", "evaluateFaultRules", Access.roles(NOTARY), false);
        add("POST", REQUEST + "/documents", "requestAdditionalDocument", Access.roles(NOTARY), true);
        add("PATCH", REQUEST + "/documents", "uploadDocument", Access.roles(APPLICANT), true);
        add("GET", DOCUMENT, "getDocument", Access.roles(APPLICANT, NOTARY), false);
        add("DELETE", DOCUMENT, "deleteDocument", Access.roles(APPLICANT), false);
        add("GET", DOCUMENT + "/eidasAttributes", "getEidasDocumentAttributes", Access.roles(NOTARY, APPLICANT), false);
        add("POST", DOCUMENT + "/eidasAttributes", "fetchEidasAttributes", Access.roles(APPLICANT), false);
        add(
                "GET",
                REQUEST + "/identityAttributes",
                "getOnboardingRequestIdentityAttributes",
                Access.roles(NOTARY),
                false);
        add(
                "PUT",
                REQUEST + "/identityAttributes",
                "updateOnboardingRequestIdentityAttributes",
                Access.roles(NOTARY),
                true);
        add("POST", REQUEST + "/comments", "addComment", Access.roles(APPLICANT, NOTARY), true);
    }

    private static void referenceData() {
        add("GET", V1 + "/onboardingStatus", "getStatus", Access.roles(APPLICANT, NOTARY, MANAGER), false);
        ROUTES.add(new Route(
                "PATCH",
                V1 + "/onboardingStatus/{onboardingStatusId}",
                "setLabel",
                Access.roles(MANAGER),
                false,
                false));
        add("GET", V1 + "/participantTypes", "getParticipantTypes", Access.authenticated(), false);
        add("GET", V1 + "/eidasAttributes", "getEidasAttributes", Access.roles(MANAGER), false);
        ROUTES.add(new Route(
                "GET", V1 + "/user/onboardingData", "getUserOnboardingData", Access.roles(APPLICANT), false, false));
        add("GET", V1 + "/info/version", "version", Access.authenticated(), false);
    }

    private static void tier1() {
        add("POST", "/tier1/v2/onboardingRequests", "createOnboardingRequest", Access.createRequest(), true);
        add("GET", "/tier1/v2/user", "getUserSessionData", Access.roles(APPLICANT), false);
        add("DELETE", "/tier1/v2/user", "deleteApplicantUser", Access.roles(APPLICANT), false);
    }

    private static void add(String method, String pattern, String operationId, Access access, boolean body) {
        ROUTES.add(new Route(method, pattern, operationId, access, body, true));
    }

    public static List<Route> routes() {
        return List.copyOf(ROUTES);
    }

    /** Result of matching a request path: the routes declared for the matched path pattern. */
    public record Match(String pattern, List<Route> routes) {

        public Optional<Route> forMethod(String method) {
            return routes.stream().filter(r -> r.method().equals(method)).findFirst();
        }

        public String allowHeader() {
            Set<String> methods = new LinkedHashSet<>();
            routes.forEach(r -> methods.add(r.method()));
            return String.join(", ", methods);
        }
    }

    /** Finds the declared path pattern for a raw request path; literal segments win over variables. */
    public static Optional<Match> match(String path) {
        String[] segments = path.split("/", -1);
        String best = null;
        int bestLiterals = -1;
        for (Route route : ROUTES) {
            int literals = literalMatches(route.pattern().split("/", -1), segments);
            if (literals > bestLiterals) {
                bestLiterals = literals;
                best = route.pattern();
            }
        }
        if (best == null) {
            return Optional.empty();
        }
        String pattern = best;
        return Optional.of(new Match(
                pattern,
                ROUTES.stream().filter(r -> r.pattern().equals(pattern)).toList()));
    }

    /** Number of literal segments matched, or -1 when the pattern does not match. */
    static int literalMatches(String[] pattern, String[] segments) {
        if (pattern.length != segments.length) {
            return -1;
        }
        int literals = 0;
        for (int i = 0; i < pattern.length; i++) {
            boolean variable = pattern[i].startsWith("{");
            if (variable && segments[i].isEmpty()) {
                return -1;
            }
            if (!variable && !pattern[i].equals(segments[i])) {
                return -1;
            }
            literals += variable ? 0 : 1;
        }
        return literals;
    }
}
