package com.codebridge.problems;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

public final class ProblemDtos {
    private ProblemDtos() {}

    /** NEW, STARTED or SOLVED for the current student. */
    public enum Progress { NEW, STARTED, SOLVED }

    public record ProblemSummary(Long id, String slug, String title, Topic topic, Difficulty difficulty,
                                 Progress progress, boolean bookmarked, boolean custom) {}

    public record SampleTest(String input, String expectedOutput) {}

    /** Never contains the reference solution or the hidden tests. */
    public record ProblemDetail(Long id, String slug, String title, Topic topic, Difficulty difficulty, String description,
                                String inputFormat, String outputFormat, String constraints, String explanation,
                                String clarifications, List<SampleTest> samples, int hiddenTestCount,
                                boolean custom, boolean bookmarked) {}

    public record AnalysisResponse(ContentSource source, String objective, List<String> inputAttributes,
                                   List<String> outputRequirements, List<String> constraints, List<String> concepts,
                                   List<String> edgeCases, List<String> dataStructures, String expectedComplexity,
                                   boolean needsClarification, List<String> clarifyingQuestions) {
        public static AnalysisResponse of(ProblemAnalysis a) {
            return new AnalysisResponse(a.getSource(), a.getObjective(), a.getInputAttributes(), a.getOutputRequirements(),
                    a.getConstraintsFound(), a.getConcepts(), a.getEdgeCases(), a.getDataStructures(),
                    a.getExpectedComplexity(), a.isNeedsClarification(), a.getClarifyingQuestions());
        }
    }

    public record TestInput(@NotNull @Size(max = 5000) String input, @NotBlank @Size(max = 5000) String expectedOutput) {}

    public record CustomProblemRequest(@NotBlank @Size(max = 120) String title, @NotNull Topic topic,
                                       @NotNull Difficulty difficulty, @NotBlank @Size(max = 5000) String description,
                                       @NotNull @Size(max = 1000) String inputFormat,
                                       @NotNull @Size(max = 1000) String outputFormat,
                                       @NotNull @Size(max = 1000) String constraints,
                                       @NotEmpty(message = "Add at least one sample test")
                                       @Size(max = 2, message = "Add one or two sample tests")
                                       List<@Valid TestInput> samples) {}

    public record AdminTest(@NotNull TestKind kind, @NotNull @Size(max = 100000) String input,
                            @NotNull @Size(max = 100000) String expectedOutput) {}

    /** Used to read and to write a library problem in the administrator pages. */
    public record AdminProblem(Long id,
                               @NotBlank @Pattern(regexp = "[a-z0-9]+(-[a-z0-9]+)*", message = "Use lowercase words joined by hyphens")
                               @Size(max = 80) String slug,
                               @NotBlank @Size(max = 120) String title, @NotNull Topic topic, @NotNull Difficulty difficulty,
                               @NotBlank @Size(max = 5000) String description, @NotBlank @Size(max = 2000) String inputFormat,
                               @NotBlank @Size(max = 2000) String outputFormat, @NotBlank @Size(max = 2000) String constraints,
                               @NotBlank @Size(max = 5000) String explanation, @NotNull @Size(max = 120) String expectedTime,
                               @NotNull @Size(max = 120) String expectedSpace, @NotBlank @Size(max = 1000) String objective,
                               @NotNull @Size(max = 8) List<@NotBlank String> concepts,
                               @NotNull @Size(max = 10) List<@NotBlank String> edgeCases,
                               @NotNull @Size(max = 6) List<@NotBlank String> dataStructures,
                               @NotNull @Size(max = 4) List<@NotBlank String> hints,
                               @NotBlank @Size(max = 20000) String referenceSolution,
                               @NotNull @Size(max = 20000) String inputValidator,
                               boolean published,
                               @NotEmpty @Size(max = 40) List<@Valid AdminTest> tests) {}

    public record AdminProblemRow(Long id, String slug, String title, Topic topic, Difficulty difficulty,
                                  boolean published, long tests) {}

    public record ValidationResult(boolean valid, List<String> problems) {}
}
