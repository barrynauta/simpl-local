package eu.simpl.onboarding.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 406 notAcceptable when the Accept header allows neither application/json nor application/problem+json (decision D5
 * step 5). Runs after the handler is found (so after 405 and 415) and before the body is read (so before 400).
 */
public class AcceptHeaderInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String accept = request.getHeader(HttpHeaders.ACCEPT);
        if (accept == null || accept.isBlank()) {
            return true;
        }
        if (!isAcceptable(accept)) {
            throw new ApiException(
                    ProblemType.NOT_ACCEPTABLE, "The API answers only application/json or application/problem+json");
        }
        return true;
    }

    static boolean isAcceptable(String accept) {
        List<MediaType> types;
        try {
            types = MediaType.parseMediaTypes(accept);
        } catch (InvalidMediaTypeException e) {
            return false;
        }
        for (MediaType type : types) {
            if (qualityOf(type) <= 0) {
                continue;
            }
            if (type.includes(MediaType.APPLICATION_JSON) || type.includes(MediaType.APPLICATION_PROBLEM_JSON)) {
                return true;
            }
        }
        return false;
    }

    private static double qualityOf(MediaType type) {
        try {
            return type.getQualityValue();
        } catch (IllegalArgumentException e) {
            return 0;
        }
    }
}
