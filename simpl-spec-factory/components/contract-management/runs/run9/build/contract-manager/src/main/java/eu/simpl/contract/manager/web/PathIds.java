package eu.simpl.contract.manager.web;

import eu.simpl.contract.common.text.Patterns;
import eu.simpl.contract.common.web.ApiException;
import java.util.regex.Pattern;

/** Validation of path parameters (D36, D57). */
final class PathIds {

    private PathIds() {}

    static String negotiation(String value) {
        return check("contractNegotiationId", value, Patterns.ID);
    }

    static String agreement(String value) {
        return check("contractAgreementId", value, Patterns.UUID).toLowerCase(java.util.Locale.ROOT);
    }

    static String definition(String value) {
        return check("contractDefinitionId", value, Patterns.ID);
    }

    private static String check(String name, String value, Pattern pattern) {
        if (!Patterns.matches(pattern, value)) {
            throw ApiException.badRequest(name, "does not match the pattern " + pattern.pattern());
        }
        return value;
    }
}
