package eu.simpl.contract.common.web;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ErrorReportValve;

/**
 * Requests that Tomcat refuses before any filter runs (an encoded slash or a NUL in the path, a broken header) also
 * answer with a problem body (D27) instead of Tomcat's HTML page.
 */
public class JsonErrorReportValve extends ErrorReportValve {
    @Override
    protected void report(Request request, Response response, Throwable throwable) {
        int status = response.getStatus();
        if (status < 400 || response.getContentWritten() > 0 || !response.setErrorReported()) {
            return;
        }
        ProblemType type = status == 404
                ? ProblemType.NOT_FOUND
                : status < 500 ? ProblemType.BAD_REQUEST : ProblemType.INTERNAL_SERVER_ERROR;
        String detail = type == ProblemType.INTERNAL_SERVER_ERROR
                ? Messages.INTERNAL
                : type == ProblemType.NOT_FOUND ? Messages.NO_PATH : Messages.VALIDATION;
        String body = "{\"type\":\"" + type.uri() + "\",\"title\":\"" + type.title() + "\",\"status\":" + type.status()
                + ",\"detail\":\"" + detail + "\",\"correlationId\":\"" + UUID.randomUUID() + "\"}";
        try {
            response.setStatus(type.status());
            response.setContentType(ProblemWriter.MEDIA_TYPE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getReporter().write(body);
            response.finishResponse();
        } catch (IOException | IllegalStateException e) {
            // the connection is gone; nothing more to answer
        }
    }
}
