package com.github.smartnose.jsonstreamfaker;

import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the datetime generation functionality in FakeDataGenerator and GenerationController
 */
public class DateTimeGenerationTest {

    private JsonSchema.FieldDefinition createDatetimeField(String semanticTag, Map<String, Object> constraints) {
        return new JsonSchema.FieldDefinition("string", semanticTag, constraints, null, null);
    }
    
    /**
     * Test generation of datetime values with default format
     */
    @Test
    public void testDateTimeGeneration() {
        // Create a schema with datetime field
        Map<String, JsonSchema.FieldDefinition> fields = new HashMap<>();
        
        Map<String, Object> datetimeConstraints = new HashMap<>();
        fields.put("timestamp", createDatetimeField("datetime", datetimeConstraints));
        
        JsonSchema schema = new JsonSchema("object", fields);
        FakeDataGenerator generator = new FakeDataGenerator(schema);
        
        // Generate the object and check timestamp format
        JSONObject result = generator.generateObject();
        assertTrue(result.has("timestamp"), "Result should have timestamp field");
        
        String timestamp = result.getString("timestamp");
        assertTrue(isValidDatetime(timestamp), 
                "Generated timestamp should be a valid datetime: " + timestamp);
    }
    
    /**
     * Test generation of datetime values with custom format
     */
    @Test
    public void testDateTimeGenerationWithFormat() {
        // Create a schema with datetime field with custom format
        Map<String, JsonSchema.FieldDefinition> fields = new HashMap<>();
        
        Map<String, Object> datetimeConstraints = new HashMap<>();
        datetimeConstraints.put("format", "yyyy-MM-dd HH:mm");
        fields.put("timestamp", createDatetimeField("datetime", datetimeConstraints));
        
        JsonSchema schema = new JsonSchema("object", fields);
        FakeDataGenerator generator = new FakeDataGenerator(schema);
        
        // Generate the object and check timestamp format
        JSONObject result = generator.generateObject();
        assertTrue(result.has("timestamp"), "Result should have timestamp field");
        
        String timestamp = result.getString("timestamp");
        
        // Check that the format matches the pattern
        assertTrue(Pattern.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}", timestamp),
                "Generated timestamp should match custom format: " + timestamp);
        
        // Verify it's a valid datetime in the specified format
        try {
            LocalDateTime.parse(timestamp, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        } catch (DateTimeParseException e) {
            fail("Generated timestamp is not a valid date in the expected format: " + timestamp);
        }
    }
    
    /**
     * Test generation of date-only values
     */
    @Test
    public void testDateGeneration() {
        // Create a schema with date field
        Map<String, JsonSchema.FieldDefinition> fields = new HashMap<>();
        
        Map<String, Object> dateConstraints = new HashMap<>();
        fields.put("date", createDatetimeField("date", dateConstraints));
        
        JsonSchema schema = new JsonSchema("object", fields);
        FakeDataGenerator generator = new FakeDataGenerator(schema);
        
        // Generate the object and check date format
        JSONObject result = generator.generateObject();
        assertTrue(result.has("date"), "Result should have date field");
        
        String date = result.getString("date");
        
        // Check that the format matches the date-only pattern
        assertTrue(Pattern.matches("\\d{4}-\\d{2}-\\d{2}", date),
                "Generated date should match yyyy-MM-dd format: " + date);
        
        // Verify it's a valid date
        try {
            LocalDate.parse(date, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        } catch (DateTimeParseException e) {
            fail("Generated date is not valid: " + date);
        }
    }
    
    /**
     * Test generation of time-only values
     */
    @Test
    public void testTimeGeneration() {
        // Create a schema with time field
        Map<String, JsonSchema.FieldDefinition> fields = new HashMap<>();
        
        Map<String, Object> timeConstraints = new HashMap<>();
        fields.put("time", createDatetimeField("time", timeConstraints));
        
        JsonSchema schema = new JsonSchema("object", fields);
        FakeDataGenerator generator = new FakeDataGenerator(schema);
        
        // Generate the object and check time format
        JSONObject result = generator.generateObject();
        assertTrue(result.has("time"), "Result should have time field");
        
        String time = result.getString("time");
        
        // Check that the format matches the time-only pattern
        assertTrue(Pattern.matches("\\d{2}:\\d{2}:\\d{2}", time),
                "Generated time should match HH:mm:ss format: " + time);
    }
    
    /**
     * Test generation of Unix timestamps
     */
    @Test
    public void testTimestampGeneration() {
        // Create a schema with timestamp field
        Map<String, JsonSchema.FieldDefinition> fields = new HashMap<>();
        
        Map<String, Object> timestampConstraints = new HashMap<>();
        fields.put("unixtime", createDatetimeField("timestamp", timestampConstraints));
        
        // Add millisecond timestamp too
        Map<String, Object> msTimestampConstraints = new HashMap<>();
        msTimestampConstraints.put("milliseconds", true);
        fields.put("unixtime_ms", createDatetimeField("timestamp", msTimestampConstraints));
        
        JsonSchema schema = new JsonSchema("object", fields);
        FakeDataGenerator generator = new FakeDataGenerator(schema);
        
        // Generate the object and check timestamps
        JSONObject result = generator.generateObject();
        assertTrue(result.has("unixtime"), "Result should have unixtime field");
        assertTrue(result.has("unixtime_ms"), "Result should have unixtime_ms field");
        
        String unixtime = result.getString("unixtime");
        String unixtime_ms = result.getString("unixtime_ms");
        
        // Check that they are numeric values
        assertTrue(Pattern.matches("\\d+", unixtime),
                "Generated unixtime should be numeric: " + unixtime);
        assertTrue(Pattern.matches("\\d+", unixtime_ms),
                "Generated unixtime_ms should be numeric: " + unixtime_ms);
        
        // Verify the millisecond timestamp has more digits (at least 3 more)
        assertTrue(unixtime_ms.length() >= unixtime.length() + 3,
                "Millisecond timestamp should have at least 3 more digits than second timestamp");
    }
    
    /**
     * Test GenerationController with timestamp generation
     */
    @Test
    public void testGenerationControllerWithTimestamp() throws IOException {
        // Create a schema with a field
        Map<String, JsonSchema.FieldDefinition> fields = new HashMap<>();
        fields.put("name", createDatetimeField("name", new HashMap<>()));
        JsonSchema schema = new JsonSchema("object", fields);
        
        // Create a memory sink to capture output
        TestDataSink dataSink = new TestDataSink();
        FakeDataGenerator generator = new FakeDataGenerator(schema);
        
        // Create controller with timestamp generation enabled
        GenerationController controller = new GenerationController(
                generator, dataSink, 5L, null, true, "generatedAt");
        
        // Generate data
        controller.start();
        
        // Verify all generated objects have the timestamp field
        List<JSONObject> generatedObjects = dataSink.getObjects();
        assertEquals(5, generatedObjects.size(), "Should have generated 5 objects");
        
        for (JSONObject obj : generatedObjects) {
            assertTrue(obj.has("generatedAt"), "Object should have generatedAt field");
            String timestamp = obj.getString("generatedAt");
            assertTrue(isValidIsoInstant(timestamp), 
                    "Generated timestamp should be a valid ISO-8601 instant: " + timestamp);
        }
    }
    
    /**
     * Test data sink implementation that stores generated objects in memory
     */
    private static class TestDataSink implements DataSink {
        private final List<JSONObject> objects = new java.util.ArrayList<>();
        
        @Override
        public void send(JSONObject jsonObject) throws IOException {
            objects.add(new JSONObject(jsonObject.toString()));
        }
        
        @Override
        public void flush() throws IOException {
            // Nothing to do
        }
        
        @Override
        public void close() throws IOException {
            // Nothing to do
        }
        
        public List<JSONObject> getObjects() {
            return objects;
        }
    }
    
    /**
     * Check if a string is a valid ISO-8601 datetime
     */
    private boolean isValidIsoInstant(String datetime) {
        try {
            java.time.Instant.parse(datetime);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }
    
    /**
     * Check if a string is a valid datetime (more flexible than ISO-8601)
     */
    private boolean isValidDatetime(String datetime) {
        try {
            // Try multiple formats
            try {
                ZonedDateTime.parse(datetime);
                return true;
            } catch (DateTimeParseException e1) {
                try {
                    LocalDateTime.parse(datetime, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'"));
                    return true;
                } catch (DateTimeParseException e2) {
                    LocalDateTime.parse(datetime);
                    return true;
                }
            }
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * Test datetime generation with semantic tags and constraints like those in person-schema.json
     */
    @Test
    public void testDateTimeGenerationWithSemanticTagAndConstraints() {
        // Create a schema with datetime field using semanticTag (as in person-schema.json)
        Map<String, JsonSchema.FieldDefinition> fields = new HashMap<>();
        
        Map<String, Object> datetimeConstraints = new HashMap<>();
        datetimeConstraints.put("format", "yyyy-MM-dd'T'HH:mm:ss'Z'");
        datetimeConstraints.put("min", "2023-01-01T00:00:00Z");
        datetimeConstraints.put("max", "2025-05-18T23:59:59Z");
        
        // Create field with "datetime" semantic tag, just like in person-schema.json
        JsonSchema.FieldDefinition registrationDateField = 
            new JsonSchema.FieldDefinition("string", "datetime", datetimeConstraints, null, null);
        fields.put("registrationDate", registrationDateField);
        
        JsonSchema schema = new JsonSchema("object", fields);
        FakeDataGenerator generator = new FakeDataGenerator(schema);
        
        // Generate and verify the datetime
        JSONObject result = generator.generateObject();
        assertTrue(result.has("registrationDate"), "Result should have registrationDate field");
        
        String datetime = result.getString("registrationDate");
        System.out.println("Generated datetime: " + datetime);
        
        // Format check
        assertTrue(
            Pattern.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z", datetime),
            "Generated datetime should match yyyy-MM-dd'T'HH:mm:ss'Z' format: " + datetime
        );
        
        // Parse and verify bounds
        try {
            // Fix: Don't quote the Z timezone designator - it's not a literal character
            ZonedDateTime parsedDate = ZonedDateTime.parse(datetime, 
                DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssX"));
            
            ZonedDateTime minDate = ZonedDateTime.parse("2023-01-01T00:00:00Z", 
                DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssX"));
            ZonedDateTime maxDate = ZonedDateTime.parse("2025-05-18T23:59:59Z", 
                DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssX"));
            
            assertTrue(parsedDate.compareTo(minDate) >= 0, "Generated date should be >= min constraint");
            assertTrue(parsedDate.compareTo(maxDate) <= 0, "Generated date should be <= max constraint");
        } catch (DateTimeParseException e) {
            fail("Generated datetime is not valid: " + datetime + ", Error: " + e.getMessage());
        }
    }
    
    /**
     * Test schema processing from JSON string to object generation
     */
    @Test
    public void testSchemaProcessingFromJson() throws IOException {
        // Sample schema similar to person-schema.json with datetime field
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
        
        // Use the actual schema parsing logic that the application uses
        JsonSchema schema = new SchemaParser(schemaJson).parse();
        FakeDataGenerator generator = new FakeDataGenerator(schema);
        
        // Generate multiple objects to ensure consistency
        for (int i = 0; i < 5; i++) {
            JSONObject result = generator.generateObject();
            assertTrue(result.has("registrationDate"), "Result should have registrationDate field");
            
            String datetime = result.getString("registrationDate");
            
            // Verify format and validity
            assertTrue(
                Pattern.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z", datetime),
                "Generated datetime should match yyyy-MM-dd'T'HH:mm:ss'Z' format: " + datetime
            );
            
            try {
                // Fix: Use the correct pattern for parsing ISO-8601 datetimes with Z timezone
                ZonedDateTime.parse(datetime, DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssX"));
            } catch (DateTimeParseException e) {
                fail("Generated datetime is not valid: " + datetime + ", Error: " + e.getMessage());
            }
        }
    }
    
    /**
     * Test schema processing from JSON string to object generation
     * This tests the full pipeline from schema parsing to data generation,
     * specifically for semanticTag-based datetime fields
     */
    @Test
    public void testSchemaProcessingFromJsonWithSemanticTag() throws IOException {
        // Sample schema similar to person-schema.json with datetime field using semanticTag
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
        
        // Parse schema from JSON string
        SchemaParser parser = new SchemaParser(schemaJson);
        JsonSchema schema = parser.parse();
        
        // Create generator with the parsed schema
        FakeDataGenerator generator = new FakeDataGenerator(schema);
        
        // Generate multiple objects to ensure consistency
        for (int i = 0; i < 5; i++) {
            JSONObject result = generator.generateObject();
            assertTrue(result.has("registrationDate"), "Result should have registrationDate field");
            
            String datetime = result.getString("registrationDate");
            System.out.println("Generated datetime: " + datetime);
            
            // Verify format and validity
            assertTrue(
                Pattern.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}Z", datetime),
                "Generated datetime should match yyyy-MM-dd'T'HH:mm:ss'Z' format: " + datetime
            );
            
            try {
                ZonedDateTime parsedDate = ZonedDateTime.parse(datetime, 
                    DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssX"));
                
                ZonedDateTime minDate = ZonedDateTime.parse("2023-01-01T00:00:00Z", 
                    DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssX"));
                ZonedDateTime maxDate = ZonedDateTime.parse("2025-05-18T23:59:59Z", 
                    DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ssX"));
                
                assertTrue(parsedDate.compareTo(minDate) >= 0, "Generated date should be >= min constraint");
                assertTrue(parsedDate.compareTo(maxDate) <= 0, "Generated date should be <= max constraint");
            } catch (DateTimeParseException e) {
                fail("Generated datetime is not valid: " + datetime);
            }
        }
    }
}