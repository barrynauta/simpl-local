package eu.europa.ec.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.observability.Metrics;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;

@ExtendWith(MockitoExtension.class)
class BodySizeFilterTest {

    @Mock
    private HttpServletRequest request;

    @Mock
    private HttpServletResponse response;

    @Mock
    private FilterChain chain;

    @Mock
    private Metrics metrics;

    @Mock
    private OperationResolver operations;

    private OffboardingProperties props;
    private BodySizeFilter filter;

    @BeforeEach
    void setUp() {
        props = new OffboardingProperties();
        filter = new BodySizeFilter(props, new Problems(new ObjectMapper()), metrics, operations);
    }

    @Test
    void rejectsAnOversizedJsonBodyWith413() throws Exception {
        when(request.getContentType()).thenReturn(MediaType.APPLICATION_JSON_VALUE);
        when(request.getContentLengthLong()).thenReturn(props.getMaxBodySize() + 1);
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        when(response.getOutputStream()).thenReturn(outputStream(sink));

        filter.doFilter(request, response, chain);

        verify(chain, never()).doFilter(request, response);
        verify(response).setStatus(413);
        verify(response).setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        String body = sink.toString(StandardCharsets.UTF_8);
        assertThat(body).contains("\"title\":\"Payload too large\"");
    }

    @Test
    void passesThroughABodyWithinTheLimit() throws Exception {
        when(request.getContentType()).thenReturn(MediaType.APPLICATION_JSON_VALUE);
        when(request.getContentLengthLong()).thenReturn(props.getMaxBodySize());

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(response, never()).setStatus(anyInt());
    }

    @Test
    void passesThroughANonJsonBodyRegardlessOfSize() throws Exception {
        when(request.getContentType()).thenReturn(MediaType.TEXT_PLAIN_VALUE);
        when(request.getContentLengthLong()).thenReturn(props.getMaxBodySize() + 1);

        filter.doFilter(request, response, chain);

        verify(chain).doFilter(request, response);
        verify(response, never()).setStatus(anyInt());
    }

    @Test
    void treatsANullContentTypeAsJson() throws Exception {
        when(request.getContentType()).thenReturn(null);
        when(request.getContentLengthLong()).thenReturn(props.getMaxBodySize() + 1);
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        when(response.getOutputStream()).thenReturn(outputStream(sink));

        filter.doFilter(request, response, chain);

        verify(chain, never()).doFilter(request, response);
        verify(response).setStatus(413);
    }

    @Test
    void treatsProblemJsonContentTypeAsJson() throws Exception {
        when(request.getContentType()).thenReturn(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        when(request.getContentLengthLong()).thenReturn(props.getMaxBodySize() + 1);
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        when(response.getOutputStream()).thenReturn(outputStream(sink));

        filter.doFilter(request, response, chain);

        verify(chain, never()).doFilter(request, response);
        verify(response).setStatus(413);
    }

    @Test
    void countsTheRefusalWhenOperationResolves() throws Exception {
        when(request.getContentType()).thenReturn(MediaType.APPLICATION_JSON_VALUE);
        when(request.getContentLengthLong()).thenReturn(props.getMaxBodySize() + 1);
        when(operations.resolve(request)).thenReturn("offboardParticipant");
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        when(response.getOutputStream()).thenReturn(outputStream(sink));

        filter.doFilter(request, response, chain);

        verify(metrics).refused("offboardParticipant", "413", "payloadTooLarge");
    }

    private static ServletOutputStream outputStream(ByteArrayOutputStream sink) {
        return new ServletOutputStream() {
            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setWriteListener(WriteListener writeListener) {
                // no asynchronous writes
            }

            @Override
            public void write(int b) {
                sink.write(b);
            }
        };
    }
}
