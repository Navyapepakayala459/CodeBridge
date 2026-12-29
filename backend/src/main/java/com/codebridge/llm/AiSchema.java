package com.codebridge.llm;

import com.networknt.schema.InputFormat;
import com.networknt.schema.Schema;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

/** Loads the files in resources/schemas and checks every AI answer against them. */
@Component
public class AiSchema {
    private final ObjectMapper json;
    private final SchemaRegistry registry = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
    private final Map<String, Loaded> schemas = new ConcurrentHashMap<>();

    private record Loaded(JsonNode forVendor, Schema validator) {}

    public AiSchema(ObjectMapper json) {
        this.json = json;
    }

    /** Vendors reject size limits in schemas, so these become part of the description and are checked here instead. */
    public JsonNode forVendor(String name) {
        return load(name).forVendor();
    }

    /** Returns the problems found, or an empty list when the answer is valid. */
    public List<String> validate(String name, String answer) {
        try {
            return load(name).validator().validate(answer, InputFormat.JSON).stream().map(Object::toString).toList();
        } catch (RuntimeException e) {
            return List.of("The answer is not valid JSON.");
        }
    }

    private Loaded load(String name) {
        return schemas.computeIfAbsent(name, n -> {
            try (InputStream in = new ClassPathResource("schemas/" + n + ".json").getInputStream()) {
                JsonNode full = json.readTree(in);
                JsonNode reduced = full.deepCopy();
                moveLimits(reduced);
                return new Loaded(reduced, registry.getSchema(full.toString(), InputFormat.JSON));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    private void moveLimits(JsonNode node) {
        if (node instanceof ObjectNode object && object.path("type").isString()) {
            String limit = "";
            if (object.has("minimum")) {
                limit = "Between " + object.get("minimum") + " and " + object.get("maximum") + ".";
            } else if (object.has("maxItems")) {
                limit = "At most " + object.get("maxItems") + " items.";
            }
            if (!limit.isEmpty()) {
                String description = object.path("description").asString("");
                object.put("description", description.isEmpty() ? limit : description + ". " + limit);
                object.remove(List.of("minimum", "maximum", "maxItems"));
            }
        }
        node.forEach(this::moveLimits);
    }
}
