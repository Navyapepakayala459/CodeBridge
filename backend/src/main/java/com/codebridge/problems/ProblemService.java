package com.codebridge.problems;

import com.codebridge.common.ApiException;
import com.codebridge.common.PageResponse;
import com.codebridge.common.Texts;
import com.codebridge.learning.LearningSession;
import com.codebridge.learning.LearningSessionRepository;
import com.codebridge.problems.ProblemDtos.*;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProblemService {
    private final ProblemRepository problems;
    private final ProblemTestCaseRepository tests;
    private final BookmarkRepository bookmarks;
    private final LearningSessionRepository sessions;

    public enum StatusFilter { ALL, SOLVED, UNSOLVED, BOOKMARKED }

    /** Finds a problem that this student may open: a published library problem or one of their own. */
    public Problem visible(Long userId, Long problemId) {
        return problems.findById(problemId)
                .filter(p -> p.isLibrary() ? p.isPublished() : p.getOwnerId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("The problem"));
    }

    @Transactional(readOnly = true)
    public PageResponse<ProblemSummary> browse(Long userId, boolean mine, Topic topic, Difficulty difficulty,
                                               String search, StatusFilter status, int page, int size) {
        String pattern = "%" + search.strip().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        var result = problems.browse(userId, mine, topic, difficulty, pattern, status.name(),
                PageRequest.of(page, size, Sort.by("id")));
        var marked = bookmarks.problemIds(userId);
        var started = sessions.findByUserIdAndProblemIdIn(userId, result.map(Problem::getId).getContent()).stream()
                .collect(Collectors.toMap(LearningSession::getProblemId, Function.identity()));
        return PageResponse.of(result.map(p -> summary(p, started.get(p.getId()), marked.contains(p.getId()))));
    }

    public static ProblemSummary summary(Problem p, LearningSession session, boolean bookmarked) {
        var progress = session == null ? Progress.NEW : session.getSolvedAt() == null ? Progress.STARTED : Progress.SOLVED;
        return new ProblemSummary(p.getId(), p.getSlug(), p.getTitle(), p.getTopic(), p.getDifficulty(), progress,
                bookmarked, !p.isLibrary());
    }

    @Transactional(readOnly = true)
    public ProblemDetail detail(Long userId, Long problemId) {
        return detail(userId, visible(userId, problemId));
    }

    /** For a session the student already owns. It keeps working after an administrator unpublishes the problem. */
    public Problem ofSession(Long problemId) {
        return problems.findById(problemId).orElseThrow(() -> ApiException.notFound("The problem"));
    }

    public ProblemDetail detail(Long userId, Problem p) {
        var all = tests.findByProblemIdOrderByPosition(p.getId());
        var samples = all.stream().filter(t -> t.getKind() == TestKind.SAMPLE)
                .map(t -> new SampleTest(t.getInput(), t.getExpectedOutput())).toList();
        return new ProblemDetail(p.getId(), p.getSlug(), p.getTitle(), p.getTopic(), p.getDifficulty(), p.getDescription(),
                p.getInputFormat(), p.getOutputFormat(), p.getConstraintsText(), p.getExplanation(), p.getClarifications(),
                samples, all.size() - samples.size(), !p.isLibrary(),
                bookmarks.existsByUserIdAndProblemId(userId, p.getId()));
    }

    @Transactional
    public ProblemDetail createCustom(Long userId, CustomProblemRequest r) {
        var p = new Problem();
        p.setSlug("custom-" + UUID.randomUUID());
        p.setOwnerId(userId);
        p.setTitle(Texts.clean(r.title()).strip());
        p.setTopic(r.topic());
        p.setDifficulty(r.difficulty());
        p.setDescription(Texts.clean(r.description()).strip());
        p.setInputFormat(Texts.clean(r.inputFormat()).strip());
        p.setOutputFormat(Texts.clean(r.outputFormat()).strip());
        p.setConstraintsText(Texts.clean(r.constraints()).strip());
        problems.save(p);
        int position = 1;
        for (var sample : r.samples()) {
            var t = new ProblemTestCase();
            t.setProblemId(p.getId());
            t.setPosition(position++);
            t.setKind(TestKind.SAMPLE);
            t.setInput(Texts.clean(sample.input()));
            t.setExpectedOutput(Texts.clean(sample.expectedOutput()));
            tests.save(t);
        }
        return detail(userId, p.getId());
    }

    @Transactional
    public void deleteCustom(Long userId, Long problemId) {
        var p = visible(userId, problemId);
        if (p.isLibrary()) {
            throw ApiException.badRequest("NOT_YOURS", "Library problems cannot be deleted here.");
        }
        problems.delete(p);
    }

    @Transactional
    public void bookmark(Long userId, Long problemId, boolean on) {
        visible(userId, problemId);
        boolean exists = bookmarks.existsByUserIdAndProblemId(userId, problemId);
        if (on && !exists) {
            bookmarks.save(new Bookmark(userId, problemId));
        } else if (!on && exists) {
            bookmarks.deleteByUserIdAndProblemId(userId, problemId);
        }
    }
}
