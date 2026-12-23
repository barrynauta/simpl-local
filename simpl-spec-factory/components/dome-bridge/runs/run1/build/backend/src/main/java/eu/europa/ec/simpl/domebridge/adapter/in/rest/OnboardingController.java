package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import com.fasterxml.jackson.annotation.JsonInclude;
import eu.europa.ec.simpl.domebridge.adapter.in.rest.ApiOperation.Paths;
import eu.europa.ec.simpl.domebridge.application.OnboardingService;
import eu.europa.ec.simpl.domebridge.domain.Onboarding;
import eu.europa.ec.simpl.domebridge.domain.OnboardingDecision;
import eu.europa.ec.simpl.domebridge.domain.OnboardingProfile;
import eu.europa.ec.simpl.domebridge.domain.OnboardingState;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** I5: the onboarding of the data space into DOME, for the Federation Manager. */
@RestController
@RequestMapping(Paths.BASE)
class OnboardingController {

    private static final int MAX_DISPLAY_NAME = 200;
    private static final int MAX_DESCRIPTION = 4000;
    private static final int MAX_EMAIL = 254;
    private static final int MAX_URI = 2000;
    private static final int MAX_NOTE = 2000;
    private static final int MAX_MESSAGE = 4000;
    private static final int MAX_DOME_REFERENCE = 200;
    private static final int MAX_DOCUMENTS = 20;
    private static final int MAX_DOCUMENT_REF = 2000;

    private final OnboardingService onboardings;

    OnboardingController(OnboardingService onboardings) {
        this.onboardings = onboardings;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record CorrectionPackage(int onboardingVersion, String message, List<String> documentRefs, Instant preparedAt) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    record WithdrawalPackage(
            OnboardingState state,
            int onboardingVersion,
            OnboardingBody.Profile profile,
            String domeReference,
            Instant preparedAt) {}

    private enum ProfileVerdict {
        CONFIRMED,
        REFUSED
    }

    @GetMapping(Paths.ONBOARDING)
    ResponseEntity<OnboardingBody> getOnboarding() {
        return answer(HttpStatus.OK, onboardings.get());
    }

    @PostMapping(Paths.ONBOARDING)
    ResponseEntity<OnboardingBody> requestOnboarding(HttpServletRequest request) {
        JsonBody body = JsonBody.of(request);
        String environment = body.requiredText("environment", Integer.MAX_VALUE);
        OnboardingProfile profile = new OnboardingProfile(
                body.requiredText(OnboardingProfile.DISPLAY_NAME, MAX_DISPLAY_NAME),
                body.optionalText(OnboardingProfile.DESCRIPTION, MAX_DESCRIPTION),
                email(body, body.requiredText(OnboardingProfile.CONTACT_EMAIL, MAX_EMAIL)),
                website(body, body.optionalText(OnboardingProfile.WEBSITE, MAX_URI)));
        body.requireValid();
        return answer(HttpStatus.CREATED, onboardings.request(environment, profile));
    }

    @PostMapping(Paths.CORRECTION)
    CorrectionPackage prepareOnboardingCorrection(HttpServletRequest request) {
        JsonBody body = JsonBody.of(request);
        String message = body.requiredText("message", MAX_MESSAGE);
        List<String> documentRefs = body.textList("documentRefs", MAX_DOCUMENTS, MAX_DOCUMENT_REF);
        body.requireValid();
        OnboardingService.Correction correction = onboardings.prepareCorrection(message, documentRefs);
        return new CorrectionPackage(
                correction.onboardingVersion(),
                correction.message(),
                correction.documentRefs(),
                correction.preparedAt());
    }

    @PostMapping(Paths.WITHDRAWAL)
    ResponseEntity<WithdrawalPackage> withdrawOnboardingRequest(
            @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        Onboarding withdrawn = onboardings.withdraw(ifMatch);
        return ResponseEntity.ok()
                .eTag(Integer.toString(withdrawn.version()))
                .body(new WithdrawalPackage(
                        withdrawn.state(),
                        withdrawn.version(),
                        OnboardingBody.Profile.of(withdrawn.profile()),
                        withdrawn.domeReference(),
                        withdrawn.updatedAt()));
    }

    @PostMapping(Paths.DECISION)
    ResponseEntity<OnboardingBody> recordOnboardingDecision(
            HttpServletRequest request, @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        JsonBody body = JsonBody.of(request);
        OnboardingDecision decision = new OnboardingDecision(
                body.requiredEnum("decision", OnboardingDecision.Verdict.class),
                body.optionalText("domeReference", MAX_DOME_REFERENCE),
                body.optionalText("note", MAX_NOTE));
        body.requireValid();
        return answer(HttpStatus.OK, onboardings.recordDecision(ifMatch, decision));
    }

    @PutMapping(Paths.CONNECTION)
    ResponseEntity<OnboardingBody> putPublicationConnection(
            HttpServletRequest request, @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        JsonBody body = JsonBody.of(request);
        String name = "credentialsSecretRef";
        String secretRef = body.checkedText(
                name,
                body.requiredText(name, Integer.MAX_VALUE),
                TextRules::isSecretName,
                "must be 1 to 63 lower case letters, digits or hyphens, and not start with a hyphen");
        body.requireValid();
        return answer(HttpStatus.OK, onboardings.connect(ifMatch, secretRef));
    }

    @PatchMapping(Paths.PROFILE)
    ResponseEntity<OnboardingBody> patchOnboardingProfile(
            HttpServletRequest request, @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        JsonBody body = JsonBody.of(request);
        Map<String, String> patch = new LinkedHashMap<>();
        if (body.has(OnboardingProfile.DISPLAY_NAME)) {
            patch.put(
                    OnboardingProfile.DISPLAY_NAME,
                    body.optionalText(OnboardingProfile.DISPLAY_NAME, MAX_DISPLAY_NAME));
        }
        if (body.has(OnboardingProfile.DESCRIPTION)) {
            patch.put(OnboardingProfile.DESCRIPTION, clearable(body, OnboardingProfile.DESCRIPTION, MAX_DESCRIPTION));
        }
        if (body.has(OnboardingProfile.CONTACT_EMAIL)) {
            patch.put(
                    OnboardingProfile.CONTACT_EMAIL,
                    email(body, body.optionalText(OnboardingProfile.CONTACT_EMAIL, MAX_EMAIL)));
        }
        if (body.has(OnboardingProfile.WEBSITE)) {
            patch.put(OnboardingProfile.WEBSITE, website(body, clearable(body, OnboardingProfile.WEBSITE, MAX_URI)));
        }
        if (patch.isEmpty()) {
            body.reject("profile", "must name at least one property to change");
        }
        body.requireValid();
        return answer(HttpStatus.OK, onboardings.prepareProfileChange(ifMatch, patch));
    }

    @PostMapping(Paths.PROFILE_DECISION)
    ResponseEntity<OnboardingBody> recordProfileDecision(
            HttpServletRequest request, @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        JsonBody body = JsonBody.of(request);
        ProfileVerdict verdict = body.requiredEnum("decision", ProfileVerdict.class);
        String note = body.optionalText("note", MAX_NOTE);
        body.requireValid();
        return answer(
                HttpStatus.OK, onboardings.recordProfileDecision(ifMatch, verdict == ProfileVerdict.CONFIRMED, note));
    }

    @PostMapping(Paths.DEACTIVATION)
    ResponseEntity<OnboardingBody> deactivateOnboarding(
            HttpServletRequest request, @RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
        Onboarding deactivating = onboardings.deactivate(ifMatch, RequestFacts.user(request));
        return ResponseEntity.accepted()
                .eTag(Integer.toString(deactivating.version()))
                .header(HttpHeaders.LOCATION, Paths.BASE + Paths.ONBOARDING)
                .body(OnboardingBody.of(deactivating));
    }

    private static String email(JsonBody body, String value) {
        return body.checkedText(OnboardingProfile.CONTACT_EMAIL, value, TextRules::isEmail, "must be an email address");
    }

    private static String website(JsonBody body, String value) {
        return body.checkedText(OnboardingProfile.WEBSITE, value, TextRules::isAbsoluteUri, "must be an absolute URI");
    }

    private static String clearable(JsonBody body, String name, int maxLength) {
        return body.isNull(name) ? null : body.optionalText(name, maxLength);
    }

    private static ResponseEntity<OnboardingBody> answer(HttpStatus status, Onboarding onboarding) {
        return ResponseEntity.status(status)
                .eTag(Integer.toString(onboarding.version()))
                .body(OnboardingBody.of(onboarding));
    }
}
