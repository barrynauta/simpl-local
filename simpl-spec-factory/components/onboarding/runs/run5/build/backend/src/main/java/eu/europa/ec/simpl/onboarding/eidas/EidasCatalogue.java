package eu.europa.ec.simpl.onboarding.eidas;

import eu.europa.ec.simpl.onboarding.domain.EidasPersonType;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * The eIDAS attribute catalogue, reference data shipped with the component (D24). The attributes are the eIDAS SAML
 * attribute profile v1.2 minimum data sets and optional attributes; ids are name-based UUIDs of the URI, so they are
 * stable across installations.
 */
@Component
public class EidasCatalogue {

    private static final String NATURAL = "http://eidas.europa.eu/attributes/naturalperson/";
    private static final String LEGAL = "http://eidas.europa.eu/attributes/legalperson/";

    private final List<EidasAttribute> attributes = new ArrayList<>();

    public EidasCatalogue() {
        n("PersonIdentifier", "Person identifier", "MANDATORY_MDS");
        n("CurrentFamilyName", "Current family name", "MANDATORY_MDS");
        n("CurrentGivenName", "Current given name", "MANDATORY_MDS");
        n("DateOfBirth", "Date of birth", "MANDATORY_MDS");
        n("BirthName", "Birth name", "OPTIONAL_MDS");
        n("PlaceOfBirth", "Place of birth", "OPTIONAL_MDS");
        n("CurrentAddress", "Current address", "OPTIONAL_MDS");
        n("Gender", "Gender", "OPTIONAL_MDS");
        l("LegalPersonIdentifier", "Legal person identifier", "MANDATORY_MDS");
        l("LegalName", "Legal name", "MANDATORY_MDS");
        l("LegalPersonAddress", "Legal person address", "OPTIONAL_MDS");
        l("VATRegistrationNumber", "VAT registration number", "OPTIONAL_MDS");
        l("TaxReference", "Tax reference", "OPTIONAL_MDS");
        l("D-2012-17-EUIdentifier", "EU identifier (Directive 2012/17/EU)", "OPTIONAL_MDS");
        l("LEI", "Legal Entity Identifier", "OPTIONAL_MDS");
        l("EORI", "Economic Operator Registration and Identification", "OPTIONAL_MDS");
        l("SEED", "System for Exchange of Excise Data", "OPTIONAL_MDS");
        l("SIC", "Standard Industrial Classification", "OPTIONAL_MDS");
    }

    private void n(String name, String human, String category) {
        add(NATURAL + name, name, human, category, EidasPersonType.NATURAL_PERSON);
    }

    private void l(String name, String human, String category) {
        add(LEGAL + name, name, human, category, EidasPersonType.LEGAL_PERSON);
    }

    private void add(String uri, String friendly, String human, String category, EidasPersonType type) {
        UUID id = UUID.nameUUIDFromBytes(uri.getBytes(StandardCharsets.UTF_8));
        attributes.add(new EidasAttribute(id, uri, friendly, human, category, type));
    }

    public List<EidasAttribute> all() {
        return List.copyOf(attributes);
    }

    public Optional<EidasAttribute> byId(UUID id) {
        return attributes.stream().filter(a -> a.id().equals(id)).findFirst();
    }

    /** Matches a name from an eIDAS document: the URI, the friendly name, or a URI ending in the friendly name. */
    public Optional<EidasAttribute> byName(String name) {
        if (name == null || name.isBlank()) {
            return Optional.empty();
        }
        String n = name.trim();
        String lower = n.toLowerCase(Locale.ROOT);
        return attributes.stream()
                .filter(a -> a.uri().equalsIgnoreCase(n)
                        || a.friendlyName().equalsIgnoreCase(n)
                        || lower.endsWith("/" + a.friendlyName().toLowerCase(Locale.ROOT))
                        || lower.endsWith(":" + a.friendlyName().toLowerCase(Locale.ROOT)))
                .findFirst();
    }
}
