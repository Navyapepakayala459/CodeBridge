package com.codebridge.execution;

public enum Language {
    JAVA("java"), PYTHON("python"), C("c"), CPP("cpp");

    /** Key in codebridge.judge0.language-ids. */
    private final String key;

    Language(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
