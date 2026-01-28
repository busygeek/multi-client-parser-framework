package com.framework.parser.exception;

public class ClientConfigException extends RuntimeException {
    
    public ClientConfigException(String message) {
        super(message);
    }
    
    public ClientConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
