package com.codebridge.execution;

/** What Judge0 measured for one run. timeMs and memoryKb are null when Judge0 did not report them. */
public record ExecutionOutcome(Verdict verdict, String stdout, String errorOutput, String compileOutput,
                               Integer timeMs, Integer memoryKb) {}
