package com.framework.parser.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Metadata about parsed data
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Metadata {
    
    /**
     * Source file name
     */
    private String sourceFile;
    
    /**
     * File type
     */
    private FileType fileType;
    
    /**
     * Parsing timestamp
     */
    @Builder.Default
    private LocalDateTime parsedAt = LocalDateTime.now();
    
    /**
     * Number of records/rows processed
     */
    private Long recordCount;
    
    /**
     * File size in bytes
     */
    private Long fileSize;
    
    /**
     * Processing time in milliseconds
     */
    private Long processingTimeMs;
    
    /**
     * Additional custom metadata
     */
    @Builder.Default
    private Map<String, Object> customAttributes = new HashMap<>();
    
    /**
     * Any warnings during parsing
     */
    @Builder.Default
    private Map<String, String> warnings = new HashMap<>();
    
    public void addCustomAttribute(String key, Object value) {
        this.customAttributes.put(key, value);
    }
    
    public void addWarning(String code, String message) {
        this.warnings.put(code, message);
    }
}
