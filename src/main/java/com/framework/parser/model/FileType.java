package com.framework.parser.model;

import lombok.Getter;

/**
 * Supported file types for parsing
 */
@Getter
public enum FileType {
    JSON("application/json", ".json"),
    XML("application/xml", ".xml"),
    EXCEL("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ".xlsx"),
    HTML("text/html", ".html");

    private final String mimeType;
    private final String extension;

    FileType(String mimeType, String extension) {
        this.mimeType = mimeType;
        this.extension = extension;
    }

    public static FileType fromFilename(String filename) {
        if (filename == null) {
            throw new IllegalArgumentException("Filename cannot be null");
        }
        
        String lowerFilename = filename.toLowerCase();
        if (lowerFilename.endsWith(".json")) return JSON;
        if (lowerFilename.endsWith(".xml")) return XML;
        if (lowerFilename.endsWith(".xlsx") || lowerFilename.endsWith(".xls")) return EXCEL;
        if (lowerFilename.endsWith(".html") || lowerFilename.endsWith(".htm")) return HTML;
        
        throw new IllegalArgumentException("Unsupported file type: " + filename);
    }

    public static FileType fromMimeType(String mimeType) {
        if (mimeType == null) {
            throw new IllegalArgumentException("MIME type cannot be null");
        }
        
        for (FileType type : values()) {
            if (type.mimeType.equals(mimeType)) {
                return type;
            }
        }
        
        throw new IllegalArgumentException("Unsupported MIME type: " + mimeType);
    }
}
