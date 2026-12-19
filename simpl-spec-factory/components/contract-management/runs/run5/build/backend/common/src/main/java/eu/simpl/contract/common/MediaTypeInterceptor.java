package eu.simpl.contract.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Checks Accept (406), Content-Type (415) and body size (413) after the method (405) is known and before
 * the body is read, as D28 orders them.
 */
public class MediaTypeInterceptor implements HandlerInterceptor {

    public static final long JSON_LIMIT = 2L * 1024 * 1024;
    private static final MediaType PROBLEM = MediaType.parseMediaType(ProblemWriter.PROBLEM_JSON);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }
        OperationSpec spec = method.getMethodAnnotation(OperationSpec.class);
        if (spec == null) {
            return true;
        }
        checkAccept(request.getHeader("Accept"), spec.textAllowed());
        checkContentType(request, spec.body());
        checkSize(request, spec.body());
        return true;
    }

    static void checkAccept(String accept, boolean textAllowed) {
        if (accept == null || accept.isBlank()) {
            return;
        }
        List<MediaType> types;
        try {
            types = MediaType.parseMediaTypes(accept);
        } catch (InvalidMediaTypeException e) {
            throw notAcceptable();
        }
        if (types.stream().noneMatch(type -> acceptable(type, textAllowed))) {
            throw notAcceptable();
        }
    }

    static boolean acceptable(MediaType type, boolean textAllowed) {
        return type.isCompatibleWith(MediaType.APPLICATION_JSON)
                || type.isCompatibleWith(PROBLEM)
                || (textAllowed && type.isCompatibleWith(MediaType.TEXT_PLAIN));
    }

    static void checkContentType(HttpServletRequest request, OperationSpec.Body body) {
        if (body == OperationSpec.Body.NONE) {
            return;
        }
        if (!hasBody(request) && body == OperationSpec.Body.JSON_OPTIONAL) {
            return;
        }
        MediaType expected =
                body == OperationSpec.Body.MULTIPART ? MediaType.MULTIPART_FORM_DATA : MediaType.APPLICATION_JSON;
        String declared = request.getContentType();
        if (declared == null && body != OperationSpec.Body.MULTIPART) {
            // D29 refuses a declared type other than application/json. A JSON body sent without any Content-Type is
            // read as JSON, so a body that is not JSON gets 400 (D11, D16) and a valid one passes.
            return;
        }
        if (!sameType(expected, declared)) {
            throw unsupported();
        }
    }

    static boolean hasBody(HttpServletRequest request) {
        return request.getContentLengthLong() > 0 || request.getHeader("Transfer-Encoding") != null;
    }

    static boolean sameType(MediaType expected, String header) {
        if (header == null) {
            return false;
        }
        try {
            MediaType actual = MediaType.parseMediaType(header);
            return expected.getType().equals(actual.getType()) && expected.getSubtype().equals(actual.getSubtype());
        } catch (InvalidMediaTypeException e) {
            return false;
        }
    }

    static void checkSize(HttpServletRequest request, OperationSpec.Body body) {
        if (body != OperationSpec.Body.MULTIPART && request.getContentLengthLong() > JSON_LIMIT) {
            throw tooLarge();
        }
    }

    static ApiException notAcceptable() {
        return new ApiException(ErrorCode.NOT_ACCEPTABLE, "The requested media type is not supported");
    }

    static ApiException unsupported() {
        return new ApiException(ErrorCode.UNSUPPORTED_MEDIA_TYPE, "The media type of the request body is not supported");
    }

    static ApiException tooLarge() {
        return new ApiException(ErrorCode.PAYLOAD_TOO_LARGE, "The request body is too large");
    }
}
