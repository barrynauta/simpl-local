package eu.simpl.contract.ui;

import eu.simpl.contract.common.outbound.HttpAnswer;
import eu.simpl.contract.common.outbound.Outbound;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;

/** Calls the Contract Manager PATCH /contractOffers/{id}/{accept|reject} with the UI backend key (D8, D50). */
@Component
public class ContractManagerClient {
    public static final String NEIGHBOUR = "contract-manager";
    private final Outbound http;
    private final String baseUrl;
    private final String apiKey;

    public ContractManagerClient(
            Outbound http,
            @Value("${app.contract-manager-url}") String baseUrl,
            @Value("${app.contract-manager-api-key}") String apiKey) {
        this.http = http;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.apiKey = apiKey;
    }

    /** The status of the Contract Manager's answer; DependencyException when it failed or did not answer. */
    public int decide(String contractNegotiationId, boolean accept) {
        String url = baseUrl + "/contractOffers/" + contractNegotiationId + "/" + (accept ? "accept" : "reject");
        HttpAnswer a = http.call(NEIGHBOUR, HttpMethod.PATCH, url, null, Map.of("X-Api-Key", apiKey));
        return a.status();
    }
}
