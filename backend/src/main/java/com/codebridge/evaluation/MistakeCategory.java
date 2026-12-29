package com.codebridge.evaluation;

import com.codebridge.problems.Topic;
import java.util.Set;

/** Kinds of logical mistakes, each with a revision tip and the topics that give good practice for it. */
public enum MistakeCategory {
    INCORRECT_INITIALIZATION("Incorrect initialization", "Before the loop starts, ask whether the starting value could already be wrong for some input.", Topic.ARRAYS, Topic.DYNAMIC_PROGRAMMING),
    OFF_BY_ONE("Off-by-one error", "Trace the first and the last round of each loop by hand.", Topic.LOOPS, Topic.SEARCHING),
    MISSING_BASE_CASE("Missing base case", "Write down the answer for the smallest input before you write the recursive step.", Topic.RECURSION, Topic.DYNAMIC_PROGRAMMING),
    INCORRECT_LOOP_BOUNDARY("Incorrect loop boundary", "Say in words which positions the loop must visit, then compare that with your start and end.", Topic.LOOPS, Topic.ARRAYS),
    MISSING_CONDITION("Missing condition", "List every situation the input can be in and check that each one has a branch.", Topic.CONDITIONS, Topic.LOOPS),
    UNHANDLED_NEGATIVE_VALUES("Unhandled negative values", "Try an input in which every number is negative.", Topic.ARRAYS, Topic.MATHEMATICS),
    MISSING_EMPTY_INPUT("Missing empty input handling", "Try the smallest input that the constraints allow.", Topic.STRINGS, Topic.LINKED_LISTS),
    MISSING_EDGE_CASE("Missing edge case", "Test equal values, a single item and the largest allowed input.", Topic.CONDITIONS, Topic.ARRAYS),
    INCORRECT_DATA_STRUCTURE("Unsuitable data structure", "Write down the operation you repeat most, then choose the structure that makes it fast.", Topic.HASHING, Topic.STACKS, Topic.QUEUES),
    INVALID_ASSUMPTION("Invalid assumption", "Check each assumption against the constraints. Is the input really sorted, unique or positive?", Topic.SEARCHING, Topic.SORTING),
    NON_TERMINATION("Loop or recursion may not end", "Name the value that gets closer to the end in every step.", Topic.LOOPS, Topic.RECURSION),
    INCOMPLETE_LOGIC("Incomplete logic", "Read your steps as if you were the computer and follow only what is written.", Topic.LOOPS, Topic.ARRAYS),
    INCORRECT_LOGIC("Incorrect main idea", "Solve two small examples by hand and compare each step with your pseudocode.", Topic.ARRAYS, Topic.STRINGS);

    private final String label;
    private final String tip;
    private final Set<Topic> practiceTopics;

    MistakeCategory(String label, String tip, Topic... practiceTopics) {
        this.label = label;
        this.tip = tip;
        this.practiceTopics = Set.of(practiceTopics);
    }

    public String label() {
        return label;
    }

    public String tip() {
        return tip;
    }

    public Set<Topic> practiceTopics() {
        return practiceTopics;
    }

    /** Small slips are fixed by one changed line, so detailed scaffolding would give the answer away. */
    public boolean isSmallSlip() {
        return this == INCORRECT_INITIALIZATION || this == OFF_BY_ONE || this == INCORRECT_LOOP_BOUNDARY
                || this == UNHANDLED_NEGATIVE_VALUES || this == MISSING_EMPTY_INPUT;
    }
}
