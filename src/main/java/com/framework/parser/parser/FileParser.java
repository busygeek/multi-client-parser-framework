package com.framework.parser.parser;

import com.framework.parser.config.ClientConfig;
import com.framework.parser.model.FileType;
import com.framework.parser.model.NormalizedData;

import java.io.InputStream;

/**
 * Base interface for all file parsers
 * Strategy pattern for different file types
 */
public interface FileParser {
    
    /**
     * Check if this parser supports the given file type
     */
    boolean supports(FileType fileType);
    
    /**
     * Parse the input stream and return normalized data
     * 
     * @param inputStream The input file stream
     * @param config Client-specific configuration
     * @param filename Original filename (for context)
     * @return Normalized data structure
     */
    NormalizedData parse(InputStream inputStream, ClientConfig config, String filename);
    
    /**
     * Get the file type this parser handles
     */
    FileType getFileType();
}
