# 📚 Configuration Examples

Real-world examples for various use cases.

## Table of Contents
1. [Financial Services](#financial-services)
2. [Healthcare](#healthcare)
3. [E-commerce](#e-commerce)
4. [Complex Excel Scenarios](#complex-excel-scenarios)
5. [Multi-Source Integration](#multi-source-integration)

---

## Financial Services

### Scenario: Bank Statement Processing

**Input Files:**
- Excel: Monthly statements with multiple sheets
- JSON: Transaction details
- HTML: Account summary

**Configuration:**

```yaml
client:
  id: bank-statements
  name: "Bank Statement Processor"
  supportedFileTypes:
    - JSON
    - EXCEL
    - HTML

parsing:
  excel:
    mode: streaming
    headerScanLimit: 30
  json:
    mode: tree

rules:
  # Extract account information from JSON
  jsonRules:
    - name: accountNumber
      jsonPath: "$.account.number"
      required: true
    
    - name: accountHolder
      jsonPath: "$.account.holder.name"
      required: true
    
    - name: openingBalance
      jsonPath: "$.balance.opening"
      required: true
    
    - name: closingBalance
      jsonPath: "$.balance.closing"
      required: true

  # Extract transactions from Excel
  excelRules:
    # Transaction details
    - name: transactions
      sheetMatch:
        byRegex: "Transaction.*"
      table:
        headerRow:
          contains: ["Date", "Description", "Debit", "Credit", "Balance"]
        columns:
          date: "Date"
          description: "Description"
          debit: "Debit"
          credit: "Credit"
          balance: "Balance"
        readUntil:
          emptyRow: true
          maxRows: 5000
    
    # Summary sheet
    - name: summary
      sheetMatch:
        byName: "Summary"
      cells:
        cellReferences:
          totalDebits: "B10"
          totalCredits: "B11"
          netChange: "B12"
          serviceCharges: "B15"

  # Extract from HTML if available
  htmlRules:
    - name: statementPeriod
      selector: ".statement-period"
    
    - name: accountType
      selector: ".account-type"

logic:
  derivedFields:
    - name: netBalance
      expression: "openingBalance + totalCredits - totalDebits"
    
    - name: accountStatus
      condition: "closingBalance > 0"
      value: "Active"
    
    - name: averageBalance
      expression: "(openingBalance + closingBalance) / 2"

  validations:
    - field: accountNumber
      rule: required
      errorMessage: "Account number is mandatory"
    
    - field: closingBalance
      rule: numeric
      errorMessage: "Closing balance must be numeric"

output:
  includeEmptyFields: false
  dateFormat: "MM/dd/yyyy"
  numberFormat: "$#,##0.00"
```

---

## Healthcare

### Scenario: HEDIS Quality Measures

**Input Files:**
- Excel: Member roster and measure data
- JSON: Provider and facility information

**Configuration:**

```yaml
client:
  id: hedis-measures
  name: "HEDIS Quality Reporting"
  supportedFileTypes:
    - EXCEL
    - JSON

parsing:
  excel:
    mode: streaming
    headerScanLimit: 50
    ignoreEmptyRows: true

rules:
  jsonRules:
    - name: providerId
      jsonPath: "$.provider.npi"
      required: true
    
    - name: providerName
      jsonPath: "$.provider.name"
      required: true
    
    - name: reportingYear
      jsonPath: "$.reporting.year"
      required: true

  excelRules:
    # Member roster
    - name: members
      sheetMatch:
        byName: "Member Roster"
      table:
        headerRow:
          contains: ["Member ID", "Name", "DOB", "Gender"]
        columns:
          memberId: "Member ID"
          memberName: "Name"
          dateOfBirth: "DOB"
          gender: "Gender"
          enrollmentDate: "Enrollment Date"
        readUntil:
          emptyRow: true
    
    # BCS Measure (Breast Cancer Screening)
    - name: bcs_measure
      sheetMatch:
        byRegex: "BCS.*"
      table:
        headerRow:
          contains: ["Member ID", "Eligible", "Compliant"]
        columns:
          memberId: "Member ID"
          eligible: "Eligible"
          compliant: "Compliant"
          screeningDate: "Screening Date"
        readUntil:
          emptyRow: true
    
    # CCS Measure (Cervical Cancer Screening)
    - name: ccs_measure
      sheetMatch:
        byRegex: "CCS.*"
      table:
        headerRow:
          contains: ["Member ID", "Eligible", "Compliant"]
        columns:
          memberId: "Member ID"
          eligible: "Eligible"
          compliant: "Compliant"
        readUntil:
          emptyRow: true
    
    # Summary metrics
    - name: quality_summary
      sheetMatch:
        byName: "Summary"
      cells:
        cellReferences:
          totalMembers: "B2"
          totalMeasures: "B3"
          overallCompliance: "B4"
          bcsRate: "C10"
          ccsRate: "C11"

logic:
  derivedFields:
    - name: complianceRate
      expression: "compliant / eligible"
    
    - name: meetsBenchmark
      condition: "complianceRate > 0.75"
      value: "Yes"

  validations:
    - field: memberId
      rule: required
      errorMessage: "Member ID required"

output:
  dateFormat: "MM/dd/yyyy"
  numberFormat: "0.00%"
```

---

## E-commerce

### Scenario: Order Processing

**Input Files:**
- JSON: Order details
- Excel: Product inventory
- HTML: Shipping manifest

**Configuration:**

```yaml
client:
  id: ecommerce-orders
  name: "E-commerce Order Processor"
  supportedFileTypes:
    - JSON
    - EXCEL
    - HTML

rules:
  jsonRules:
    - name: orderId
      jsonPath: "$.order.id"
      required: true
    
    - name: customerId
      jsonPath: "$.customer.id"
      required: true
    
    - name: items
      jsonPath: "$.order.items[*]"
      required: true
    
    - name: orderTotal
      jsonPath: "$.order.total"
      required: true
    
    - name: shippingAddress
      jsonPath: "$.shipping.address"
      required: true

  excelRules:
    # Product inventory
    - name: inventory
      sheetMatch:
        byName: "Inventory"
      table:
        headerRow:
          contains: ["SKU", "Product", "Quantity", "Price"]
        columns:
          sku: "SKU"
          product: "Product"
          quantity: "Quantity"
          price: "Price"
        readUntil:
          emptyRow: true
    
    # Order line items
    - name: order_items
      sheetMatch:
        byName: "Order Items"
      table:
        headerRow:
          contains: ["Item", "SKU", "Qty", "Price"]
        columns:
          itemName: "Item"
          sku: "SKU"
          quantity: "Qty"
          unitPrice: "Price"
        readUntil:
          emptyRow: true

  htmlRules:
    - name: trackingNumber
      selector: "#tracking-number"
    
    - name: carrier
      selector: ".shipping-carrier"
    
    - name: estimatedDelivery
      selector: ".delivery-date"

logic:
  derivedFields:
    - name: subtotal
      expression: "orderTotal * 0.9"
    
    - name: tax
      expression: "orderTotal * 0.1"
    
    - name: shippingFee
      condition: "orderTotal < 50"
      value: "9.99"
    
    - name: finalTotal
      expression: "subtotal + tax + shippingFee"

  validations:
    - field: orderId
      rule: required
    
    - field: orderTotal
      rule: numeric
```

---

## Complex Excel Scenarios

### Scenario 1: Financial Report with Multiple Calculation Sheets

```yaml
excelRules:
  # Income Statement
  - name: income_statement
    sheetMatch:
      byRegex: "Income.*"
    table:
      headerRow:
        contains: ["Account", "Current Year", "Prior Year"]
        rowIndex: 2  # Header on row 3 (0-indexed)
      columns:
        account: "Account"
        currentYear: "Current Year"
        priorYear: "Prior Year"
      startRow: 3
      readUntil:
        marker: "Total Revenue"
  
  # Balance Sheet
  - name: balance_sheet
    sheetMatch:
      byName: "Balance Sheet"
    table:
      headerRow:
        startsWith: "Assets"
      columns:
        category: "Category"
        amount: "Amount"
        percentage: "% of Total"
      readUntil:
        marker: "Total Assets"
  
  # Key metrics from dashboard
  - name: dashboard_metrics
    sheetMatch:
      byRegex: "Dashboard.*"
    cells:
      cellReferences:
        revenue: "B5"
        expenses: "B6"
        netIncome: "B7"
        ebitda: "D5"
        grossMargin: "D6"
        netMargin: "D7"
```

### Scenario 2: Survey Data with Variable Headers

```yaml
excelRules:
  - name: survey_responses
    sheetMatch:
      byName: "Responses"
    table:
      headerRow:
        # Header might be in first 10 rows
        contains: ["Respondent ID", "Date"]
      columns:
        respondentId: "Respondent ID"
        date: "Date"
        q1: "Question 1"
        q2: "Question 2"
        q3: "Question 3"
        comments: "Comments"
      readUntil:
        emptyRow: true
        maxRows: 10000
```

### Scenario 3: Multi-Level Hierarchical Data

```yaml
excelRules:
  # Parent category sheet
  - name: categories
    sheetMatch:
      byIndex: "0"
    table:
      headerRow:
        contains: ["Category ID", "Category Name"]
      columns:
        categoryId: "Category ID"
        categoryName: "Category Name"
        parentId: "Parent ID"
      readUntil:
        emptyRow: true
  
  # Child items sheet
  - name: items
    sheetMatch:
      byIndex: "1"
    table:
      headerRow:
        contains: ["Item ID", "Item Name", "Category ID"]
      columns:
        itemId: "Item ID"
        itemName: "Item Name"
        categoryId: "Category ID"
        price: "Price"
      readUntil:
        emptyRow: true
```

---

## Multi-Source Integration

### Scenario: Combining JSON, Excel, and HTML

```yaml
client:
  id: multi-source
  name: "Multi-Source Data Integration"
  supportedFileTypes:
    - JSON
    - EXCEL
    - HTML

rules:
  # Get customer info from JSON
  jsonRules:
    - name: customerId
      jsonPath: "$.customer.id"
    
    - name: customerName
      jsonPath: "$.customer.name"

  # Get order details from Excel
  excelRules:
    - name: orders
      sheetMatch:
        byName: "Orders"
      table:
        headerRow:
          contains: ["Order ID", "Date", "Amount"]
        columns:
          orderId: "Order ID"
          orderDate: "Date"
          amount: "Amount"
        readUntil:
          emptyRow: true

  # Get shipping info from HTML
  htmlRules:
    - name: trackingNumber
      selector: "#tracking"
    
    - name: shippingStatus
      selector: ".status"

logic:
  derivedFields:
    # Cross-reference data
    - name: customerOrderCount
      expression: "orders.length"
    
    - name: totalOrderValue
      expression: "sum(orders.amount)"
    
    - name: averageOrderValue
      expression: "totalOrderValue / customerOrderCount"

  validations:
    - field: customerId
      rule: required
    
    - field: totalOrderValue
      rule: numeric
```

---

## Tips & Best Practices

### 1. Header Detection

Use multiple strategies for robust header detection:

```yaml
headerRow:
  contains: ["Column1", "Column2"]  # All columns must be present
  startsWith: "Data"                # Row starts with specific text
  rowIndex: 0                       # Exact row number (fallback)
```

### 2. Dynamic Column Mapping

Map expected fields to actual column names:

```yaml
columns:
  # fieldName: "Excel Column Name"
  customerId: "Customer ID"    # Maps to "Customer ID" column
  name: "Full Name"            # Maps to "Full Name" column
  email: "Email Address"       # Maps to "Email Address" column
```

### 3. Read Control

Control when to stop reading:

```yaml
readUntil:
  emptyRow: true        # Stop at first empty row
  marker: "Total"       # Stop when cell contains "Total"
  maxRows: 1000         # Maximum 1000 rows
```

### 4. Error Handling

Make fields required and provide defaults:

```yaml
jsonRules:
  - name: importantField
    jsonPath: "$.path"
    required: true              # Fail if not found
    defaultValue: "N/A"         # Use if not found
```

---

**These examples cover 90% of real-world scenarios!**
