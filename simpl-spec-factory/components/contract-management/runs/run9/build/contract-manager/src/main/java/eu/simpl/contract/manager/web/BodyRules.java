package eu.simpl.contract.manager.web;

import eu.simpl.contract.common.text.HtmlAllowList;
import eu.simpl.contract.common.text.JsonFields;
import eu.simpl.contract.common.text.Patterns;
import eu.simpl.contract.common.text.Sha256;
import eu.simpl.contract.manager.service.Requests;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/** Body rules shared by the connector-facing operations (D12, D30, D31, D38, D67). */
final class BodyRules {

    static final int HUMAN_READABLE_MAX_BYTES = 1024 * 1024;
    static final int NAME_MAX = 256;
    static final Set<String> CREATE_FIELDS = Set.of(
            "contractNegotiationId",
            "assetId",
            "providerId",
            "consumerId",
            "contractOfferId",
            "resourceName",
            "providerName",
            "consumerName",
            "humanReadable",
            "hash");

    private BodyRules() {}

    /** ContractAgreementCreate; humanReadable and hash are required for create (D38), optional for issue (D53). */
    static Requests.CreateOffer createOffer(JsonNode body, boolean termsRequired) {
        JsonFields f = JsonFields.of(body).allowOnly(CREATE_FIELDS);
        String id = f.required("contractNegotiationId", Patterns.ID);
        String assetId = f.required("assetId", Patterns.ID);
        String providerId = f.required("providerId", Patterns.PARTICIPANT_ID);
        String consumerId = f.required("consumerId", Patterns.PARTICIPANT_ID);
        String offerId = f.optional("contractOfferId", Patterns.ID);
        String resourceName = f.text("resourceName", false, NAME_MAX);
        String providerName = f.text("providerName", false, NAME_MAX);
        String consumerName = f.text("consumerName", false, NAME_MAX);
        String[] terms = terms(f, termsRequired);
        f.done();
        return new Requests.CreateOffer(
                id,
                assetId,
                providerId,
                consumerId,
                offerId,
                resourceName,
                providerName,
                consumerName,
                terms[0],
                terms[1]);
    }

    /** humanReadable and hash with the checks of D17 and D30: size, allow list, hash over UTF-8. */
    static String[] terms(JsonFields f, boolean required) {
        String humanReadable = f.text("humanReadable", required);
        String hash = f.text("hash", required);
        if (humanReadable == null && hash == null) {
            return new String[] {null, null};
        }
        if (humanReadable == null || hash == null) {
            f.addProblem(humanReadable == null ? "humanReadable" : "hash", "is required together with the other");
            return new String[] {null, null};
        }
        boolean ok = true;
        if (humanReadable.getBytes(StandardCharsets.UTF_8).length > HUMAN_READABLE_MAX_BYTES) {
            f.addProblem("humanReadable", "must not be larger than 1 MiB");
            ok = false;
        } else if (!HtmlAllowList.isAllowed(humanReadable)) {
            f.addProblem("humanReadable", "contains HTML outside the allowed list");
            ok = false;
        }
        if (!Patterns.matches(Patterns.SHA256_HEX, hash)) {
            f.addProblem("hash", "must be a lowercase hex SHA-256 of 64 characters");
            ok = false;
        } else if (ok && !Sha256.hexOfUtf8(humanReadable).equals(hash)) {
            f.addProblem("hash", "does not match the SHA-256 of humanReadable");
        }
        return new String[] {humanReadable, hash};
    }
}
