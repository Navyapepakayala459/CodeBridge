package com.codebridge.agent;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SolutionGuardTest {
    private static final String REFERENCE = "n = int(input())\nbest = values[0]\nfor x in values[1:]:\n    if x > best:\n        best = max(best, x)\nprint(best)\n";

    @Test
    void allowsGuidance() {
        assertThat(SolutionGuard.check("What is the value of best before the loop starts?", REFERENCE, 2)).isEmpty();
    }

    @Test
    void rejectsLongCodeBlocksEvenWhenTheyAreNotClosed() {
        assertThat(SolutionGuard.check("Here:\n```java\na\nb\nc\nd\n", null, 3)).isPresent();
        assertThat(SolutionGuard.check("Here:\n```java\na\nb\n```", null, 3)).isEmpty();
    }

    @Test
    void rejectsLinesOfTheReferenceWithOtherSpacing() {
        assertThat(SolutionGuard.check("best=values[0]\nfor x in values[1:]:\n  best = max(best,x)", REFERENCE, 9)).isPresent();
    }
}
