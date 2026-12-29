package com.codebridge.execution;

import com.codebridge.problems.TestKind;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class ExecutionDtos {
    private ExecutionDtos() {}

    /** customInput is optional. Without it, the sample tests are run. */
    public record RunRequest(@NotNull Language language, @NotBlank @Size(max = 50000) String source,
                             @Size(max = 20000) String customInput) {}

    public record SubmitRequest(@NotNull Language language, @NotBlank @Size(max = 50000) String source) {}

    /** For hidden tests only position, verdict, time and memory are filled in. */
    public record TestResult(int position, TestKind kind, Verdict verdict, String input, String expectedOutput,
                             String actualOutput, String errorOutput, Integer timeMs, Integer memoryKb) {
        static TestResult of(ExecutionResult r) {
            boolean hidden = r.getKind() == TestKind.HIDDEN;
            return new TestResult(r.getPosition(), r.getKind(), r.getVerdict(), hidden ? null : r.getInput(),
                    hidden ? null : r.getExpectedOutput(), hidden ? null : r.getActualOutput(),
                    hidden ? null : r.getErrorOutput(), r.getTimeMs(), r.getMemoryKb());
        }
    }

    public record SubmissionResponse(Long id, CodeSubmission.Kind kind, Language language, String source, Verdict verdict,
                                     int passed, int total, String compileOutput, Instant createdAt, List<TestResult> results) {
        public static SubmissionResponse of(CodeSubmission s, List<ExecutionResult> results) {
            return new SubmissionResponse(s.getId(), s.getKind(), s.getLanguage(), s.getSource(), s.getVerdict(), s.getPassed(),
                    s.getTotal(), s.getCompileOutput(), s.getCreatedAt(), results.stream().map(TestResult::of).toList());
        }
    }
}
