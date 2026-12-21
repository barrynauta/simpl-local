package eu.simpl.contract.manager.it;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** Queries (D23, D25, D45, D46, D50) and contract clause documents (D49). */
class QueryDocumentTest extends IntegrationBase {

    @Test
    void listFiltersPagesAndHidesActionsFromReaders() {
        String[] p = providerActive();
        Resp all = writer("GET", "/usageContracts?size=100", null);
        assertThat(all.status()).isEqualTo(200);
        assertThat(all.json().get("size").asInt()).isEqualTo(100);
        Resp one = user("GET", "/usageContracts?contractNegotiationId=" + p[0], null, "CONTRACT_READ");
        assertThat(one.json().get("totalItems").asInt()).isEqualTo(1);
        JsonNode item = one.json().get("items").get(0);
        assertThat(item.has("availableActions") ? item.get("availableActions").size() : 0)
                .isZero();
        Resp w = writer("GET", "/usageContracts?contractNegotiationId=" + p[0], null);
        assertThat(w.json().get("items").get(0).get("availableActions").toString())
                .contains("SUSPEND");
        assertThat(writer(
                                "GET",
                                "/usageContracts?resourceName=WEATHER&lifecycleStatus=ACTIVE&processStatus=NONE&providerName=provider",
                                null)
                        .json()
                        .get("totalItems")
                        .asInt())
                .isGreaterThan(0);
        assertThat(writer("GET", "/usageContracts?lifecycleStatus=BROKEN", null).status())
                .isEqualTo(400);
        assertThat(writer("GET", "/usageContracts?size=101", null).status()).isEqualTo(400);
        assertThat(writer("GET", "/usageContracts?page=-1", null).status()).isEqualTo(400);
        assertThat(writer("GET", "/usageContracts?page=x", null).status()).isEqualTo(400);
        assertThat(writer("GET", "/usageContracts?contractNegotiationId=a.b", null)
                        .status())
                .isEqualTo(400);
        assertThat(writer("GET", "/usageContracts?bogus=1", null).status()).isEqualTo(400);
        assertThat(user("GET", "/usageContracts", null).status()).isEqualTo(403);
        // D26: the wrong kind of credential is a missing credential.
        assertThat(send("GET", "/contract/v1/usageContracts", null, "X-Api-Key", KEY)
                        .status())
                .isEqualTo(401);
        assertThat(user("GET", "/reporting/contractStatistics", null, "CONTRACT_WRITE")
                        .status())
                .isEqualTo(401);
        assertThat(send("GET", "/contract/v1/usageContracts", null).status()).isEqualTo(401);
        assertThat(send(
                                "GET",
                                "/contract/v1/usageContracts",
                                null,
                                "Authorization",
                                "Bearer " + eu.simpl.contract.common.testing.Jwts.expired("u", "CONTRACT_READ"))
                        .status())
                .isEqualTo(401);
    }

    @Test
    void detailsCarryTheLiveConsentAndDegradeWithoutIt() {
        String[] p = providerActive();
        STUB.on("GET", "/consent/consentAssertions", 200, "[{\"consentAssertionId\":\"ca-1\",\"status\":\"GRANTED\"}]");
        JsonNode d = details(p[0]);
        assertThat(d.get("consentAssertion").get("consentAssertionId").asString())
                .isEqualTo("ca-1");
        assertThat(d.get("consentAssertion").get("manageUrl").asString())
                .isEqualTo("http://consent-ui.test/consentAssertions/ca-1");
        STUB.on("GET", "/consent/consentAssertions", 200, "{\"items\":[{\"consentAssertionId\":\"ca-2\"}]}");
        assertThat(details(p[0])
                        .get("consentAssertion")
                        .get("consentAssertionId")
                        .asString())
                .isEqualTo("ca-2");
        STUB.on("GET", "/consent/consentAssertions", 503, "{}");
        Resp r = writer("GET", "/usageContracts/" + p[0], null);
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.json().has("consentAssertion")).isFalse();
        STUB.on("GET", "/consent/consentAssertions", 404, "{}");
        assertThat(details(p[0]).has("consentAssertion")).isFalse();
    }

    @Test
    void statistics() {
        providerActive();
        Resp r = send("GET", "/contract/v1/reporting/contractStatistics", null, "X-Api-Key", MON_KEY);
        assertThat(r.status()).isEqualTo(200);
        assertThat(r.json().get("usageContractsByStatus").toString()).contains("FINALIZED");
        assertThat(send("GET", "/contract/v1/reporting/contractStatistics", null, "X-Api-Key", PLAIN_KEY)
                        .status())
                .isEqualTo(403);
        assertThat(send("GET", "/contract/v1/reporting/contractStatistics", null, "X-Api-Key", "nope")
                        .status())
                .isEqualTo(401);
        assertThat(send("GET", "/contract/v1/reporting/contractStatistics?x=1", null, "X-Api-Key", MON_KEY)
                        .status())
                .isEqualTo(400);
    }

    @Test
    void publicEndpointsAndMetrics() {
        assertThat(send("GET", "/contract/v1/openapi.yaml", null).body()).contains("openapi:");
        assertThat(send("GET", "/contract/v1/asyncapi.yaml", null).body()).contains("asyncapi");
        Resp m = send("GET", "/actuator/prometheus", null);
        assertThat(m.body()).contains("contract_validation_results", "contract_establishment_timeouts");
        assertThat(send("GET", "/health", null).body()).contains("UP");
        assertThat(send("GET", "/health/liveness", null).status()).isEqualTo(200);
        assertThat(send("DELETE", "/contract/v1/usageContracts", null, "X-Api-Key", KEY)
                        .status())
                .isEqualTo(405);
        assertThat(send("GET", "/contract/v1/nothing", null).status()).isEqualTo(401);
        assertThat(send("GET", "/contract/v1/nothing", null, "X-Api-Key", KEY).status())
                .isEqualTo(404);
        Resp corr = send("GET", "/health", null, "X-Correlation-Id", "abc-123");
        assertThat(corr.raw().headers().firstValue("X-Correlation-Id").orElseThrow())
                .isEqualTo("abc-123");
    }

    @Test
    void uploadsDocuments() throws Exception {
        byte[] pdf = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);
        HttpResponse<String> ok = upload("clause.pdf", "application/pdf", pdf);
        assertThat(ok.statusCode()).as(ok.body()).isEqualTo(201);
        JsonNode d = M.readTree(ok.body());
        assertThat(d.get("hash").asString()).hasSize(64);
        assertThat(d.get("documentReference").asString()).contains("/contractClauseDocuments/");
        assertThat(jdbc.sql("SELECT count(*) FROM contract_clause_document")
                        .query(Long.class)
                        .single())
                .isPositive();

        assertThat(upload(
                                "clause.docx",
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                docx())
                        .statusCode())
                .isEqualTo(201);
        assertThat(upload("clause.pdf", "application/pdf", "hello".getBytes()).statusCode())
                .isEqualTo(415);
        assertThat(upload("clause.txt", "text/plain", "hello".getBytes()).statusCode())
                .isEqualTo(201);
        assertThat(upload("clause.png", "image/png", "hello".getBytes()).statusCode())
                .isEqualTo(415);
        assertThat(upload("clause.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", pdf)
                        .statusCode())
                .isEqualTo(415);
        assertThat(upload("clause.pdf", "application/pdf", new byte[0]).statusCode())
                .isEqualTo(400);
        assertThat(upload("a/../b.pdf", "application/pdf", pdf).statusCode()).isIn(201, 400);
        byte[] big = new byte[10 * 1024 * 1024 + 10];
        System.arraycopy(pdf, 0, big, 0, pdf.length);
        assertThat(upload("big.pdf", "application/pdf", big).statusCode()).isEqualTo(413);
    }

    private HttpResponse<String> upload(String name, String type, byte[] content) throws Exception {
        String boundary = "it" + id().replace("-", "");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"file\"; filename=\"" + name
                        + "\"\r\nContent-Type: " + type + "\r\n\r\n")
                .getBytes(StandardCharsets.UTF_8));
        out.write(content);
        out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        HttpRequest rq = HttpRequest.newBuilder(
                        URI.create("http://localhost:" + port + "/contract/v1/contractClauseDocuments"))
                .header("Authorization", "Bearer " + eu.simpl.contract.common.testing.Jwts.token("u", "CONTRACT_WRITE"))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()))
                .build();
        return HTTP.send(rq, HttpResponse.BodyHandlers.ofString());
    }

    private static byte[] docx() throws Exception {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(b)) {
            z.putNextEntry(new ZipEntry("[Content_Types].xml"));
            z.write(
                    "<?xml version=\"1.0\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"><Override PartName=\"/word/document.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>"
                            .getBytes());
            z.closeEntry();
            z.putNextEntry(new ZipEntry("word/document.xml"));
            z.write("<w:document xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\"/>"
                    .getBytes());
            z.closeEntry();
        }
        return b.toByteArray();
    }
}
