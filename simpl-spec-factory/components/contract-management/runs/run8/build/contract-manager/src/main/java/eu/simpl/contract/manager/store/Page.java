package eu.simpl.contract.manager.store;

import java.util.List;

/**
 * One page of a list and the total number of matches.
 *
 * @param items the items
 * @param totalItems all matches
 * @param <T> item type
 */
public record Page<T>(List<T> items, long totalItems) {}
