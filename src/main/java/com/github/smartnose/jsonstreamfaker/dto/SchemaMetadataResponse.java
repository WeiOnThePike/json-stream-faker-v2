package com.github.smartnose.jsonstreamfaker.dto;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * DTO describing the supported schema capabilities.
 */
public class SchemaMetadataResponse implements Serializable {
    private final List<TypeMetadata> types;
    private final List<SemanticTagMetadata> semanticTags;
    private final Map<String, Object> extensions;

    public SchemaMetadataResponse(List<TypeMetadata> types,
                                  List<SemanticTagMetadata> semanticTags,
                                  Map<String, Object> extensions) {
        this.types = types;
        this.semanticTags = semanticTags;
        this.extensions = extensions;
    }

    public List<TypeMetadata> getTypes() {
        return types;
    }

    public List<SemanticTagMetadata> getSemanticTags() {
        return semanticTags;
    }

    public Map<String, Object> getExtensions() {
        return extensions;
    }

    public static class TypeMetadata implements Serializable {
        private final String name;
        private final String description;
        private final List<String> supportedConstraints;
        private final Map<String, Object> attributes;

        public TypeMetadata(String name, String description, List<String> supportedConstraints,
                            Map<String, Object> attributes) {
            this.name = name;
            this.description = description;
            this.supportedConstraints = supportedConstraints;
            this.attributes = attributes;
        }

        public String getName() {
            return name;
        }

        public String getDescription() {
            return description;
        }

        public List<String> getSupportedConstraints() {
            return supportedConstraints;
        }

        public Map<String, Object> getAttributes() {
            return attributes;
        }
    }

    public static class SemanticTagMetadata implements Serializable {
        private final String tag;
        private final String appliesTo;
        private final String description;
        private final Map<String, Object> attributes;

        public SemanticTagMetadata(String tag, String appliesTo, String description) {
            this(tag, appliesTo, description, Map.of());
        }

        public SemanticTagMetadata(String tag, String appliesTo, String description,
                                   Map<String, Object> attributes) {
            this.tag = tag;
            this.appliesTo = appliesTo;
            this.description = description;
            this.attributes = attributes == null ? Map.of() : attributes;
        }

        public String getTag() {
            return tag;
        }

        public String getAppliesTo() {
            return appliesTo;
        }

        public String getDescription() {
            return description;
        }

        public Map<String, Object> getAttributes() {
            return attributes;
        }
    }
}
