package com.framework.parser.exception;

public class ParserNotFoundException extends RuntimeException {
    
    public ParserNotFoundException(String message) {
        super(message);
    }
    
    public ParserNotFoundException(String message, Throwable cause) {
        super(message, cause);
    }
}
