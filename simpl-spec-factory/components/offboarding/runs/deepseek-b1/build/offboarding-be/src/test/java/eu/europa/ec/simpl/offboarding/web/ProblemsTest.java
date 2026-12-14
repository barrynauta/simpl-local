package eu.europa.ec.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.offboarding.domain.ProblemType;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ProblemsTest {

    @Test
    void bodyCarriesExactlyTheD4Members() {
        Problems problems = new Problems(new ObjectMapper());
        Map<String, Object> body = problems.body(ProblemType.INVALID_INPUT, "field is wrong");

        assertThat(body).containsOnlyKeys("type", "title", "status", "detail", "instance");
        assertThat(body.get("type")).isEqualTo("urn:problem-type:simpl:offboarding:invalidInput");
        assertThat(body.get("title")).isEqualTo("Invalid input");
        assertThat(body.get("status")).isEqualTo(400);
        assertThat(body.get("detail")).isEqualTo("field is wrong");
        assertThat((String) body.get("instance")).startsWith("urn:uuid:");
    }

    @Test
    void writeSerialisesProblemAndSetsStatusContentTypeAndEncoding() throws Exception {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        ServletOutputStream output = new ServletOutputStream() {
            @Override
            public void write(int b) {
                buffer.write(b);
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setWriteListener(WriteListener writeListener) {}
        };
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(response.getOutputStream()).thenReturn(output);

        Problems problems = new Problems(new ObjectMapper());
        problems.write(response, ProblemType.RESOURCE_NOT_FOUND, "no such participant");

        verify(response).setStatus(404);
        verify(response).setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        verify(response).setCharacterEncoding("UTF-8");

        String json = buffer.toString(StandardCharsets.UTF_8);
        assertThat(json).contains("\"status\":404");
        assertThat(json).contains("\"title\":\"Resource not found\"");
        assertThat(json).contains("\"detail\":\"no such participant\"");
    }
}
