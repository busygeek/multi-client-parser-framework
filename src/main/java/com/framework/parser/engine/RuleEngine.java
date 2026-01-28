package com.framework.parser.engine;

import com.framework.parser.config.ClientConfig;
import com.framework.parser.model.NormalizedData;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Rule Engine - Applies business logic and transformations
 * Processes derived fields, validations, and conditions
 */
@Slf4j
@Component
public class RuleEngine {
    
    /**
     * Apply all rules from configuration to normalized data
     */
    public NormalizedData applyRules(NormalizedData data, ClientConfig config) {
        if (config.getLogic() == null) {
            return data;
        }
        
        log.debug("Applying rules for client: {}", config.getClient().getId());
        
        // Apply derived fields
        if (config.getLogic().getDerivedFields() != null) {
            applyDerivedFields(data, config.getLogic().getDerivedFields());
        }
        
        // Apply validations
        if (config.getLogic().getValidations() != null) {
            applyValidations(data, config.getLogic().getValidations());
        }
        
        // Apply output filters
        if (config.getOutput() != null && !config.getOutput().isIncludeEmptyFields()) {
            removeEmptyFields(data);
        }
        
        return data;
    }
    
    /**
     * Apply derived field logic
     */
    private void applyDerivedFields(NormalizedData data, 
                                   java.util.List<ClientConfig.Logic.DerivedField> derivedFields) {
        for (ClientConfig.Logic.DerivedField field : derivedFields) {
            try {
                // Check condition if present
                boolean shouldApply = true;
                if (field.getCondition() != null && !field.getCondition().isEmpty()) {
                    shouldApply = evaluateCondition(field.getCondition(), data);
                }
                
                if (shouldApply) {
                    Object value;
                    
                    if (field.getExpression() != null && !field.getExpression().isEmpty()) {
                        // Evaluate expression
                        value = evaluateExpression(field.getExpression(), data);
                    } else {
                        // Use static value
                        value = field.getValue();
                    }
                    
                    data.addField(field.getName(), value);
                    log.debug("Applied derived field: {} = {}", field.getName(), value);
                }
                
            } catch (Exception e) {
                log.error("Failed to apply derived field: {}", field.getName(), e);
            }
        }
    }
    
    /**
     * Evaluate a condition expression
     * Simple implementation - can be extended with SpEL or MVEL for complex expressions
     */
    private boolean evaluateCondition(String condition, NormalizedData data) {
        try {
            // Simple condition parsing: "fieldName > value"
            // Format: "amount > 1000"
            
            String[] parts = condition.split(" ");
            if (parts.length < 3) {
                log.warn("Invalid condition format: {}", condition);
                return false;
            }
            
            String fieldName = parts[0];
            String operator = parts[1];
            String compareValue = parts[2];
            
            Object fieldValue = data.getField(fieldName);
            if (fieldValue == null) {
                return false;
            }
            
            // Try numeric comparison
            try {
                double numValue = Double.parseDouble(fieldValue.toString());
                double numCompare = Double.parseDouble(compareValue);
                
                switch (operator) {
                    case ">":
                        return numValue > numCompare;
                    case ">=":
                        return numValue >= numCompare;
                    case "<":
                        return numValue < numCompare;
                    case "<=":
                        return numValue <= numCompare;
                    case "==":
                    case "=":
                        return numValue == numCompare;
                    case "!=":
                        return numValue != numCompare;
                    default:
                        log.warn("Unsupported operator: {}", operator);
                        return false;
                }
            } catch (NumberFormatException e) {
                // String comparison
                String strValue = fieldValue.toString();
                
                switch (operator) {
                    case "==":
                    case "=":
                        return strValue.equals(compareValue);
                    case "!=":
                        return !strValue.equals(compareValue);
                    case "contains":
                        return strValue.contains(compareValue);
                    default:
                        log.warn("Unsupported string operator: {}", operator);
                        return false;
                }
            }
            
        } catch (Exception e) {
            log.error("Failed to evaluate condition: {}", condition, e);
            return false;
        }
    }
    
    /**
     * Evaluate an expression
     * Simple implementation - can be extended with SpEL or MVEL
     */
    private Object evaluateExpression(String expression, NormalizedData data) {
        try {
            // Simple expression evaluation
            // For example: "amount * 0.1" (10% calculation)
            
            String evaluable = expression;
            
            // Replace field names with their actual values
            for (Map.Entry<String, Object> entry : data.getData().entrySet()) {
                String fieldName = entry.getKey();
                Object fieldValue = entry.getValue();
                
                // Only replace if it's a number
                if (fieldValue instanceof Number) {
                    // Use word boundaries to avoid partial replacements
                    evaluable = evaluable.replaceAll("\\b" + fieldName + "\\b", String.valueOf(fieldValue));
                }
            }
            
            // If no replacements were made and expression contains field names, return null
            if (evaluable.equals(expression) && !expression.matches("^[0-9+\\-*/.() ]+$")) {
                log.debug("Expression contains unreplaced field names: {}", expression);
                return null;
            }
            
            // Evaluate simple arithmetic (basic implementation)
            return evaluateArithmetic(evaluable);
            
        } catch (Exception e) {
            log.warn("Failed to evaluate expression: {}", expression);
            return null;
        }
    }
    
    /**
     * Simple arithmetic evaluator with better error handling
     */
    private Object evaluateArithmetic(String expression) {
        try {
            expression = expression.trim();
            
            // Check if it's just a number
            if (expression.matches("^-?\\d+\\.?\\d*$")) {
                return Double.parseDouble(expression);
            }
            
            // Handle parentheses first (simple version - one level)
            if (expression.contains("(")) {
                int start = expression.lastIndexOf('(');
                int end = expression.indexOf(')', start);
                if (start >= 0 && end > start) {
                    String inner = expression.substring(start + 1, end);
                    Object innerResult = evaluateArithmetic(inner);
                    if (innerResult == null) return null;
                    expression = expression.substring(0, start) + innerResult + expression.substring(end + 1);
                    return evaluateArithmetic(expression);
                }
            }
            
            // Order of operations: * / before + -
            
            // Multiplication and Division
            if (expression.contains("*") || expression.contains("/")) {
                // Find first * or /
                int multPos = expression.indexOf("*");
                int divPos = expression.indexOf("/");
                int pos = -1;
                char op = ' ';
                
                if (multPos >= 0 && divPos >= 0) {
                    pos = Math.min(multPos, divPos);
                    op = expression.charAt(pos);
                } else if (multPos >= 0) {
                    pos = multPos;
                    op = '*';
                } else {
                    pos = divPos;
                    op = '/';
                }
                
                // Extract operands
                String[] parts = new String[2];
                
                // Left operand
                int leftStart = pos - 1;
                while (leftStart > 0 && (Character.isDigit(expression.charAt(leftStart)) || expression.charAt(leftStart) == '.')) {
                    leftStart--;
                }
                if (leftStart < pos - 1) {
                    parts[0] = expression.substring(leftStart + (leftStart == 0 ? 0 : 1), pos).trim();
                } else {
                    return null;
                }
                
                // Right operand
                int rightEnd = pos + 1;
                while (rightEnd < expression.length() && (Character.isDigit(expression.charAt(rightEnd)) || expression.charAt(rightEnd) == '.')) {
                    rightEnd++;
                }
                if (rightEnd > pos + 1) {
                    parts[1] = expression.substring(pos + 1, rightEnd).trim();
                } else {
                    return null;
                }
                
                double left = Double.parseDouble(parts[0]);
                double right = Double.parseDouble(parts[1]);
                double result = op == '*' ? left * right : left / right;
                
                // Replace in expression and evaluate again
                String newExpr = expression.substring(0, leftStart + (leftStart == 0 ? 0 : 1)) + result + expression.substring(rightEnd);
                return evaluateArithmetic(newExpr);
            }
            
            // Addition and Subtraction
            if (expression.contains("+")) {
                String[] parts = expression.split("\\+");
                if (parts.length == 2) {
                    double left = Double.parseDouble(parts[0].trim());
                    double right = Double.parseDouble(parts[1].trim());
                    return left + right;
                }
            }
            
            if (expression.contains("-") && !expression.startsWith("-")) {
                int pos = expression.indexOf("-", 1); // Skip leading minus
                if (pos > 0) {
                    String leftPart = expression.substring(0, pos).trim();
                    String rightPart = expression.substring(pos + 1).trim();
                    double left = Double.parseDouble(leftPart);
                    double right = Double.parseDouble(rightPart);
                    return left - right;
                }
            }
            
            // Just a number
            return Double.parseDouble(expression);
            
        } catch (Exception e) {
            log.debug("Could not evaluate arithmetic: {}", expression);
            return null;
        }
    }
    
    /**
     * Apply validation rules
     */
    private void applyValidations(NormalizedData data, 
                                  java.util.List<ClientConfig.Logic.Validation> validations) {
        for (ClientConfig.Logic.Validation validation : validations) {
            try {
                Object value = data.getField(validation.getField());
                
                boolean isValid = validateField(value, validation.getRule());
                
                if (!isValid) {
                    log.warn("Validation failed for field {}: {}", 
                            validation.getField(), validation.getErrorMessage());
                    
                    // Add validation error to metadata
                    if (data.getMetadata().containsKey("validation")) {
                        data.getMetadata().get("validation")
                            .addWarning(validation.getField(), validation.getErrorMessage());
                    }
                }
                
            } catch (Exception e) {
                log.error("Failed to validate field: {}", validation.getField(), e);
            }
        }
    }
    
    /**
     * Validate a field value against a rule
     */
    private boolean validateField(Object value, String rule) {
        if (value == null) {
            return !rule.equals("required");
        }
        
        String strValue = value.toString();
        
        switch (rule.toLowerCase()) {
            case "required":
                return !strValue.isEmpty();
            case "numeric":
                try {
                    Double.parseDouble(strValue);
                    return true;
                } catch (NumberFormatException e) {
                    return false;
                }
            case "email":
                return strValue.matches("^[A-Za-z0-9+_.-]+@(.+)$");
            case "notempty":
                return !strValue.trim().isEmpty();
            default:
                log.warn("Unknown validation rule: {}", rule);
                return true;
        }
    }
    
    /**
     * Remove empty fields from data
     */
    private void removeEmptyFields(NormalizedData data) {
        data.getData().entrySet().removeIf(entry -> {
            Object value = entry.getValue();
            return value == null || 
                   (value instanceof String && ((String) value).trim().isEmpty());
        });
    }
}
