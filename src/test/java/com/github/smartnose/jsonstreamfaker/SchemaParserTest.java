package com.github.smartnose.jsonstreamfaker;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class SchemaParserTest {

    @Test
    public void testParseSimpleSchema() throws IOException {
        // Create a temporary schema file
        File tempFile = File.createTempFile("schema-", ".json");
        tempFile.deleteOnExit();
        
        try (FileWriter writer = new FileWriter(tempFile)) {
            writer.write("{\n" +
                    "  \"type\": \"object\",\n" +
                    "  \"properties\": {\n" +
                    "    \"id\": {\n" +
                    "      \"type\": \"string\",\n" +
                    "      \"faker\": \"uuid\"\n" +
                    "    },\n" +
                    "    \"name\": {\n" +
                    "      \"type\": \"string\",\n" +
                    "      \"faker\": \"name\"\n" +
                    "    },\n" +
                    "    \"email\": {\n" +
                    "      \"type\": \"string\",\n" +
                    "      \"faker\": \"email\"\n" +
                    "    },\n" +
                    "    \"age\": {\n" +
                    "      \"type\": \"integer\",\n" +
                    "      \"minimum\": 18,\n" +
                    "      \"maximum\": 65,\n" +
                    "      \"faker\": \"age\"\n" +
                    "    }\n" +
                    "  }\n" +
                    "}");
        }
        
        // Parse the schema
        SchemaParser parser = new SchemaParser(tempFile);
        JsonSchema schema = parser.parse();
        
        // Verify the parsed schema
        assertEquals("object", schema.getRootType());
        assertNotNull(schema.getFields());
        assertEquals(4, schema.getFields().size());
        
        // Check that the fields were parsed correctly
        assertTrue(schema.getFields().containsKey("id"));
        assertTrue(schema.getFields().containsKey("name"));
        assertTrue(schema.getFields().containsKey("email"));
        assertTrue(schema.getFields().containsKey("age"));
        
        // Verify a field's properties
        JsonSchema.FieldDefinition ageDef = schema.getFields().get("age");
        assertEquals("integer", ageDef.getType());
        assertEquals("age", ageDef.getSemanticTag());
        assertEquals(18.0, ageDef.getConstraints().get("minimum"));
        assertEquals(65.0, ageDef.getConstraints().get("maximum"));
    }
    
    @Test
    public void testParseSchemaWithSemanticTag() throws IOException {
        // Test schema with semanticTag instead of faker for datetime fields
        String schemaJson = "{\n" +
                "  \"type\": \"object\",\n" +
                "  \"properties\": {\n" +
                "    \"id\": {\n" +
                "      \"type\": \"string\",\n" +
                "      \"faker\": \"uuid\"\n" +
                "    },\n" +
                "    \"name\": {\n" +
                "      \"type\": \"string\",\n" +
                "      \"faker\": \"name\"\n" +
                "    },\n" +
                "    \"registrationDate\": {\n" +
                "      \"type\": \"string\",\n" +
                "      \"semanticTag\": \"datetime\",\n" +
                "      \"constraints\": {\n" +
                "        \"format\": \"yyyy-MM-dd'T'HH:mm:ss'Z'\",\n" +
                "        \"min\": \"2023-01-01T00:00:00Z\",\n" +
                "        \"max\": \"2025-05-18T23:59:59Z\"\n" +
                "      }\n" +
                "    }\n" +
                "  }\n" +
                "}";
        
        // Parse the schema
        SchemaParser parser = new SchemaParser(schemaJson);
        JsonSchema schema = parser.parse();
        
        // Verify the parsed schema
        assertEquals("object", schema.getRootType());
        assertNotNull(schema.getFields());
        assertEquals(3, schema.getFields().size());
        
        // Check the datetime field was parsed correctly with the semanticTag
        assertTrue(schema.getFields().containsKey("registrationDate"));
        JsonSchema.FieldDefinition dateDef = schema.getFields().get("registrationDate");
        assertEquals("string", dateDef.getType());
        assertEquals("datetime", dateDef.getSemanticTag());
        
        // Verify the constraints from the constraints object were extracted
        Map<String, Object> constraints = dateDef.getConstraints();
        assertEquals("yyyy-MM-dd'T'HH:mm:ss'Z'", constraints.get("format"));
        assertEquals("2023-01-01T00:00:00Z", constraints.get("min"));
        assertEquals("2025-05-18T23:59:59Z", constraints.get("max"));
    }
}