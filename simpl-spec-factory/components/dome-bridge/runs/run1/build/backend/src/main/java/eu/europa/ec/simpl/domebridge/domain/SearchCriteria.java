package eu.europa.ec.simpl.domebridge.domain;

import java.util.Map;

/** A search of the Query Mapper Adapter, in the language of the Bridge. */
public record SearchCriteria(String text, Map<String, String> filters, int page, int size) {}
