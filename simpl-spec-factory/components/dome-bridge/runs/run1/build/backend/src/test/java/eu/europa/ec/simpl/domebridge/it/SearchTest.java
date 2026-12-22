package eu.europa.ec.simpl.domebridge.it;

import static org.assertj.core.api.Assertions.assertThat;

import com.github.tomakehurst.wiremock.verification.LoggedRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SearchTest extends BridgeTest {

    private static final String TRANSLATION = "{\"text\":\"translation\"}";
    private static final String ERROR = "\"status\":500,\"reason\":\"internal-detail\"";

    @BeforeEach
    void discovery() {
        enableDiscovery();
    }

    @Test
    @DisplayName("D23, D40: the body of a search is required, although each of its fields is optional")
    void searchWithoutBody() {
        call("qma1", "POST", "/searches", null).names("body");
        call("qma1", "POST", "/searches", "{}").is(200);
    }

    @Test
    @DisplayName(
            "DOME-6/AC1, AC2: a match with its origin, link and contacts; one query on the quick-search attributes")
    void match() {
        Answer answer = search(TRANSLATION).is(200);

        assertThat(answer.text("total")).isEqualTo("1");
        assertThat(answer.text("offerings.0.id")).isEqualTo("po-001");
        assertThat(answer.text("offerings.0.name")).isEqualTo("Translation AI");
        assertThat(answer.text("offerings.0.origin")).isEqualTo("DOME");
        assertThat(answer.text("offerings.0.description")).isNotBlank();
        assertThat(answer.text("offerings.0.href")).isEqualTo(DOME.baseUrl() + OFFERINGS + "/po-001");
        assertThat(answer.text("offerings.0.providerContacts.0.email")).isEqualTo("support@translation-ai.example");
        LoggedRequest query = domeRequests("GET", OFFERINGS).getFirst();
        assertThat(query.queryParameter("q").firstValue()).isEqualTo("translation");
        assertThat(query.queryParameter("qFields").firstValue())
                .isEqualTo("name,description,category.name,productSpecification.name");
        assertThat(query.getHeader("Authorization")).isNull();
        assertThat(domeCalls("GET", OFFERINGS)).isEqualTo(1);
    }

    @Test
    @DisplayName("DOME-6/AC3: nothing is kept between searches")
    void removedInDome() {
        search(TRANSLATION).is(200);
        fault("search", 1, "\"body\":\"[]\"");
        assertThat(search(TRANSLATION).is(200).body().path("offerings")).isEmpty();
    }

    @Test
    @DisplayName("DOME-6/AC4: DOME silent twice gives 503 within the bound")
    void silent() {
        fault("search", 2, "\"delayMs\":700");
        search(TRANSLATION).isProblem(503, "domeUnavailable");
        await(() -> domeCalls("GET", OFFERINGS) == 2, () -> domeCalls("GET", OFFERINGS));
        assertThat(search(TRANSLATION).is(200).text("total")).isEqualTo("1");
    }

    @Test
    @DisplayName("DOME-6/AC5: a DOME error gives 502 without detail; the log has the status and the correlation id")
    void domeError() {
        fault("search", 2, ERROR);
        Answer answer = call(
                        "qma1",
                        "POST",
                        "/searches",
                        TRANSLATION,
                        "traceparent",
                        "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01")
                .isProblem(502, "domeError");

        assertThat(answer.http().body()).doesNotContain("internal-detail");
        assertThat(answer.text("correlationId")).isEqualTo("0af7651916cd43dd8448eb211c80319c");
        assertThat(LOGS).anySatisfy(event -> {
            assertThat(event.getFormattedMessage()).contains("DOME answered 500");
            assertThat(event.getMDCPropertyMap()).containsEntry("correlationId", "0af7651916cd43dd8448eb211c80319c");
        });
        assertThat(domeRequests("GET", OFFERINGS).getFirst().getHeader("traceparent"))
                .startsWith("00-0af7651916cd43dd8448eb211c80319c-");
    }

    @ParameterizedTest
    @CsvSource({"400,1", "404,1", "408,2", "429,2", "503,2"})
    @DisplayName("D9: only technical errors are tried once more; an HTTP error of DOME gives 502")
    void retried(int status, int calls) {
        fault("search", 2, "\"status\":" + status);
        search(TRANSLATION).isProblem(502, "domeError");
        assertThat(domeCalls("GET", OFFERINGS)).isEqualTo(calls);
    }

    @Test
    @DisplayName("DOME-6/AC6, AC16, AC17, AC18: the circuit opens after 5 failures in a row and closes again")
    void circuit() {
        fault("search", 4, ERROR);
        search(TRANSLATION).isProblem(502, "domeError");
        search(TRANSLATION).isProblem(502, "domeError");
        search(TRANSLATION).is(200);
        fault("search", 4, ERROR);
        search(TRANSLATION).isProblem(502, "domeError");
        search(TRANSLATION).isProblem(502, "domeError");
        search(TRANSLATION).is(200);
        fault("search", 5, ERROR);
        search(TRANSLATION).isProblem(502, "domeError");
        search(TRANSLATION).isProblem(502, "domeError");
        search(TRANSLATION).isProblem(503, "domeUnavailable");
        int before = domeCalls("GET", OFFERINGS);

        Answer refused = search(TRANSLATION).isProblem(503, "domeUnavailable");
        assertThat(domeCalls("GET", OFFERINGS)).isEqualTo(before);
        assertThat(refused.http().headers().firstValueAsLong("Retry-After").orElseThrow())
                .isBetween(1L, 2L);
        await(() -> search(TRANSLATION).status() == 200, () -> "the circuit stays open");
    }

    @Test
    @DisplayName("DOME-6/AC7, DOME-5/AC2: without discovery no call reaches DOME")
    void notEnabled() {
        fm("DELETE", "/discoveryConfiguration", null, "\"1\"").is(204);
        search(TRANSLATION).isProblem(409, "discoveryNotEnabled");
        assertThat(domeCalls("GET", OFFERINGS)).isZero();
    }

    @Test
    @DisplayName("DOME-6/AC8, AC11: only the Query Mapper Adapter searches")
    void callers() {
        call("fm1", "POST", "/searches", TRANSLATION).isProblem(403, "forbidden");
        call(null, "POST", "/searches", TRANSLATION).isProblem(401, "unauthorized");
        assertThat(domeCalls("GET", OFFERINGS)).isZero();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            {"size":101}                 | size
            {"size":0}                   | size
            {"size":1.5}                 | size
            {"size":"20"}                | size
            {"size":1e400}               | size
            {"page":-1}                  | page
            {"page":200,"size":100}      | page
            {"page":2147483648}          | page
            {"text":7}                   | text
            {"text":null}                | text
            {"text":"a\\u0000b"}         | text
            {"filters":[]}               | filters
            {"filters":{"name":1}}       | filters.name
            """)
    @DisplayName("DOME-6/AC9, AC22, AC24, D27: values outside the limits are named")
    void limits(String body, String field) {
        search(body).names(field);
    }

    @Test
    @DisplayName("DOME-6/AC23, AC25, D27: the limits themselves")
    void atTheLimits() {
        search("{\"text\":\"translation\",\"size\":100}").is(200);
        search("{\"text\":\"translation\",\"size\":1.0,\"page\":0}").is(200);
        search("{\"page\":100,\"size\":100}").is(200);
        search("{\"text\":\"" + "a".repeat(500) + "\"}").is(200);
        search("{\"text\":\"" + "a".repeat(501) + "\"}").names("text");
        String filters =
                repeat(21, i -> "\"f" + i + "\":\"x\"").replace('[', '{').replace(']', '}');
        search("{\"filters\":" + filters + "}").names("filters");
    }

    @Test
    @DisplayName("DOME-6/AC10, AC12: filters of the search schema are used, others are dropped and named")
    void filters() {
        Answer unknown = search("{\"text\":\"translation\",\"filters\":{\"colour\":\"red\"}}")
                .is(200);
        assertThat(unknown.text("offerings.0.name")).isEqualTo("Translation AI");
        assertThat(unknown.text("unsupportedCriteria.0")).isEqualTo("colour");
        assertThat(domeRequests("GET", OFFERINGS).getFirst().getUrl()).doesNotContain("colour");

        Answer category = search("{\"filters\":{\"category\":\"AI\"}}").is(200);
        assertThat(category.body()
                        .path("offerings")
                        .valueStream()
                        .map(o -> o.path("name").stringValue()))
                .contains("Translation AI")
                .doesNotContain("Weather Feed");
        assertThat(category.body().path("unsupportedCriteria")).isEmpty();
    }

    @Test
    @DisplayName("DOME-6/AC13, AC14, AC15, AC26: the search scope follows the configuration")
    void scope() {
        assertThat(call("qma1", "GET", "/searchScope", null).is(200).text("discoveryEnabled"))
                .isEqualTo("true");
        fm("DELETE", "/discoveryConfiguration", null, "\"1\"").is(204);
        assertThat(call("qma1", "GET", "/searchScope", null).is(200).text("discoveryEnabled"))
                .isEqualTo("false");
        call("fm1", "GET", "/searchScope", null).isProblem(403, "forbidden");
        call(null, "GET", "/searchScope", null).isProblem(401, "unauthorized");
    }

    @Test
    @DisplayName("DOME-6/AC19, AC20: pages")
    void pages() {
        seedDome(repeat(24, i -> "{\"id\":\"p" + i + "\",\"name\":\"translation " + i + "\"}"));
        Answer first =
                search("{\"text\":\"translation\",\"page\":0,\"size\":20}").is(200);
        assertThat(first.body().path("offerings")).hasSize(20);
        assertThat(first.text("total")).isEqualTo("25");
        Answer second =
                search("{\"text\":\"translation\",\"page\":1,\"size\":20}").is(200);
        assertThat(second.body().path("offerings")).hasSize(5);
        assertThat(second.text("page")).isEqualTo("1");
    }

    @Test
    @DisplayName("D10: items without id or name are left out; an unreadable or too large answer gives 502")
    void untrustedAnswers() {
        fault(
                "search",
                1,
                "\"body\":\"[{\\\"id\\\":\\\"a\\\"},{\\\"name\\\":\\\"b\\\"},7,{\\\"id\\\":\\\"c\\\",\\\"name\\\":\\\"d\\\"}]\"");
        assertThat(search("{}").is(200).body().path("offerings")).hasSize(1);
        fault("search", 1, "\"body\":\"<html>\"");
        search("{}").isProblem(502, "domeError");
        fault("search", 1, "\"body\":\"{}\"");
        search("{}").isProblem(502, "domeError");
        fault("search", 1, "\"body\":\"[" + " ".repeat(5 * 1024 * 1024) + "]\"");
        search("{}").isProblem(502, "domeError");
    }
}
