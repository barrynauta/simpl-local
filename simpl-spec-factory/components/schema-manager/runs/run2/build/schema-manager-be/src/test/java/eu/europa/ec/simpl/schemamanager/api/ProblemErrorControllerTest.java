package eu.europa.ec.simpl.schemamanager.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.RequestDispatcher;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/** Errors outside the controllers still answer a contract problem. */
class ProblemErrorControllerTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final ProblemErrorController controller = new ProblemErrorController(new ProblemWriter(mapper));

    @ParameterizedTest
    @CsvSource({
        "400,urn:problem-type:simpl:badRequest,400",
        "413,urn:problem-type:simpl:badRequest,400",
        "401,urn:problem-type:simpl:unauthorized,401",
        "403,urn:problem-type:simpl:forbidden,403",
        "404,urn:problem-type:simpl:notFound,404",
        "405,urn:problem-type:simpl:methodNotAllowed,405",
        "406,urn:problem-type:simpl:notAcceptable,406",
        "415,urn:problem-type:simpl:unsupportedMediaType,415",
        "503,urn:problem-type:simpl:internalServerError,500",
        "-1,urn:problem-type:simpl:internalServerError,500"
    })
    void mapsStatusToProblem(int status, String type, int expected) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (status > 0) {
            request.setAttribute(RequestDispatcher.ERROR_STATUS_CODE, status);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        controller.error(request, response);
        JsonNode body = mapper.readTree(response.getContentAsString());
        assertThat(response.getStatus()).isEqualTo(expected);
        assertThat(body.path("type").asText()).isEqualTo(type);
        assertThat(body.path("detail").asText()).isNotBlank();
        assertThat(response.getContentType()).startsWith("application/problem+json");
    }
}
