package com.framework.parser.parser;

import com.framework.parser.config.ClientConfig;
import com.framework.parser.exception.ParsingException;
import com.framework.parser.model.FileType;
import com.framework.parser.model.Metadata;
import com.framework.parser.model.NormalizedData;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * HTML Parser with CSS selector and XPath support
 */
@Slf4j
@Component
public class HtmlFileParser implements FileParser {
    
    @Override
    public boolean supports(FileType fileType) {
        return FileType.HTML.equals(fileType);
    }
    
    @Override
    public FileType getFileType() {
        return FileType.HTML;
    }
    
    @Override
    public NormalizedData parse(InputStream inputStream, ClientConfig config, String filename) {
        long startTime = System.currentTimeMillis();
        log.info("Parsing HTML file: {}", filename);
        
        try {
            Document document = Jsoup.parse(inputStream, "UTF-8", "");
            NormalizedData normalizedData = new NormalizedData();
            
            // Apply HTML rules
            if (config.getRules() != null && config.getRules().getHtmlRules() != null) {
                for (ClientConfig.HtmlRule rule : config.getRules().getHtmlRules()) {
                    processHtmlRule(document, rule, normalizedData);
                }
            }
            
            // Add metadata
            Metadata metadata = Metadata.builder()
                    .sourceFile(filename)
                    .fileType(FileType.HTML)
                    .parsedAt(LocalDateTime.now())
                    .processingTimeMs(System.currentTimeMillis() - startTime)
                    .build();
            
            normalizedData.addMetadata("parsing", metadata);
            
            log.info("Successfully parsed HTML file: {} in {}ms", 
                    filename, metadata.getProcessingTimeMs());
            
            return normalizedData;
            
        } catch (Exception e) {
            log.error("Failed to parse HTML file: {}", filename, e);
            throw new ParsingException("Failed to parse HTML file: " + filename, e);
        }
    }
    
    /**
     * Process a single HTML rule
     */
    private void processHtmlRule(Document document, ClientConfig.HtmlRule rule, NormalizedData data) {
        log.debug("Processing HTML rule: {}", rule.getName());
        
        try {
            // Search by text first if specified
            if (rule.getSearchString() != null && !rule.getSearchString().isEmpty()) {
                searchByText(document, rule, data);
                return;
            }
            
            // Use CSS selector if available
            if (rule.getSelector() != null && !rule.getSelector().isEmpty()) {
                extractByCssSelector(document, rule, data);
                return;
            }
            
            // Use XPath if available (JSoup doesn't support XPath directly, so we'll use selector)
            if (rule.getXpath() != null && !rule.getXpath().isEmpty()) {
                log.warn("XPath support is limited in JSoup. Use CSS selectors instead for rule: {}", 
                        rule.getName());
                extractByXPath(document, rule, data);
                return;
            }
            
            log.warn("No extraction method specified for HTML rule: {}", rule.getName());
            
        } catch (Exception e) {
            log.error("Error processing HTML rule: {}", rule.getName(), e);
            if (rule.isRequired()) {
                throw new ParsingException("Failed to process required HTML rule: " + rule.getName(), e);
            }
        }
    }
    
    /**
     * Extract data using CSS selector
     */
    private void extractByCssSelector(Document document, ClientConfig.HtmlRule rule, NormalizedData data) {
        Elements elements = document.select(rule.getSelector());
        
        if (elements.isEmpty()) {
            log.warn("No elements found for selector: {}", rule.getSelector());
            if (rule.isRequired()) {
                throw new ParsingException("Required element not found: " + rule.getSelector());
            }
            return;
        }
        
        // Extract specific attribute or text
        if (rule.getAttribute() != null && !rule.getAttribute().isEmpty()) {
            List<String> values = new ArrayList<>();
            for (Element element : elements) {
                String attrValue = element.attr(rule.getAttribute());
                if (attrValue != null && !attrValue.isEmpty()) {
                    values.add(attrValue);
                }
            }
            data.addField(rule.getName(), values.size() == 1 ? values.get(0) : values);
        } else {
            // Extract text content
            List<String> texts = new ArrayList<>();
            for (Element element : elements) {
                String text = element.text();
                if (text != null && !text.isEmpty()) {
                    texts.add(text);
                }
            }
            data.addField(rule.getName(), texts.size() == 1 ? texts.get(0) : texts);
        }
        
        log.debug("Extracted {} elements for rule: {}", elements.size(), rule.getName());
    }
    
    /**
     * Search HTML by text content
     */
    private void searchByText(Document document, ClientConfig.HtmlRule rule, NormalizedData data) {
        Elements elements = document.getElementsContainingOwnText(rule.getSearchString());
        
        if (elements.isEmpty()) {
            log.warn("No elements found containing text: {}", rule.getSearchString());
            if (rule.isRequired()) {
                throw new ParsingException("Required text not found: " + rule.getSearchString());
            }
            return;
        }
        
        List<String> matches = new ArrayList<>();
        for (Element element : elements) {
            matches.add(element.text());
        }
        
        data.addField(rule.getName(), matches.size() == 1 ? matches.get(0) : matches);
        log.debug("Found {} elements containing text: {}", matches.size(), rule.getSearchString());
    }
    
    /**
     * Extract by XPath (limited support via conversion to CSS)
     */
    private void extractByXPath(Document document, ClientConfig.HtmlRule rule, NormalizedData data) {
        // JSoup doesn't natively support XPath
        // For production, consider using a library like HtmlUnit or XPath library
        log.warn("XPath {} cannot be directly processed. Consider using CSS selectors.", rule.getXpath());
        
        // Attempt basic XPath-to-CSS conversion for simple cases
        String cssSelector = convertSimpleXPathToCSS(rule.getXpath());
        if (cssSelector != null) {
            ClientConfig.HtmlRule cssRule = ClientConfig.HtmlRule.builder()
                    .name(rule.getName())
                    .selector(cssSelector)
                    .attribute(rule.getAttribute())
                    .required(rule.isRequired())
                    .build();
            extractByCssSelector(document, cssRule, data);
        }
    }
    
    /**
     * Convert simple XPath to CSS selector
     * Only handles basic cases like //div[@class='example']
     */
    private String convertSimpleXPathToCSS(String xpath) {
        // This is a simplified converter for demonstration
        // For production, use a proper XPath library
        
        if (xpath.startsWith("//")) {
            xpath = xpath.substring(2);
        }
        
        // Convert //div[@class='example'] to div.example
        if (xpath.contains("[@class='") || xpath.contains("[@class=\"")) {
            String[] parts = xpath.split("\\[@class=");
            if (parts.length == 2) {
                String element = parts[0];
                String className = parts[1].replaceAll("['\"]", "").replace("]", "");
                return element + "." + className;
            }
        }
        
        // Convert //div[@id='example'] to div#example
        if (xpath.contains("[@id='") || xpath.contains("[@id=\"")) {
            String[] parts = xpath.split("\\[@id=");
            if (parts.length == 2) {
                String element = parts[0];
                String id = parts[1].replaceAll("['\"]", "").replace("]", "");
                return element + "#" + id;
            }
        }
        
        return null;
    }
}
