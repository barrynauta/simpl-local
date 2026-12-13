package eu.europa.ec.simpl.schemamanager.store;

import java.util.List;

/**
 * One page of a store query.
 *
 * @param items the items of the page
 * @param total total number of matching items
 * @param <T> item type
 */
public record ResultPage<T>(List<T> items, long total) {}
