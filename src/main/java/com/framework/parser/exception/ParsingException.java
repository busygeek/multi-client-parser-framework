package com.framework.parser.exception;

/**
 * Base exception for the parsing framework
 */
public class ParsingException extends RuntimeException {
    
    public ParsingException(String message) {
        super(message);
    }
    
    public ParsingException(String message, Throwable cause) {
        super(message, cause);
    }
}
