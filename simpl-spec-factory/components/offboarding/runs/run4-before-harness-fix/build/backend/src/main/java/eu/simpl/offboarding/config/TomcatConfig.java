package eu.simpl.offboarding.config;

import eu.simpl.offboarding.web.ProblemType;
import eu.simpl.offboarding.web.Problems;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.apache.catalina.Host;
import org.apache.catalina.connector.Request;
import org.apache.catalina.connector.Response;
import org.apache.catalina.valves.ErrorReportValve;
import org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import eu.simpl.offboarding.observability.Json;

/**
 * Container-level answers (a malformed URI, an encoded slash) also use the problem form, and an encoded slash
 * reaches the application, which answers 400 invalidInput instead of the container's HTML page.
 */
@Configuration
public class TomcatConfig {

    @Bean
    WebServerFactoryCustomizer<TomcatServletWebServerFactory> problemErrorPages() {
        return factory -> {
            factory.addConnectorCustomizers(connector -> {
                connector.setEncodedSolidusHandling("passthrough");
                connector.setAllowTrace(false);
            });
            factory.addContextCustomizers(context -> {
                if (context.getParent() instanceof org.apache.catalina.core.StandardHost host) {
                    host.setErrorReportValveClass(ProblemErrorReportValve.class.getName());
                }
            });
        };
    }

    /** Writes a problem body for errors the container answers itself. */
    public static class ProblemErrorReportValve extends ErrorReportValve {
        @Override
        protected void report(Request request, Response response, Throwable throwable) {
            int status = response.getStatus();
            if (status < 400 || response.getContentWritten() > 0 || !response.setErrorReported()) {
                return;
            }
            try {
                ProblemType type = ProblemType.forStatus(status);
                byte[] bytes = Json.write(Problems.body(type, status >= 500 ? "An unexpected error occurred" : "The request is not valid"))
                        .getBytes(StandardCharsets.UTF_8);
                response.setContentType(Problems.MEDIA_TYPE);
                response.setCharacterEncoding("UTF-8");
                response.getOutputStream().write(bytes);
                response.finishResponse();
            } catch (IOException | IllegalStateException e) {
                // nothing more can be written
            }
        }
    }

    static Class<?> hostType() {
        return Host.class;
    }
}
