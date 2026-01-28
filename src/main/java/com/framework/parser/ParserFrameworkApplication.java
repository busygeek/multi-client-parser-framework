package com.framework.parser;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Multi-Client Parser Framework - Main Application
 * 
 * Production-ready framework for parsing multiple file formats
 * (JSON, XML, Excel, HTML) with client-specific rules and configurations.
 * 
 * @author Framework Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableAsync
public class ParserFrameworkApplication {

    public static void main(String[] args) {
        SpringApplication.run(ParserFrameworkApplication.class, args);
    }
}
