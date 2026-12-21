package eu.simpl.contract.common.it;

import eu.simpl.contract.common.config.ServiceRoutes;
import eu.simpl.contract.common.security.ApiKeyRegistry;
import eu.simpl.contract.common.security.Caller;
import eu.simpl.contract.common.security.TokenAuthenticator;
import eu.simpl.contract.common.web.ApiException;
import eu.simpl.contract.common.web.Route;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.databind.JsonNode;

/** A minimal service that uses the shared filters, gate and exception handler of the common module. */
@SpringBootApplication(scanBasePackages = "eu.simpl.contract.common")
public class CommonTestApp {

    static final String BASE = "/svc/v1";

    @Bean
    ServiceRoutes serviceRoutes() {
        return new ServiceRoutes() {
            @Override
            public String basePath() {
                return BASE;
            }

            @Override
            public List<Route> routes() {
                return List.of(
                        Route.key("POST", BASE + "/echo", "echo", Set.of("CONNECTOR"), Route.BodyKind.JSON),
                        Route.key("GET", BASE + "/things/{id}", "thing", Set.of("CONNECTOR"), Route.BodyKind.NONE),
                        Route.key("GET", BASE + "/things/special", "special", Set.of("CONNECTOR"), Route.BodyKind.NONE),
                        Route.user("GET", BASE + "/read", "read", Route.Access.USER_READ, Route.BodyKind.NONE),
                        Route.user("POST", BASE + "/write", "write", Route.Access.USER_WRITE, Route.BodyKind.JSON),
                        Route.key("POST", BASE + "/upload", "upload", Set.of("CONNECTOR"), Route.BodyKind.MULTIPART)
                                .withMaxBody(1024 * 1024),
                        Route.key("GET", BASE + "/boom/{kind}", "boom", Set.of("CONNECTOR"), Route.BodyKind.NONE),
                        Route.key("GET", BASE + "/text", "text", Set.of("CONNECTOR"), Route.BodyKind.NONE)
                                .withProduces(List.of(MediaType.TEXT_PLAIN)),
                        Route.key("GET", BASE + "/query", "query", Set.of("CONNECTOR"), Route.BodyKind.NONE));
            }
        };
    }

    @Bean
    ApiKeyRegistry apiKeyRegistry() {
        return new ApiKeyRegistry(Map.of("CONNECTOR", "key-connector", "PLAIN", "key-plain"));
    }

    @Bean
    TokenAuthenticator tokenAuthenticator() {
        return token -> switch (token) {
            case "writer" -> Optional.of(Caller.user(Set.of(Caller.CONTRACT_WRITE)));
            case "reader" -> Optional.of(Caller.user(Set.of(Caller.CONTRACT_READ)));
            case "norole" -> Optional.of(Caller.user(Set.of()));
            default -> Optional.empty();
        };
    }

    @RestController
    static class TestController {

        @PostMapping(BASE + "/echo")
        JsonNode echo(@RequestBody JsonNode body) {
            return body;
        }

        @GetMapping(BASE + "/things/{id}")
        Map<String, String> thing(@PathVariable String id) {
            if (id.equals("missing")) {
                throw ApiException.notFound("No thing");
            }
            return Map.of("id", id);
        }

        @GetMapping(BASE + "/things/special")
        Map<String, String> special() {
            return Map.of("id", "special");
        }

        @GetMapping(BASE + "/read")
        Map<String, String> read() {
            return Map.of("ok", "read");
        }

        @PostMapping(BASE + "/write")
        Map<String, String> write(@RequestBody JsonNode body) {
            return Map.of("ok", "write");
        }

        @PostMapping(BASE + "/upload")
        Map<String, Long> upload(@RequestPart("file") MultipartFile file) {
            return Map.of("size", file.getSize());
        }

        @GetMapping(BASE + "/text")
        String text() {
            return "plain";
        }

        @GetMapping(BASE + "/query")
        Map<String, Integer> query(@RequestParam int n) {
            return Map.of("n", n);
        }

        @GetMapping(BASE + "/boom/{kind}")
        Object boom(@PathVariable String kind) {
            switch (kind) {
                case "store" -> throw new DataAccessResourceFailureException("connection refused to db-host:5432");
                case "conflict" -> throw ApiException.conflict("state");
                case "forbidden" -> throw ApiException.forbidden();
                case "server" -> throw ApiException.serverError("Neighbour unavailable");
                default -> throw new IllegalStateException("secret internal detail");
            }
        }
    }
}
