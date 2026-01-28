package com.framework.parser.config;

import com.framework.parser.model.FileType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Complete client configuration loaded from YAML
 * Combines client settings, parsing config, and rules in one structure
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClientConfig {
    
    // ========== CLIENT INFORMATION ==========
    private Client client;
    
    // ========== PARSING CONFIGURATION ==========
    private Parsing parsing;
    
    // ========== RULES ==========
    private Rules rules;
    
    // ========== OUTPUT CONFIGURATION ==========
    private Output output;
    
    // ========== BUSINESS LOGIC ==========
    private Logic logic;
    
    /**
     * Client basic information
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Client {
        private String id;
        private String name;
        private List<FileType> supportedFileTypes;
        private String template; // Optional custom template
        private String description;
    }
    
    /**
     * Parsing configuration for different file types
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Parsing {
        private JsonParsing json;
        private HtmlParsing html;
        private ExcelParsing excel;
        private XmlParsing xml;
        
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class JsonParsing {
            @Builder.Default
            private String mode = "streaming"; // streaming or tree
            @Builder.Default
            private boolean prettyPrint = false;
        }
        
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class HtmlParsing {
            @Builder.Default
            private String selectorType = "css"; // css or xpath
            @Builder.Default
            private boolean preserveWhitespace = false;
        }
        
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class ExcelParsing {
            @Builder.Default
            private String mode = "streaming"; // streaming or full
            @Builder.Default
            private int headerScanLimit = 20; // How many rows to scan for header
            @Builder.Default
            private boolean ignoreEmptyRows = true;
            @Builder.Default
            private boolean trimCellValues = true;
        }
        
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class XmlParsing {
            @Builder.Default
            private String mode = "streaming"; // streaming or dom
            @Builder.Default
            private boolean namespaceAware = false;
        }
    }
    
    /**
     * All rules for this client
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Rules {
        @Builder.Default
        private List<CommonRule> common = new ArrayList<>();
        
        @Builder.Default
        private List<JsonRule> jsonRules = new ArrayList<>();
        
        @Builder.Default
        private List<HtmlRule> htmlRules = new ArrayList<>();
        
        @Builder.Default
        private List<ExcelRule> excelRules = new ArrayList<>();
        
        @Builder.Default
        private List<XmlRule> xmlRules = new ArrayList<>();
    }
    
    /**
     * Common rules applicable to all file types
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CommonRule {
        private String name;
        private String source; // json, excel, html, xml
        private String path;
        private String defaultValue;
        private boolean required;
        private String dataType; // string, number, date, boolean
    }
    
    /**
     * JSON-specific rules
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class JsonRule {
        private String name;
        private String jsonPath; // JSONPath expression
        private String defaultValue;
        private boolean required;
        private String transform; // Optional transformation
    }
    
    /**
     * HTML-specific rules
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HtmlRule {
        private String name;
        private String selector; // CSS selector
        private String xpath; // XPath (alternative)
        private String attribute; // Optional attribute to extract
        private String searchString; // Text to search for
        private boolean required;
    }
    
    /**
     * Excel-specific rules - handles complex Excel scenarios
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExcelRule {
        private String name;
        private SheetMatch sheetMatch;
        private TableConfig table;
        private CellsConfig cells;
        private String readMode; // table, cells, range, dynamic
        
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class SheetMatch {
            private String byName;
            private String byIndex;
            private String byRegex;
        }
        
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class TableConfig {
            private HeaderRow headerRow;
            @Builder.Default
            private Map<String, String> columns = new HashMap<>(); // fieldName -> columnName
            private ReadUntil readUntil;
            private Integer startRow;
            private Integer endRow;
            
            @Data
            @Builder
            @NoArgsConstructor
            @AllArgsConstructor
            public static class HeaderRow {
                private List<String> contains;
                private Integer rowIndex;
                private String startsWith;
            }
            
            @Data
            @Builder
            @NoArgsConstructor
            @AllArgsConstructor
            public static class ReadUntil {
                @Builder.Default
                private boolean emptyRow = true;
                private String marker;
                private Integer maxRows;
            }
        }
        
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class CellsConfig {
            @Builder.Default
            private Map<String, String> cellReferences = new HashMap<>(); // fieldName -> cellRef (e.g., "B2")
        }
    }
    
    /**
     * XML-specific rules
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class XmlRule {
        private String name;
        private String xpath;
        private String defaultValue;
        private boolean required;
    }
    
    /**
     * Business logic and derived fields
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Logic {
        @Builder.Default
        private List<DerivedField> derivedFields = new ArrayList<>();
        
        @Builder.Default
        private List<Validation> validations = new ArrayList<>();
        
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class DerivedField {
            private String name;
            private String condition; // Expression
            private String value;
            private String expression; // For calculations
        }
        
        @Data
        @Builder
        @NoArgsConstructor
        @AllArgsConstructor
        public static class Validation {
            private String field;
            private String rule;
            private String errorMessage;
        }
    }
    
    /**
     * Output configuration
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Output {
        @Builder.Default
        private boolean includeEmptyFields = false;
        
        @Builder.Default
        private boolean htmlWrapper = true;
        
        @Builder.Default
        private String dateFormat = "yyyy-MM-dd";
        
        @Builder.Default
        private String numberFormat = "#,##0.00";
    }
}
