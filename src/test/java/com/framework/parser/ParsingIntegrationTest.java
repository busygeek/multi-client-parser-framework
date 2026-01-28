package com.framework.parser;

import com.framework.parser.config.ClientConfig;
import com.framework.parser.dto.ParseRequest;
import com.framework.parser.dto.ParseResponse;
import com.framework.parser.registry.ClientConfigRegistry;
import com.framework.parser.service.ParsingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;

import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests for the parsing framework
 */
@SpringBootTest
public class ParsingIntegrationTest {
    
    @Autowired
    private ParsingService parsingService;
    
    @Autowired
    private ClientConfigRegistry clientConfigRegistry;
    
    @Test
    public void testApplicationStarts() {
        assertNotNull(parsingService);
        assertNotNull(clientConfigRegistry);
    }
    
    @Test
    public void testClientConfigLoading() {
        // Test that clientA config is loaded
        assertTrue(clientConfigRegistry.hasConfig("clientA"));
        
        ClientConfig config = clientConfigRegistry.getConfig("clientA");
        assertNotNull(config);
        assertEquals("clientA", config.getClient().getId());
        assertEquals("Financial Services Client A", config.getClient().getName());
    }
    
    @Test
    public void testJsonFileParsing() throws Exception {
        // Load sample JSON
        InputStream is = getClass().getClassLoader()
                .getResourceAsStream("sample-data.json");
        assertNotNull(is, "Sample JSON file not found");
        
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "sample-data.json",
                "application/json",
                is
        );
        
        ParseRequest request = ParseRequest.builder()
                .clientId("clientA")
                .filename("sample-data.json")
                .includeMetadata(true)
                .build();
        
        ParseResponse response = parsingService.parseFile("clientA", file, request);
        
        // Assertions
        assertTrue(response.isSuccess(), "Parsing should succeed");
        assertNotNull(response.getHtml(), "HTML output should not be null");
        assertTrue(response.getHtml().contains("<!DOCTYPE html>"), "Should contain HTML");
        assertEquals("clientA", response.getClientId());
        assertEquals("sample-data.json", response.getFilename());
        assertNotNull(response.getProcessingTimeMs());
        assertTrue(response.getProcessingTimeMs() > 0);
        
        // Check metadata
        assertNotNull(response.getMetadata());
        
        System.out.println("=== Test Passed ===");
        System.out.println("Processing Time: " + response.getProcessingTimeMs() + "ms");
        System.out.println("HTML Length: " + response.getHtml().length());
    }
    
    @Test
    public void testHealthCheck() {
        var health = parsingService.getHealth();
        
        assertNotNull(health);
        assertEquals("UP", health.get("status"));
        assertTrue((Integer) health.get("registeredClients") >= 2); // clientA and clientB
        assertTrue((Integer) health.get("registeredParsers") >= 4); // JSON, XML, Excel, HTML
    }
}
