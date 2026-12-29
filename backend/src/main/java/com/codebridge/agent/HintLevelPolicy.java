package com.codebridge.agent;

import com.codebridge.evaluation.MistakeCategory;
import com.codebridge.problems.Difficulty;
import com.codebridge.users.SkillLevel;
import java.util.ArrayList;

/** Decides how much help a hint gives. The rules are fixed and are shown to the student with every hint. */
public final class HintLevelPolicy {
    private HintLevelPolicy() {}

    /**
     * @param failedAttempts     failed pseudocode attempts plus failed code submissions in this session
     * @param highestLevelSoFar  0 when no hint was given for the current attempt
     * @param repeatedMistake    the student made this kind of mistake in an earlier problem or attempt
     */
    public record Situation(SkillLevel skill, Difficulty difficulty, int failedAttempts, MistakeCategory category,
                            int highestLevelSoFar, boolean repeatedMistake) {}

    public record Decision(int level, String reason) {}

    public static Decision decide(Situation s) {
        int level = 1;
        var reasons = new ArrayList<String>();
        if (s.failedAttempts() >= 2) {
            level++;
            reasons.add(s.failedAttempts() + " attempts so far");
        }
        if (s.failedAttempts() >= 4) {
            level++;
        }
        if (s.skill() == SkillLevel.BEGINNER && s.failedAttempts() >= 1) {
            level++;
            reasons.add("beginner level");
        }
        if (s.skill() == SkillLevel.ADVANCED) {
            level--;
            reasons.add("advanced level");
        }
        if (s.repeatedMistake()) {
            level++;
            reasons.add("a mistake you have met before");
        }
        if (s.difficulty() == Difficulty.HARD && s.failedAttempts() >= 1) {
            level++;
            reasons.add("a hard problem");
        }
        if (s.highestLevelSoFar() > 0) {
            // Asking again always gives something new, one step at a time.
            level = s.highestLevelSoFar() + 1;
            reasons.clear();
            reasons.add("you asked for more help after level " + s.highestLevelSoFar());
        }
        int highest = 4;
        if (s.category() != null && s.category().isSmallSlip() && s.failedAttempts() < 4) {
            highest = 3;
            if (level > highest) {
                reasons.add("kept at level 3 because one small change is enough here");
            }
        }
        level = Math.max(1, Math.min(level, highest));
        return new Decision(level, reasons.isEmpty() ? "Your first hint starts with an idea to think about."
                : "Chosen because of: " + String.join(", ", reasons) + ".");
    }
}
