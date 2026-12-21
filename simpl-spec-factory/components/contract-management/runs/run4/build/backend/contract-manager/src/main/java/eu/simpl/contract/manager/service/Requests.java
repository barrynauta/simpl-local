package eu.simpl.contract.manager.service;

import eu.simpl.contract.manager.domain.LifecycleAction;
import java.util.UUID;

/** Validated request bodies of the Contract Manager operations. */
public final class Requests {

    private Requests() {}

    /** POST /agreements/{contractNegotiationId}/search (D11). */
    public record Search(
            String consumerId,
            String assetId,
            String contractAgreementId,
            String contractDefinitionId,
            String providerId) {}

    /** POST .../create (D12, D38). */
    public record Create(
            String contractNegotiationId,
            String assetId,
            String providerId,
            String consumerId,
            String contractOfferId,
            String resourceName,
            String providerName,
            String consumerName,
            String humanReadable,
            String hash) {}

    /** POST /contractOffers/{contractNegotiationId} (D12). */
    public record Offer(
            String humanReadable,
            String hash,
            String assetId,
            String providerId,
            String consumerId,
            String contractAgreementId,
            String resourceName,
            String providerName,
            String consumerName) {}

    /** POST /usageContracts/{id}/lifecycleMessages (D22, D44). */
    public record LifecycleMessage(UUID messageId, LifecycleAction action, String reason, String senderId) {}
}
