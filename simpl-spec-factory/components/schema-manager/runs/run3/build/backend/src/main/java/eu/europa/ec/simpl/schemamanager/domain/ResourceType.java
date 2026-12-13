package eu.europa.ec.simpl.schemamanager.domain;

import java.util.Locale;
import java.util.Optional;

/**
 * The closed set of resource types of resource description schemas (D6). Values are matched
 * case-insensitively; the schema stores the value as sent.
 */
public enum ResourceType {
    DATA("Data", "DataOfferingShape", "DataOffering"),
    APPLICATION("Application", "ApplicationOfferingShape", "ApplicationOffering"),
    INFRASTRUCTURE("Infrastructure", "InfrastructureOfferingShape", "InfrastructureOffering");

    private final String label;
    private final String offeringShapeName;
    private final String offeringClassName;

    ResourceType(String label, String offeringShapeName, String offeringClassName) {
        this.label = label;
        this.offeringShapeName = offeringShapeName;
        this.offeringClassName = offeringClassName;
    }

    public String label() {
        return label;
    }

    public String offeringShapeName() {
        return offeringShapeName;
    }

    public String offeringClassName() {
        return offeringClassName;
    }

    /**
     * Finds the known resource type of a value, ignoring case.
     *
     * @param value the raw value
     * @return the resource type, or empty for an unknown value
     */
    public static Optional<ResourceType> fromValue(String value) {
        if (value == null) {
            return Optional.empty();
        }
        for (ResourceType type : values()) {
            if (type.label.equalsIgnoreCase(value)) {
                return Optional.of(type);
            }
        }
        return Optional.empty();
    }

    /**
     * Finds the resource type whose offering shape has the given local name, ignoring case.
     *
     * @param localName local name of a shape
     * @return the resource type, or empty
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
}
