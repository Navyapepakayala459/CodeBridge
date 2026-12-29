package com.codebridge.llm;

import com.codebridge.common.ApiError;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class LlmExceptionHandler {
    @ExceptionHandler(LlmException.class)
    ResponseEntity<ApiError> handle(LlmException e) {
        var status = e.getReason() == LlmException.Reason.BUDGET_EXCEEDED ? HttpStatus.TOO_MANY_REQUESTS : HttpStatus.SERVICE_UNAVAILABLE;
        return ResponseEntity.status(status).body(new ApiError("AI_" + e.getReason().name(), e.getMessage()));
    }
}
