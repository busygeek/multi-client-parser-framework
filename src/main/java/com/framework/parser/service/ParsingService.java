package com.framework.parser.service;

import com.framework.parser.config.ClientConfig;
import com.framework.parser.dto.ParseRequest;
import com.framework.parser.dto.ParseResponse;
import com.framework.parser.engine.RuleEngine;
import com.framework.parser.exception.ParsingException;
import com.framework.parser.model.FileType;
import com.framework.parser.model.NormalizedData;
import com.framework.parser.parser.FileParser;
import com.framework.parser.registry.ClientConfigRegistry;
import com.framework.parser.registry.ParserRegistry;
import com.framework.parser.renderer.HtmlRenderer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Main parsing service - Orchestrates the entire parsing pipeline
 * 
 * Pipeline:
 * 1. Load client configuration
 * 2. Determine file type
 * 3. Get appropriate parser
 * 4. Parse file to normalized data
 * 5. Apply rules and business logic
 * 6. Render to HTML
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ParsingService {
    
    private final ClientConfigRegistry clientConfigRegistry;
    private final ParserRegistry parserRegistry;
    private final RuleEngine ruleEngine;
    private final HtmlRenderer htmlRenderer;
    
    /**
     * Main entry point for file parsing
     */
    public ParseResponse parseFile(String clientId, MultipartFile file, ParseRequest request) {
        long startTime = System.currentTimeMillis();
        
        log.info("Starting file parsing - Client: {}, File: {}", clientId, file.getOriginalFilename());
        
        try {
            // Step 1: Load client configuration
            ClientConfig config = clientConfigRegistry.getConfig(clientId);
            log.debug("Loaded configuration for client: {}", clientId);
            
            // Step 2: Determine file type
            FileType fileType = FileType.fromFilename(file.getOriginalFilename());
            log.debug("Detected file type: {}", fileType);
            
            // Step 3: Validate client supports this file type
            validateFileType(config, fileType);
            
            // Step 4: Get appropriate parser
            FileParser parser = parserRegistry.getParser(fileType);
            log.debug("Using parser: {}", parser.getClass().getSimpleName());
            
            // Step 5: Parse file
            NormalizedData normalizedData;
            try (InputStream inputStream = file.getInputStream()) {
                normalizedData = parser.parse(inputStream, config, file.getOriginalFilename());
            }
            log.info("Successfully parsed file to normalized data");
            
            // Step 6: Apply rules and business logic
            normalizedData = ruleEngine.applyRules(normalizedData, config);
            log.info("Applied rules and business logic");
            
            // Step 7: Render to HTML
            String html = htmlRenderer.render(normalizedData, config);
            log.info("Rendered HTML output");
            
            // Step 8: Build response
            ParseResponse response = ParseResponse.builder()
                    .success(true)
                    .html(html)
                    .clientId(clientId)
                    .filename(file.getOriginalFilename())
                    .timestamp(LocalDateTime.now())
                    .processingTimeMs(System.currentTimeMillis() - startTime)
                    .build();
            
            // Add metadata if requested
            if (request.isIncludeMetadata()) {
                response.setMetadata(convertMetadataToMap(normalizedData));
            }
            
            // Add raw data if requested
            if (request.isReturnRawData()) {
                response.setRawData(normalizedData);
            }
            
            log.info("File parsing completed successfully in {}ms", response.getProcessingTimeMs());
            return response;
            
        } catch (Exception e) {
            log.error("File parsing failed for client: {}, file: {}", 
                    clientId, file.getOriginalFilename(), e);
            
            return ParseResponse.builder()
                    .success(false)
                    .clientId(clientId)
                    .filename(file.getOriginalFilename())
                    .timestamp(LocalDateTime.now())
                    .processingTimeMs(System.currentTimeMillis() - startTime)
                    .errorMessage(e.getMessage())
                    .errorCode(determineErrorCode(e))
                    .build();
        }
    }
    
    /**
     * Parse file from InputStream (for programmatic usage)
     */
    public ParseResponse parseFile(String clientId, InputStream inputStream, 
                                   String filename, ParseRequest request) {
        long startTime = System.currentTimeMillis();
        
        log.info("Starting file parsing - Client: {}, File: {}", clientId, filename);
        
        try {
            // Step 1: Load client configuration
            ClientConfig config = clientConfigRegistry.getConfig(clientId);
            
            // Step 2: Determine file type
            FileType fileType = FileType.fromFilename(filename);
            
            // Step 3: Validate
            validateFileType(config, fileType);
            
            // Step 4: Get parser
            FileParser parser = parserRegistry.getParser(fileType);
            
            // Step 5: Parse
            NormalizedData normalizedData = parser.parse(inputStream, config, filename);
            
            // Step 6: Apply rules
            normalizedData = ruleEngine.applyRules(normalizedData, config);
            
            // Step 7: Render
            String html = htmlRenderer.render(normalizedData, config);
            
            // Step 8: Build response
            ParseResponse response = ParseResponse.builder()
                    .success(true)
                    .html(html)
                    .clientId(clientId)
                    .filename(filename)
                    .timestamp(LocalDateTime.now())
                    .processingTimeMs(System.currentTimeMillis() - startTime)
                    .build();
            
            if (request.isIncludeMetadata()) {
                response.setMetadata(convertMetadataToMap(normalizedData));
            }
            
            if (request.isReturnRawData()) {
                response.setRawData(normalizedData);
            }
            
            log.info("File parsing completed successfully in {}ms", response.getProcessingTimeMs());
            return response;
            
        } catch (Exception e) {
            log.error("File parsing failed", e);
            
            return ParseResponse.builder()
                    .success(false)
                    .clientId(clientId)
                    .filename(filename)
                    .timestamp(LocalDateTime.now())
                    .processingTimeMs(System.currentTimeMillis() - startTime)
                    .errorMessage(e.getMessage())
                    .errorCode(determineErrorCode(e))
                    .build();
        }
    }
    
    /**
     * Validate that client supports the file type
     */
    private void validateFileType(ClientConfig config, FileType fileType) {
        if (config.getClient() == null || 
            config.getClient().getSupportedFileTypes() == null || 
            config.getClient().getSupportedFileTypes().isEmpty()) {
            return; // No restrictions
        }
        
        if (!config.getClient().getSupportedFileTypes().contains(fileType)) {
            throw new ParsingException(
                    String.format("Client %s does not support file type: %s", 
                            config.getClient().getId(), fileType));
        }
    }
    
    /**
     * Convert metadata to simple map for response
     */
    private Map<String, Object> convertMetadataToMap(NormalizedData data) {
        Map<String, Object> metadataMap = new HashMap<>();
        
        data.getMetadata().forEach((key, metadata) -> {
            Map<String, Object> metaInfo = new HashMap<>();
            metaInfo.put("sourceFile", metadata.getSourceFile());
            metaInfo.put("fileType", metadata.getFileType());
            metaInfo.put("parsedAt", metadata.getParsedAt());
            metaInfo.put("recordCount", metadata.getRecordCount());
            metaInfo.put("processingTimeMs", metadata.getProcessingTimeMs());
            
            if (!metadata.getWarnings().isEmpty()) {
                metaInfo.put("warnings", metadata.getWarnings());
            }
            
            metadataMap.put(key, metaInfo);
        });
        
        return metadataMap;
    }
    
    /**
     * Determine error code based on exception type
     */
    private String determineErrorCode(Exception e) {
        if (e instanceof ParsingException) {
            return "PARSING_ERROR";
        } else if (e instanceof IllegalArgumentException) {
            return "INVALID_INPUT";
        } else {
            return "INTERNAL_ERROR";
        }
    }
    
    /**
     * Health check method
     */
    public Map<String, Object> getHealth() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("timestamp", LocalDateTime.now());
        health.put("registeredClients", clientConfigRegistry.getAllConfigs().size());
        health.put("registeredParsers", parserRegistry.getAllParsers().size());
        return health;
    }
}
