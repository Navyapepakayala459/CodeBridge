package com.codebridge.common;

import java.util.Arrays;
import java.util.stream.Collectors;

public final class Texts {
    private Texts() {}

    /** Ignores trailing spaces on each line and blank lines at the end, as most judges do. */
    public static String normalizeOutput(String text) {
        if (text == null) {
            return "";
        }
        return Arrays.stream(text.replace("\r\n", "\n").split("\n", -1))
                .map(String::stripTrailing).collect(Collectors.joining("\n")).stripTrailing();
    }

    public static String limit(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "\n... (shortened)";
    }

    /** PostgreSQL text columns cannot store the NUL character. */
    public static String clean(String text) {
        return text == null ? "" : text.replace("\u0000", "");
    }
}
