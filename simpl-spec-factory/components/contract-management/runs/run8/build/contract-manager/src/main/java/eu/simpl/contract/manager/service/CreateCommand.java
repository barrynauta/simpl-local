package eu.simpl.contract.manager.service;

import java.util.UUID;

/**
 * The create call of D12 and D38.
 *
 * @param contractAgreementId agreement from the path
 * @param contractDefinitionId definition from the path
 * @param contractNegotiationId negotiation
 * @param assetId resource
 * @param providerId Provider
 * @param consumerId Consumer
 * @param contractOfferId connector offer reference
 * @param resourceName display name
 * @param providerName display name
 * @param consumerName display name
 * @param humanReadable human-readable version
 * @param hash offer hash
 */
public record CreateCommand(
        UUID contractAgreementId,
        String contractDefinitionId,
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
