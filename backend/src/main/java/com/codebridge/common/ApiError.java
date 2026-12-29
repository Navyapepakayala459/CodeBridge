package com.codebridge.common;

import java.util.Map;

/** The JSON body of every failed request. */
public record ApiError(String code, String message, Map<String, String> fields) {
    public ApiError(String code, String message) {
        this(code, message, Map.of());
    }
}
