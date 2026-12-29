package com.codebridge.common;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.List;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/** Stores a short list of texts as a JSON array in one text column. */
@Converter
public class StringListConverter implements AttributeConverter<List<String>, String> {
    private static final JsonMapper JSON = JsonMapper.builder().build();

    @Override
    public String convertToDatabaseColumn(List<String> value) {
        return JSON.writeValueAsString(value == null ? List.of() : value);
    }

    @Override
    public List<String> convertToEntityAttribute(String value) {
        return value == null ? List.of() : JSON.readValue(value, new TypeReference<List<String>>() {});
    }
}
