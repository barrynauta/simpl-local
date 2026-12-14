package eu.europa.ec.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import eu.europa.ec.simpl.offboarding.exception.ProblemException;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private Problems problems;

    @Mock
    private Metrics metrics;

    @Mock
    private OperationResolver operations;

    @BeforeEach
    void setUp() {
        problems = new Problems(new ObjectMapper());
        handler = new GlobalExceptionHandler(problems, metrics, operations);
    }

    @ParameterizedTest
    @EnumSource(ProblemType.class)
    void problemExceptionMapsToItsProblemType(ProblemType type) {
        ProblemException ex = new ProblemException(type, "detail-" + type.suffix());

        ResponseEntity<Map<String, Object>> response = handler.problem(ex, mock(HttpServletRequest.class));

        assertProblem(response, type, "detail-" + type.suffix());
    }

    @Test
    void badRequestWithTypeMismatchNamesTheParameter() {
        MethodArgumentTypeMismatchException ex =
                new MethodArgumentTypeMismatchException("abc", UUID.class, "participantId", null, null);

        ResponseEntity<Map<String, Object>> response = handler.badRequest(ex, mock(HttpServletRequest.class));

        assertProblem(response, ProblemType.INVALID_INPUT, "Path parameter 'participantId' must be a UUID");
    }

    @Test
    void badRequestWithOtherExceptionUsesInvalidInput() {
        MissingServletRequestParameterException ex = new MissingServletRequestParameterException("reason", "String");

        ResponseEntity<Map<String, Object>> response = handler.badRequest(ex, mock(HttpServletRequest.class));

        assertProblem(response, ProblemType.INVALID_INPUT, "Invalid input");
    }

    @Test
    void unsupportedMediaTypeReturns415() {
        ResponseEntity<Map<String, Object>> response = handler.unsupportedMediaType(mock(HttpServletRequest.class));

        assertProblem(response, ProblemType.UNSUPPORTED_MEDIA_TYPE, "The request body must be application/json");
    }

    @Test
    void notAcceptableReturns406() {
        ResponseEntity<Map<String, Object>> response = handler.notAcceptable(mock(HttpServletRequest.class));

        assertProblem(response, ProblemType.NOT_ACCEPTABLE, "The Accept header allows no supported media type");
    }

    @Test
    void methodNotAllowedReturns405WithAllowHeader() {
        HttpRequestMethodNotSupportedException ex =
                new HttpRequestMethodNotSupportedException("PATCH", List.of("GET", "POST"));

        ResponseEntity<Map<String, Object>> response = handler.methodNotAllowed(ex, mock(HttpServletRequest.class));

        assertThat(response.getStatusCode().value()).isEqualTo(405);
        assertThat(response.getHeaders().getFirst(HttpHeaders.ALLOW))
                .contains("GET")
                .contains("POST");
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(response.getBody().get("type")).isEqualTo(ProblemType.METHOD_NOT_ALLOWED.urn());
        assertThat(response.getBody().get("title")).isEqualTo(ProblemType.METHOD_NOT_ALLOWED.title());
    }

    @Test
    void methodNotAllowedWithoutSupportedMethodsUsesEmptyAllowHeader() {
        HttpRequestMethodNotSupportedException ex = new HttpRequestMethodNotSupportedException("PATCH");

        ResponseEntity<Map<String, Object>> response = handler.methodNotAllowed(ex, mock(HttpServletRequest.class));

        assertThat(response.getHeaders().getFirst(HttpHeaders.ALLOW)).isEmpty();
    }

    @Test
    void noResourceFoundReturns404() {
        ResponseEntity<Map<String, Object>> response = handler.notFound(mock(HttpServletRequest.class));

        assertProblem(response, ProblemType.RESOURCE_NOT_FOUND, "The participant does not exist");
    }

    @Test
    void dependencyUnavailableReturns503() {
        ResponseEntity<Map<String, Object>> response = handler.dependencyUnavailable(mock(HttpServletRequest.class));

        assertProblem(response, ProblemType.DEPENDENCY_UNAVAILABLE, "A dependency is unavailable");
    }

    @Test
    void internalErrorReturns500() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/v1/participants/x");

        ResponseEntity<Map<String, Object>> response = handler.internalError(new RuntimeException("boom"), request);

        assertProblem(response, ProblemType.INTERNAL_ERROR, "An unexpected error occurred");
    }

    @Test
    void refusedCallIsCountedWhenOperationResolves() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(operations.resolve(request)).thenReturn("offboardParticipant");

        handler.problem(new ProblemException(ProblemType.INVALID_STATE, "bad"), request);

        verify(metrics).refused("offboardParticipant", "409", ProblemType.INVALID_STATE.suffix());
    }

    private static void assertProblem(ResponseEntity<Map<String, Object>> response, ProblemType type, String detail) {
        assertThat(response.getStatusCode().value()).isEqualTo(type.status());
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
        Map<String, Object> body = response.getBody();
        assertThat(body.get("type")).isEqualTo(type.urn());
        assertThat(body.get("title")).isEqualTo(type.title());
        assertThat(body.get("status")).isEqualTo(type.status());
        assertThat(body.get("detail")).isEqualTo(detail);
        assertThat(String.valueOf(body.get("instance"))).startsWith("urn:uuid:");
    }
}
