package eu.simpl.onboarding.service;

import eu.simpl.onboarding.store.RequestStore;
import eu.simpl.onboarding.store.RequestStore.RequestRow;
import eu.simpl.onboarding.web.ApiException;
import eu.simpl.onboarding.web.Caller;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Who reaches which request (D6): the NOTARY reaches every request, the APPLICANT only its own; an unknown id and
 * another applicant's id give the same 404.
 */
@Component
public class RequestAccess {

    static final String NOT_FOUND = "Onboarding request not found";

    private final RequestStore store;

    public RequestAccess(RequestStore store) {
        this.store = store;
    }

    public static boolean owns(Caller caller, RequestRow r) {
        return r.ownerSub().equals(caller.sub());
    }

    /** For operations open to NOTARY and APPLICANT. */
    public RequestRow visible(Caller caller, UUID id) {
        RequestRow r = store.find(id).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
        return check(caller, r, caller.isNotary());
    }

    /** For operations of the APPLICANT only: the caller must own the request. */
    public RequestRow owned(Caller caller, UUID id) {
        RequestRow r = store.find(id).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
        return check(caller, r, false);
    }

    /** The same checks on the row-locked request. */
    public RequestRow lockVisible(Caller caller, UUID id) {
        RequestRow r = store.lock(id).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
        return check(caller, r, caller.isNotary());
    }

    public RequestRow lockOwned(Caller caller, UUID id) {
        RequestRow r = store.lock(id).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
        return check(caller, r, false);
    }

    /** For NOTARY-only operations. */
    public RequestRow any(UUID id) {
        return store.find(id).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
    }

    public RequestRow lockAny(UUID id) {
        return store.lock(id).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
    }

    private static RequestRow check(Caller caller, RequestRow r, boolean seesAll) {
        if (!seesAll && !owns(caller, r)) {
            throw ApiException.notFound(NOT_FOUND);
        }
        return r;
    }
}
