package com.codebridge.llm;

import java.io.InterruptedIOException;
import lombok.Getter;

/** Why an AI call failed. The message is shown to the student, so it never contains vendor details. */
@Getter
public class LlmException extends RuntimeException {
    public enum Reason {
        NOT_CONFIGURED("AI features are not set up yet. Add an AI provider key to the .env file.", false),
        TIMEOUT("The AI took too long to answer. Please try again.", true),
        RATE_LIMITED("The AI service is busy. Please try again in a minute.", true),
        UNAVAILABLE("The AI service is not available right now. Please try again.", true),
        REJECTED("The AI service did not accept the request. Check the API key and the model name in the .env file.", false),
        REFUSED("The AI declined to answer this request.", false),
        INVALID_RESPONSE("The AI gave an answer that did not pass our checks, so it was not used. Please try again.", true),
        BUDGET_EXCEEDED("You have reached the daily AI limit. You can continue tomorrow, or keep coding without AI feedback.", false);

        private final String message;
        private final boolean retryable;

        Reason(String message, boolean retryable) {
            this.message = message;
            this.retryable = retryable;
        }

        public boolean retryable() {
            return retryable;
        }
    }

    private final Reason reason;
    /** Usage of a call that was billed although its answer could not be used. */
    private final LlmProvider.Reply billed;

    public LlmException(Reason reason) {
        this(reason, null);
    }

    public LlmException(Reason reason, LlmProvider.Reply billed) {
        super(reason.message);
        this.reason = reason;
        this.billed = billed;
    }

    /** Tells a slow answer apart from a connection that could not be used. */
    static LlmException ofConnection(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof InterruptedIOException) {
                return new LlmException(Reason.TIMEOUT);
            }
        }
        return new LlmException(Reason.UNAVAILABLE);
    }
}
