package com.codebridge.agent;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ComplexityAnalyzerTest {
    private final ComplexityAnalyzer analyzer = new ComplexityAnalyzer();

    @Test
    void comparesNotations() {
        assertThat(analyzer.compare("", "O(n * m)", "O(n*m)")).contains("matches");
        assertThat(analyzer.compare("", "O(n log n) because of sorting", "O(n log n)")).contains("matches");
        assertThat(analyzer.compare("", "O(n²)", "O(n)")).contains("expected time");
        assertThat(analyzer.compare("Note.", "O(n)", "")).isEqualTo("Note.");
    }
}
