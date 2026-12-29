package com.codebridge.agent;

import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Rule-based check on texts that go to the student. The prompt already forbids full solutions, and this check
 * catches answers that contain one anyway.
 */
public final class SolutionGuard {
    private static final Pattern CODE_BLOCK = Pattern.compile("```[^\\n]*\\n(.*?)(```|\\z)", Pattern.DOTALL);
    private static final int MIN_LINE = 10;

    private SolutionGuard() {}

    /** Returns a complaint when the text gives too much away. */
    public static Optional<String> check(String text, String reference, int maxCodeLines) {
        var blocks = CODE_BLOCK.matcher(text);
        int codeLines = 0;
        while (blocks.find()) {
            codeLines += (int) blocks.group(1).lines().filter(l -> !l.isBlank()).count();
        }
        if (codeLines > maxCodeLines) {
            return Optional.of("it contains too much code. Give guidance instead of a solution.");
        }
        if (reference == null || reference.isBlank()) {
            return Optional.empty();
        }
        Set<String> secret = meaningfulLines(reference);
        Set<String> given = meaningfulLines(text);
        long shared = secret.stream().filter(given::contains).count();
        if (shared >= 3 || (shared >= 2 && shared * 2 >= secret.size())) {
            return Optional.of("it reveals lines of the reference solution. Give guidance instead.");
        }
        return Optional.empty();
    }

    private static Set<String> meaningfulLines(String text) {
        return Arrays.stream(text.split("\n")).map(l -> l.replaceAll("[\\s;`]+", ""))
                .filter(l -> l.length() >= MIN_LINE && !l.startsWith("import") && !l.startsWith("from") && !l.contains("input()"))
                .collect(Collectors.toSet());
    }
}
