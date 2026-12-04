package eu.simpl.onboarding.api;

import eu.simpl.onboarding.api.Bodies.AdditionalDocumentBody;
import eu.simpl.onboarding.api.Bodies.CommentBody;
import eu.simpl.onboarding.api.Bodies.IdentityAttributeBody;
import eu.simpl.onboarding.api.Bodies.RejectBody;
import eu.simpl.onboarding.api.Bodies.UpdateRequestBody;
import eu.simpl.onboarding.api.Bodies.UploadBody;
import eu.simpl.onboarding.api.Dtos.DocumentDto;
import eu.simpl.onboarding.api.Dtos.EidasAttributeWithValueDto;
import eu.simpl.onboarding.api.Dtos.IdentityAttributeDto;
import eu.simpl.onboarding.api.Dtos.RequestDto;
import eu.simpl.onboarding.api.Dtos.RequestPageDto;
import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.request.DocumentService;
import eu.simpl.onboarding.request.RequestSearch;
import eu.simpl.onboarding.request.RequestService;
import eu.simpl.onboarding.security.CurrentUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Onboarding request operations of onboarding v1 (decisions D6 to D18). */
@RestController
@RequestMapping(path = "/v1/onboardingRequests", produces = MediaType.APPLICATION_JSON_VALUE)
public class RequestController {

    private static final String JSON = MediaType.APPLICATION_JSON_VALUE;

    private final RequestService requests;
    private final RequestSearch search;
    private final DocumentService documents;

    public RequestController(RequestService requests, RequestSearch search, DocumentService documents) {
        this.requests = requests;
        this.search = search;
        this.documents = documents;
    }

    @GetMapping
    public RequestPageDto search(HttpServletRequest http) {
        Map<String, String> dates = new HashMap<>();
        for (String name : List.of(
                "creationTimestampFrom",
                "creationTimestampTo",
                "updateTimestampFrom",
                "updateTimestampTo",
                "lastStatusUpdateTimestampFrom",
                "lastStatusUpdateTimestampTo")) {
            String value = single(http, name);
            if (value != null) {
                dates.put(name, value);
            }
        }
        String[] sort = http.getParameterValues("sort");
        RequestSearch.Query query = new RequestSearch.Query(
                integer(single(http, "page"), 0, "page"),
                integer(single(http, "size"), RequestSearch.DEFAULT_SIZE, "size"),
                sort == null ? List.of() : expandSort(sort),
                limited(single(http, "status"), 100, "status"),
                limited(single(http, "email"), 255, "email"),
                limited(single(http, "organization"), 255, "organization"),
                limited(single(http, "participantType"), 100, "participantType"),
                dates);
        return search.search(query, CurrentUser.get());
    }

    /** 'sort=a,asc&sort=b' or 'sort=a,asc,b,desc' are both accepted. */
    static List<String> expandSort(String[] values) {
        return Arrays.stream(values).filter(v -> !v.isBlank()).toList();
    }

    static String single(HttpServletRequest http, String name) {
        String[] values = http.getParameterValues(name);
        if (values == null || values.length == 0) {
            return null;
        }
        if (values.length > 1) {
            throw ApiException.invalid("'" + name + "' is given more than once");
        }
        return values[0].isEmpty() ? null : values[0];
    }

    static int integer(String value, int fallback, String name) {
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw ApiException.invalid("'" + name + "' must be an integer");
        }
    }

    private static String limited(String value, int max, String name) {
        if (value != null && value.length() > max) {
            throw ApiException.invalid("'" + name + "' is longer than " + max + " characters");
        }
        return value;
    }

    @GetMapping("/{onboardingRequestId}")
    public RequestDto get(@PathVariable UUID onboardingRequestId) {
        return requests.get(onboardingRequestId, CurrentUser.get());
    }

    @PatchMapping(path = "/{onboardingRequestId}", consumes = JSON)
    public RequestDto update(@PathVariable UUID onboardingRequestId, @Valid @RequestBody UpdateRequestBody body) {
        return requests.update(onboardingRequestId, body, CurrentUser.get());
    }

    @DeleteMapping("/{onboardingRequestId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID onboardingRequestId) {
        requests.delete(onboardingRequestId, CurrentUser.get());
    }

    @PostMapping("/{onboardingRequestId}/submit")
    public RequestDto submit(@PathVariable UUID onboardingRequestId) {
        return requests.submit(onboardingRequestId, CurrentUser.get());
    }

    @PostMapping("/{onboardingRequestId}/requestRevision")
    public RequestDto requestRevision(@PathVariable UUID onboardingRequestId) {
        return requests.requestRevision(onboardingRequestId, CurrentUser.get());
    }

    @PostMapping(path = "/{onboardingRequestId}/reject", consumes = JSON)
    public RequestDto reject(@PathVariable UUID onboardingRequestId, @Valid @RequestBody RejectBody body) {
        return requests.reject(onboardingRequestId, body, CurrentUser.get());
    }

    @PostMapping("/{onboardingRequestId}/approve")
    public RequestDto approve(@PathVariable UUID onboardingRequestId) {
        return requests.approve(onboardingRequestId, CurrentUser.get());
    }

    @PostMapping("/{onboardingRequestId}/evaluateFaultRules")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void evaluateFaultRules(@PathVariable UUID onboardingRequestId) {
        requests.evaluateFaultRules(onboardingRequestId, CurrentUser.get());
    }

    @PostMapping(path = "/{onboardingRequestId}/comments", consumes = JSON)
    public RequestDto addComment(@PathVariable UUID onboardingRequestId, @Valid @RequestBody CommentBody body) {
        return requests.addComment(onboardingRequestId, body, CurrentUser.get());
    }

    @GetMapping("/{onboardingRequestId}/identityAttributes")
    public List<IdentityAttributeDto> identityAttributes(@PathVariable UUID onboardingRequestId) {
        return requests.identityAttributes(onboardingRequestId);
    }

    @PutMapping(path = "/{onboardingRequestId}/identityAttributes", consumes = JSON)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void replaceIdentityAttributes(
            @PathVariable UUID onboardingRequestId,
            @RequestBody @NotNull @Size(max = 100) List<@NotNull @Valid IdentityAttributeBody> body) {
        requests.replaceIdentityAttributes(onboardingRequestId, body, CurrentUser.get());
    }

    @PostMapping(path = "/{onboardingRequestId}/documents", consumes = JSON)
    public RequestDto requestAdditionalDocument(
            @PathVariable UUID onboardingRequestId, @Valid @RequestBody AdditionalDocumentBody body) {
        return documents.requestAdditional(onboardingRequestId, body);
    }

    @PatchMapping(path = "/{onboardingRequestId}/documents", consumes = JSON)
    public RequestDto upload(@PathVariable UUID onboardingRequestId, @Valid @RequestBody UploadBody body) {
        return documents.upload(onboardingRequestId, body, CurrentUser.get());
    }

    @GetMapping("/{onboardingRequestId}/documents/{documentId}")
    public DocumentDto document(@PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        return documents.get(onboardingRequestId, documentId, CurrentUser.get());
    }

    @DeleteMapping("/{onboardingRequestId}/documents/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDocument(@PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        documents.deleteContent(onboardingRequestId, documentId, CurrentUser.get());
    }

    @GetMapping("/{onboardingRequestId}/documents/{documentId}/eidasAttributes")
    public List<EidasAttributeWithValueDto> eidasAttributes(
            @PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        return documents.eidasAttributes(onboardingRequestId, documentId, CurrentUser.get());
    }

    @PostMapping("/{onboardingRequestId}/documents/{documentId}/eidasAttributes")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void fetchEidasAttributes(@PathVariable UUID onboardingRequestId, @PathVariable UUID documentId) {
        documents.fetchEidas(onboardingRequestId, documentId, CurrentUser.get());
    }
}
