package eu.simpl.contract.manager.service;

import eu.simpl.contract.common.client.NeighbourClient;

/** The neighbours of decision E6, each with its own breakers. */
public record Neighbours(
        NeighbourClient connector,
        NeighbourClient vcIssuer,
        NeighbourClient signer,
        NeighbourClient wallet,
        NeighbourClient counterparty,
        NeighbourClient consent,
        NeighbourClient participants,
        NeighbourClient contractUi) {}
