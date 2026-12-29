package com.codebridge.agent;

import static org.assertj.core.api.Assertions.assertThat;

import com.codebridge.agent.AiAnswers.ErrorItem;
import com.codebridge.evaluation.LogicalError;
import com.codebridge.evaluation.MistakeCategory;
import com.codebridge.evaluation.Severity;
import java.util.List;
import org.junit.jupiter.api.Test;

class LogicalErrorDetectorTest {
    @Test
    void keepsTheWorstErrorOfEachCategoryAndSortsBySeverity() {
        var raw = new AiAnswers.Evaluation(1, 1, 1, 1, 1, 1, List.of(), List.of(
                new ErrorItem(MistakeCategory.MISSING_EDGE_CASE, Severity.LOW, "", "low", ""),
                new ErrorItem(MistakeCategory.OFF_BY_ONE, Severity.MEDIUM, "", "medium", ""),
                new ErrorItem(MistakeCategory.OFF_BY_ONE, Severity.HIGH, "2: loop to N", "high", "")), List.of(), List.of(), List.of(), "", "");
        var found = new LogicalErrorDetector().detect(raw, "start\nLoop  to n");
        assertThat(found).extracting(LogicalError::getDescription).containsExactly("high", "low");
        assertThat(found.getFirst().getPseudocodeStep()).isEqualTo("loop to N");
    }

    @Test
    void dropsQuotesTheStudentNeverWrote() {
        assertThat(LogicalErrorDetector.quoteOrEmpty("sort the list", "loop over the list")).isEmpty();
    }
}
