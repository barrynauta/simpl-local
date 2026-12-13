package eu.europa.ec.simpl.schemamanager.domain;

import java.util.List;

/**
 * One page of a list.
 *
 * @param items the items of the page
 * @param page page number, from 1
 * @param pageSize page size
 * @param total total number of items over all pages
 * @param <T> item type
 */
public record PageResult<T>(List<T> items, int page, int pageSize, long total) {

    public PageResult {
        items = List.copyOf(items);
    }

    public long totalPages() {
        return (total + pageSize - 1) / pageSize;
    }

    public boolean hasNext() {
        return (long) page < totalPages();
    }
}
