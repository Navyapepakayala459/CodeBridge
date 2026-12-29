package com.codebridge.agent;

import com.codebridge.evaluation.LogicalError;
import com.codebridge.evaluation.MistakeCategory;
import com.codebridge.evaluation.Severity;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Agent component 3. Cleans the raw error list: one error per category, worst first, and only real quotes. */
@Component
public class LogicalErrorDetector {

    public List<LogicalError> detect(AiAnswers.Evaluation evaluation, String pseudocode) {
        var byCategory = new EnumMap<MistakeCategory, LogicalError>(MistakeCategory.class);
        for (var item : evaluation.errors()) {
            var known = byCategory.get(item.category());
            if (known != null && known.getSeverity().compareTo(item.severity()) <= 0) {
                continue;
            }
            var error = new LogicalError();
            error.setCategory(item.category());
            error.setSeverity(item.severity());
            error.setPseudocodeStep(quoteOrEmpty(item.pseudocodeStep(), pseudocode));
            error.setDescription(item.description());
            error.setGuidance(item.guidance());
            byCategory.put(item.category(), error);
        }
        return byCategory.values().stream().sorted(Comparator.comparing(LogicalError::getSeverity)).toList();
    }

    public static boolean hasHigh(List<LogicalError> errors) {
        return errors.stream().anyMatch(e -> e.getSeverity() == Severity.HIGH);
    }

    /** Keeps a quoted step only when the student really wrote it. */
    static String quoteOrEmpty(String quote, String pseudocode) {
        String withoutNumber = quote.replaceFirst("^\\s*\\d+:\\s*", "").strip();
        return !withoutNumber.isEmpty() && squash(pseudocode).contains(squash(withoutNumber)) ? withoutNumber : "";
    }

    private static String squash(String text) {
        return text.replaceAll("\\s+", " ").strip().toLowerCase(Locale.ROOT);
    }
}
