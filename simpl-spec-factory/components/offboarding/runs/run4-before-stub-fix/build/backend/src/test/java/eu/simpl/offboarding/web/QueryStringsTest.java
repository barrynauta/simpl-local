package eu.simpl.offboarding.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class QueryStringsTest {

    private static final String LIST = "listForcedOffboardingRequests";

    @Test
    void emptyIsFine() {
        assertThat(QueryStrings.problem(null, LIST)).isNull();
        assertThat(QueryStrings.problem("", LIST)).isNull();
        assertThat(QueryStrings.problem("&&", LIST)).isNull();
    }

    @Test
    void validStates() {
        assertThat(QueryStrings.problem("states=PENDING&states=EXPIRED&other=1", LIST)).isNull();
        assertThat(QueryStrings.problem("states=CONFIRMED", LIST)).isNull();
        assertThat(QueryStrings.problem("states=CANCELLED", LIST)).isNull();
    }

    @Test
    void invalidStateValue() {
        assertThat(QueryStrings.problem("states=pending", LIST)).contains("'states'");
        assertThat(QueryStrings.problem("states", LIST)).contains("'states'");
        assertThat(QueryStrings.problem("states=NOPE", "getOffboarding")).isNull();
        assertThat(QueryStrings.problem("states=NOPE", null)).isNull();
    }

    @Test
    void badEncodingAndNames() {
        assertThat(QueryStrings.problem("a=%zz", LIST)).isEqualTo("The query string is not valid");
        assertThat(QueryStrings.problem("%zz=1", LIST)).isEqualTo("The query string is not valid");
        assertThat(QueryStrings.problem("=1", LIST)).isEqualTo("The query string has a parameter without a name");
        assertThat(QueryStrings.problem("a=%C3%28", LIST)).isEqualTo("The query string is not valid");
        assertThat(QueryStrings.problem("a=%C3%A9", LIST)).isNull();
        assertThat(QueryStrings.problem("a=é", LIST)).isEqualTo("The query string is not valid");
    }

    @Test
    void statesValues() {
        assertThat(QueryStrings.states(null)).isEmpty();
        assertThat(QueryStrings.states("")).isEmpty();
        assertThat(QueryStrings.states("states=PENDING&x=1&states=EXPIRED&=PENDING&state=CONFIRMED"))
                .containsExactly("PENDING", "EXPIRED");
        assertThat(QueryStrings.states("st%61tes=CANCELLED")).containsExactly("CANCELLED");
    }

    @Test
    void decode() {
        assertThat(QueryStrings.decode("a+b%20c")).isEqualTo("a b c");
        assertThat(QueryStrings.decode("%41")).isEqualTo("A");
        assertThat(QueryStrings.decode("%4")).isNull();
        assertThat(QueryStrings.decode("%")).isNull();
        assertThat(QueryStrings.decode("%4g")).isNull();
        assertThat(QueryStrings.decode("%g4")).isNull();
        assertThat(QueryStrings.decode("abc%41")).isEqualTo("abcA");
        assertThat(QueryStrings.decode("")).isEmpty();
        assertThat(QueryStrings.decode("%ff")).isNull();
        assertThat(QueryStrings.decode("é")).isNull();
        assertThat(QueryStrings.decode("\u007f")).isEqualTo("\u007f");
    }
}
