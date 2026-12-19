package eu.simpl.contract.common;

import java.util.List;

/** A page of results: {items, page, size, totalItems} (D21, D36(13), D46). */
public record PageResponse<T>(List<T> items, int page, int size, long totalItems) {}
