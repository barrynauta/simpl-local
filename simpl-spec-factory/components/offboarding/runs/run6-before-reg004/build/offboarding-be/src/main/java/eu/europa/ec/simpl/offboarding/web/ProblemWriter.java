package eu.europa.ec.simpl.offboarding.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Writes a problem answer from a filter or a handler outside Spring MVC. */
@Component
public class ProblemWriter {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final CallLog callLog;

    public ProblemWriter(CallLog callLog) {
        this.callLog = callLog;
    }

    public void write(HttpServletRequest req, HttpServletResponse res, ProblemType type, String detail, String allow)
            throws IOException {
        if (res.isCommitted()) {
            return;
        }
        res.resetBuffer();
        res.setStatus(type.status());
        res.setContentType("application/problem+json");
        if (allow != null) {
            res.setHeader("Allow", allow);
        }
        res.getOutputStream().write(JSON.writeValueAsBytes(Problem.of(type, detail)));
        res.flushBuffer();
        callLog.call(req, type.status(), type.code());
    }
}
