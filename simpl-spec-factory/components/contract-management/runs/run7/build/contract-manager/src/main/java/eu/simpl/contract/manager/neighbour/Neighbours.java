package eu.simpl.contract.manager.neighbour;

import eu.simpl.contract.common.outbound.DependencyException;
import eu.simpl.contract.common.outbound.HttpAnswer;
import eu.simpl.contract.common.outbound.Outbound;
import eu.simpl.contract.manager.config.Settings;
import eu.simpl.contract.manager.domain.CredentialChecks;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** Typed calls to the neighbours of E6 on their decided paths. */
@Component
public class Neighbours {
    public static final String CONNECTOR = "connector";
    /**
     * Post-commit connector notifications have their own circuit breaker (D32), so failing request-path calls such
     * as /signed cannot keep them from their retries.
     */
    public static final String CONNECTOR_NOTIFICATIONS = "connector-notifications";

    public static final String VC_ISSUER = "vc-issuer";
    public static final String SIGNER = "signer";
    public static final String WALLET = "wallet";
    public static final String COUNTERPARTY = "counterparty";
    public static final String CONSENT = "consent";
    public static final String PARTICIPANTS = "participants";
    public static final String UI_BACKEND = "ui-backend";

    public static final String WALLET_UNAVAILABLE = "Secure storage location unavailable";
    public static final String WALLET_FULL = "Secure storage location is full";
    public static final String WALLET_CORRUPTED = "Secure storage location is corrupted";

    private final Outbound http;
    private final Settings settings;
    private final ObjectMapper mapper;

    public Neighbours(Outbound http, Settings settings, ObjectMapper mapper) {
        this.http = http;
        this.settings = settings;
        this.mapper = mapper;
    }

    /** VC Issuer: issues a usage contract VC over the subject (D14, D18). */
    public JsonNode issue(ObjectNode credentialSubject) {
        ObjectNode body = mapper.createObjectNode();
        body.putArray("type").add("VerifiableCredential").add("UsageContractCredential");
        body.set("credentialSubject", credentialSubject);
        HttpAnswer a =
                http.call(VC_ISSUER, HttpMethod.POST, settings.vcIssuerUrl + "/credentials", write(body), Map.of());
        return objectOr(VC_ISSUER, a);
    }

    /** Signer Service: adds a proof (D14, D18). */
    public JsonNode sign(JsonNode credential) {
        HttpAnswer a =
                http.call(SIGNER, HttpMethod.POST, settings.signerUrl + "/signatures", write(credential), Map.of());
        return objectOr(SIGNER, a);
    }

    /** Signer Service: VALID, INVALID or INDETERMINATE (D17). */
    public String validateSignature(JsonNode credential) {
        HttpAnswer a = http.call(
                SIGNER, HttpMethod.POST, settings.signerUrl + "/signatures/validation", write(credential), Map.of());
        JsonNode n = objectOr(SIGNER, a);
        for (String f : new String[] {"result", "status", "validationResult"}) {
            String v = CredentialChecks.text(n, f);
            if (v != null) {
                return v;
            }
        }
        return "INDETERMINATE";
    }

    /** VC Issuer: credential status, null when the issuer does not know it. */
    public String credentialStatus(String credentialId) {
        String url = settings.vcIssuerUrl + "/credentials/status?id="
                + URLEncoder.encode(credentialId, StandardCharsets.UTF_8);
        HttpAnswer a = http.call(VC_ISSUER, HttpMethod.GET, url, null, Map.of());
        if (a.status() == 404) {
            return null;
        }
        return CredentialChecks.text(objectOr(VC_ISSUER, a), "status");
    }

    /** Wallet: stores the signed VC; failures carry the messages of D19. */
    public void store(JsonNode credential) {
        HttpAnswer a;
        try {
            a = http.call(WALLET, HttpMethod.POST, settings.walletUrl + "/credentials", write(credential), Map.of());
        } catch (DependencyException e) {
            throw e.withDetail(walletMessage(e));
        }
        if (!a.ok()) {
            throw new DependencyException(WALLET, DependencyException.Kind.CLIENT_ERROR, a.status(), WALLET_CORRUPTED);
        }
    }

    static String walletMessage(DependencyException e) {
        if (e.kind() == DependencyException.Kind.SERVER_ERROR) {
            if (e.status() == 503) {
                return WALLET_UNAVAILABLE;
            }
            return e.status() == 507 ? WALLET_FULL : WALLET_CORRUPTED;
        }
        return WALLET_UNAVAILABLE;
    }

    /** Connector decision call (D13): POST /signed/{id}/true|false, no body; any 2xx is success. */
    public void signed(String contractNegotiationId, boolean accepted) {
        String url = settings.connectorUrl + "/signed/" + enc(contractNegotiationId) + "/" + accepted;
        HttpAnswer a = http.call(CONNECTOR, HttpMethod.POST, url, null, Map.of());
        requireOk(CONNECTOR, a);
    }

    /** Connector notification (D13); throws when the connector did not take it. */
    public void notifyConnector(String contractNegotiationId, String notificationJson) {
        String url = settings.connectorUrl + "/notifications/" + enc(contractNegotiationId);
        requireOk(
                CONNECTOR_NOTIFICATIONS,
                http.call(CONNECTOR_NOTIFICATIONS, HttpMethod.POST, url, notificationJson, Map.of()));
    }

    /** UI backend POST /contractOffers/{id} (D12). Answers the status: 201, 409 or another 4xx. */
    public int createOfferPresentation(String contractNegotiationId, String humanReadable, String hash) {
        ObjectNode body = mapper.createObjectNode();
        body.put("humanReadable", humanReadable);
        body.put("hash", hash);
        String url = settings.uiBackendUrl + "/contractOffers/" + enc(contractNegotiationId);
        return http.call(UI_BACKEND, HttpMethod.POST, url, write(body), Map.of("X-Api-Key", settings.uiApiKey))
                .status();
    }

    /** Counter-party channel (D22): true when it confirmed with 2xx. */
    public void sendLifecycleMessage(String contractNegotiationId, String messageJson) {
        String url = settings.counterpartyUrl + "/usageContracts/" + enc(contractNegotiationId) + "/lifecycleMessages";
        requireOk(
                COUNTERPARTY,
                http.call(
                        COUNTERPARTY,
                        HttpMethod.POST,
                        url,
                        messageJson,
                        Map.of("X-Api-Key", settings.counterpartyApiKey)));
    }

    /** Consent Management (D23): the CONTRACT consent assertion of the negotiation, if any. */
    public Optional<JsonNode> consentAssertion(String contractNegotiationId) {
        String url = settings.consentUrl + "/consentAssertions?contractNegotiationId=" + enc(contractNegotiationId)
                + "&type=CONTRACT";
        HttpAnswer a = http.call(CONSENT, HttpMethod.GET, url, null, Map.of());
        if (!a.ok()) {
            return Optional.empty();
        }
        JsonNode n = firstItem(parse(a.body()));
        return n != null && n.isObject() && CredentialChecks.text(n, "consentAssertionId") != null
                ? Optional.of(n)
                : Optional.empty();
    }

    /** Participant directory (D20): the email of a participant, if known. */
    public Optional<String> participantEmail(String participantId) {
        HttpAnswer a = http.call(
                PARTICIPANTS,
                HttpMethod.GET,
                settings.participantDirectoryUrl + "/participants/" + enc(participantId),
                null,
                Map.of());
        if (!a.ok()) {
            return Optional.empty();
        }
        return Optional.ofNullable(CredentialChecks.text(parse(a.body()), "email"));
    }

    /** Unwraps an items envelope and takes the first element of an array. */
    private static JsonNode firstItem(JsonNode body) {
        JsonNode n = body;
        if (n != null && n.isObject() && n.has("items")) {
            n = n.get("items");
        }
        if (n != null && n.isArray()) {
            n = n.isEmpty() ? null : n.get(0);
        }
        return n;
    }

    private void requireOk(String neighbour, HttpAnswer a) {
        if (!a.ok()) {
            throw new DependencyException(neighbour, DependencyException.Kind.CLIENT_ERROR, a.status());
        }
    }

    private JsonNode objectOr(String neighbour, HttpAnswer a) {
        requireOk(neighbour, a);
        JsonNode n = parse(a.body());
        if (n == null || !n.isObject()) {
            throw new DependencyException(neighbour, DependencyException.Kind.SERVER_ERROR, a.status());
        }
        return n;
    }

    private JsonNode parse(String body) {
        try {
            return body == null || body.isBlank() ? null : mapper.readTree(body);
        } catch (JacksonException e) {
            return null;
        }
    }

    private String write(Object o) {
        return mapper.writeValueAsString(o);
    }

    static String enc(String s) {
        if (s.matches("^[A-Za-z0-9:-]+$")) {
            return s;
        }
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
