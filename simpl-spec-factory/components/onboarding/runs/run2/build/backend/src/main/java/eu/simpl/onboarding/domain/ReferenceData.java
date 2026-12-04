package eu.simpl.onboarding.domain;

import eu.simpl.onboarding.domain.Enums.PersonType;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/**
 * Reference data shipped with the component (D24, D11): the eIDAS attribute catalogue (eIDAS SAML attribute
 * profile v1.2 names) and the supported MIME type values (at most 500, D16). Kept in code so the operations that
 * read them work while the store is down (D23).
 */
public final class ReferenceData {

    public record EidasAttribute(UUID id, String uri, String friendlyName, String humanReadableName, String category,
                                 PersonType personType) {
    }

    private static final String NP = "http://eidas.europa.eu/attributes/naturalperson/";
    private static final String LP = "http://eidas.europa.eu/attributes/legalperson/";

    public static final List<EidasAttribute> EIDAS_ATTRIBUTES = List.of(
            np(1, "PersonIdentifier", "Person identifier", "MANDATORY_MDS"),
            np(2, "CurrentFamilyName", "Current family name", "MANDATORY_MDS"),
            np(3, "CurrentGivenName", "Current given name", "MANDATORY_MDS"),
            np(4, "DateOfBirth", "Date of birth", "MANDATORY_MDS"),
            np(5, "BirthName", "Birth name", "OPTIONAL_MDS"),
            np(6, "PlaceOfBirth", "Place of birth", "OPTIONAL_MDS"),
            np(7, "CurrentAddress", "Current address", "OPTIONAL_MDS"),
            np(8, "Gender", "Gender", "OPTIONAL_MDS"),
            np(9, "Nationality", "Nationality", "COMMON"),
            np(10, "CountryOfBirth", "Country of birth", "COMMON"),
            np(11, "Email", "E-mail address", "COMMON"),
            lp(21, "LegalPersonIdentifier", "Legal person identifier", "MANDATORY_MDS"),
            lp(22, "LegalName", "Legal name", "MANDATORY_MDS"),
            lp(23, "LegalPersonAddress", "Legal address", "OPTIONAL_MDS"),
            lp(24, "VATRegistrationNumber", "VAT registration number", "OPTIONAL_MDS"),
            lp(25, "TaxReference", "Tax reference", "OPTIONAL_MDS"),
            lp(26, "D-2012-17-EUIdentifier", "EU identifier (Directive 2012/17/EU)", "OPTIONAL_MDS"),
            lp(27, "LEI", "Legal Entity Identifier", "OPTIONAL_MDS"),
            lp(28, "EORI", "Economic Operator Registration and Identification", "OPTIONAL_MDS"),
            lp(29, "SEED", "System for Exchange of Excise Data identifier", "OPTIONAL_MDS"),
            lp(30, "SIC", "Standard Industrial Classification", "OPTIONAL_MDS"));

    public static final List<String> SUPPORTED_MIME_TYPES = load();

    private ReferenceData() {
    }

    private static EidasAttribute np(int n, String name, String human, String category) {
        return new EidasAttribute(id(n), NP + name, name, human, category, PersonType.NATURAL_PERSON);
    }

    private static EidasAttribute lp(int n, String name, String human, String category) {
        return new EidasAttribute(id(n), LP + name, name, human, category, PersonType.LEGAL_PERSON);
    }

    private static UUID id(int n) {
        return UUID.fromString(String.format("5e1d0a5a-7c1b-4e0f-a1d2-%012d", n));
    }

    public static Optional<EidasAttribute> eidasAttribute(UUID id) {
        return EIDAS_ATTRIBUTES.stream().filter(a -> a.id().equals(id)).findFirst();
    }

    public static Optional<EidasAttribute> eidasAttributeByUri(String uri) {
        return EIDAS_ATTRIBUTES.stream().filter(a -> a.uri().equals(uri)).findFirst();
    }

    public static boolean isSupportedMimeType(String value) {
        return value != null && SUPPORTED_MIME_TYPES.contains(value.toLowerCase(Locale.ROOT));
    }

    public static List<String> supportedMimeTypes(String search) {
        if (search == null || search.isBlank()) {
            return SUPPORTED_MIME_TYPES;
        }
        String s = search.toLowerCase(Locale.ROOT).strip();
        return SUPPORTED_MIME_TYPES.stream().filter(v -> v.contains(s)).toList();
    }

    private static List<String> load() {
        try (InputStream in = ReferenceData.class.getResourceAsStream("/supported-mime-types.txt")) {
            if (in == null) {
                return List.of();
            }
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            return Arrays.stream(text.split("\n")).map(String::strip).filter(s -> !s.isEmpty()).limit(500).toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
