package eu.europa.ec.simpl.domebridge.domain;

import java.util.List;
import java.util.Map;

/**
 * An offering that DOME holds, translated from TMF620. Never stored (D37).
 *
 * @param providerContacts the contact points as DOME gives them, null when it gives none (A18)
 * @param properties the fields of the DOME search schema, as strings
 */
public record DomeOffering(
        String id,
        String name,
        String description,
        String href,
        List<Map<String, Object>> providerContacts,
        Map<String, String> properties) {}
