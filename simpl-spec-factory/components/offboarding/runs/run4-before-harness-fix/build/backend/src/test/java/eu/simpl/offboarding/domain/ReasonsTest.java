package eu.simpl.offboarding.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReasonsTest {

    @Test
    void nullIsRequired() {
        assertThat(Reasons.problem(null)).contains("Member 'reason' is required");
    }

    @Test
    void lengthBounds() {
        assertThat(Reasons.problem("a".repeat(19))).isPresent();
        assertThat(Reasons.problem("a".repeat(20))).isEmpty();
        assertThat(Reasons.problem("a".repeat(2000))).isEmpty();
        assertThat(Reasons.problem("a".repeat(2001))).contains("Member 'reason' must have 20 to 2000 characters");
        assertThat(Reasons.problem("")).isPresent();
    }

    @Test
    void countsCodePoints() {
        String emoji = "😀";
        assertThat(Reasons.problem(emoji.repeat(20))).isEmpty();
        assertThat(Reasons.problem(emoji.repeat(19))).isPresent();
        assertThat(Reasons.problem(emoji.repeat(2000))).isEmpty();
        assertThat(Reasons.problem(emoji.repeat(2001))).isPresent();
    }

    @Test
    void onlyWhitespaceIsRejected() {
        assertThat(Reasons.problem(" ".repeat(30))).contains("Member 'reason' must not be only spaces");
        assertThat(Reasons.problem("   ﻿\t\n  ".repeat(5))).contains("Member 'reason' must not be only spaces");
        assertThat(Reasons.problem(" ".repeat(30) + "x")).isEmpty();
        assertThat(Reasons.problem(" ".repeat(30) + "x")).isEmpty();
    }

    @Test
    void constants() {
        assertThat(Reasons.MIN).isEqualTo(20);
        assertThat(Reasons.MAX).isEqualTo(2000);
    }
}
