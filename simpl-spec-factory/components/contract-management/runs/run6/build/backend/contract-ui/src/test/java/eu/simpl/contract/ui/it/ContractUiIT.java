package eu.simpl.contract.ui.it;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.simpl.contract.common.FakeNeighbours;
import eu.simpl.contract.common.TextRules;
import eu.simpl.contract.ui.domain.OfferStatus;
import eu.simpl.contract.ui.persistence.ContractOfferRepository;
import eu.simpl.contract.ui.service.OfferTimeoutJob;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** The Contract UI backend end to end with a real PostgreSQL and a fake Contract Manager (D3, D14, D15, D56). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContractUiIT {

    static final String API = "/contract-ui/v1";
    static final String KEY = "k-manager";
    static final String HR = "<p>Terms</p>";
    static final String HASH = TextRules.sha256Hex(HR);
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");
    static final FakeNeighbours FAKE;

    static {
        POSTGRES.start();
        try {
            FAKE = new FakeNeighbours();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
        r.add("ui.contract-manager-url", () -> FAKE.url("contract-manager"));
        r.add("ui.contract-manager-api-key", () -> "k-cm");
        r.add("ui.api-key", () -> KEY);
        r.add("ui.offer-timeout", () -> "PT1H");
        r.add("ui.offer-timeout-cron", () -> "-");
        r.add("ui.read-timeout", () -> "PT1S");
        r.add("ui.circuit-open", () -> "PT0.1S");
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    ContractOfferRepository repository;

    @Autowired
    OfferTimeoutJob job;

    @Autowired
    JdbcTemplate jdbc;

    @BeforeEach
    void reset() {
        FAKE.reset();
    }

    static RequestPostProcessor writer() {
        return jwt().authorities(
                        new SimpleGrantedAuthority("ROLE_CONTRACT_READ"),
                        new SimpleGrantedAuthority("ROLE_CONTRACT_WRITE"));
    }

    static RequestPostProcessor reader() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_CONTRACT_READ"));
    }

    static RequestPostProcessor key(String key) {
        return request -> {
            request.addHeader("X-Api-Key", key);
            return request;
        };
    }

    ResultActions call(MockHttpServletRequestBuilder b, RequestPostProcessor auth, String json) throws Exception {
        if (json != null) {
            b = b.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(b.with(auth));
    }

    String offer() throws Exception {
        String n = "n-" + UUID.randomUUID();
        call(post(API + "/contractOffers/" + n), key(KEY), body(HR, HASH))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.offerUrl").value("http://frontend.test/contractOffers/" + n));
        return n;
    }

    static String body(String hr, String hash) {
        return "{\"humanReadable\":\"" + hr + "\",\"hash\":\"" + hash + "\",\"status\":\"CREATED\"}";
    }

    @Test
    void createListAndRead() throws Exception {
        String n = offer();
        call(post(API + "/contractOffers/" + n), key(KEY), body(HR, HASH)).andExpect(status().isConflict());
        call(get(API + "/contractOffers/" + n), reader(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andExpect(jsonPath("$.humanReadable").value(HR));
        call(get(API + "/contractOffers?page=0&size=1"), reader(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.size").value(1));
        call(get(API + "/contractOffers?size=0"), reader(), null).andExpect(status().isBadRequest());
        call(get(API + "/contractOffers?other=1"), reader(), null).andExpect(status().isBadRequest());
        call(get(API + "/contractOffers/" + n + "?x=1"), reader(), null).andExpect(status().isBadRequest());
        call(get(API + "/contractOffers/unknown-1"), reader(), null).andExpect(status().isNotFound());
        call(get(API + "/contractOffers"), jwt(), null).andExpect(status().isForbidden());
        mvc.perform(get(API + "/contractOffers")).andExpect(status().isUnauthorized());
    }

    @Test
    void createValidatesInput() throws Exception {
        String n = "n-" + UUID.randomUUID();
        call(post(API + "/contractOffers/" + n), key(KEY), body(HR, "0".repeat(64)))
                .andExpect(status().isBadRequest());
        call(
                        post(API + "/contractOffers/" + n),
                        key(KEY),
                        body("<script>x</script>", TextRules.sha256Hex("<script>x</script>")))
                .andExpect(status().isBadRequest());
        call(post(API + "/contractOffers/" + n), key(KEY), body(HR, HASH).replace("CREATED", "ACCEPTED"))
                .andExpect(status().isBadRequest());
        call(post(API + "/contractOffers/" + n), key(KEY), "{\"humanReadable\":\"x\",\"extra\":1}")
                .andExpect(status().isBadRequest());
        call(post(API + "/contractOffers/bad%20id"), key(KEY), body(HR, HASH)).andExpect(status().isBadRequest());
        call(post(API + "/contractOffers/" + n), key("wrong"), body(HR, HASH)).andExpect(status().isUnauthorized());
        call(post(API + "/contractOffers/" + n), writer(), body(HR, HASH)).andExpect(status().isUnauthorized());
        assertThat(repository.find(n)).isEmpty();
    }

    @Test
    void decisionsGoToTheContractManagerFirst() throws Exception {
        String n = offer();
        call(patch(API + "/contractOffers/" + n + "/ACCEPTED"), writer(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));
        assertThat(FAKE.calls("contract-manager", "/contractOffers/" + n + "/accept"))
                .hasSize(1);
        assertThat(FAKE.calls("contract-manager").get(0).header("X-Api-Key")).isEqualTo("k-cm");
        assertThat(FAKE.calls("contract-manager").get(0).header("traceparent")).isNotBlank();
        assertThat(repository.find(n).orElseThrow().status()).isEqualTo(OfferStatus.ACCEPTED);
        call(patch(API + "/contractOffers/" + n + "/REJECTED"), writer(), null).andExpect(status().isConflict());

        String r = offer();
        call(patch(API + "/contractOffers/" + r + "/REJECTED"), writer(), null)
                .andExpect(jsonPath("$.status").value("REJECTED"));
        assertThat(FAKE.calls("contract-manager", "/contractOffers/" + r + "/reject"))
                .hasSize(1);
        call(patch(API + "/contractOffers/" + r + "/TERMINATED"), writer(), null)
                .andExpect(status().isBadRequest());
        call(patch(API + "/contractOffers/" + r + "/ACCEPTED"), reader(), null).andExpect(status().isForbidden());
        call(patch(API + "/contractOffers/unknown-1/ACCEPTED"), writer(), null).andExpect(status().isNotFound());
    }

    @Test
    void managerAnswersAreMapped() throws Exception {
        for (int[] pair : new int[][] {{404, 404}, {409, 409}, {500, 500}, {503, 500}}) {
            String n = offer();
            FAKE.status("contract-manager", pair[0]);
            call(patch(API + "/contractOffers/" + n + "/ACCEPTED"), writer(), null)
                    .andExpect(status().is(pair[1]));
            assertThat(repository.find(n).orElseThrow().status()).isEqualTo(OfferStatus.CREATED);
            FAKE.status("contract-manager", 0);
            Thread.sleep(150);
        }
        String slow = offer();
        FAKE.delay("contract-manager", 1500);
        call(patch(API + "/contractOffers/" + slow + "/REJECTED"), writer(), null)
                .andExpect(status().isInternalServerError());
    }

    @Test
    void timeoutJobTerminatesEveryExpiredOfferAndSkipsFailures() throws Exception {
        List<String> expired = new ArrayList<>();
        for (int i = 0; i < 210; i++) {
            expired.add(offer());
        }
        String fresh = offer();
        String accepted = offer();
        call(patch(API + "/contractOffers/" + accepted + "/ACCEPTED"), writer(), null)
                .andExpect(status().isOk());
        jdbc.update(
                "UPDATE contract_offer SET created_date = now() - interval '2 hours' WHERE contract_negotiation_id"
                        + " <> ?",
                fresh);
        String failing = expired.get(3);
        FAKE.override(
                "contract-manager", c -> c.path().contains(failing) ? new FakeNeighbours.Answer(500, "{}") : null);
        int done = job.runOnce();
        assertThat(done).isGreaterThanOrEqualTo(209);
        for (String n : expired) {
            assertThat(repository.find(n).orElseThrow().status())
                    .isEqualTo(n.equals(failing) ? OfferStatus.CREATED : OfferStatus.TERMINATED);
        }
        assertThat(repository.find(fresh).orElseThrow().status()).isEqualTo(OfferStatus.CREATED);
        assertThat(repository.find(accepted).orElseThrow().status()).isEqualTo(OfferStatus.ACCEPTED);
        FAKE.reset();
        Thread.sleep(150);
        job.run();
        assertThat(repository.find(failing).orElseThrow().status()).isEqualTo(OfferStatus.TERMINATED);
    }

    @Test
    void publicEndpointsAndErrors() throws Exception {
        mvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mvc.perform(get(API + "/health")).andExpect(status().isOk());
        mvc.perform(get(API + "/openapi.yaml")).andExpect(status().isOk());
        mvc.perform(get("/actuator/prometheus")).andExpect(status().isOk());
        mvc.perform(delete(API + "/contractOffers").with(reader())).andExpect(status().isMethodNotAllowed());
        // D60: a reader gets 403 on a decision before the operation value is validated (400).
        mvc.perform(patch(API + "/contractOffers/x/NOPE").with(reader())).andExpect(status().isForbidden());
        mvc.perform(patch(API + "/contractOffers/x/NOPE").with(writer())).andExpect(status().isBadRequest());
        // D60: a user with a wrong method on /contractOffers/{id} gets 405, not 401.
        mvc.perform(delete(API + "/contractOffers/x").with(reader())).andExpect(status().isMethodNotAllowed());
        mvc.perform(put(API + "/contractOffers/x").header("Authorization", "Bearer bad"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(API + "/contractOffers").with(reader()).accept(MediaType.TEXT_HTML))
                .andExpect(status().isNotAcceptable());
        mvc.perform(post(API + "/contractOffers/x")
                        .with(key(KEY))
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("x"))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void storeStoppedMidOperationGives500() throws Exception {
        String n = offer();
        POSTGRES.getDockerClient().pauseContainerCmd(POSTGRES.getContainerId()).exec();
        try {
            call(get(API + "/contractOffers/" + n), reader(), null)
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.type").value("urn:problem-type:simpl:internalServerError"));
        } finally {
            POSTGRES.getDockerClient()
                    .unpauseContainerCmd(POSTGRES.getContainerId())
                    .exec();
        }
        call(get(API + "/contractOffers/" + n), reader(), null).andExpect(status().isOk());
    }
}
