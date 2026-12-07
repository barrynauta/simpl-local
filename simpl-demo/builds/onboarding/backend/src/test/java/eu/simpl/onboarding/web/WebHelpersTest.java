package eu.simpl.onboarding.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class WebHelpersTest {

    private static JsonBody body(String json) {
        return JsonBody.object(json.getBytes(StandardCharsets.UTF_8));
    }

    enum Color {
        RED,
        GREEN
    }

    @Test
    void jsonBodyReadsTypedFields() {
        UUID id = UUID.randomUUID();
        JsonBody b = body("{\"s\":\"text\",\"n\":5,\"b\":true,\"u\":\"" + id + "\",\"e\":\"RED\","
                + "\"o\":{\"x\":\"y\"},\"a\":[{\"k\":1},{\"k\":2}],\"d\":\"2025-01-02T03:04:05Z\","
                + "\"mail\":\"a@example.org\",\"nul\":null}");
        assertThat(b.requiredString("s", 1, 10)).isEqualTo("text");
        assertThat(b.integer("n", 0, 10)).contains(5L);
        assertThat(b.requiredBool("b")).isTrue();
        assertThat(b.requiredUuid("u")).isEqualTo(id);
        assertThat(b.requiredEnum("e", Color.class)).isEqualTo(Color.RED);
        assertThat(b.requiredObject("o").requiredString("x", 1, 5)).isEqualTo("y");
        assertThat(b.requiredArray("a", 5)).hasSize(2);
        assertThat(b.dateTime("d")).isPresent();
        assertThat(b.email("mail", 100)).contains("a@example.org");
        assertThat(b.pattern("s", 1, 10, Pattern.compile("^[a-z]+$"))).contains("text");
        assertThat(b.has("s")).isTrue();
        assertThat(b.present("nul")).isFalse();
        assertThat(b.string("missing", 0, 5)).isEmpty();
        assertThat(b.name("s")).contains("s");
        assertThat(body("{}").isEmptyObject()).isTrue();
    }

    @Test
    void jsonBodyRefusesBadInput() {
        assertThatThrownBy(() -> body("{\"s\":\"text\"}").only("t")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> body("[1]")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> body("{oops")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> JsonBody.object(new byte[0])).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> body("{\"s\":5}").requiredString("s", 1, 5)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> body("{\"s\":\"toolong\"}").requiredString("s", 1, 3))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> body("{\"n\":50}").integer("n", 0, 10)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> body("{\"b\":\"yes\"}").requiredBool("b")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> body("{\"u\":\"nope\"}").requiredUuid("u")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> body("{\"e\":\"BLUE\"}").requiredEnum("e", Color.class))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> body("{\"m\":\"not-mail\"}").email("m", 100)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> body("{\"a\":[1,2,3]}").requiredArray("a", 2)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> body("{}").requiredObject("o")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> JsonBody.parseDateTime("yesterday", "x")).isInstanceOf(ApiException.class);
        assertThat(JsonBody.array("[{\"a\":1}]".getBytes(StandardCharsets.UTF_8), 3))
                .hasSize(1);
        assertThatThrownBy(() -> JsonBody.array("{}".getBytes(StandardCharsets.UTF_8), 3))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void paramsPagingAndSorting() {
        Map<String, String> columns = Map.of("name", "name", "creationTimestamp", "created_at");
        Params.Page p = Params.page(null, null, null, columns, "name,ASC");
        assertThat(p.number()).isZero();
        assertThat(p.size()).isEqualTo(10);
        assertThat(p.orderBy()).contains("name").contains("id");
        assertThat(Params.page("2", "5", List.of("creationTimestamp,DESC"), columns, "name,ASC")
                        .offset())
                .isEqualTo(10);
        assertThat(Params.page("999999999999999999999", "5", List.of(""), columns, "name,ASC")
                        .number())
                .isPositive();
        assertThat(Params.orderBy(List.of("", " "), columns, "name,ASC")).contains("name");
        assertThatThrownBy(() -> Params.page("-1", null, null, columns, "name,ASC"))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Params.page("x", null, null, columns, "name,ASC"))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Params.page(null, "101", null, columns, "name,ASC"))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Params.orderBy(List.of("nope,ASC"), columns, "name,ASC"))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Params.orderBy(List.of("name,SIDEWAYS"), columns, "name,ASC"))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> Params.id("nope", "id")).isInstanceOf(ApiException.class);
    }

    @Test
    void guardFilterHelpers() {
        assertThat(RequestGuardFilter.isJson("application/json; charset=utf-8")).isTrue();
        assertThat(RequestGuardFilter.isJson("text/plain")).isFalse();
        assertThat(RequestGuardFilter.isJson("not a type")).isFalse();
        assertThat(RequestGuardFilter.isJson(null)).isFalse();

        MockHttpServletRequest r = new MockHttpServletRequest();
        assertThat(RequestGuardFilter.acceptable(r)).isTrue();
        r.addHeader("Accept", "application/*");
        assertThat(RequestGuardFilter.acceptable(r)).isTrue();
        MockHttpServletRequest html = new MockHttpServletRequest();
        html.addHeader("Accept", "text/html");
        assertThat(RequestGuardFilter.acceptable(html)).isFalse();
        MockHttpServletRequest junk = new MockHttpServletRequest();
        junk.addHeader("Accept", "///");
        assertThat(RequestGuardFilter.acceptable(junk)).isFalse();

        Map<String, String[]> q = RequestGuardFilter.GuardedRequest.parseQuery("a=1&a=2&=skip&b&c=%E2%82%AC&d=%zz");
        assertThat(q.get("a")).containsExactly("1", "2");
        assertThat(q).doesNotContainKey("");
        assertThat(q.get("b")).containsExactly("");
        assertThat(q.get("c")).containsExactly("€");
        assertThat(q.get("d")).containsExactly("%zz");
        assertThat(RequestGuardFilter.GuardedRequest.parseQuery(null)).isEmpty();
    }

    @Test
    void routeTableMatchesDecidedPaths() {
        assertThat(RouteTable.match("/v1/onboardingRequests")).isPresent();
        assertThat(RouteTable.match("/v1/onboardingRequests/" + UUID.randomUUID() + "/submit"))
                .isPresent();
        assertThat(RouteTable.match("/v1/mimeTypes/supported")).isPresent();
        assertThat(RouteTable.match("/v1/nothing")).isEmpty();
        var match = RouteTable.match("/v1/mimeTypes").orElseThrow();
        assertThat(match.forMethod("GET")).isPresent();
        assertThat(match.forMethod("PATCH")).isEmpty();
        assertThat(match.allowHeader()).contains("GET").contains("POST");
        assertThat(RouteTable.routes()).isNotEmpty();
    }

    @Test
    void traceContext() {
        assertThat(TraceContext.traceIdFrom("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"))
                .isEqualTo("4bf92f3577b34da6a3ce929d0e0e4736");
        assertThat(TraceContext.traceIdFrom("garbage")).hasSize(32).isNotEqualTo("garbage");
        assertThat(TraceContext.newTraceId()).hasSize(32);
        TraceContext.startNew();
        assertThat(TraceContext.current()).hasSize(32);
        assertThat(TraceContext.outgoingTraceparent()).startsWith("00-" + TraceContext.current());
    }
}
