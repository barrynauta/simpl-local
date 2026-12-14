package eu.europa.ec.simpl.offboarding.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import eu.europa.ec.simpl.offboarding.config.OffboardingProperties;
import eu.europa.ec.simpl.offboarding.observability.RequestContext;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.net.InetAddress;
import java.net.Socket;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import javax.net.ssl.SSLEngine;
import javax.net.ssl.X509ExtendedTrustManager;
import org.junit.jupiter.api.Test;

class AgentHttpClientTest {

    private static AgentHttpClient client(
            OffboardingProperties props, AddressChecker addressChecker, AgentCircuitBreaker breaker) {
        return new AgentHttpClient(
                props, new RequestContext(), new ObjectMapper().findAndRegisterModules(), addressChecker, breaker);
    }

    @Test
    void returnsNullWhenTheHostSuffixIsNotAllowed() {
        OffboardingProperties props = new OffboardingProperties();
        props.setAllowedAgentSuffixes(List.of(".dataspace.example"));
        AgentHttpClient client = client(props, new AddressChecker(), new AgentCircuitBreaker(props));
        assertThat(client.getActiveContractSummary("evil.example.com", Set.of()))
                .isNull();
    }

    @Test
    void returnsNullWhenNoSuffixesAreAllowed() {
        OffboardingProperties props = new OffboardingProperties();
        props.setAllowedAgentSuffixes(List.of());
        AgentHttpClient client = client(props, new AddressChecker(), new AgentCircuitBreaker(props));
        assertThat(client.getActiveContractSummary("agent.dataspace.example", Set.of()))
                .isNull();
    }

    @Test
    void returnsNullWhenTheHostDoesNotResolve() {
        OffboardingProperties props = new OffboardingProperties();
        props.setAllowedAgentSuffixes(List.of(".invalid"));
        AgentHttpClient client = client(props, new AddressChecker(), new AgentCircuitBreaker(props));
        assertThat(client.getActiveContractSummary("no-such-host.invalid", Set.of()))
                .isNull();
    }

    @Test
    void returnsNullWhenTheHostResolvesToALoopbackAddress() {
        OffboardingProperties props = new OffboardingProperties();
        props.setAllowedAgentSuffixes(List.of("localhost"));
        AgentHttpClient client = client(props, new AddressChecker(), new AgentCircuitBreaker(props));
        assertThat(client.getActiveContractSummary("localhost", Set.of())).isNull();
    }

    @Test
    void returnsNullWhenTheHostResolvesToAPrivateAddress() {
        OffboardingProperties props = new OffboardingProperties();
        props.setAllowedAgentSuffixes(List.of("10.0.0.1"));
        AgentHttpClient client = client(props, new AddressChecker(), new AgentCircuitBreaker(props));
        assertThat(client.getActiveContractSummary("10.0.0.1", Set.of())).isNull();
    }

    @Test
    void returnsNullWhenTheCircuitBreakerIsOpen() {
        OffboardingProperties props = new OffboardingProperties();
        props.setAllowedAgentSuffixes(List.of("localhost"));
        AddressChecker addressChecker = mock(AddressChecker.class);
        when(addressChecker.isAllowed(any(InetAddress.class))).thenReturn(true);
        AgentCircuitBreaker breaker = mock(AgentCircuitBreaker.class);
        when(breaker.isOpen("localhost")).thenReturn(true);
        AgentHttpClient client = client(props, addressChecker, breaker);
        assertThat(client.getActiveContractSummary("localhost", Set.of())).isNull();
        verify(breaker).isOpen("localhost");
    }

    @Test
    void recordsABreakerFailureWhenTheConnectionFailsAfterRetries() {
        OffboardingProperties props = new OffboardingProperties();
        props.setAllowedAgentSuffixes(List.of("localhost"));
        props.setCallTimeout(Duration.ofSeconds(2));
        props.setRetryWaits(List.of(Duration.ZERO, Duration.ZERO));
        AddressChecker addressChecker = mock(AddressChecker.class);
        when(addressChecker.isAllowed(any(InetAddress.class))).thenReturn(true);
        AgentCircuitBreaker breaker = mock(AgentCircuitBreaker.class);
        when(breaker.isOpen(anyString())).thenReturn(false);
        AgentHttpClient client = client(props, addressChecker, breaker);
        assertThat(client.getActiveContractSummary("localhost", Set.of())).isNull();
        verify(breaker).failure("localhost");
    }

    @Test
    void capturingTrustManagerRecordsTheLeafAndDelegatesEachCheck() throws Exception {
        X509ExtendedTrustManager delegate = mock(X509ExtendedTrustManager.class);
        X509Certificate leaf = mock(X509Certificate.class);
        X509Certificate[] chain = new X509Certificate[] {leaf};
        Object capturing = newCapturingTrustManager(new X509ExtendedTrustManager[] {delegate});

        invoke(capturing, "checkServerTrusted", new Class<?>[] {X509Certificate[].class, String.class}, chain, "RSA");
        invoke(capturing, "checkClientTrusted", new Class<?>[] {X509Certificate[].class, String.class}, chain, "RSA");
        SSLEngine engine = mock(SSLEngine.class);
        invoke(
                capturing,
                "checkServerTrusted",
                new Class<?>[] {X509Certificate[].class, String.class, SSLEngine.class},
                chain,
                "RSA",
                engine);
        invoke(
                capturing,
                "checkClientTrusted",
                new Class<?>[] {X509Certificate[].class, String.class, SSLEngine.class},
                chain,
                "RSA",
                engine);
        Socket socket = mock(Socket.class);
        invoke(
                capturing,
                "checkServerTrusted",
                new Class<?>[] {X509Certificate[].class, String.class, Socket.class},
                chain,
                "RSA",
                socket);
        invoke(
                capturing,
                "checkClientTrusted",
                new Class<?>[] {X509Certificate[].class, String.class, Socket.class},
                chain,
                "RSA",
                socket);

        assertThat(leaf(capturing)).isSameAs(leaf);

        verify(delegate).checkServerTrusted(chain, "RSA");
        verify(delegate).checkClientTrusted(chain, "RSA");
        verify(delegate).checkServerTrusted(chain, "RSA", engine);
        verify(delegate).checkClientTrusted(chain, "RSA", engine);
        verify(delegate).checkServerTrusted(chain, "RSA", socket);
        verify(delegate).checkClientTrusted(chain, "RSA", socket);
    }

    @Test
    void capturingTrustManagerLeavesTheLeafEmptyForMissingChains() throws Exception {
        X509ExtendedTrustManager delegate = mock(X509ExtendedTrustManager.class);
        Object capturing = newCapturingTrustManager(new X509ExtendedTrustManager[] {delegate});

        invoke(
                capturing,
                "checkServerTrusted",
                new Class<?>[] {X509Certificate[].class, String.class},
                new X509Certificate[0],
                "RSA");
        assertThat(leaf(capturing)).isNull();

        invoke(capturing, "checkServerTrusted", new Class<?>[] {X509Certificate[].class, String.class}, null, "RSA");
        assertThat(leaf(capturing)).isNull();
    }

    @Test
    void capturingTrustManagerUsesTheFirstDelegateForAcceptedIssuers() throws Exception {
        X509ExtendedTrustManager delegate = mock(X509ExtendedTrustManager.class);
        X509Certificate[] issuers = new X509Certificate[0];
        when(delegate.getAcceptedIssuers()).thenReturn(issuers);
        Object capturing = newCapturingTrustManager(new X509ExtendedTrustManager[] {delegate});
        Object result = invoke(capturing, "getAcceptedIssuers", new Class<?>[0]);
        assertThat(result).isSameAs(issuers);
    }

    @Test
    void capturingTrustManagerReturnsNoIssuersWithoutDelegates() throws Exception {
        Object capturing = newCapturingTrustManager(new X509ExtendedTrustManager[0]);
        Object result = invoke(capturing, "getAcceptedIssuers", new Class<?>[0]);
        assertThat((X509Certificate[]) result).isEmpty();
    }

    private static Object newCapturingTrustManager(X509ExtendedTrustManager[] delegates) throws Exception {
        Class<?> ctmClass =
                Class.forName("eu.europa.ec.simpl.offboarding.client.AgentHttpClient$CapturingTrustManager");
        Constructor<?> ctor = ctmClass.getDeclaredConstructor(X509ExtendedTrustManager[].class);
        ctor.setAccessible(true);
        return ctor.newInstance((Object) delegates);
    }

    private static Object invoke(Object target, String name, Class<?>[] parameterTypes, Object... args)
            throws Exception {
        Method method = target.getClass().getDeclaredMethod(name, parameterTypes);
        method.setAccessible(true);
        return method.invoke(target, args);
    }

    private static X509Certificate leaf(Object capturing) throws Exception {
        return (X509Certificate) invoke(capturing, "leaf", new Class<?>[0]);
    }
}
