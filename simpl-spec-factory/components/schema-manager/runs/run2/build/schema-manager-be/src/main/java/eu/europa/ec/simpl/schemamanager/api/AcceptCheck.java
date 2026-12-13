package eu.europa.ec.simpl.schemamanager.api;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Content negotiation (D55 step 2): JSON operations answer application/json, content reads answer
 * text/turtle. A request whose Accept header allows neither gets 406 before any parameter check.
 */
public class AcceptCheck implements HandlerInterceptor {

    private static final List<MediaType> JSON = List.of(MediaType.APPLICATION_JSON, MediaType.APPLICATION_PROBLEM_JSON);
    private static final List<MediaType> TURTLE = List.of(MediaType.parseMediaType("text/turtle"));

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws HttpMediaTypeNotAcceptableException {
        if (!(handler instanceof HandlerMethod method)) {
            return true;
        }
        if (method.getBeanType() != SchemaController.class && method.getBeanType() != WebhookController.class) {
            return true;
        }
        String name = method.getMethod().getName();
        List<MediaType> produced = "latest".equals(name) || "version".equals(name) ? TURTLE : JSON;
        if ("delete".equals(name)) {
            return true;
        }
        String accept = request.getHeader(HttpHeaders.ACCEPT);
        if (accept == null || accept.isBlank()) {
            return true;
        }
        List<MediaType> accepted;
        try {
            accepted = MediaType.parseMediaTypes(accept);
        } catch (InvalidMediaTypeException e) {
            throw new HttpMediaTypeNotAcceptableException(produced);
        }
        for (MediaType wanted : accepted) {
            if (wanted.getQualityValue() <= 0) {
                continue;
            }
            for (MediaType offered : produced) {
                if (wanted.isCompatibleWith(offered)) {
                    return true;
                }
            }
        }
        throw new HttpMediaTypeNotAcceptableException(produced);
    }
}
