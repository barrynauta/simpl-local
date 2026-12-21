package eu.simpl.contract.manager.service;

import eu.simpl.contract.manager.domain.UsageContract;
import tools.jackson.databind.node.ObjectNode;

/** credentialSubject of a usage contract VC, from the own record only (D17, D66, SEC-X02). */
final class Subjects {

    private Subjects() {}

    static ObjectNode consumer(Json json, UsageContract c) {
        ObjectNode subject = json.object();
        putIf(subject, "contractNegotiationId", c.contractNegotiationId);
        putIf(subject, "assetId", c.assetId);
        putIf(subject, "providerId", c.providerId);
        putIf(subject, "consumerId", c.consumerId);
        putIf(subject, "offerHash", c.offerHash);
        return subject;
    }

    static ObjectNode provider(Json json, UsageContract c) {
        ObjectNode subject = consumer(json, c);
        putIf(subject, "contractAgreementId", c.contractAgreementId);
        return subject;
    }

    private static void putIf(ObjectNode node, String name, String value) {
        if (value != null) {
            node.put(name, value);
        }
    }
}
