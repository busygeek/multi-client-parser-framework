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
 * Represents a section of structured data (e.g., a table, list, or nested object)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Section {
    
    /**
     * Section identifier (e.g., "orders", "summary", "customers")
     */
    private String name;
    
    /**
     * Section type (TABLE, LIST, OBJECT, etc.)
     */
    private SectionType type;
    
    /**
     * Rows of data (for tables)
     */
    @Builder.Default
    private List<Map<String, Object>> rows = new ArrayList<>();
    
    /**
     * Key-value pairs (for simple sections)
     */
    @Builder.Default
    private Map<String, Object> fields = new HashMap<>();
    
    /**
     * Nested sections (for hierarchical data)
     */
    @Builder.Default
    private List<Section> children = new ArrayList<>();
    
    /**
     * Additional attributes
     */
    @Builder.Default
    private Map<String, String> attributes = new HashMap<>();
    
    public enum SectionType {
        TABLE,      // Tabular data (Excel sheet, HTML table)
        LIST,       // Array of items
        OBJECT,     // Single object with fields
        NESTED,     // Nested structure
        CUSTOM      // Custom structure
    }
    
    /**
     * Add a row to the section (for tables)
     */
    public void addRow(Map<String, Object> row) {
        this.rows.add(row);
    }
    
    /**
     * Add a field (for objects)
     */
    public void addField(String key, Object value) {
        this.fields.put(key, value);
    }
    
    /**
     * Add a child section
     */
    public void addChild(Section child) {
        this.children.add(child);
    }
}
