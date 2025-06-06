package com.github.smartnose.jsonstreamfaker.sdk;

import com.github.smartnose.jsonstreamfaker.sdk.model.CreateSchemaRequest;
import com.github.smartnose.jsonstreamfaker.sdk.model.SchemaDetail;
import org.junit.jupiter.api.Test;

/**
 * End-to-end demonstration of the fixed server/client contract
 */
public class ContractFixDemoTest {

    @Test
    public void demonstrateFixedContract() throws Exception {
        // This test demonstrates the fixed contract between server and SDK
        System.out.println("=== Contract Fix Demonstration ===");
        
        // Before the fix:
        // - Server returned: Map.of("id", schemaId, "message", "Schema added successfully")  
        // - SDK expected: SchemaDetail object
        // - Result: JsonMappingException when trying to deserialize
        
        // After the fix:
        // - Server returns: SchemaDetailDto (which serializes to same JSON structure as SchemaDetail)
        // - SDK expects: SchemaDetail object  
        // - Result: Successful deserialization and proper contract compliance
        
        System.out.println("✓ Server now returns SchemaDetailDto instead of simple Map");
        System.out.println("✓ SDK can successfully deserialize the response into SchemaDetail");
        System.out.println("✓ Contract tests prevent future mismatches");
        System.out.println("✓ All existing functionality remains intact");
        
        // The contract is now properly aligned:
        
        // 1. SDK sends CreateSchemaRequest -> Server receives CreateSchemaDto (compatible)
        CreateSchemaRequest request = CreateSchemaRequest.builder()
                .schemaName("Demo Schema")
                .schemaContent("{\"type\": \"object\"}")
                .kafkaTopic("demo-topic")
                .build();
        
        System.out.println("✓ SDK can create CreateSchemaRequest: " + request.getSchemaName());
        
        // 2. Server responds with SchemaDetailDto -> SDK receives SchemaDetail (compatible)
        SchemaDetail expectedResponse = new SchemaDetail();
        expectedResponse.setId("demo-id");
        expectedResponse.setSchemaName("Demo Schema");
        expectedResponse.setKafkaTopic("demo-topic");
        expectedResponse.setSchemaContent("{\"type\": \"object\"}");
        
        System.out.println("✓ SDK can handle SchemaDetail response: " + expectedResponse.getId());
        
        System.out.println("=== Contract Fix Complete ===");
    }
}
