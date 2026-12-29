package com.codebridge.problems;

public enum Topic {
    ARRAYS("Arrays"), STRINGS("Strings"), LOOPS("Loops"), CONDITIONS("Conditions"), MATHEMATICS("Mathematics"),
    SEARCHING("Searching"), SORTING("Sorting"), RECURSION("Recursion"), HASHING("Hashing"), STACKS("Stacks"),
    QUEUES("Queues"), LINKED_LISTS("Linked lists"), DYNAMIC_PROGRAMMING("Dynamic programming");

    private final String label;

    Topic(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
