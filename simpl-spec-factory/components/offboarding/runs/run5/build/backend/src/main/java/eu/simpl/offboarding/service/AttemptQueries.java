package eu.simpl.offboarding.service;

import eu.simpl.offboarding.store.Store;
import eu.simpl.offboarding.store.StoreUnavailable;
import eu.simpl.offboarding.web.ApiException;
import eu.simpl.offboarding.web.ProblemType;
import java.util.UUID;
import org.springframework.stereotype.Service;
import tools.jackson.databind.node.ObjectNode;

/** getOffboarding (AD-12, C18): only ended attempts of this participant. */
@Service
public class AttemptQueries {
  private final Store store;

  public AttemptQueries(Store store) {
    this.store = store;
  }

  public ObjectNode get(UUID pid, UUID attemptId) {
    try {
      return store.find(pid, attemptId).map(AttemptJson::of).orElseThrow(() ->
          new ApiException(ProblemType.RESOURCE_NOT_FOUND, "The off-boarding attempt does not exist"));
    } catch (StoreUnavailable e) {
      throw new ApiException(ProblemType.DEPENDENCY_UNAVAILABLE, "The store of the Offboarding service is unavailable");
    }
  }
}
