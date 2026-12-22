package eu.europa.ec.simpl.domebridge.adapter.in.rest;

import java.io.IOException;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ErrorReportValve;
import org.apache.coyote.ActionCode;

/** Answers requests that Tomcat itself refuses, before any filter runs, with a problem body instead of a page. */
class ProblemErrorValve extends ErrorReportValve {

    private static final int CLIENT_ERROR = 400;
    private static final int SERVER_ERROR = 500;

    @Override
    protected void report(Request request, Response response, Throwable throwable) {
        int status = response.getStatus();
        if (status < CLIENT_ERROR || response.getContentWritten() > 0 || !response.setErrorReported()) {
            return;
        }
        boolean clientError = status < SERVER_ERROR;
        String name = clientError ? "badRequest" : "internalError";
        String title = clientError ? "Malformed request" : "Internal error";
        response.getCoyoteResponse().action(ActionCode.IS_IO_ALLOWED, null);
        try {
            response.setContentType("application/problem+json");
            response.setCharacterEncoding("UTF-8");
            response.getReporter()
                    .write("{\"type\":\"urn:problem-type:simpl:domeBridge:" + name + "\",\"title\":\"" + title
                            + "\",\"status\":" + status + "}");
            response.finishResponse();
        } catch (IOException e) {
            container.getLogger().debug("The error answer could not be written", e);
        }
    }
}
