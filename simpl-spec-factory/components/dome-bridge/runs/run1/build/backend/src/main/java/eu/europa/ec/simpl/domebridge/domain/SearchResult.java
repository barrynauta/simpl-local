package eu.europa.ec.simpl.domebridge.domain;

import java.util.List;

/** One page of DOME offerings, with the criteria DOME could not take (DOME-R27). */
public record SearchResult(
        List<DomeOffering> offerings, long total, int page, int size, List<String> unsupportedCriteria) {}
