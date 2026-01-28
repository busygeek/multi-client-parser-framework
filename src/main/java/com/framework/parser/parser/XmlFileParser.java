package com.framework.parser.parser;

import com.framework.parser.config.ClientConfig;
import com.framework.parser.exception.ParsingException;
import com.framework.parser.model.FileType;
import com.framework.parser.model.Metadata;
import com.framework.parser.model.NormalizedData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.xml.namespace.QName;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * XML Parser with StAX streaming support
 */
@Slf4j
@Component
public class XmlFileParser implements FileParser {
    
    private final XMLInputFactory xmlInputFactory;
    
    public XmlFileParser() {
        this.xmlInputFactory = XMLInputFactory.newInstance();
        // Security settings
        xmlInputFactory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        xmlInputFactory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
    }
    
    @Override
    public boolean supports(FileType fileType) {
        return FileType.XML.equals(fileType);
    }
    
    @Override
    public FileType getFileType() {
        return FileType.XML;
    }
    
    @Override
    public NormalizedData parse(InputStream inputStream, ClientConfig config, String filename) {
        long startTime = System.currentTimeMillis();
        log.info("Parsing XML file: {}", filename);
        
        try {
            XMLStreamReader reader = xmlInputFactory.createXMLStreamReader(inputStream);
            NormalizedData normalizedData = new NormalizedData();
            
            // Parse XML structure
            parseXmlStream(reader, normalizedData, "", config);
            
            // Apply XML rules
            applyXmlRules(normalizedData, config);
            
            reader.close();
            
            // Add metadata
            Metadata metadata = Metadata.builder()
                    .sourceFile(filename)
                    .fileType(FileType.XML)
                    .parsedAt(LocalDateTime.now())
                    .processingTimeMs(System.currentTimeMillis() - startTime)
                    .build();
            
            normalizedData.addMetadata("parsing", metadata);
            
            log.info("Successfully parsed XML file: {} in {}ms", 
                    filename, metadata.getProcessingTimeMs());
            
            return normalizedData;
            
        } catch (Exception e) {
            log.error("Failed to parse XML file: {}", filename, e);
            throw new ParsingException("Failed to parse XML file: " + filename, e);
        }
    }
    
    /**
     * Parse XML using StAX streaming
     */
    private void parseXmlStream(XMLStreamReader reader, NormalizedData data, 
                               String currentPath, ClientConfig config) throws Exception {
        Map<String, List<Object>> arrays = new HashMap<>();
        String currentElement = null;
        StringBuilder textContent = new StringBuilder();
        
        while (reader.hasNext()) {
            int event = reader.next();
            
            switch (event) {
                case XMLStreamConstants.START_ELEMENT:
                    currentElement = reader.getLocalName();
                    String newPath = currentPath.isEmpty() ? currentElement : currentPath + "." + currentElement;
                    
                    // Process attributes
                    for (int i = 0; i < reader.getAttributeCount(); i++) {
                        QName attrName = reader.getAttributeName(i);
                        String attrValue = reader.getAttributeValue(i);
                        data.addField(newPath + "[@" + attrName.getLocalPart() + "]", attrValue);
                    }
                    
                    textContent = new StringBuilder();
                    break;
                    
                case XMLStreamConstants.CHARACTERS:
                case XMLStreamConstants.CDATA:
                    textContent.append(reader.getText());
                    break;
                    
                case XMLStreamConstants.END_ELEMENT:
                    String elementName = reader.getLocalName();
                    String content = textContent.toString().trim();
                    
                    if (!content.isEmpty() && currentElement != null) {
                        String path = currentPath.isEmpty() ? currentElement : currentPath + "." + currentElement;
                        
                        // Track arrays
                        arrays.computeIfAbsent(path, k -> new ArrayList<>()).add(content);
                    }
                    
                    currentElement = null;
                    textContent = new StringBuilder();
                    break;
                    
                default:
                    break;
            }
        }
        
        // Add arrays to data
        for (Map.Entry<String, List<Object>> entry : arrays.entrySet()) {
            if (entry.getValue().size() == 1) {
                data.addField(entry.getKey(), entry.getValue().get(0));
            } else {
                data.addField(entry.getKey(), entry.getValue());
            }
        }
    }
    
    /**
     * Apply XML-specific rules
     */
    private void applyXmlRules(NormalizedData data, ClientConfig config) {
        if (config.getRules() == null || config.getRules().getXmlRules() == null) {
            return;
        }
        
        for (ClientConfig.XmlRule rule : config.getRules().getXmlRules()) {
            // XPath evaluation would go here
            // For now, we rely on the path-based data structure
            log.debug("Applying XML rule: {}", rule.getName());
            
            // Check if field exists in data
            Object value = data.getField(rule.getXpath());
            
            if (value == null) {
                if (rule.isRequired()) {
                    log.warn("Required XML field not found: {}", rule.getName());
                }
                if (rule.getDefaultValue() != null) {
                    data.addField(rule.getName(), rule.getDefaultValue());
                }
            } else {
                data.addField(rule.getName(), value);
            }
        }
    }
}
