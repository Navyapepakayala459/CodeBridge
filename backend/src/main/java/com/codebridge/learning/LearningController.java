package com.codebridge.learning;

import com.codebridge.agent.AgentController;
import com.codebridge.evaluation.EvaluationDtos.*;
import com.codebridge.execution.ExecutionDtos.RunRequest;
import com.codebridge.execution.ExecutionDtos.SubmissionResponse;
import com.codebridge.execution.ExecutionDtos.SubmitRequest;
import com.codebridge.execution.ExecutionService;
import com.codebridge.execution.Language;
import com.codebridge.learning.LearningDtos.*;
import com.codebridge.problems.ProblemService;
import com.codebridge.security.CurrentUser;
import com.codebridge.security.RateLimiter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Learning sessions", description = "The reasoning-first workflow. Most steps return the full session with the next action.")
@RestController
@RequestMapping("/api/sessions")
@RequiredArgsConstructor
public class LearningController {
    private final AgentController agent;
    private final LearningService learning;
    private final ProblemService problems;
    private final ExecutionService execution;
    private final RateLimiter rateLimiter;

    @Operation(summary = "Start or continue a problem")
    @PostMapping
    SessionView start(@AuthenticationPrincipal CurrentUser user, @Valid @RequestBody StartRequest request) {
        return learning.view(user.id(), agent.start(user.id(), problems.visible(user.id(), request.problemId())));
    }

    @Operation(summary = "Read a session")
    @GetMapping("/{id}")
    SessionView get(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return learning.view(user.id(), id);
    }

    @Operation(summary = "Autosave pseudocode or code")
    @PutMapping("/{id}/draft")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void draft(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id, @Valid @RequestBody DraftRequest request) {
        learning.saveDraft(user.id(), id, request);
    }

    @Operation(summary = "Analyse the problem", description = "Send clarification answers here when the analysis asked questions.")
    @PostMapping("/{id}/analysis")
    SessionView analyze(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id, @Valid @RequestBody AnalyzeRequest request) {
        rateLimiter.checkAi(user.id());
        agent.analyze(user.id(), id, request.clarification());
        return learning.view(user.id(), id);
    }

    @Operation(summary = "Submit pseudocode for a reasoning evaluation")
    @PostMapping("/{id}/pseudocode")
    SessionView pseudocode(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id, @Valid @RequestBody PseudocodeRequest request) {
        rateLimiter.checkAi(user.id());
        agent.submitPseudocode(user.id(), id, request.content());
        return learning.view(user.id(), id);
    }

    @Operation(summary = "All counterexamples of a session")
    @GetMapping("/{id}/counterexamples")
    List<CounterexampleView> counterexamples(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return learning.counterexamples(user.id(), id);
    }

    @Operation(summary = "Ask for the next hint")
    @PostMapping("/{id}/hints")
    SessionView hint(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        rateLimiter.checkAi(user.id());
        agent.giveHint(user.id(), id);
        return learning.view(user.id(), id);
    }

    @Operation(summary = "Start coding before the reasoning is confirmed")
    @PostMapping("/{id}/exploratory")
    SessionView exploratory(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        agent.startExploratory(user.id(), id);
        return learning.view(user.id(), id);
    }

    @Operation(summary = "Run code on the sample tests or on your own input")
    @PostMapping("/{id}/code/run")
    SubmissionResponse run(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id, @Valid @RequestBody RunRequest request) {
        rateLimiter.checkExecution(user.id());
        return execution.view(agent.runCode(user.id(), id, request.language(), request.source(), request.customInput()));
    }

    @Operation(summary = "Submit code to all tests", description = "Hidden tests report only the result, never their data.")
    @PostMapping("/{id}/code/submit")
    SessionView submit(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id, @Valid @RequestBody SubmitRequest request) {
        rateLimiter.checkExecution(user.id());
        agent.submitCode(user.id(), id, request.language(), request.source());
        return learning.view(user.id(), id);
    }

    @Operation(summary = "Ask again for the AI review of a solved problem")
    @PostMapping("/{id}/evaluation")
    SessionView review(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        rateLimiter.checkAi(user.id());
        agent.review(user.id(), id);
        return learning.view(user.id(), id);
    }

    @Operation(summary = "Confirm that you changed your approach on purpose")
    @PostMapping("/{id}/evaluation/acknowledge")
    SessionView acknowledge(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        agent.acknowledgeApproach(user.id(), id);
        return learning.view(user.id(), id);
    }

    @Operation(summary = "Reveal the reference solution", description = "Allowed after solving or after 3 failed attempts.")
    @PostMapping("/{id}/solution")
    SolutionResponse solution(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return new SolutionResponse(Language.PYTHON, agent.reveal(user.id(), id));
    }

    @Operation(summary = "Practise the reasoning of a solved problem again")
    @PostMapping("/{id}/restart")
    SessionView restart(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        agent.restart(user.id(), id);
        return learning.view(user.id(), id);
    }

    @Operation(summary = "Read the mentor chat")
    @GetMapping("/{id}/mentor")
    List<MentorMessageView> conversation(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return learning.conversation(user.id(), id);
    }

    @Operation(summary = "Send a message to the mentor")
    @PostMapping("/{id}/mentor")
    List<MentorMessageView> askMentor(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id, @Valid @RequestBody MentorRequest request) {
        rateLimiter.checkAi(user.id());
        return learning.askMentor(user.id(), id, request.message());
    }

    @Operation(summary = "How the reasoning changed over time")
    @GetMapping("/{id}/timeline")
    List<TimelineItem> timeline(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return learning.timeline(user.id(), id);
    }

    @Operation(summary = "Read your last explanation")
    @GetMapping("/{id}/explanation")
    ExplanationView explanation(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return learning.explanation(user.id(), id);
    }

    @Operation(summary = "Explain your solution and get feedback")
    @PostMapping("/{id}/explanation")
    ExplanationView explain(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id, @Valid @RequestBody ExplanationRequest request) {
        rateLimiter.checkAi(user.id());
        return learning.explain(user.id(), id, request);
    }

    @Operation(summary = "What-if questions and your answers")
    @GetMapping("/{id}/what-if")
    WhatIfResponse whatIf(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id) {
        return learning.whatIf(user.id(), id);
    }

    @Operation(summary = "Answer a what-if question")
    @PostMapping("/{id}/what-if")
    WhatIfResponse answerWhatIf(@AuthenticationPrincipal CurrentUser user, @PathVariable Long id, @Valid @RequestBody WhatIfRequest request) {
        rateLimiter.checkAi(user.id());
        return learning.answerWhatIf(user.id(), id, request);
    }
}
