package eu.europa.ec.simpl.schemamanager.domain;

import java.util.Locale;
import java.util.Optional;

/**
 * The closed set of resource types of resource description schemas (D6). Values are matched
 * case-insensitively; the value is stored as sent.
 */
public enum ResourceType {
    DATA("Data", "DataOfferingShape", "DataOffering"),
    APPLICATION("Application", "ApplicationOfferingShape", "ApplicationOffering"),
    INFRASTRUCTURE("Infrastructure", "InfrastructureOfferingShape", "InfrastructureOffering");

    private final String value;
    private final String offeringShapeName;
    private final String offeringClassName;

    ResourceType(String value, String offeringShapeName, String offeringClassName) {
        this.value = value;
        this.offeringShapeName = offeringShapeName;
        this.offeringClassName = offeringClassName;
    }

    /** @return the canonical wire value, for example Data */
    public String value() {
        return value;
    }

    /** @return the local name of the offering shape that a schema of this type declares */
    public String offeringShapeName() {
        return offeringShapeName;
    }

    /** @return the local name of the simpl class that the offering shape targets */
    public String offeringClassName() {
        return offeringClassName;
    }

    /**
     * Finds the resource type of a value, ignoring case.
     *
     * @param value the value, may be null
     * @return the resource type, or empty when the value is not a known resource type
     */
    public static Optional<ResourceType> fromValue(String value) {
        if (value == null) {
            return Optional.empty();
        }
        for (ResourceType type : values()) {
            if (type.value.equalsIgnoreCase(value)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    /**
     * Finds the resource type whose offering shape has this local name, ignoring case.
     *
     * @param localName local name of a shape
     * @return the resource type, or empty when the name is not an offering shape name
     */
    public static Optional<ResourceType> fromOfferingShapeName(String localName) {
        if (localName == null) {
            return Optional.empty();
        }
        String lower = localName.toLowerCase(Locale.ROOT);
        for (ResourceType type : values()) {
            if (type.offeringShapeName.toLowerCase(Locale.ROOT).equals(lower)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    /**
     * The key that defines the scope of the one-published rule for a resource type value.
     *
     * @param resourceType a resource type value as stored
     * @return the lower-case scope key, or null for null
     */
    public static String scopeKey(String resourceType) {
        return resourceType == null ? null : resourceType.toLowerCase(Locale.ROOT);
    }
}
