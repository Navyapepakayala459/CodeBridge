package com.codebridge.agent;

import java.util.Locale;
import org.springframework.stereotype.Component;

/** Agent component 9. Compares the estimated complexity of the code with the expected one for the problem. */
@Component
public class ComplexityAnalyzer {

    /** Adds a comparison to the explanation. Estimates are never mixed with the measured run time. */
    public String compare(String note, String estimated, String expected) {
        if (expected == null || expected.isBlank()) {
            return note;
        }
        String verdict = normalize(estimated).equals(normalize(expected))
                ? "This matches the expected " + expected + "."
                : "The expected time for this problem is " + expected + ". Compare it with your estimate and think about where a difference comes from.";
        return note.strip() + " " + verdict;
    }

    static String normalize(String bigO) {
        String text = bigO.toLowerCase(Locale.ROOT).replace("²", "^2").replace("·", "*");
        int start = text.indexOf("o(");
        if (start < 0) {
            return text.replaceAll("\\s+", "");
        }
        int depth = 0;
        for (int i = start + 1; i < text.length(); i++) {
            depth += text.charAt(i) == '(' ? 1 : text.charAt(i) == ')' ? -1 : 0;
            if (depth == 0) {
                return text.substring(start, i + 1).replaceAll("[\\s*]+", "");
            }
        }
        return text.replaceAll("\\s+", "");
    }
}
