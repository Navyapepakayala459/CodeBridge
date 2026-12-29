package com.codebridge.problems;

import com.codebridge.common.ApiException;
import com.codebridge.common.Texts;
import com.codebridge.execution.CodeExecutor;
import com.codebridge.execution.Language;
import com.codebridge.execution.Verdict;
import com.codebridge.learning.LearningSessionRepository;
import com.codebridge.problems.ProblemDtos.*;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminProblemService {
    private final ProblemRepository problems;
    private final ProblemTestCaseRepository tests;
    private final ProblemAnalysisRepository analyses;
    private final LearningSessionRepository sessions;
    private final ProblemWriter writer;
    private final CodeExecutor executor;

    @Transactional(readOnly = true)
    public List<AdminProblemRow> list() {
        return problems.findByOwnerIdIsNullOrderByTitle().stream()
                .map(p -> new AdminProblemRow(p.getId(), p.getSlug(), p.getTitle(), p.getTopic(), p.getDifficulty(),
                        p.isPublished(), tests.findByProblemIdOrderByPosition(p.getId()).size()))
                .toList();
    }

    @Transactional(readOnly = true)
    public AdminProblem get(Long id) {
        var p = library(id);
        var a = analyses.findByProblemId(id).orElseGet(ProblemAnalysis::new);
        return new AdminProblem(p.getId(), p.getSlug(), p.getTitle(), p.getTopic(), p.getDifficulty(), p.getDescription(),
                p.getInputFormat(), p.getOutputFormat(), p.getConstraintsText(), p.getExplanation(), p.getExpectedTime(),
                p.getExpectedSpace(), a.getObjective() == null ? "" : a.getObjective(), a.getConcepts(), a.getEdgeCases(),
                a.getDataStructures(), p.getCuratedHints(), p.getReferenceSolution(),
                p.getInputValidator() == null ? "" : p.getInputValidator(), p.isPublished(),
                tests.findByProblemIdOrderByPosition(id).stream()
                        .map(t -> new AdminTest(t.getKind(), t.getInput(), t.getExpectedOutput())).toList());
    }

    @Transactional
    public AdminProblem save(Long id, AdminProblem data) {
        var problem = id == null ? new Problem() : library(id);
        problems.findBySlug(data.slug()).filter(other -> !other.getId().equals(id)).ifPresent(other -> {
            throw ApiException.conflict("SLUG_TAKEN", "Another problem already uses this short name.");
        });
        return get(writer.write(problem, data).getId());
    }

    /** Deleting would also erase student history, so a problem that was used can only be unpublished. */
    @Transactional
    public void delete(Long id) {
        var p = library(id);
        if (sessions.existsByProblemId(id)) {
            throw ApiException.conflict("IN_USE", "Students have worked on this problem. Unpublish it instead.");
        }
        problems.delete(p);
    }

    /** Runs the validator and the reference solution in Judge0 against every stored test. */
    public ValidationResult validate(Long id) {
        var p = library(id);
        var cases = tests.findByProblemIdOrderByPosition(id);
        var inputs = cases.stream().map(ProblemTestCase::getInput).toList();
        var found = new ArrayList<String>();
        if (p.getInputValidator() != null && !p.getInputValidator().isBlank()) {
            var checks = executor.run(Language.PYTHON, p.getInputValidator(), inputs);
            for (int i = 0; i < checks.size(); i++) {
                if (checks.get(i).verdict() != Verdict.RAN) {
                    found.add("Test " + (i + 1) + ": the input does not pass the input validator.");
                }
            }
        }
        var runs = executor.run(Language.PYTHON, p.getReferenceSolution(), inputs);
        for (int i = 0; i < runs.size(); i++) {
            if (runs.get(i).verdict() != Verdict.RAN) {
                found.add("Test " + (i + 1) + ": the reference solution did not finish (" + runs.get(i).verdict() + ").");
            } else if (!Texts.normalizeOutput(runs.get(i).stdout()).equals(Texts.normalizeOutput(cases.get(i).getExpectedOutput()))) {
                found.add("Test " + (i + 1) + ": the reference solution gives a different output.");
            }
        }
        return new ValidationResult(found.isEmpty(), found);
    }

    private Problem library(Long id) {
        return problems.findById(id).filter(Problem::isLibrary).orElseThrow(() -> ApiException.notFound("The problem"));
    }
}
