package eu.europa.ec.simpl.schemamanager.api;

import eu.europa.ec.simpl.schemamanager.domain.ProblemException;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import java.util.regex.Pattern;

/**
 * Parameter checks of the contract (D55 step 3): patterns, enums and paging. Each failure is a 400
 * with a detail that names the parameter.
 */
final class RequestChecks {

    static final Pattern PASCAL_CASE = Pattern.compile("^[A-Z][a-zA-Z0-9]{2,63}$");
    static final String SCHEMA_NAME_DETAIL =
            "Path parameter schemaName must contain only alphanumeric characters and follow PascalCase.";

    private RequestChecks() {}

    static String pathSchemaName(String value) {
        if (value == null || !PASCAL_CASE.matcher(value).matches()) {
            throw ProblemException.badRequest(SCHEMA_NAME_DETAIL);
        }
        return value;
    }

    static String fieldName(String value) {
        if (value == null || value.isBlank()) {
            throw ProblemException.badRequest("Field 'name' is required.");
        }
        if (!PASCAL_CASE.matcher(value).matches()) {
            throw ProblemException.badRequest(
                    "Field 'name' must contain only alphanumeric characters, follow PascalCase and have 3 to 64 "
                            + "characters.");
        }
        return value;
    }

    static String resourceType(String value, String kind) {
        if (value != null && !PASCAL_CASE.matcher(value).matches()) {
            throw ProblemException.badRequest(
                    kind + " 'resourceType' must be in PascalCase, alphanumeric, with 3 to " + "64 characters.");
        }
        return value;
    }

    static SchemaType schemaType(String value, String kind) {
        return SchemaType.parseOrDefault(value)
                .orElseThrow(() ->
                        ProblemException.badRequest(kind + " 'schemaType' need to have value RESOURCE or SEARCH."));
    }

    static SchemaStatus status(String value) {
        if (value == null) {
            return null;
        }
        return SchemaStatus.parse(value)
                .orElseThrow(() -> ProblemException.badRequest(
                        "Query parameter 'status' need to have value REVOKED or PUBLISHED."));
    }

    static int positive(String value, String name, int defaultValue, int maximum) {
        if (value == null) {
            return defaultValue;
        }
        java.math.BigInteger parsed;
        try {
            parsed = new java.math.BigInteger(value.trim());
        } catch (NumberFormatException e) {
            throw ProblemException.badRequest("Query parameter '" + name + "' must be a whole number of at least 1.");
        }
        if (parsed.signum() < 1) {
            throw ProblemException.badRequest("Query parameter '" + name + "' must be a whole number of at least 1.");
        }
        // The OpenAPI sets no upper bound: a larger value is served as the largest one (no 400).
        return parsed.compareTo(java.math.BigInteger.valueOf(maximum)) > 0 ? maximum : parsed.intValue();
    }

    static String requiredText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw ProblemException.badRequest("Field '" + field + "' is required.");
        }
        if (value.length() > maxLength) {
            throw ProblemException.badRequest(
                    "Field '" + field + "' must not be longer than " + maxLength + " characters.");
        }
        return value;
    }
}
