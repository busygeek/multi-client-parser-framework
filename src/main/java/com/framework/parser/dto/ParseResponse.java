package com.framework.parser.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Response DTO for file parsing
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParseResponse {
    
    /**
     * Generated HTML output
     */
    private String html;
    
    /**
     * Success indicator
     */
    private boolean success;
    
    /**
     * Processing timestamp
     */
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
    
    /**
     * Processing time in milliseconds
     */
    private Long processingTimeMs;
    
    /**
     * Client ID
     */
    private String clientId;
    
    /**
     * Original filename
     */
    private String filename;
    
    /**
     * Optional metadata (if requested)
     */
    private Map<String, Object> metadata;
    
    /**
     * Optional raw data (if requested)
     */
    private Object rawData;
    
    /**
     * Error message (if failed)
     */
    private String errorMessage;
    
    /**
     * Error code (if failed)
     */
    private String errorCode;
}
