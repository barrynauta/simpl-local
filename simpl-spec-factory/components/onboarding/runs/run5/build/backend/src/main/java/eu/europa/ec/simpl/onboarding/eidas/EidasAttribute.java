package eu.europa.ec.simpl.onboarding.eidas;

import eu.europa.ec.simpl.onboarding.domain.EidasPersonType;
import java.util.UUID;

/** One entry of the eIDAS attribute catalogue (OpenAPI EidasAttribute). */
public record EidasAttribute(
        UUID id,
        String uri,
        String friendlyName,
        String humanReadableName,
        String category,
        EidasPersonType personType) {}
