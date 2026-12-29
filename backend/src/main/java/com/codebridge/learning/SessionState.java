package com.codebridge.learning;

public enum SessionState {
    PROBLEM_ANALYSIS, REASONING_REQUIRED, REASONING_EVALUATION, REVISION_REQUIRED, HINT_AVAILABLE,
    IMPLEMENTATION_READY, CODE_EXECUTION, FINAL_EVALUATION, COMPLETED;

    /** States in which the server is working and the student has to wait. */
    public boolean isBusy() {
        return this == REASONING_EVALUATION || this == CODE_EXECUTION || this == FINAL_EVALUATION;
    }
}
