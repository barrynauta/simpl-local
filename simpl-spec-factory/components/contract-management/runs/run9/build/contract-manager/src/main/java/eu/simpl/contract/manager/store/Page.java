package eu.simpl.contract.manager.store;

import java.util.List;

/** One page of a list (D21, D46). */
public record Page<T>(List<T> items, int page, int size, long totalItems) {}
