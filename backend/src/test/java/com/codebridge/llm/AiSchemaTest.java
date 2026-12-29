package com.codebridge.llm;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class AiSchemaTest {
    private final AiSchema schemas = new AiSchema(JsonMapper.builder().build());

    @Test
    void acceptsOnlyAnswersThatFollowTheSchema() {
        assertThat(schemas.validate("hint", "{\"hint\":\"Think\"}")).isEmpty();
        assertThat(schemas.validate("hint", "{\"hint\":\"Think\",\"solution\":\"x\"}")).isNotEmpty();
        assertThat(schemas.validate("hint", "{}")).isNotEmpty();
        assertThat(schemas.validate("hint", "not json")).isNotEmpty();
    }

    @Test
    void checksLimitsThatVendorsDoNotSupport() {
        String review = """
                {"readabilityScore":%d,"qualityScore":1,"consistencyScore":1,"approachDiffers":false,"consistencyNote":"","estimatedTime":"O(1)",
                 "estimatedSpace":"O(1)","complexityNote":"","potentialIssues":[],"suggestions":[],"summary":""}""";
        assertThat(schemas.validate("code-review", review.formatted(100))).isEmpty();
        assertThat(schemas.validate("code-review", review.formatted(101))).isNotEmpty();
    }
}
