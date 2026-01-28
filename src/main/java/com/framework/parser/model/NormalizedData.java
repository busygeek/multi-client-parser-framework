package com.framework.parser.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Normalized data structure - Universal internal format
 * All parsers convert their specific formats into this structure
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NormalizedData {
    
    /**
     * Main data container - flat key-value structure
     */
    @Builder.Default
    private Map<String, Object> data = new HashMap<>();
    
    /**
     * Structured sections for hierarchical data
     */
    @Builder.Default
    private List<Section> sections = new ArrayList<>();
    
    /**
     * Metadata about the parsing process
     */
    @Builder.Default
    private Map<String, Metadata> metadata = new HashMap<>();
    
    /**
     * Add a data field
     */
    public void addField(String key, Object value) {
        this.data.put(key, value);
    }
    
    /**
     * Add a section
     */
    public void addSection(Section section) {
        this.sections.add(section);
    }
    
    /**
     * Add metadata
     */
    public void addMetadata(String key, Metadata metadata) {
        this.metadata.put(key, metadata);
    }
    
    /**
     * Get field value safely
     */
    public Object getField(String key) {
        return this.data.get(key);
    }
    
    /**
     * Get field as string
     */
    public String getFieldAsString(String key) {
        Object value = getField(key);
        return value != null ? value.toString() : null;
    }
    
    /**
     * Check if field exists
     */
    public boolean hasField(String key) {
        return this.data.containsKey(key);
    }
    
    /**
     * Merge another NormalizedData into this one
     */
    public void merge(NormalizedData other) {
        if (other != null) {
            this.data.putAll(other.getData());
            this.sections.addAll(other.getSections());
            this.metadata.putAll(other.getMetadata());
        }
    }
}
