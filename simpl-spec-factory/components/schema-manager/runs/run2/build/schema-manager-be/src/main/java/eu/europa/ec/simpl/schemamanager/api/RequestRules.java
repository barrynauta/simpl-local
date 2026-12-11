package eu.europa.ec.simpl.schemamanager.api;

import eu.europa.ec.simpl.schemamanager.domain.InvalidRequestException;
import eu.europa.ec.simpl.schemamanager.domain.ResourceType;
import eu.europa.ec.simpl.schemamanager.domain.SchemaStatus;
import eu.europa.ec.simpl.schemamanager.domain.SchemaType;
import java.util.regex.Pattern;

/**
 * The request parameter rules of the OpenAPI (patterns, enums, minimums), checked before any
 * lookup (D48, D55 step 3), with the detail texts of the OpenAPI examples.
 */
public final class RequestRules {

    /** Pattern of schema names and resource types (OpenAPI): PascalCase, alphanumeric, 3 to 64 characters. */
    public static final Pattern PASCAL_CASE = Pattern.compile("^[A-Z][a-zA-Z0-9]{2,63}$");

    /** Detail of a schema name in the path that breaks the pattern (OpenAPI example). */
    public static final String INVALID_PATH_NAME =
            "Path parameter schemaName must contain only alphanumeric characters and follow PascalCase.";

    private RequestRules() {}

    /**
     * @param name the path parameter
     * @return the name
     */
    public static String pathSchemaName(String name) {
        if (name == null || !PASCAL_CASE.matcher(name).matches()) {
            throw new InvalidRequestException(INVALID_PATH_NAME);
        }
        return name;
    }

    /**
     * @param value the schemaType value, may be null
     * @param where 'Query parameter' or 'Form field'
     * @return the schema type, RESOURCE when absent
     */
    public static SchemaType schemaType(String value, String where) {
        return SchemaType.parseOrDefault(value)
                .orElseThrow(() ->
                        new InvalidRequestException(where + " 'schemaType' need to have value RESOURCE or SEARCH."));
    }

    /**
     * @param value the status query parameter, may be null
     * @return the status, or null when absent
     */
    public static SchemaStatus statusFilter(String value) {
        if (value == null) {
            return null;
        }
        return SchemaStatus.parse(value)
                .orElseThrow(() -> new InvalidRequestException(
                        "Query parameter 'status' need to have value REVOKED or PUBLISHED."));
    }

    /**
     * Checks the pattern of a resourceType value.
     *
     * @param value the value, may be null
     * @param where 'Query parameter' or 'Form field'
     * @return the value
     */
    public static String resourceTypePattern(String value, String where) {
        if (value != null && !PASCAL_CASE.matcher(value).matches()) {
            throw new InvalidRequestException(where
                    + " 'resourceType' must contain only alphanumeric characters, follow PascalCase and be 3 to 64"
                    + " characters long.");
        }
        return value;
    }

    /**
     * The resourceType rules of a create (D4, D6): required for RESOURCE and a known value, absent
     * for SEARCH.
     *
     * @param schemaType schema type
     * @param resourceType resourceType as sent, may be null
     */
    public static void resourceTypeForCreate(SchemaType schemaType, String resourceType) {
        if (schemaType == SchemaType.SEARCH) {
            if (resourceType != null) {
                throw searchWithResourceType("Form field");
            }
            return;
        }
        if (resourceType == null) {
            throw new InvalidRequestException("Form field 'resourceType' is required when 'schemaType' is RESOURCE.");
        }
        if (ResourceType.fromValue(resourceType).isEmpty()) {
            throw new InvalidRequestException(
                    "Form field 'resourceType' must be one of Data, Application or" + " Infrastructure.");
        }
    }

    /**
     * @param where 'Query parameter' or 'Form field'
     * @return the 400 of a resourceType sent with schemaType SEARCH
     */
    public static InvalidRequestException searchWithResourceType(String where) {
        return new InvalidRequestException(where + " 'resourceType' is not allowed when 'schemaType' is SEARCH.");
    }

    /**
     * @param value page or pageSize as sent, may be null
     * @param name parameter name
     * @param defaultValue value when absent
     * @return the value, at least 1
     */
    public static long positive(String value, String name, long defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        java.math.BigInteger parsed;
        String text = value.trim();
        if (text.length() > 1000) {
            throw new InvalidRequestException("Query parameter '" + name + "' must be a whole number of at least 1.");
        }
        try {
            parsed = new java.math.BigInteger(text);
        } catch (NumberFormatException e) {
            throw new InvalidRequestException("Query parameter '" + name + "' must be a whole number of at least 1.");
        }
        if (parsed.signum() < 1) {
            throw new InvalidRequestException("Query parameter '" + name + "' must be a whole number of at least 1.");
        }
        // The contract sets no maximum: a number beyond the long range counts as the largest long.
        return parsed.bitLength() > 63 ? Long.MAX_VALUE : parsed.longValue();
    }

    /**
     * @param value a required text field, may be null
     * @param name field name
     * @param maxLength longest value
     * @return the value
     */
    public static String requiredText(String value, String name, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new InvalidRequestException("Form field '" + name + "' is required.");
        }
        if (value.length() > maxLength) {
            throw new InvalidRequestException(
                    "Form field '" + name + "' must not be longer than " + maxLength + " characters.");
        }
        return value;
    }

    /**
     * @param name the name form field
     * @return the name
     */
    public static String formSchemaName(String name) {
        if (!PASCAL_CASE.matcher(name).matches()) {
            throw new InvalidRequestException("Form field 'name' must contain only alphanumeric characters, follow"
                    + " PascalCase and be 3 to 64 characters long.");
        }
        return name;
    }
}
