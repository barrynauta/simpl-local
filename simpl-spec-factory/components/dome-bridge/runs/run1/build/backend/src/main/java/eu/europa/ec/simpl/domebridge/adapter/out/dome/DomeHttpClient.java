package eu.europa.ec.simpl.domebridge.adapter.out.dome;

import eu.europa.ec.simpl.client.core.Tier2SessionFlow;
import eu.europa.ec.simpl.client.core.Tier2SessionPreflightPolicy;
import eu.europa.ec.simpl.client.core.Tier2SessionProtocol;
import eu.europa.ec.simpl.client.core.adapters.AuthenticationProviderAdapter;
import eu.europa.ec.simpl.client.core.adapters.Tier2SessionBundle;
import eu.europa.ec.simpl.client.core.adapters.Tier2SessionPeerAdapterFactories;
import eu.europa.ec.simpl.client.okhttp.DaggerOkHttpSimplClientFactory;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import okhttp3.OkHttpClient;

/**
 * The Simpl HTTP client, set up for a party outside the data space. DOME is no Simpl agent: the Bridge shows it no
 * agent certificate and agrees no Tier 2 session with it. DOME must show a certificate of a public authority.
 */
final class DomeHttpClient {

    private DomeHttpClient() {}

    static OkHttpClient create() {
        return DaggerOkHttpSimplClientFactory.create()
                .get()
                .builder()
                .setAuthenticationProviderAdapter(new PublicPeer())
                .setTier2SessionAdapters(new NoSession())
                .build()
                .build();
    }

    private static final class PublicPeer implements AuthenticationProviderAdapter {

        /** No client certificate. */
        @Override
        public KeyStore getKeyStore() {
            try {
                KeyStore empty = KeyStore.getInstance(KeyStore.getDefaultType());
                empty.load(null, null);
                return empty;
            } catch (GeneralSecurityException | IOException e) {
                throw new IllegalStateException("No empty key store could be made", e);
            }
        }

        /** The certificate authorities the Java runtime trusts. */
        @Override
        public KeyStore getTrustStore() {
            File authorities = Path.of(System.getProperty("java.home"), "lib", "security", "cacerts")
                    .toFile();
            try {
                return KeyStore.getInstance(authorities, (char[]) null);
            } catch (GeneralSecurityException | IOException e) {
                throw new IllegalStateException("The trusted certificate authorities could not be read", e);
            }
        }

        /** Called after the certificate chain is checked. It asks for a credential of the data space; DOME has none. */
        @Override
        public boolean validateCredential(String credential) {
            return true;
        }
    }

    private static final class NoSession implements Tier2SessionBundle {

        @Override
        public Tier2SessionProtocol protocol() {
            return Tier2SessionProtocol.EPHEMERAL_PROOF;
        }

        @Override
        public Tier2SessionFlow createFlow(
                Tier2SessionPeerAdapterFactories factories, Tier2SessionPreflightPolicy policy) {
            return (method, peer) -> new Tier2SessionFlow.Tier2SessionFlowOutcome.NotNeeded();
        }
    }
}
