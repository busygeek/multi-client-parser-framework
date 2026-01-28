package com.framework.parser.parser;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.framework.parser.config.ClientConfig;
import com.framework.parser.exception.ParsingException;
import com.framework.parser.model.FileType;
import com.framework.parser.model.Metadata;
import com.framework.parser.model.NormalizedData;
import com.framework.parser.model.Section;
import com.jayway.jsonpath.Configuration;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.Option;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;

/**
 * JSON Parser with streaming support for large files
 */
@Slf4j
@Component
public class JsonFileParser implements FileParser {
    
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JsonFactory jsonFactory = new JsonFactory();
    
    @Override
    public boolean supports(FileType fileType) {
        return FileType.JSON.equals(fileType);
    }
    
    @Override
    public FileType getFileType() {
        return FileType.JSON;
    }
    
    @Override
    public NormalizedData parse(InputStream inputStream, ClientConfig config, String filename) {
        long startTime = System.currentTimeMillis();
        log.info("Parsing JSON file: {}", filename);
        
        try {
            // Determine parsing mode
            String mode = "streaming";
            if (config.getParsing() != null && config.getParsing().getJson() != null) {
                mode = config.getParsing().getJson().getMode();
            }
            
            NormalizedData normalizedData;
            
            if ("streaming".equalsIgnoreCase(mode)) {
                normalizedData = parseStreaming(inputStream, config);
            } else {
                normalizedData = parseTree(inputStream, config);
            }
            
            // Add metadata
            Metadata metadata = Metadata.builder()
                    .sourceFile(filename)
                    .fileType(FileType.JSON)
                    .parsedAt(LocalDateTime.now())
                    .processingTimeMs(System.currentTimeMillis() - startTime)
                    .build();
            
            normalizedData.addMetadata("parsing", metadata);
            
            log.info("Successfully parsed JSON file: {} in {}ms", 
                    filename, metadata.getProcessingTimeMs());
            
            return normalizedData;
            
        } catch (Exception e) {
            log.error("Failed to parse JSON file: {}", filename, e);
            throw new ParsingException("Failed to parse JSON file: " + filename, e);
        }
    }
    
    /**
     * Parse using streaming API for large files
     */
    private NormalizedData parseStreaming(InputStream inputStream, ClientConfig config) throws Exception {
        NormalizedData data = new NormalizedData();
        
        try (JsonParser parser = jsonFactory.createParser(inputStream)) {
            parseJsonTokens(parser, data, "");
        }
        
        // Apply JSON rules from config
        applyJsonRules(data, config);
        
        return data;
    }
    
    /**
     * Parse using tree model (for smaller files or when full structure needed)
     */
    private NormalizedData parseTree(InputStream inputStream, ClientConfig config) throws Exception {
        // Read entire JSON into string for JSONPath
        String jsonContent = new String(inputStream.readAllBytes());
        
        NormalizedData data = new NormalizedData();
        
        // Parse as tree
        Object document = Configuration.defaultConfiguration()
                .addOptions(Option.DEFAULT_PATH_LEAF_TO_NULL)
                .jsonProvider()
                .parse(jsonContent);
        
        // Apply JSONPath rules
        if (config.getRules() != null) {
            // Apply common rules
            if (config.getRules().getCommon() != null) {
                for (ClientConfig.CommonRule rule : config.getRules().getCommon()) {
                    if ("json".equalsIgnoreCase(rule.getSource())) {
                        Object value = JsonPath.read(document, rule.getPath());
                        data.addField(rule.getName(), value);
                    }
                }
            }
            
            // Apply JSON-specific rules
            if (config.getRules().getJsonRules() != null) {
                for (ClientConfig.JsonRule rule : config.getRules().getJsonRules()) {
                    try {
                        Object value = JsonPath.read(document, rule.getJsonPath());
                        data.addField(rule.getName(), value);
                    } catch (Exception e) {
                        if (rule.isRequired()) {
                            log.warn("Required field {} not found in JSON", rule.getName());
                        }
                        if (rule.getDefaultValue() != null) {
                            data.addField(rule.getName(), rule.getDefaultValue());
                        }
                    }
                }
            }
        }
        
        return data;
    }
    
    /**
     * Parse JSON tokens recursively
     */
    private void parseJsonTokens(JsonParser parser, NormalizedData data, String currentPath) throws Exception {
        JsonToken token;
        String currentFieldName = null;
        
        while ((token = parser.nextToken()) != null) {
            switch (token) {
                case FIELD_NAME:
                    currentFieldName = parser.getCurrentName();
                    break;
                    
                case VALUE_STRING:
                case VALUE_NUMBER_INT:
                case VALUE_NUMBER_FLOAT:
                case VALUE_TRUE:
                case VALUE_FALSE:
                case VALUE_NULL:
                    if (currentFieldName != null) {
                        String path = currentPath.isEmpty() ? currentFieldName : currentPath + "." + currentFieldName;
                        Object value = getTokenValue(parser, token);
                        data.addField(path, value);
                    }
                    break;
                    
                case START_ARRAY:
                    if (currentFieldName != null) {
                        String path = currentPath.isEmpty() ? currentFieldName : currentPath + "." + currentFieldName;
                        List<Object> array = parseArray(parser);
                        data.addField(path, array);
                    }
                    break;
                    
                case START_OBJECT:
                    if (currentFieldName != null) {
                        String newPath = currentPath.isEmpty() ? currentFieldName : currentPath + "." + currentFieldName;
                        parseJsonTokens(parser, data, newPath);
                    }
                    break;
                    
                case END_OBJECT:
                    return; // Exit current object level
                    
                default:
                    break;
            }
        }
    }
    
    /**
     * Parse JSON array
     */
    private List<Object> parseArray(JsonParser parser) throws Exception {
        List<Object> array = new ArrayList<>();
        JsonToken token;
        
        while ((token = parser.nextToken()) != null) {
            if (token == JsonToken.END_ARRAY) {
                break;
            }
            
            if (token == JsonToken.START_OBJECT) {
                Map<String, Object> obj = parseObject(parser);
                array.add(obj);
            } else if (token == JsonToken.START_ARRAY) {
                array.add(parseArray(parser));
            } else {
                array.add(getTokenValue(parser, token));
            }
        }
        
        return array;
    }
    
    /**
     * Parse JSON object
     */
    private Map<String, Object> parseObject(JsonParser parser) throws Exception {
        Map<String, Object> obj = new HashMap<>();
        String fieldName = null;
        JsonToken token;
        
        while ((token = parser.nextToken()) != null) {
            if (token == JsonToken.END_OBJECT) {
                break;
            }
            
            if (token == JsonToken.FIELD_NAME) {
                fieldName = parser.getCurrentName();
            } else if (fieldName != null) {
                if (token == JsonToken.START_OBJECT) {
                    obj.put(fieldName, parseObject(parser));
                } else if (token == JsonToken.START_ARRAY) {
                    obj.put(fieldName, parseArray(parser));
                } else {
                    obj.put(fieldName, getTokenValue(parser, token));
                }
                fieldName = null;
            }
        }
        
        return obj;
    }
    
    /**
     * Get value from current token
     */
    private Object getTokenValue(JsonParser parser, JsonToken token) throws Exception {
        switch (token) {
            case VALUE_STRING:
                return parser.getText();
            case VALUE_NUMBER_INT:
                return parser.getLongValue();
            case VALUE_NUMBER_FLOAT:
                return parser.getDoubleValue();
            case VALUE_TRUE:
                return true;
            case VALUE_FALSE:
                return false;
            case VALUE_NULL:
            default:
                return null;
        }
    }
    
    /**
     * Apply JSON-specific rules from configuration
     */
    private void applyJsonRules(NormalizedData data, ClientConfig config) {
        if (config.getRules() == null || config.getRules().getJsonRules() == null) {
            return;
        }
        
        // Rules are already applied during parsing
        // This method can be used for post-processing if needed
    }
}
