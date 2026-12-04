package eu.simpl.onboarding.request;

import eu.simpl.onboarding.common.ApiException;
import eu.simpl.onboarding.common.Messages;
import eu.simpl.onboarding.persistence.RequestEntity;
import eu.simpl.onboarding.persistence.RequestRepository;
import eu.simpl.onboarding.security.CurrentUser;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Whose requests a caller reaches (decision D6): the NOTARY every request, the APPLICANT only the requests it created.
 * Not existing and not owned answer the same 404 with the same detail, so existence is never revealed.
 */
@Component
public class RequestAccess {

    private final RequestRepository requests;

    public RequestAccess(RequestRepository requests) {
        this.requests = requests;
    }

    /**
     * Loads a request the caller may reach.
     *
     * @param id the request id
     * @param user the caller
     * @return the request
     * @throws ApiException 404 when the request does not exist or is not reachable
     */
    public RequestEntity load(UUID id, CurrentUser user) {
        RequestEntity request =
                requests.findById(id).orElseThrow(() -> ApiException.notFound(Messages.REQUEST_NOT_FOUND));
        if (!user.isNotary() && !request.getOwnerSub().equals(user.sub())) {
            throw ApiException.notFound(Messages.REQUEST_NOT_FOUND);
        }
        return request;
    }

    /**
     * Loads a request for an operation that only its owner (an APPLICANT) may do.
     *
     * @param id the request id
     * @param user the caller
     * @return the request
     */
    public RequestEntity loadOwned(UUID id, CurrentUser user) {
        RequestEntity request =
                requests.findById(id).orElseThrow(() -> ApiException.notFound(Messages.REQUEST_NOT_FOUND));
        if (!request.getOwnerSub().equals(user.sub())) {
            throw ApiException.notFound(Messages.REQUEST_NOT_FOUND);
        }
        return request;
    }

    /**
     * Loads a request for a NOTARY operation.
     *
     * @param id the request id
     * @return the request
     */
    public RequestEntity loadAny(UUID id) {
        return requests.findById(id).orElseThrow(() -> ApiException.notFound(Messages.REQUEST_NOT_FOUND));
    }
}
