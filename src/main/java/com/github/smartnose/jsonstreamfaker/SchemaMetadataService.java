package com.github.smartnose.jsonstreamfaker;

import com.github.smartnose.jsonstreamfaker.dto.SchemaMetadataResponse;
import com.github.smartnose.jsonstreamfaker.dto.SchemaMetadataResponse.SemanticTagMetadata;
import com.github.smartnose.jsonstreamfaker.dto.SchemaMetadataResponse.TypeMetadata;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Provides metadata describing supported schema constructs and semantic tags.
 */
@Service
public class SchemaMetadataService {

    private final SchemaMetadataResponse cachedResponse;

    public SchemaMetadataService(JsonStreamFakerConfig config) {
        this.cachedResponse = buildMetadata(config);
    }

    private SchemaMetadataResponse buildMetadata(JsonStreamFakerConfig config) {
        List<TypeMetadata> types = List.of(
                new TypeMetadata(
                        "object",
                        "Container type composed of named properties.",
                        List.of("properties"),
                        Map.of("notes", "Each property can declare its own type, faker tag, and constraints.")
                ),
                new TypeMetadata(
                        "array",
                        "Repeating collection of items defined by the 'items' attribute.",
                        List.of("items", "minItems", "maxItems"),
                        Map.of("notes", "Complex array items are supported via nested definitions.")
                ),
                new TypeMetadata(
                        "string",
                        "Text field optionally bound to a semantic faker tag.",
                        List.of("minLength", "maxLength", "pattern", "enum", "format"),
                        Map.of("supportsSemanticTags", true)
                ),
                new TypeMetadata(
                        "integer",
                        "Whole-number field with optional semantic presets.",
                        List.of("minimum", "maximum"),
                        Map.of("supportsSemanticTags", true)
                ),
                new TypeMetadata(
                        "number",
                        "Floating-point field with optional semantic presets.",
                        List.of("minimum", "maximum"),
                        Map.of("supportsSemanticTags", true)
                ),
                new TypeMetadata(
                        "boolean",
                        "True/false value.",
                        List.of(),
                        Map.of()
                ),
                new TypeMetadata(
                        "null",
                        "Always emits JSON null.",
                        List.of(),
                        Map.of()
                )
        );

        List<SemanticTagMetadata> semanticTags = List.of(
                new SemanticTagMetadata("datetime", "string", "ISO-8601 datetime formatted by the optional 'format', 'min', and 'max' constraints.",
                        Map.of("constraints", List.of("format", "min", "max"))),
                new SemanticTagMetadata("date", "string", "Date-only representation.", Map.of("constraints", List.of("format", "min", "max"))),
                new SemanticTagMetadata("time", "string", "Time-only representation.", Map.of("constraints", List.of("format", "min", "max"))),
                new SemanticTagMetadata("timestamp", "string", "Unix timestamp (seconds by default). Use 'milliseconds' constraint to switch precision.",
                        Map.of("constraints", List.of("min", "max", "milliseconds"))),
                new SemanticTagMetadata("skewed_id", "string", "ID derived from log-normal or Pareto distributions.",
                        Map.of("constraints", List.of("skewedId_distribution", "skewedId_prefix", "skewedId_logNormal_scale", "skewedId_logNormal_shape", "skewedId_pareto_scale", "skewedId_pareto_shape"))),
                new SemanticTagMetadata("name", "string", "Full name"),
                new SemanticTagMetadata("firstName", "string", "Given name"),
                new SemanticTagMetadata("lastName", "string", "Surname"),
                new SemanticTagMetadata("email", "string", "Email address"),
                new SemanticTagMetadata("phoneNumber", "string", "Phone number"),
                new SemanticTagMetadata("address", "string", "Full postal address"),
                new SemanticTagMetadata("street", "string", "Street address"),
                new SemanticTagMetadata("city", "string", "City name"),
                new SemanticTagMetadata("state", "string", "State or province"),
                new SemanticTagMetadata("zipCode", "string", "Postal/ZIP code"),
                new SemanticTagMetadata("country", "string", "Country"),
                new SemanticTagMetadata("company", "string", "Company name"),
                new SemanticTagMetadata("uuid", "string", "UUID"),
                new SemanticTagMetadata("ipv4", "string", "IPv4 address"),
                new SemanticTagMetadata("ipv6", "string", "IPv6 address"),
                new SemanticTagMetadata("url", "string", "HTTP/HTTPS URL"),
                new SemanticTagMetadata("isbn", "string", "ISBN-13 code"),
                new SemanticTagMetadata("creditCard", "string", "Credit card number"),
                new SemanticTagMetadata("age", "integer", "Age in years"),
                new SemanticTagMetadata("year", "integer", "Calendar year"),
                new SemanticTagMetadata("month", "integer", "Month of year (1-12)"),
                new SemanticTagMetadata("day", "integer", "Day of month (1-31)"),
                new SemanticTagMetadata("price", "integer", "Price in smallest currency unit"),
                new SemanticTagMetadata("latitude", "number", "Latitude coordinate"),
                new SemanticTagMetadata("longitude", "number", "Longitude coordinate"),
                new SemanticTagMetadata("percentage", "number", "0-100 percentage"),
                new SemanticTagMetadata("addGenerationTimestamp", "meta", "When set true the service injects a timestamp into each record.",
                        Map.of("field", "timestampFieldName"))
        );

        Map<String, Object> extensions = Map.of(
                "fakerProperty", "Use 'faker' to attach a semantic tag to a field.",
                "customConstraints", "Use the 'constraints' object to specify custom generation settings (e.g., min/max windows).",
                "generatorDefaults", Map.of(
                        "batchSize", config.getDefaults().getBatchSize(),
                        "intervalMs", config.getDefaults().getIntervalMs(),
                        "timestampField", "_generatedAt"
                )
        );

        return new SchemaMetadataResponse(types, semanticTags, extensions);
    }

    public SchemaMetadataResponse getMetadata() {
        return cachedResponse;
    }
}
