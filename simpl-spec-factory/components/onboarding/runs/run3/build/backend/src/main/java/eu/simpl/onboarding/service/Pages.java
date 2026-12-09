package eu.simpl.onboarding.service;

import eu.simpl.onboarding.web.Params;

/** Page metadata of paged lists (D16, D64). */
public final class Pages {

    private Pages() {}

    public static Obj metadata(Params.Page page, long total) {
        long totalPages = (total + page.size() - 1) / page.size();
        return new Obj()
                .with("size", (long) page.size())
                .with("number", (long) page.number())
                .with("totalElements", total)
                .with("totalPages", totalPages);
    }
}
