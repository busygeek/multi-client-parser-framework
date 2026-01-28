package com.framework.parser.renderer;

import com.framework.parser.config.ClientConfig;
import com.framework.parser.exception.RenderingException;
import com.framework.parser.model.NormalizedData;
import com.framework.parser.model.Section;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.text.DecimalFormat;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * HTML Renderer - Converts normalized data to HTML
 * Simple string-based rendering (no Thymeleaf complications)
 */
@Slf4j
@Component
public class HtmlRenderer {
    
    /**
     * Render normalized data to HTML
     */
    public String render(NormalizedData data, ClientConfig config) {
        long startTime = System.currentTimeMillis();
        
        try {
            log.info("Rendering HTML output for client: {}", 
                    config.getClient() != null ? config.getClient().getId() : "unknown");
            
            String html = buildHtml(data, config);
            
            log.info("Rendered HTML in {}ms", System.currentTimeMillis() - startTime);
            
            return html;
            
        } catch (Exception e) {
            log.error("Failed to render HTML", e);
            throw new RenderingException("Failed to render HTML", e);
        }
    }
    
    /**
     * Build HTML string
     */
    private String buildHtml(NormalizedData data, ClientConfig config) {
        StringBuilder html = new StringBuilder();
        
        // HTML Header
        html.append("<!DOCTYPE html>\n");
        html.append("<html lang=\"en\">\n");
        html.append("<head>\n");
        html.append("    <meta charset=\"UTF-8\">\n");
        html.append("    <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">\n");
        html.append("    <title>");
        html.append(config.getClient() != null ? escapeHtml(config.getClient().getName()) : "Parsed Data");
        html.append("</title>\n");
        html.append(getStyles());
        html.append("</head>\n");
        html.append("<body>\n");
        html.append("    <div class=\"container\">\n");
        
        // Header
        html.append("        <h1>");
        html.append(config.getClient() != null ? escapeHtml(config.getClient().getName()) : "Parsed Data Report");
        html.append("</h1>\n");
        
        // Client Info
        if (config.getClient() != null) {
            html.append("        <div class=\"client-info\">\n");
            html.append("            <p><strong>Client ID:</strong> ");
            html.append(escapeHtml(config.getClient().getId()));
            html.append("</p>\n");
            html.append("            <p><strong>Generated:</strong> ");
            html.append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            html.append("</p>\n");
            html.append("        </div>\n");
        }
        
        // Data Fields Section
        if (!data.getData().isEmpty()) {
            html.append("        <div class=\"data-fields\">\n");
            html.append("            <h2>Data Fields</h2>\n");
            
            for (Map.Entry<String, Object> entry : data.getData().entrySet()) {
                if (shouldIncludeField(entry.getValue(), config)) {
                    html.append("            <div class=\"field\">\n");
                    html.append("                <span class=\"field-name\">");
                    html.append(escapeHtml(formatFieldName(entry.getKey())));
                    html.append(":</span>\n");
                    html.append("                <span class=\"field-value\">");
                    html.append(escapeHtml(formatValue(entry.getValue(), config)));
                    html.append("</span>\n");
                    html.append("            </div>\n");
                }
            }
            
            html.append("        </div>\n");
        }
        
        // Sections
        if (!data.getSections().isEmpty()) {
            for (Section section : data.getSections()) {
                html.append(renderSection(section, config));
            }
        }
        
        // Empty State
        if (data.getData().isEmpty() && data.getSections().isEmpty()) {
            html.append("        <div class=\"empty-message\">\n");
            html.append("            No data to display\n");
            html.append("        </div>\n");
        }
        
        // Metadata
        if (!data.getMetadata().isEmpty()) {
            html.append("        <div class=\"metadata\">\n");
            html.append("            <h3>Processing Information</h3>\n");
            html.append("            <p><strong>Source:</strong> ");
            html.append(data.getMetadata().values().iterator().next().getSourceFile());
            html.append("</p>\n");
            html.append("            <p><strong>File Type:</strong> ");
            html.append(data.getMetadata().values().iterator().next().getFileType());
            html.append("</p>\n");
            if (data.getMetadata().values().iterator().next().getProcessingTimeMs() != null) {
                html.append("            <p><strong>Processing Time:</strong> ");
                html.append(data.getMetadata().values().iterator().next().getProcessingTimeMs());
                html.append(" ms</p>\n");
            }
            html.append("        </div>\n");
        }
        
        html.append("    </div>\n");
        html.append("</body>\n");
        html.append("</html>");
        
        return html.toString();
    }
    
    /**
     * Render a section
     */
    private String renderSection(Section section, ClientConfig config) {
        StringBuilder html = new StringBuilder();
        
        html.append("        <div class=\"section\">\n");
        html.append("            <div class=\"section-header\">");
        html.append(escapeHtml(formatFieldName(section.getName())));
        html.append("</div>\n");
        
        // Table Type Section
        if (section.getType() == Section.SectionType.TABLE && !section.getRows().isEmpty()) {
            html.append("            <table>\n");
            html.append("                <thead>\n");
            html.append("                    <tr>\n");
            
            // Headers
            Set<String> columns = section.getRows().get(0).keySet();
            for (String column : columns) {
                html.append("                        <th>");
                html.append(escapeHtml(formatFieldName(column)));
                html.append("</th>\n");
            }
            
            html.append("                    </tr>\n");
            html.append("                </thead>\n");
            html.append("                <tbody>\n");
            
            // Rows
            for (Map<String, Object> row : section.getRows()) {
                html.append("                    <tr>\n");
                for (String column : columns) {
                    html.append("                        <td>");
                    Object value = row.get(column);
                    html.append(escapeHtml(formatValue(value, config)));
                    html.append("</td>\n");
                }
                html.append("                    </tr>\n");
            }
            
            html.append("                </tbody>\n");
            html.append("            </table>\n");
        }
        
        // Object Type Section
        else if (section.getType() == Section.SectionType.OBJECT && !section.getFields().isEmpty()) {
            for (Map.Entry<String, Object> field : section.getFields().entrySet()) {
                html.append("            <div class=\"field\">\n");
                html.append("                <span class=\"field-name\">");
                html.append(escapeHtml(formatFieldName(field.getKey())));
                html.append(":</span>\n");
                html.append("                <span class=\"field-value\">");
                html.append(escapeHtml(formatValue(field.getValue(), config)));
                html.append("</span>\n");
                html.append("            </div>\n");
            }
        }
        
        // Empty Section
        else {
            html.append("            <div class=\"empty-message\">No data available</div>\n");
        }
        
        html.append("        </div>\n");
        
        return html.toString();
    }
    
    /**
     * Get CSS styles
     */
    private String getStyles() {
        return """
            <style>
                * {
                    margin: 0;
                    padding: 0;
                    box-sizing: border-box;
                }
                
                body {
                    font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
                    line-height: 1.6;
                    color: #333;
                    background-color: #f5f5f5;
                    padding: 20px;
                }
                
                .container {
                    max-width: 1200px;
                    margin: 0 auto;
                    background: white;
                    padding: 30px;
                    border-radius: 8px;
                    box-shadow: 0 2px 4px rgba(0,0,0,0.1);
                }
                
                h1 {
                    color: #2c3e50;
                    margin-bottom: 10px;
                    font-size: 28px;
                    border-bottom: 3px solid #3498db;
                    padding-bottom: 10px;
                }
                
                h2 {
                    color: #34495e;
                    margin-top: 30px;
                    margin-bottom: 15px;
                    font-size: 22px;
                    border-left: 4px solid #3498db;
                    padding-left: 10px;
                }
                
                h3 {
                    color: #7f8c8d;
                    margin-top: 20px;
                    margin-bottom: 10px;
                    font-size: 18px;
                }
                
                .client-info {
                    background: #ecf0f1;
                    padding: 15px;
                    border-radius: 5px;
                    margin-bottom: 25px;
                }
                
                .client-info p {
                    margin: 5px 0;
                }
                
                .data-fields {
                    margin: 20px 0;
                }
                
                .field {
                    padding: 10px;
                    margin: 8px 0;
                    background: #f8f9fa;
                    border-left: 3px solid #3498db;
                    border-radius: 3px;
                }
                
                .field-name {
                    font-weight: 600;
                    color: #2c3e50;
                    display: inline-block;
                    min-width: 200px;
                }
                
                .field-value {
                    color: #555;
                    display: inline-block;
                }
                
                .section {
                    margin: 30px 0;
                    padding: 20px;
                    background: #fff;
                    border: 1px solid #ddd;
                    border-radius: 5px;
                }
                
                .section-header {
                    background: #3498db;
                    color: white;
                    padding: 12px 15px;
                    margin: -20px -20px 20px -20px;
                    border-radius: 5px 5px 0 0;
                    font-size: 18px;
                    font-weight: 600;
                }
                
                table {
                    width: 100%;
                    border-collapse: collapse;
                    margin: 15px 0;
                    background: white;
                }
                
                thead {
                    background: #34495e;
                    color: white;
                }
                
                th {
                    padding: 12px;
                    text-align: left;
                    font-weight: 600;
                    border: 1px solid #ddd;
                }
                
                td {
                    padding: 10px 12px;
                    border: 1px solid #ddd;
                }
                
                tbody tr:nth-child(even) {
                    background-color: #f8f9fa;
                }
                
                tbody tr:hover {
                    background-color: #e9ecef;
                }
                
                .empty-message {
                    padding: 20px;
                    text-align: center;
                    color: #7f8c8d;
                    font-style: italic;
                }
                
                .metadata {
                    margin-top: 40px;
                    padding: 15px;
                    background: #f8f9fa;
                    border-radius: 5px;
                    font-size: 12px;
                    color: #666;
                }
                
                .metadata p {
                    margin: 5px 0;
                }
                
                @media print {
                    body {
                        background: white;
                        padding: 0;
                    }
                    
                    .container {
                        box-shadow: none;
                    }
                }
            </style>
            """;
    }
    
    /**
     * Format field name (convert camelCase to Title Case)
     */
    private String formatFieldName(String fieldName) {
        if (fieldName == null) return "";
        
        // Convert camelCase to spaces
        String formatted = fieldName.replaceAll("([A-Z])", " $1");
        
        // Capitalize first letter
        if (!formatted.isEmpty()) {
            formatted = formatted.substring(0, 1).toUpperCase() + formatted.substring(1);
        }
        
        return formatted.trim();
    }
    
    /**
     * Format value based on type and configuration
     */
    private String formatValue(Object value, ClientConfig config) {
        if (value == null) {
            return "";
        }
        
        // Date formatting
        if (value instanceof Date) {
            String dateFormat = config.getOutput() != null ? 
                    config.getOutput().getDateFormat() : "yyyy-MM-dd";
            SimpleDateFormat sdf = new SimpleDateFormat(dateFormat);
            return sdf.format((Date) value);
        }
        
        // Number formatting
        if (value instanceof Number) {
            String numberFormat = config.getOutput() != null ? 
                    config.getOutput().getNumberFormat() : "#,##0.00";
            try {
                DecimalFormat df = new DecimalFormat(numberFormat);
                return df.format(value);
            } catch (Exception e) {
                return value.toString();
            }
        }
        
        // List formatting
        if (value instanceof List) {
            List<?> list = (List<?>) value;
            if (list.isEmpty()) return "";
            if (list.size() == 1) return formatValue(list.get(0), config);
            
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < Math.min(list.size(), 5); i++) {
                if (i > 0) sb.append(", ");
                sb.append(formatValue(list.get(i), config));
            }
            if (list.size() > 5) {
                sb.append(" ... (").append(list.size()).append(" items)");
            }
            return sb.toString();
        }
        
        return value.toString();
    }
    
    /**
     * Check if field should be included based on configuration
     */
    private boolean shouldIncludeField(Object value, ClientConfig config) {
        if (config.getOutput() != null && !config.getOutput().isIncludeEmptyFields()) {
            if (value == null) return false;
            if (value instanceof String && ((String) value).trim().isEmpty()) return false;
            if (value instanceof List && ((List<?>) value).isEmpty()) return false;
        }
        return true;
    }
    
    /**
     * Escape HTML special characters
     */
    private String escapeHtml(String text) {
        if (text == null) return "";
        
        return text
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
