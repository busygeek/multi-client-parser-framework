package com.framework.parser.controller;

import com.framework.parser.dto.ParseRequest;
import com.framework.parser.dto.ParseResponse;
import com.framework.parser.service.ParsingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.validation.Valid;
import java.util.Map;

/**
 * REST Controller for file parsing operations
 */
@Slf4j
@RestController
@RequestMapping("/api/parse")
@RequiredArgsConstructor
public class ParsingController {
    
    private final ParsingService parsingService;
    
    /**
     * Parse a file and return HTML
     * 
     * @param clientId Client identifier
     * @param file File to parse
     * @param includeMetadata Include metadata in response
     * @param returnRawData Return raw normalized data
     * @return Parse response with HTML
     */
    @PostMapping(value = "/{clientId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ParseResponse> parseFile(
            @PathVariable String clientId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "includeMetadata", defaultValue = "false") boolean includeMetadata,
            @RequestParam(value = "returnRawData", defaultValue = "false") boolean returnRawData) {
        
        log.info("Received parse request - Client: {}, File: {}, Size: {} bytes", 
                clientId, file.getOriginalFilename(), file.getSize());
        
        ParseRequest request = ParseRequest.builder()
                .clientId(clientId)
                .filename(file.getOriginalFilename())
                .includeMetadata(includeMetadata)
                .returnRawData(returnRawData)
                .build();
        
        ParseResponse response = parsingService.parseFile(clientId, file, request);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }
    }
    
    /**
     * Parse a file with explicit request body (alternative endpoint)
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ParseResponse> parseFileWithRequest(
            @RequestParam("file") MultipartFile file,
            @Valid @ModelAttribute ParseRequest request) {
        
        log.info("Received parse request with body - Client: {}, File: {}", 
                request.getClientId(), file.getOriginalFilename());
        
        ParseResponse response = parsingService.parseFile(request.getClientId(), file, request);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }
    }
    
    /**
     * Get raw HTML output only (for direct rendering)
     */
    @PostMapping(value = "/{clientId}/html", 
                 consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
                 produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> parseFileToHtml(
            @PathVariable String clientId,
            @RequestParam("file") MultipartFile file) {
        
        log.info("Received HTML parse request - Client: {}, File: {}", 
                clientId, file.getOriginalFilename());
        
        ParseRequest request = ParseRequest.builder()
                .clientId(clientId)
                .filename(file.getOriginalFilename())
                .includeMetadata(false)
                .returnRawData(false)
                .build();
        
        ParseResponse response = parsingService.parseFile(clientId, file, request);
        
        if (response.isSuccess()) {
            return ResponseEntity.ok()
                    .contentType(MediaType.TEXT_HTML)
                    .body(response.getHtml());
        } else {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .contentType(MediaType.TEXT_HTML)
                    .body("<html><body><h1>Error</h1><p>" + response.getErrorMessage() + "</p></body></html>");
        }
    }
    
    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> health = parsingService.getHealth();
        return ResponseEntity.ok(health);
    }
    
    /**
     * Test endpoint
     */
    @GetMapping("/test")
    public ResponseEntity<String> test() {
        return ResponseEntity.ok("Multi-Client Parser Framework is running!");
    }
}
