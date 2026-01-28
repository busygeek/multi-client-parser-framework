package com.framework.parser.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;

/**
 * Request DTO for file parsing
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ParseRequest {
    
    @NotBlank(message = "Client ID is required")
    private String clientId;
    
    @NotBlank(message = "Filename is required")
    private String filename;
    
    // File content will be sent as multipart/form-data
    // or could be base64 encoded
    
    /**
     * Optional: Override client configuration at runtime
     */
    private boolean includeMetadata;
    
    /**
     * Optional: Return raw normalized data instead of HTML
     */
    private boolean returnRawData;
}
