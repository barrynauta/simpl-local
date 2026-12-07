package eu.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class FiltersTest {

    @Test
    void acceptHeaderRules() {
        assertThat(Filters.RequestGuard.acceptable(null)).isTrue();
        assertThat(Filters.RequestGuard.acceptable(Collections.enumeration(List.of()))).isTrue();
        assertThat(Filters.RequestGuard.acceptable(Collections.enumeration(List.of("*/*")))).isTrue();
        assertThat(Filters.RequestGuard.acceptable(Collections.enumeration(List.of("application/problem+json")))).isTrue();
        assertThat(Filters.RequestGuard.acceptable(Collections.enumeration(List.of("text/html")))).isFalse();
        assertThat(Filters.RequestGuard.acceptable(Collections.enumeration(List.of("application/json;q=0")))).isFalse();
        assertThat(Filters.RequestGuard.acceptable(Collections.enumeration(List.of("???")))).isFalse();
    }

    @Test
    void contentTypeAndBodyRules() throws Exception {
        assertThat(Filters.RequestGuard.isJson("application/json; charset=utf-8")).isTrue();
        assertThat(Filters.RequestGuard.isJson("text/plain")).isFalse();
        assertThat(Filters.RequestGuard.isJson(null)).isFalse();
        assertThat(Filters.RequestGuard.isJson("not a type")).isFalse();
        assertThat(Filters.RequestGuard.readBounded(new ByteArrayInputStream(new byte[10]), 10)).hasSize(10);
        assertThat(Filters.RequestGuard.readBounded(new ByteArrayInputStream(new byte[11]), 10)).isNull();
        assertThat(Filters.RequestGuard.takesBody("/v1/participants/x/offboardings")).isTrue();
        assertThat(Filters.RequestGuard.takesBody("/v1/participants/x/forcedOffboardingRequests/y/confirmation")).isFalse();
    }
}
