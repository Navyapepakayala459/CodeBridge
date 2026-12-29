package com.codebridge.agent;

import com.codebridge.problems.Problem;
import com.codebridge.problems.ProblemAnalysis;
import com.codebridge.problems.Topic;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** Follow-up questions for a solved problem. They come from fixed rules and from the edge cases of the problem. */
public final class WhatIfCatalog {
    private static final EnumSet<Topic> LISTS = EnumSet.of(Topic.ARRAYS, Topic.SEARCHING, Topic.SORTING, Topic.HASHING, Topic.LINKED_LISTS);

    private WhatIfCatalog() {}

    public static List<String> questions(Problem problem, ProblemAnalysis analysis) {
        var questions = new ArrayList<String>();
        if (LISTS.contains(problem.getTopic())) {
            questions.add("What if the input is empty?");
            questions.add("What if duplicate values exist?");
            questions.add("What if the input is already sorted?");
        } else if (problem.getTopic() == Topic.STRINGS || problem.getTopic() == Topic.STACKS || problem.getTopic() == Topic.QUEUES) {
            questions.add("What if the input is empty?");
            questions.add("What if every item in the input is the same?");
        } else if (problem.getTopic() == Topic.RECURSION) {
            questions.add("What if the recursion becomes very deep?");
            questions.add("What if you had to solve it without recursion?");
        } else {
            questions.add("What if the input is the smallest allowed value?");
        }
        questions.add("What if the input size becomes very large?");
        questions.add("Can the solution use less memory?");
        if (analysis != null) {
            analysis.getEdgeCases().stream().limit(2)
                    .forEach(e -> questions.add("Your program meets this case: \"" + e + "\". Which line handles it, and how?"));
        }
        return questions.stream().filter(q -> q.length() <= 300).toList();
    }
}
