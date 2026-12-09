package eu.simpl.onboarding.service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * The eIDAS attribute catalogue shipped with the component (D24): the attributes of the eIDAS SAML
 * Attribute Profile v1.4.1 (natural and legal person). Ids are name-based UUIDs of the URI, so they are
 * stable across restarts and replicas.
 */
public final class EidasCatalogue {

    public record Entry(UUID id, String uri, String friendlyName, String humanReadableName, String category,
                        String personType) {
    }

    private static final String NP = "http://eidas.europa.eu/attributes/naturalperson/";
    private static final String LP = "http://eidas.europa.eu/attributes/legalperson/";
    private static final List<Entry> ENTRIES = new ArrayList<>();

    static {
        np("PersonIdentifier", "Person identifier", "MANDATORY_MDS");
        np("CurrentFamilyName", "Current family name", "MANDATORY_MDS");
        np("CurrentGivenName", "Current first names", "MANDATORY_MDS");
        np("DateOfBirth", "Date of birth", "MANDATORY_MDS");
        np("BirthName", "Birth name", "OPTIONAL_MDS");
        np("PlaceOfBirth", "Place of birth", "OPTIONAL_MDS");
        np("CurrentAddress", "Current address", "OPTIONAL_MDS");
        np("Gender", "Gender", "OPTIONAL_MDS");
        np("Nationality", "Nationality", "COMMON");
        np("CountryOfBirth", "Country of birth", "COMMON");
        np("TownOfBirth", "Town of birth", "COMMON");
        np("CountryOfResidence", "Country of residence", "COMMON");
        np("PhoneNumber", "Phone number", "COMMON");
        np("EmailAddress", "E-mail address", "COMMON");
        lp("LegalPersonIdentifier", "Legal person identifier", "MANDATORY_MDS");
        lp("LegalName", "Legal name", "MANDATORY_MDS");
        lp("LegalPersonAddress", "Legal person address", "OPTIONAL_MDS");
        lp("VATRegistrationNumber", "VAT registration number", "OPTIONAL_MDS");
        lp("TaxReference", "Tax reference", "OPTIONAL_MDS");
        lp("D-2012-17-EUIdentifier", "EU identifier (Directive 2012/17/EU)", "OPTIONAL_MDS");
        lp("LEI", "Legal entity identifier", "OPTIONAL_MDS");
        lp("EORI", "Economic Operator Registration and Identification", "OPTIONAL_MDS");
        lp("SEED", "System for Exchange of Excise Data identifier", "OPTIONAL_MDS");
        lp("SIC", "Standard Industrial Classification", "OPTIONAL_MDS");
        lp("LegalEmailAddress", "Legal e-mail address", "SECTOR_SPECIFIC");
        lp("LegalPhoneNumber", "Legal phone number", "SECTOR_SPECIFIC");
    }

    private EidasCatalogue() {
    }

    private static void np(String name, String human, String category) {
        add(NP + name, name, human, category, "NATURAL_PERSON");
    }

    private static void lp(String name, String human, String category) {
        add(LP + name, name, human, category, "LEGAL_PERSON");
    }

    private static void add(String uri, String friendly, String human, String category, String personType) {
        UUID id = UUID.nameUUIDFromBytes(uri.getBytes(StandardCharsets.UTF_8));
        ENTRIES.add(new Entry(id, uri, friendly, human, category, personType));
    }

    public static List<Entry> all() {
        return List.copyOf(ENTRIES);
    }

    public static Optional<Entry> byId(UUID id) {
        return ENTRIES.stream().filter(e -> e.id().equals(id)).findFirst();
    }

    /** Finds an entry by URI or friendly name (case-insensitive; also matches the last URI segment). */
    public static Optional<Entry> byName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        String n = name.trim().toLowerCase(Locale.ROOT);
        return ENTRIES.stream()
                .filter(e -> e.uri().toLowerCase(Locale.ROOT).equals(n)
                        || e.friendlyName().toLowerCase(Locale.ROOT).equals(n)
                        || n.endsWith("/" + e.friendlyName().toLowerCase(Locale.ROOT)))
                .findFirst();
    }
}
