package eu.simpl.contract.manager.api;

import eu.simpl.contract.common.ApiException;
import eu.simpl.contract.common.ContentRules;
import eu.simpl.contract.common.Hashes;
import eu.simpl.contract.common.JsonBody;
import eu.simpl.contract.common.Patterns;
import java.util.UUID;
import org.slf4j.MDC;

/** Validation of path and query values (400 stage of D60) and of the offer content (D17, D30, D31). */
final class Requests {

    static final int NAME_MAX = 256;

    private Requests() {}

    static String negotiationId(String value) {
        if (value == null || !Patterns.ID.matcher(value).matches()) {
            throw ApiException.badRequest("contractNegotiationId", "Does not match " + Patterns.ID.pattern());
        }
        MDC.put("contractNegotiationId", value);
        return value;
    }

    static UUID agreementId(String value) {
        if (value == null || !Patterns.UUID.matcher(value).matches()) {
            throw ApiException.badRequest("contractAgreementId", "Must be a UUID");
        }
        MDC.put("contractAgreementId", value);
        return UUID.fromString(value);
    }

    static String definitionId(String value) {
        if (value == null || !Patterns.ID.matcher(value).matches()) {
            throw ApiException.badRequest("contractDefinitionId", "Does not match " + Patterns.ID.pattern());
        }
        return value;
    }

    static UUID optionalUuid(JsonBody body, String field) {
        String text = body.optionalString(field, Patterns.UUID);
        return text == null ? null : UUID.fromString(text);
    }

    /**
     * Checks humanReadable and hash together: size, allow list and hash match (D17, D30, D31).
     *
     * @param body the body validator
     * @param humanReadable the text or null
     * @param hash the hash or null
     */
    static void checkOffer(JsonBody body, String humanReadable, String hash) {
        if (humanReadable == null) {
            return;
        }
        if (ContentRules.exceedsHumanReadableLimit(humanReadable)) {
            body.error("humanReadable", "Larger than 1 MiB");
        } else if (!ContentRules.isAllowedHtml(humanReadable)) {
            body.error("humanReadable", "Contains HTML outside the allow list");
        } else if (hash != null && !Hashes.sha256Hex(humanReadable).equals(hash)) {
            body.error("hash", "Does not match the SHA-256 of humanReadable");
        }
    }

    static int page(String value) {
        return integer("page", value, 0, 0, Integer.MAX_VALUE / 100);
    }

    static int size(String value) {
        return integer("size", value, 20, 1, 100);
    }

    private static int integer(String name, String value, int fallback, int min, int max) {
        if (value == null) {
            return fallback;
        }
        try {
            int number = Integer.parseInt(value);
            if (number < min || number > max) {
                throw ApiException.badRequest(name, "Must be between " + min + " and " + max);
            }
            return number;
        } catch (NumberFormatException e) {
            throw ApiException.badRequest(name, "Must be an integer");
        }
    }

    static <E extends Enum<E>> E enumValue(Class<E> type, String name, String value) {
        if (value == null) {
            return null;
        }
        try {
            return Enum.valueOf(type, value);
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest(name, "Unknown value");
        }
    }
}
