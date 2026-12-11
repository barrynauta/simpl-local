package eu.europa.ec.simpl.onboarding.service;

import eu.europa.ec.simpl.onboarding.api.dto.Dtos.EidasAttributeDto;
import eu.europa.ec.simpl.onboarding.domain.EidasPersonType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * The eIDAS attribute catalogue shipped with the component (D24). Names and URIs follow the public eIDAS SAML Attribute
 * Profile v1.2; the ids are fixed so rules keep pointing at the same attribute across restarts.
 */
@Component
public class EidasCatalogue {

    private static final String NP = "http://eidas.europa.eu/attributes/naturalperson/";
    private static final String LP = "http://eidas.europa.eu/attributes/legalperson/";

    private final List<EidasAttributeDto> all = new ArrayList<>();

    public EidasCatalogue() {
        add(1, NP + "PersonIdentifier", "PersonIdentifier", "Unique Identifier", "MANDATORY_MDS", true);
        add(2, NP + "CurrentFamilyName", "FamilyName", "Current Family Name", "MANDATORY_MDS", true);
        add(3, NP + "CurrentGivenName", "FirstName", "Current First Name(s)", "MANDATORY_MDS", true);
        add(4, NP + "DateOfBirth", "DateOfBirth", "Date of Birth", "MANDATORY_MDS", true);
        add(5, NP + "BirthName", "BirthName", "Birth Name", "OPTIONAL_MDS", true);
        add(6, NP + "PlaceOfBirth", "PlaceOfBirth", "Place of Birth", "OPTIONAL_MDS", true);
        add(7, NP + "CurrentAddress", "CurrentAddress", "Current Address", "OPTIONAL_MDS", true);
        add(8, NP + "Gender", "Gender", "Gender", "OPTIONAL_MDS", true);
        add(9, NP + "CountryOfBirth", "CountryOfBirth", "Country of Birth", "OPTIONAL_MDS", true);
        add(10, NP + "CountryOfResidence", "CountryOfResidence", "Country of Residence", "COMMON", true);
        add(11, NP + "Nationality", "Nationality", "Nationality", "COMMON", true);
        add(12, NP + "EmailAddress", "EmailAddress", "E-mail Address", "COMMON", true);
        add(13, NP + "PhoneNumber", "PhoneNumber", "Phone Number", "SECTOR_SPECIFIC", true);
        add(
                14,
                LP + "LegalPersonIdentifier",
                "LegalPersonIdentifier",
                "Legal Person Identifier",
                "MANDATORY_MDS",
                false);
        add(15, LP + "LegalName", "LegalName", "Legal Name", "MANDATORY_MDS", false);
        add(16, LP + "LegalPersonAddress", "LegalAddress", "Legal Address", "OPTIONAL_MDS", false);
        add(17, LP + "VATRegistrationNumber", "VATRegistration", "VAT Registration Number", "OPTIONAL_MDS", false);
        add(18, LP + "TaxReference", "TaxReference", "Tax Reference", "OPTIONAL_MDS", false);
        add(19, LP + "D-2012-17-EUIdentifier", "D-2012-17-EUIdentifier", "EU Identifier", "OPTIONAL_MDS", false);
        add(20, LP + "LEI", "LEI", "Legal Entity Identifier", "OPTIONAL_MDS", false);
        add(21, LP + "EORI", "EORI", "EORI Number", "OPTIONAL_MDS", false);
        add(22, LP + "SEED", "SEED", "SEED Number", "OPTIONAL_MDS", false);
        add(23, LP + "SIC", "SIC", "Standard Industrial Classification", "OPTIONAL_MDS", false);
    }

    private void add(int n, String uri, String friendly, String human, String category, boolean natural) {
        UUID id = UUID.fromString(String.format("7e1d0c2a-5b3f-4e6a-9d1c-0eda5a7a%04d", n));
        all.add(new EidasAttributeDto(
                id,
                uri,
                friendly,
                human,
                category,
                natural ? EidasPersonType.NATURAL_PERSON : EidasPersonType.LEGAL_PERSON));
    }

    public List<EidasAttributeDto> all() {
        return List.copyOf(all);
    }

    public Optional<EidasAttributeDto> byId(UUID id) {
        return all.stream().filter(a -> a.id().equals(id)).findFirst();
    }

    /** Finds an attribute by friendly name, URI or the last URI segment, ignoring case. */
    public Optional<EidasAttributeDto> byName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        String n = name.trim().toLowerCase(Locale.ROOT);
        return all.stream()
                .filter(a -> a.friendlyName().toLowerCase(Locale.ROOT).equals(n)
                        || a.uri().toLowerCase(Locale.ROOT).equals(n)
                        || a.uri()
                                .substring(a.uri().lastIndexOf('/') + 1)
                                .toLowerCase(Locale.ROOT)
                                .equals(n))
                .findFirst();
    }
}
