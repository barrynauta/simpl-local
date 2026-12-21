package eu.simpl.contract.manager.config;

/**
 * The credential of the outgoing counter-party channel (D65).
 *
 * @param value the key
 */
public record CounterpartyKey(String value) {
    @Override
    public String toString() {
        return "CounterpartyKey[***]";
    }
}
