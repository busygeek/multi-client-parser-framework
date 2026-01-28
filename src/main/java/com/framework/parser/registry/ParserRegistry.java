package com.framework.parser.registry;

import com.framework.parser.exception.ParserNotFoundException;
import com.framework.parser.model.FileType;
import com.framework.parser.parser.FileParser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry for file parsers
 * Automatically discovers and registers all FileParser implementations
 */
@Slf4j
@Component
public class ParserRegistry {
    
    private final Map<FileType, FileParser> parserMap = new ConcurrentHashMap<>();
    
    /**
     * Constructor injection - Spring autowires all FileParser beans
     */
    public ParserRegistry(List<FileParser> parsers) {
        log.info("Initializing Parser Registry with {} parsers", parsers.size());
        
        for (FileParser parser : parsers) {
            FileType fileType = parser.getFileType();
            parserMap.put(fileType, parser);
            log.info("Registered parser: {} for file type: {}", 
                    parser.getClass().getSimpleName(), fileType);
        }
    }
    
    /**
     * Get parser for a specific file type
     */
    public FileParser getParser(FileType fileType) {
        FileParser parser = parserMap.get(fileType);
        
        if (parser == null) {
            log.error("No parser found for file type: {}", fileType);
            throw new ParserNotFoundException("No parser registered for file type: " + fileType);
        }
        
        return parser;
    }
    
    /**
     * Check if a parser exists for the given file type
     */
    public boolean hasParser(FileType fileType) {
        return parserMap.containsKey(fileType);
    }
    
    /**
     * Get all registered file types
     */
    public Map<FileType, FileParser> getAllParsers() {
        return new ConcurrentHashMap<>(parserMap);
    }
}
