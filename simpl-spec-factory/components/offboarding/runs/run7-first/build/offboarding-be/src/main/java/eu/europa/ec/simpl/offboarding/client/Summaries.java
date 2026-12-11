package eu.europa.ec.simpl.offboarding.client;

import static eu.europa.ec.simpl.offboarding.client.HttpJson.malformed;

import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Iterator;
import java.util.Set;
import tools.jackson.databind.JsonNode;

/** Strict reading of the two summary answers: exactly their members, counts not negative (C5, OFFB-7/AC7). */
public final class Summaries {
    private Summaries() {}

    public static int activeResourceDescriptions(JsonNode body, String what) {
        requireExactly(body, Set.of("participantId", "active", "countedAt"), what);
        return count(body, "active", what);
    }

    /** Agreements plus negotiations of an ActiveContractSummary. */
    public static int activeContracts(JsonNode body, String what) {
        requireExactly(body, Set.of("agreements", "negotiations", "countedAt"), what);
        return count(body, "agreements", what) + count(body, "negotiations", what);
    }

    private static void requireExactly(JsonNode body, Set<String> members, String what) {
        if (body == null || !body.isObject() || body.size() != members.size()) {
            throw malformed(what);
        }
        Iterator<String> names = body.propertyNames().iterator();
        while (names.hasNext()) {
            if (!members.contains(names.next())) {
                throw malformed(what);
            }
        }
        JsonNode countedAt = body.get("countedAt");
        if (!countedAt.isString()) {
            throw malformed(what);
        }
        try {
            OffsetDateTime.parse(countedAt.asString());
        } catch (DateTimeParseException e) {
            throw malformed(what);
        }
    }

    private static int count(JsonNode body, String member, String what) {
        JsonNode value = body.get(member);
        if (value == null || !value.isIntegralNumber() || !value.canConvertToInt() || value.asInt() < 0) {
            throw malformed(what);
        }
        return value.asInt();
    }
}
