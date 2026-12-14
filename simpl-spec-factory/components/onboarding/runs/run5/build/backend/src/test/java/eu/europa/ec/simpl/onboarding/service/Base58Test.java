package eu.europa.ec.simpl.onboarding.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class Base58Test {

    @Test
    void decodesBitcoinAlphabet() {
        assertThat(new String(Base58.decode("StV1DL6CwTryKyV"), StandardCharsets.US_ASCII))
                .isEqualTo("hello world");
        assertThat(Base58.decode("1112")).containsExactly(0, 0, 0, 1);
        assertThat(Base58.decode("")).isEmpty();
        assertThat(Base58.decode("8xtUs4eNBzu1eEkDdVLCYktyH5PS2YchwD5C8RYaYN8Q1wjjb5qGPszX1TJYxt9fa1"))
                .hasSize(48);
        assertThatThrownBy(() -> Base58.decode("0OIl")).isInstanceOf(IllegalArgumentException.class);
    }
}
