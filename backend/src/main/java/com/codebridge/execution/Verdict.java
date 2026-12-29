package com.codebridge.execution;

public enum Verdict {
    ACCEPTED, WRONG_ANSWER, TIME_LIMIT_EXCEEDED, MEMORY_LIMIT_EXCEEDED, OUTPUT_LIMIT_EXCEEDED,
    COMPILATION_ERROR, RUNTIME_ERROR,
    /** The program finished, but there is no expected output to compare with. */
    RAN
}
