package com.codebridge.execution;

import java.util.List;

/** Runs a program in an isolated sandbox, once for each input. Never runs code on this server. */
public interface CodeExecutor {
    boolean isConfigured();

    /** Returns one outcome for each input, in the same order. The verdict is RAN when the program finished normally. */
    List<ExecutionOutcome> run(Language language, String source, List<String> inputs);
}
