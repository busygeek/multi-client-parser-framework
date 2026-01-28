package com.framework.parser.parser;

import com.framework.parser.config.ClientConfig;
import com.framework.parser.exception.ParsingException;
import com.framework.parser.model.FileType;
import com.framework.parser.model.Metadata;
import com.framework.parser.model.NormalizedData;
import com.framework.parser.model.Section;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Excel Parser - Handles complex Excel scenarios
 * - Multiple sheets
 * - Dynamic header detection
 * - Table and cell extraction
 * - Streaming for large files
 */
@Slf4j
@Component
public class ExcelFileParser implements FileParser {
    
    @Override
    public boolean supports(FileType fileType) {
        return FileType.EXCEL.equals(fileType);
    }
    
    @Override
    public FileType getFileType() {
        return FileType.EXCEL;
    }
    
    @Override
    public NormalizedData parse(InputStream inputStream, ClientConfig config, String filename) {
        long startTime = System.currentTimeMillis();
        log.info("Parsing Excel file: {}", filename);
        
        try (Workbook workbook = new XSSFWorkbook(inputStream)) {
            NormalizedData normalizedData = new NormalizedData();
            
            // Process each Excel rule
            if (config.getRules() != null && config.getRules().getExcelRules() != null) {
                for (ClientConfig.ExcelRule rule : config.getRules().getExcelRules()) {
                    processExcelRule(workbook, rule, normalizedData, config);
                }
            }
            
            // Add metadata
            Metadata metadata = Metadata.builder()
                    .sourceFile(filename)
                    .fileType(FileType.EXCEL)
                    .parsedAt(LocalDateTime.now())
                    .processingTimeMs(System.currentTimeMillis() - startTime)
                    .recordCount((long) workbook.getNumberOfSheets())
                    .build();
            
            normalizedData.addMetadata("parsing", metadata);
            
            log.info("Successfully parsed Excel file: {} in {}ms", 
                    filename, metadata.getProcessingTimeMs());
            
            return normalizedData;
            
        } catch (Exception e) {
            log.error("Failed to parse Excel file: {}", filename, e);
            throw new ParsingException("Failed to parse Excel file: " + filename, e);
        }
    }
    
    /**
     * Process a single Excel rule
     */
    private void processExcelRule(Workbook workbook, ClientConfig.ExcelRule rule, 
                                  NormalizedData data, ClientConfig config) {
        log.debug("Processing Excel rule: {}", rule.getName());
        
        // Find the target sheet
        Sheet sheet = findSheet(workbook, rule.getSheetMatch());
        
        if (sheet == null) {
            log.warn("Sheet not found for rule: {}", rule.getName());
            return;
        }
        
        log.debug("Found sheet: {} for rule: {}", sheet.getSheetName(), rule.getName());
        
        // Determine read mode
        if (rule.getTable() != null) {
            processTableData(sheet, rule, data, config);
        } else if (rule.getCells() != null) {
            processCellData(sheet, rule, data);
        } else {
            // Default: read as table
            processDefaultTable(sheet, rule, data, config);
        }
    }
    
    /**
     * Find sheet by various matching criteria
     */
    private Sheet findSheet(Workbook workbook, ClientConfig.ExcelRule.SheetMatch sheetMatch) {
        if (sheetMatch == null) {
            return workbook.getSheetAt(0); // Default to first sheet
        }
        
        // Match by exact name
        if (sheetMatch.getByName() != null) {
            Sheet sheet = workbook.getSheet(sheetMatch.getByName());
            if (sheet != null) {
                return sheet;
            }
        }
        
        // Match by index
        if (sheetMatch.getByIndex() != null) {
            try {
                int index = Integer.parseInt(sheetMatch.getByIndex());
                if (index >= 0 && index < workbook.getNumberOfSheets()) {
                    return workbook.getSheetAt(index);
                }
            } catch (NumberFormatException e) {
                log.warn("Invalid sheet index: {}", sheetMatch.getByIndex());
            }
        }
        
        // Match by regex
        if (sheetMatch.getByRegex() != null) {
            Pattern pattern = Pattern.compile(sheetMatch.getByRegex());
            for (int i = 0; i < workbook.getNumberOfSheets(); i++) {
                Sheet sheet = workbook.getSheetAt(i);
                if (pattern.matcher(sheet.getSheetName()).matches()) {
                    return sheet;
                }
            }
        }
        
        return null;
    }
    
    /**
     * Process table data with header detection
     */
    private void processTableData(Sheet sheet, ClientConfig.ExcelRule rule, 
                                  NormalizedData data, ClientConfig config) {
        ClientConfig.ExcelRule.TableConfig tableConfig = rule.getTable();
        
        // Find header row
        int headerRowIndex = findHeaderRow(sheet, tableConfig, config);
        
        if (headerRowIndex < 0) {
            log.warn("Header row not found for rule: {}", rule.getName());
            return;
        }
        
        log.debug("Found header row at index: {} for rule: {}", headerRowIndex, rule.getName());
        
        // Parse header
        Row headerRow = sheet.getRow(headerRowIndex);
        Map<String, Integer> columnMap = buildColumnMap(headerRow, tableConfig);
        
        if (columnMap.isEmpty()) {
            log.warn("No columns found for rule: {}", rule.getName());
            return;
        }
        
        // Create section for this table
        Section section = Section.builder()
                .name(rule.getName())
                .type(Section.SectionType.TABLE)
                .build();
        
        section.addField("sheetName", sheet.getSheetName());
        section.addField("headerRow", headerRowIndex);
        
        // Determine start and end rows
        int startRow = tableConfig.getStartRow() != null ? 
                tableConfig.getStartRow() : headerRowIndex + 1;
        int endRow = determineEndRow(sheet, tableConfig, startRow);
        
        // Read data rows
        int recordCount = 0;
        for (int rowIndex = startRow; rowIndex <= endRow; rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            
            if (row == null || isEmptyRow(row, config)) {
                if (shouldStopReading(tableConfig)) {
                    break;
                }
                continue;
            }
            
            Map<String, Object> rowData = extractRowData(row, columnMap);
            
            if (!rowData.isEmpty()) {
                section.addRow(rowData);
                recordCount++;
            }
            
            // Check max rows limit
            if (tableConfig.getReadUntil() != null && 
                tableConfig.getReadUntil().getMaxRows() != null &&
                recordCount >= tableConfig.getReadUntil().getMaxRows()) {
                break;
            }
        }
        
        data.addSection(section);
        log.debug("Processed {} rows for table: {}", recordCount, rule.getName());
    }
    
    /**
     * Find header row based on configuration
     */
    private int findHeaderRow(Sheet sheet, ClientConfig.ExcelRule.TableConfig tableConfig, 
                             ClientConfig config) {
        ClientConfig.ExcelRule.TableConfig.HeaderRow headerConfig = tableConfig.getHeaderRow();
        
        if (headerConfig == null) {
            return 0; // Default to first row
        }
        
        // If exact row index specified
        if (headerConfig.getRowIndex() != null) {
            return headerConfig.getRowIndex();
        }
        
        // Scan for header row containing specific columns
        if (headerConfig.getContains() != null && !headerConfig.getContains().isEmpty()) {
            int scanLimit = config.getParsing() != null && 
                           config.getParsing().getExcel() != null ?
                           config.getParsing().getExcel().getHeaderScanLimit() : 20;
            
            for (int i = 0; i < Math.min(scanLimit, sheet.getLastRowNum() + 1); i++) {
                Row row = sheet.getRow(i);
                if (row != null && containsHeaders(row, headerConfig.getContains())) {
                    return i;
                }
            }
        }
        
        // If starts with specific text
        if (headerConfig.getStartsWith() != null) {
            for (int i = 0; i < sheet.getLastRowNum() + 1; i++) {
                Row row = sheet.getRow(i);
                if (row != null) {
                    Cell firstCell = row.getCell(0);
                    if (firstCell != null) {
                        String cellValue = getCellValueAsString(firstCell);
                        if (cellValue != null && cellValue.startsWith(headerConfig.getStartsWith())) {
                            return i;
                        }
                    }
                }
            }
        }
        
        return 0; // Default to first row
    }
    
    /**
     * Check if row contains all required headers
     */
    private boolean containsHeaders(Row row, List<String> requiredHeaders) {
        Set<String> foundHeaders = new HashSet<>();
        
        for (Cell cell : row) {
            String cellValue = getCellValueAsString(cell);
            if (cellValue != null) {
                foundHeaders.add(cellValue.trim());
            }
        }
        
        for (String required : requiredHeaders) {
            if (!foundHeaders.contains(required.trim())) {
                return false;
            }
        }
        
        return true;
    }
    
    /**
     * Build column map from header row
     */
    private Map<String, Integer> buildColumnMap(Row headerRow, 
                                                ClientConfig.ExcelRule.TableConfig tableConfig) {
        Map<String, Integer> columnMap = new HashMap<>();
        
        if (headerRow == null) {
            return columnMap;
        }
        
        Map<String, String> configColumns = tableConfig.getColumns();
        
        for (Cell cell : headerRow) {
            String columnName = getCellValueAsString(cell);
            if (columnName != null && !columnName.trim().isEmpty()) {
                columnName = columnName.trim();
                
                // Check if this column is in the config
                for (Map.Entry<String, String> entry : configColumns.entrySet()) {
                    if (entry.getValue().equalsIgnoreCase(columnName)) {
                        columnMap.put(entry.getKey(), cell.getColumnIndex());
                        break;
                    }
                }
                
                // Also map by actual column name for flexibility
                columnMap.put(columnName, cell.getColumnIndex());
            }
        }
        
        return columnMap;
    }
    
    /**
     * Determine the last row to read
     */
    private int determineEndRow(Sheet sheet, ClientConfig.ExcelRule.TableConfig tableConfig, 
                               int startRow) {
        if (tableConfig.getEndRow() != null) {
            return tableConfig.getEndRow();
        }
        
        return sheet.getLastRowNum();
    }
    
    /**
     * Extract data from a row based on column map
     */
    private Map<String, Object> extractRowData(Row row, Map<String, Integer> columnMap) {
        Map<String, Object> rowData = new HashMap<>();
        
        for (Map.Entry<String, Integer> entry : columnMap.entrySet()) {
            String fieldName = entry.getKey();
            int columnIndex = entry.getValue();
            
            Cell cell = row.getCell(columnIndex);
            Object cellValue = getCellValue(cell);
            
            if (cellValue != null) {
                rowData.put(fieldName, cellValue);
            }
        }
        
        return rowData;
    }
    
    /**
     * Process specific cell data
     */
    private void processCellData(Sheet sheet, ClientConfig.ExcelRule rule, NormalizedData data) {
        ClientConfig.ExcelRule.CellsConfig cellsConfig = rule.getCells();
        
        if (cellsConfig.getCellReferences() == null || cellsConfig.getCellReferences().isEmpty()) {
            return;
        }
        
        for (Map.Entry<String, String> entry : cellsConfig.getCellReferences().entrySet()) {
            String fieldName = entry.getKey();
            String cellRef = entry.getValue(); // e.g., "B2"
            
            Object value = getCellValueByReference(sheet, cellRef);
            if (value != null) {
                data.addField(fieldName, value);
            }
        }
    }
    
    /**
     * Get cell value by reference (e.g., "B2")
     */
    private Object getCellValueByReference(Sheet sheet, String cellRef) {
        try {
            // Parse cell reference (e.g., "B2" -> column=1, row=1)
            int colIndex = cellRef.charAt(0) - 'A';
            int rowIndex = Integer.parseInt(cellRef.substring(1)) - 1;
            
            Row row = sheet.getRow(rowIndex);
            if (row != null) {
                Cell cell = row.getCell(colIndex);
                return getCellValue(cell);
            }
        } catch (Exception e) {
            log.warn("Invalid cell reference: {}", cellRef);
        }
        
        return null;
    }
    
    /**
     * Process default table (when no specific config provided)
     */
    private void processDefaultTable(Sheet sheet, ClientConfig.ExcelRule rule, 
                                    NormalizedData data, ClientConfig config) {
        Section section = Section.builder()
                .name(rule.getName())
                .type(Section.SectionType.TABLE)
                .build();
        
        // Read all rows
        for (Row row : sheet) {
            if (!isEmptyRow(row, config)) {
                Map<String, Object> rowData = new HashMap<>();
                for (Cell cell : row) {
                    String columnName = "col_" + cell.getColumnIndex();
                    rowData.put(columnName, getCellValue(cell));
                }
                section.addRow(rowData);
            }
        }
        
        data.addSection(section);
    }
    
    /**
     * Check if should stop reading based on configuration
     */
    private boolean shouldStopReading(ClientConfig.ExcelRule.TableConfig tableConfig) {
        return tableConfig.getReadUntil() != null && 
               tableConfig.getReadUntil().isEmptyRow();
    }
    
    /**
     * Check if row is empty
     */
    private boolean isEmptyRow(Row row, ClientConfig config) {
        if (row == null) {
            return true;
        }
        
        for (Cell cell : row) {
            if (cell != null && cell.getCellType() != CellType.BLANK) {
                String value = getCellValueAsString(cell);
                if (value != null && !value.trim().isEmpty()) {
                    return false;
                }
            }
        }
        
        return true;
    }
    
    /**
     * Get cell value as object
     */
    private Object getCellValue(Cell cell) {
        if (cell == null) {
            return null;
        }
        
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue();
                }
                return cell.getNumericCellValue();
            case BOOLEAN:
                return cell.getBooleanCellValue();
            case FORMULA:
                return cell.getCellFormula();
            case BLANK:
            default:
                return null;
        }
    }
    
    /**
     * Get cell value as string
     */
    private String getCellValueAsString(Cell cell) {
        Object value = getCellValue(cell);
        return value != null ? value.toString() : null;
    }
}
