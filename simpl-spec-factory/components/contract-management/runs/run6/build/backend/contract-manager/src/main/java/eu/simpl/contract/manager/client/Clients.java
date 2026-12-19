package eu.simpl.contract.manager.client;

import eu.simpl.contract.common.Neighbour;
import eu.simpl.contract.common.NeighbourFactory;
import eu.simpl.contract.manager.config.CmProperties;
import org.springframework.stereotype.Component;

/** The neighbours of the Contract Manager (E6), each with its own circuit breaker (D32). */
@Component
public class Clients {

    private final Neighbour connector;
    private final Neighbour vcIssuer;
    private final Neighbour signer;
    private final Neighbour wallet;
    private final Neighbour counterparty;
    private final Neighbour consent;
    private final Neighbour participants;
    private final Neighbour uiBackend;

    public Clients(NeighbourFactory factory, CmProperties p) {
        this.connector = factory.create("connector", p.connectorUrl(), null);
        this.vcIssuer = factory.create("vc-issuer", p.vcIssuerUrl(), null);
        this.signer = factory.create("signer", p.signerUrl(), null);
        this.wallet = factory.create("wallet", p.walletUrl(), null);
        this.counterparty = factory.create("counterparty", p.counterpartyUrl(), p.counterpartyApiKey());
        this.consent = factory.create("consent", p.consentUrl(), null);
        this.participants = factory.create("participant-directory", p.participantDirectoryUrl(), null);
        this.uiBackend = factory.create("contract-ui", p.contractUiUrl(), p.uiApiKey());
    }

    public Neighbour connector() {
        return connector;
    }

    public Neighbour vcIssuer() {
        return vcIssuer;
    }

    public Neighbour signer() {
        return signer;
    }

    public Neighbour wallet() {
        return wallet;
    }

    public Neighbour counterparty() {
        return counterparty;
    }

    public Neighbour consent() {
        return consent;
    }

    public Neighbour participants() {
        return participants;
    }

    public Neighbour uiBackend() {
        return uiBackend;
    }
}
