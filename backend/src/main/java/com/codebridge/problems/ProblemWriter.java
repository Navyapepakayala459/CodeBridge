package com.codebridge.problems;

import com.codebridge.problems.ProblemDtos.AdminProblem;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Saves a library problem together with its analysis and tests. Used by the seeder and by administrators. */
@Component
@RequiredArgsConstructor
public class ProblemWriter {
    private final ProblemRepository problems;
    private final ProblemTestCaseRepository tests;
    private final ProblemAnalysisRepository analyses;

    @Transactional
    public Problem write(Problem p, AdminProblem d) {
        p.setSlug(d.slug());
        p.setTitle(d.title());
        p.setTopic(d.topic());
        p.setDifficulty(d.difficulty());
        p.setDescription(d.description());
        p.setInputFormat(d.inputFormat());
        p.setOutputFormat(d.outputFormat());
        p.setConstraintsText(d.constraints());
        p.setExplanation(d.explanation());
        p.setExpectedTime(d.expectedTime());
        p.setExpectedSpace(d.expectedSpace());
        p.setCuratedHints(d.hints());
        p.setReferenceSolution(d.referenceSolution());
        p.setInputValidator(d.inputValidator());
        p.setPublished(d.published());
        problems.saveAndFlush(p);

        var a = analyses.findByProblemId(p.getId()).orElseGet(ProblemAnalysis::new);
        a.setProblemId(p.getId());
        a.setSource(ContentSource.CURATED);
        a.setObjective(d.objective());
        a.setInputAttributes(List.of(d.inputFormat()));
        a.setOutputRequirements(List.of(d.outputFormat()));
        a.setConstraintsFound(d.constraints().lines().filter(l -> !l.isBlank()).toList());
        a.setConcepts(d.concepts());
        a.setEdgeCases(d.edgeCases());
        a.setDataStructures(d.dataStructures());
        a.setExpectedComplexity(d.expectedTime().isBlank() ? "" : "Time " + d.expectedTime()
                + (d.expectedSpace().isBlank() ? "" : ", extra space " + d.expectedSpace()));
        analyses.save(a);

        tests.deleteAllOf(p.getId());
        int position = 1;
        for (var test : d.tests()) {
            var t = new ProblemTestCase();
            t.setProblemId(p.getId());
            t.setPosition(position++);
            t.setKind(test.kind());
            t.setInput(test.input());
            t.setExpectedOutput(test.expectedOutput());
            tests.save(t);
        }
        return p;
    }
}
