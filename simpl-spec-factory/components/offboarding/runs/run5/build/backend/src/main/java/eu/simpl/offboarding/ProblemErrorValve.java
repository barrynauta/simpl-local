package eu.simpl.offboarding;

import eu.simpl.offboarding.web.ProblemType;
import eu.simpl.offboarding.web.Problems;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ErrorReportValve;

/** Errors raised by Tomcat itself (before the API gate) are answered in the problem format, without a stack. */
public class ProblemErrorValve extends ErrorReportValve {
  @Override
  protected void report(Request request, Response response, Throwable t) {
    int status = response.getStatus();
    if (status < 400 || response.getContentWritten() > 0) {
      return;
    }
    ProblemType type = switch (status) {
      case 400 -> ProblemType.INVALID_INPUT;
      case 401 -> ProblemType.AUTHENTICATION_REQUIRED;
      case 403 -> ProblemType.ACCESS_DENIED;
      case 404 -> ProblemType.RESOURCE_NOT_FOUND;
      case 405 -> ProblemType.METHOD_NOT_ALLOWED;
      case 406 -> ProblemType.NOT_ACCEPTABLE;
      case 413 -> ProblemType.PAYLOAD_TOO_LARGE;
      case 415 -> ProblemType.UNSUPPORTED_MEDIA_TYPE;
      case 503 -> ProblemType.DEPENDENCY_UNAVAILABLE;
      default -> status < 500 ? ProblemType.INVALID_INPUT : ProblemType.INTERNAL_ERROR;
    };
    try {
      byte[] b = Problems.body(type, type.title).getBytes(StandardCharsets.UTF_8);
      response.setContentType(Problems.MEDIA_TYPE);
      response.setContentLength(b.length);
      response.getOutputStream().write(b);
      response.finishResponse();
    } catch (IOException | IllegalStateException e) {
      // nothing more to do
    }
  }
}
