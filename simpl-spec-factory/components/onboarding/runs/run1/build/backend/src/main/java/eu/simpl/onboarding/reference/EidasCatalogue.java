package eu.simpl.onboarding.reference;

import eu.simpl.onboarding.api.Dtos.EidasAttributeDto;
import eu.simpl.onboarding.domain.EidasPersonType;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * The eIDAS attribute catalogue shipped with the component (decision D24): the minimum data sets of the eIDAS SAML
 * attribute profile 1.2 for natural and legal persons, with stable ids.
 */
@Component
public class EidasCatalogue {

    private static final String NP = "http://eidas.europa.eu/attributes/naturalperson/";
    private static final String LP = "http://eidas.europa.eu/attributes/legalperson/";

    private final List<EidasAttributeDto> attributes = List.of(
            natural(1, "PersonIdentifier", "Person identifier", "MANDATORY_MDS"),
            natural(2, "CurrentFamilyName", "Current family name", "MANDATORY_MDS"),
            natural(3, "CurrentGivenName", "Current given name", "MANDATORY_MDS"),
            natural(4, "DateOfBirth", "Date of birth", "MANDATORY_MDS"),
            natural(5, "BirthName", "Birth name", "OPTIONAL_MDS"),
            natural(6, "PlaceOfBirth", "Place of birth", "OPTIONAL_MDS"),
            natural(7, "CurrentAddress", "Current address", "OPTIONAL_MDS"),
            natural(8, "Gender", "Gender", "OPTIONAL_MDS"),
            natural(9, "Nationality", "Nationality", "COMMON"),
            natural(10, "CountryOfBirth", "Country of birth", "COMMON"),
            natural(11, "TownOfBirth", "Town of birth", "COMMON"),
            natural(12, "CountryOfResidence", "Country of residence", "COMMON"),
            natural(13, "PhoneNumber", "Phone number", "COMMON"),
            natural(14, "EmailAddress", "E-mail address", "COMMON"),
            legal(21, "LegalPersonIdentifier", "Legal person identifier", "MANDATORY_MDS"),
            legal(22, "LegalName", "Legal name", "MANDATORY_MDS"),
            legal(23, "LegalPersonAddress", "Legal person address", "OPTIONAL_MDS"),
            legal(24, "VATRegistrationNumber", "VAT registration number", "OPTIONAL_MDS"),
            legal(25, "TaxReference", "Tax reference", "OPTIONAL_MDS"),
            legal(26, "D-2012-17-EUIdentifier", "EU identifier (Directive 2012/17/EU)", "OPTIONAL_MDS"),
            legal(27, "LEI", "Legal entity identifier", "OPTIONAL_MDS"),
            legal(28, "EORI", "Economic operator registration and identification", "OPTIONAL_MDS"),
            legal(29, "SEED", "System for exchange of excise data identifier", "OPTIONAL_MDS"),
            legal(30, "SIC", "Standard industrial classification", "OPTIONAL_MDS"),
            legal(31, "Email", "Legal person e-mail address", "COMMON"),
            legal(32, "CountryOfRegistration", "Country of registration", "COMMON"));

    private static EidasAttributeDto natural(int n, String name, String readable, String category) {
        return new EidasAttributeDto(id(n), NP + name, name, readable, category, EidasPersonType.NATURAL_PERSON.name());
    }

    private static EidasAttributeDto legal(int n, String name, String readable, String category) {
        return new EidasAttributeDto(id(n), LP + name, name, readable, category, EidasPersonType.LEGAL_PERSON.name());
    }

    private static UUID id(int n) {
        return UUID.fromString(String.format(Locale.ROOT, "e1da5000-0000-4000-8000-%012d", n));
    }

    public List<EidasAttributeDto> all() {
        return attributes;
    }

    public Optional<EidasAttributeDto> byId(UUID id) {
        return attributes.stream().filter(a -> a.id().equals(id)).findFirst();
    }

    /**
     * Finds a catalogue attribute by any key an eIDAS document may use: id, URI or friendly name (case-insensitive).
     *
     * @param key the key
     * @return the attribute
     */
    public Optional<EidasAttributeDto> byKey(String key) {
        if (key == null) {
            return Optional.empty();
        }
        String k = key.trim();
        return attributes.stream()
                .filter(a -> a.id().toString().equalsIgnoreCase(k)
                        || a.uri().equalsIgnoreCase(k)
                        || a.friendlyName().equalsIgnoreCase(k))
                .findFirst();
    }
}
