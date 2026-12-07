package eu.simpl.onboarding.eidas;

import eu.simpl.onboarding.domain.EidasPersonType;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The eIDAS attributes of the eIDAS SAML Attribute Profile v1.4.1, shipped as reference data (D24, SIMPL-20637), with
 * stable ids.
 */
public final class EidasCatalogue {

    /** One catalogue entry. */
    public record Attribute(
            UUID id,
            String uri,
            String friendlyName,
            String humanReadableName,
            String category,
            EidasPersonType personType) {}

    private static final String NP = "http://eidas.europa.eu/attributes/naturalperson/";
    private static final String LP = "http://eidas.europa.eu/attributes/legalperson/";
    private static final List<Attribute> ALL = new ArrayList<>();

    static {
        natural("PersonIdentifier", "Person identifier", "MANDATORY_MDS");
        natural("CurrentFamilyName", "Current family name", "MANDATORY_MDS");
        natural("CurrentGivenName", "Current first names", "MANDATORY_MDS");
        natural("DateOfBirth", "Date of birth", "MANDATORY_MDS");
        natural("BirthName", "Birth name", "OPTIONAL_MDS");
        natural("PlaceOfBirth", "Place of birth", "OPTIONAL_MDS");
        natural("CurrentAddress", "Current address", "OPTIONAL_MDS");
        natural("Gender", "Gender", "OPTIONAL_MDS");
        natural("Nationality", "Nationality", "COMMON");
        natural("CountryOfBirth", "Country of birth", "COMMON");
        natural("TownOfBirth", "Town of birth", "COMMON");
        natural("CountryOfResidence", "Country of residence", "COMMON");
        natural("PhoneNumber", "Phone number", "COMMON");
        natural("EmailAddress", "E-mail address", "COMMON");
        legal("LegalPersonIdentifier", "Legal person identifier", "MANDATORY_MDS");
        legal("LegalName", "Legal name", "MANDATORY_MDS");
        legal("LegalAddress", "Legal person address", "OPTIONAL_MDS");
        legal("VATRegistrationNumber", "VAT registration number", "OPTIONAL_MDS");
        legal("TaxReference", "Tax reference number", "OPTIONAL_MDS");
        legal("D-2012-17-EUIdentifier", "EU identifier (Directive 2012/17/EU)", "OPTIONAL_MDS");
        legal("LEI", "Legal Entity Identifier", "OPTIONAL_MDS");
        legal("EORI", "Economic Operator Registration and Identification", "OPTIONAL_MDS");
        legal("SEED", "System for Exchange of Excise Data identifier", "OPTIONAL_MDS");
        legal("SIC", "Standard Industrial Classification", "OPTIONAL_MDS");
        legal("LegalEmailAddress", "Legal e-mail address", "COMMON");
        legal("LegalPhoneNumber", "Legal phone number", "COMMON");
    }

    private EidasCatalogue() {}

    private static void natural(String name, String label, String category) {
        add(NP + name, name, label, category, EidasPersonType.NATURAL_PERSON);
    }

    private static void legal(String name, String label, String category) {
        add(LP + name, name, label, category, EidasPersonType.LEGAL_PERSON);
    }

    private static void add(String uri, String friendly, String label, String category, EidasPersonType type) {
        UUID id = UUID.nameUUIDFromBytes(uri.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        ALL.add(new Attribute(id, uri, friendly, label, category, type));
    }

    public static List<Attribute> all() {
        return List.copyOf(ALL);
    }

    public static Optional<Attribute> byId(UUID id) {
        return ALL.stream().filter(a -> a.id().equals(id)).findFirst();
    }

    public static Optional<Attribute> byUri(String uri) {
        return ALL.stream().filter(a -> a.uri().equals(uri)).findFirst();
    }

    public static Optional<Attribute> byFriendlyName(String friendlyName) {
        return ALL.stream()
                .filter(a -> a.friendlyName().equalsIgnoreCase(friendlyName))
                .findFirst();
    }
}
