package eu.simpl.onboarding.api;

import eu.simpl.onboarding.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Two operations of the published OpenAPI that this build does not offer (decision D36): PATCH
 * /v1/onboardingStatus/{id} and GET /v1/user/onboardingData. The declared method answers 404 resourceNotFound, as
 * for any route that is not built. Every other method answers 405 with an Allow header naming the declared method,
 * the same as on every built path.
 */
@RestController
@RequestMapping(path = "/v1", produces = MediaType.APPLICATION_JSON_VALUE)
public class NotBuiltController {

    @RequestMapping("/onboardingStatus/{onboardingStatusId}")
    void onboardingStatus(HttpServletRequest request) throws HttpRequestMethodNotSupportedException {
        answer(request, "PATCH");
    }

    @RequestMapping("/user/onboardingData")
    void onboardingData(HttpServletRequest request) throws HttpRequestMethodNotSupportedException {
        answer(request, "GET");
    }

    private static void answer(HttpServletRequest request, String declared)
            throws HttpRequestMethodNotSupportedException {
        if (declared.equals(request.getMethod())) {
            throw ApiException.notFound("The resource does not exist");
        }
        throw new HttpRequestMethodNotSupportedException(request.getMethod(), List.of(declared));
    }
}
