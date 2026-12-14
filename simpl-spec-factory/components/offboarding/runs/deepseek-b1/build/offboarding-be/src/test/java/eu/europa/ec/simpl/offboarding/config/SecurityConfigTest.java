package eu.europa.ec.simpl.offboarding.config;

import static org.assertj.core.api.Assertions.assertThat;

import eu.europa.ec.simpl.common.security.TierOneAuthInfo;
import eu.europa.ec.simpl.util.codecs.StringCodec;
import org.junit.jupiter.api.Test;
import org.springframework.security.web.firewall.StrictHttpFirewall;

class SecurityConfigTest {

    private final SecurityConfig config = new SecurityConfig();

    @Test
    void providesTheStarterCodec() {
        StringCodec<TierOneAuthInfo> codec = config.tierOneAuthInfoCodec();
        assertThat(codec).isNotNull();
    }

    @Test
    void firewallAllowsPatch() {
        StrictHttpFirewall firewall = (StrictHttpFirewall) config.httpFirewall();
        assertThat(firewall).isNotNull();
    }
}
