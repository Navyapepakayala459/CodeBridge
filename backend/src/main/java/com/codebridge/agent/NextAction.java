package com.codebridge.agent;

import com.codebridge.learning.LearningSession;
import com.codebridge.problems.ProblemAnalysis;

/** The next step that the agent chooses from the current state of a session. */
public record NextAction(String code, String title, String message) {

    public static NextAction of(LearningSession s, ProblemAnalysis analysis, boolean hasVerifiedCounterexample) {
        return switch (s.getState()) {
            case PROBLEM_ANALYSIS -> analysis != null && analysis.isNeedsClarification()
                    ? new NextAction("CLARIFY", "Clarify the problem", "The problem statement leaves some questions open. Answer them so that the feedback is about the right problem.")
                    : new NextAction("ANALYZE", "Analyse the problem", "Start the analysis to find the objective, constraints and edge cases.");
            case REASONING_REQUIRED -> s.isAiUnavailable()
                    ? new NextAction("RETRY_REASONING", "Try the reasoning check again", "Your text is saved, but the AI could not check it. Try again, or continue in exploratory mode.")
                    : new NextAction("WRITE_PSEUDOCODE", "Write your approach", "Explain in your own words or in pseudocode how you would solve this. No code yet.");
            case REASONING_EVALUATION -> new NextAction("WAIT", "Checking your reasoning", "Your approach is being checked and counterexamples are being tested.");
            case REVISION_REQUIRED -> hasVerifiedCounterexample
                    ? new NextAction("STUDY_COUNTEREXAMPLE", "Trace the counterexample", "Follow your own steps with the counterexample input. Find the step that goes wrong, then revise it.")
                    : new NextAction("REVISE", "Revise your approach", "Read the feedback and improve your pseudocode.");
            case HINT_AVAILABLE -> new NextAction("CONSIDER_HINT", "Revise, or ask for a hint", "Try to fix the issue first. A hint is ready if you want one, and it does not lower your scores.");
            case IMPLEMENTATION_READY -> s.isExploratory()
                    ? new NextAction("EXPLORE_CODE", "Code in exploratory mode", "Your reasoning is not confirmed yet. Write the code and let the tests show whether the idea works.")
                    : s.getFailedSubmissions() > 0
                    ? new NextAction("FIX_CODE", "Fix your code", "Look at the first failing test and compare it with your pseudocode.")
                    : new NextAction("IMPLEMENT", "Write the code", "Your reasoning holds up. Turn each step of your pseudocode into code, then submit it.");
            case CODE_EXECUTION -> new NextAction("WAIT", "Running your code", "Your program is running against all tests.");
            case FINAL_EVALUATION -> new NextAction("WAIT", "Reviewing your solution", "All tests passed. Your solution is being reviewed.");
            case COMPLETED -> new NextAction("REFLECT", "Explain what you built", "You solved it. Explain your solution and try a what-if challenge to make it stick.");
        };
    }
}
