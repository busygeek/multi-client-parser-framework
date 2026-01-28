# Multi-Client Parser Framework

A production-ready, scalable framework for parsing multiple file formats (JSON, XML, Excel, HTML) with client-specific rules and zero-code client onboarding.

## 🎯 Features

- **Multi-Format Support**: JSON, XML, Excel (.xlsx), HTML
- **Client-Agnostic**: Zero code changes for new clients - just add a YAML config
- **Rule-Driven**: Business logic defined in configuration, not code
- **Streaming Support**: Handles large files (5MB-150MB+) efficiently
- **Template-Based**: Custom HTML templates per client or use generic template
- **Complex Excel Handling**: 
  - Multiple sheets
  - Dynamic header detection
  - Cell-based and table-based extraction
  - Regex-based sheet matching
- **Derived Fields**: Calculate fields on the fly with expressions
- **Validation**: Built-in validation rules
- **Production-Ready**: Logging, error handling, caching, monitoring

## 🏗️ Architecture

```
INPUT FILE (JSON/XML/Excel/HTML)
       ↓
[ File Parser Layer ]
       ↓
[ Normalized Data Model ]
       ↓
[ Rule Engine ]
       ↓
[ HTML Renderer ]
       ↓
OUTPUT (HTML String)
```

## 📁 Project Structure

```
multi-client-parser-framework/
├── src/
│   ├── main/
│   │   ├── java/com/framework/parser/
│   │   │   ├── config/           # Configuration models
│   │   │   ├── controller/       # REST controllers
│   │   │   ├── dto/              # Request/Response DTOs
│   │   │   ├── engine/           # Rule engine
│   │   │   ├── exception/        # Custom exceptions
│   │   │   ├── model/            # Domain models
│   │   │   ├── parser/           # File parsers
│   │   │   ├── registry/         # Component registries
│   │   │   ├── renderer/         # HTML renderer
│   │   │   └── service/          # Business logic
│   │   └── resources/
│   │       ├── client-configs/   # Client YAML configs
│   │       ├── templates/        # HTML templates
│   │       └── application.yml   # Spring Boot config
│   └── test/                     # Tests
└── pom.xml
```

## 🚀 Getting Started

### Prerequisites

- Java 11 or 17
- Maven 3.6+

### Build

```bash
mvn clean install
```

### Run

```bash
mvn spring-boot:run
```

Server starts on: `http://localhost:8080`

## 📝 Adding a New Client

**No code changes required!** Just create a YAML file:

### Step 1: Create `client-configs/clientC.yml`

```yaml
client:
  id: clientC
  name: "New Client C"
  supportedFileTypes:
    - JSON
    - EXCEL
  template: generic

parsing:
  json:
    mode: streaming
  excel:
    mode: streaming
    headerScanLimit: 20

rules:
  jsonRules:
    - name: customerId
      jsonPath: "$.customer.id"
      required: true
  
  excelRules:
    - name: orders
      sheetMatch:
        byName: "Orders"
      table:
        headerRow:
          contains: ["Order ID", "Amount"]
        columns:
          orderId: "Order ID"
          amount: "Amount"
        readUntil:
          emptyRow: true

output:
  includeEmptyFields: false
  htmlWrapper: true
```

### Step 2: Restart Application

That's it! The new client is ready to use.

## 🔌 API Endpoints

### 1. Parse File

```bash
POST /api/parse/{clientId}
Content-Type: multipart/form-data

Parameters:
- file: MultipartFile (required)
- includeMetadata: boolean (optional, default: false)
- returnRawData: boolean (optional, default: false)
```

**Example:**

```bash
curl -X POST \
  http://localhost:8080/api/parse/clientA \
  -F "file=@data.xlsx" \
  -F "includeMetadata=true"
```

**Response:**

```json
{
  "success": true,
  "html": "<html>...</html>",
  "clientId": "clientA",
  "filename": "data.xlsx",
  "timestamp": "2024-01-27T10:30:00",
  "processingTimeMs": 245,
  "metadata": {
    "parsing": {
      "sourceFile": "data.xlsx",
      "fileType": "EXCEL",
      "recordCount": 150
    }
  }
}
```

### 2. Get HTML Only

```bash
POST /api/parse/{clientId}/html
Content-Type: multipart/form-data
Accept: text/html

Returns: Raw HTML string
```

### 3. Health Check

```bash
GET /api/parse/health
```

## 📊 Excel Configuration Examples

### Example 1: Simple Table

```yaml
excelRules:
  - name: customers
    sheetMatch:
      byName: "Customers"
    table:
      headerRow:
        contains: ["ID", "Name", "Email"]
      columns:
        customerId: "ID"
        customerName: "Name"
        email: "Email"
      readUntil:
        emptyRow: true
```

### Example 2: Dynamic Header Detection

```yaml
excelRules:
  - name: transactions
    sheetMatch:
      byRegex: "Trans.*"
    table:
      headerRow:
        startsWith: "Transaction"
      columns:
        txnId: "ID"
        amount: "Amount"
      readUntil:
        emptyRow: true
        maxRows: 1000
```

### Example 3: Cell-Based Extraction

```yaml
excelRules:
  - name: summary
    sheetMatch:
      byName: "Summary"
    cells:
      cellReferences:
        totalRevenue: "B5"
        totalOrders: "B6"
        avgOrderValue: "B7"
```

### Example 4: Multiple Sheets

```yaml
excelRules:
  - name: orders
    sheetMatch:
      byName: "Orders"
    table:
      headerRow:
        contains: ["Order ID"]
      columns:
        orderId: "Order ID"
      readUntil:
        emptyRow: true
  
  - name: products
    sheetMatch:
      byIndex: "1"  # Second sheet
    table:
      headerRow:
        rowIndex: 0
      columns:
        productId: "Product ID"
      readUntil:
        emptyRow: true
```

## 🧮 Business Logic

### Derived Fields

```yaml
logic:
  derivedFields:
    - name: discount
      condition: "amount > 1000"
      value: "10%"
    
    - name: tax
      expression: "amount * 0.08"
    
    - name: total
      expression: "amount + tax"
```

### Validations

```yaml
logic:
  validations:
    - field: email
      rule: email
      errorMessage: "Invalid email format"
    
    - field: amount
      rule: numeric
      errorMessage: "Amount must be numeric"
```

## 🎨 Custom Templates

Create custom HTML template at `src/main/resources/templates/clientA.html`:

```html
<!DOCTYPE html>
<html xmlns:th="http://www.thymeleaf.org">
<head>
    <title th:text="${clientName}">Report</title>
</head>
<body>
    <h1 th:text="${clientName}">Client Report</h1>
    
    <!-- Your custom template -->
    <div th:each="section : ${sections}">
        <h2 th:text="${section.name}">Section</h2>
        <!-- ... -->
    </div>
</body>
</html>
```

Reference in config:

```yaml
client:
  template: clientA  # Will use clientA.html
```

## 🔧 Configuration Reference

### Client Configuration

```yaml
client:
  id: string              # Unique client identifier (required)
  name: string            # Display name (required)
  description: string     # Description (optional)
  supportedFileTypes:     # Allowed file types (optional)
    - JSON
    - XML
    - EXCEL
    - HTML
  template: string        # HTML template name (optional, default: generic)
```

### Parsing Configuration

```yaml
parsing:
  json:
    mode: streaming|tree      # Default: streaming
    prettyPrint: boolean      # Default: false
  
  excel:
    mode: streaming|full      # Default: streaming
    headerScanLimit: integer  # Default: 20
    ignoreEmptyRows: boolean  # Default: true
    trimCellValues: boolean   # Default: true
  
  html:
    selectorType: css|xpath   # Default: css
    preserveWhitespace: boolean # Default: false
  
  xml:
    mode: streaming|dom       # Default: streaming
    namespaceAware: boolean   # Default: false
```

### Output Configuration

```yaml
output:
  includeEmptyFields: boolean  # Default: false
  htmlWrapper: boolean         # Default: true
  dateFormat: string          # Default: yyyy-MM-dd
  numberFormat: string        # Default: #,##0.00
```

## 🧪 Testing

```bash
# Run all tests
mvn test

# Run specific test
mvn test -Dtest=ParsingServiceTest
```

## 📈 Performance

- **Streaming**: Handles files up to 150MB+ without memory issues
- **Caching**: Client configs cached (1 hour TTL)
- **Async**: Ready for async processing if needed
- **Compression**: HTTP compression enabled

## 🔒 Security

- **File Size Limits**: 200MB max
- **XML External Entities**: Disabled
- **Input Validation**: All inputs validated
- **Error Handling**: No sensitive data in error responses

## 📚 Dependencies

- Spring Boot 2.7.18
- Apache POI 5.2.5 (Excel)
- Jackson (JSON)
- JSoup 1.17.2 (HTML)
- Thymeleaf (Templates)
- JSONPath 2.9.0
- Caffeine (Caching)

## 🐛 Troubleshooting

### Client config not loading

Check logs for:
```
Loading client configurations from: classpath:client-configs/*.yml
```

Ensure:
- File is in `src/main/resources/client-configs/`
- File has `.yml` extension
- YAML syntax is valid

### Large file OOM

Ensure streaming mode is enabled:
```yaml
parsing:
  excel:
    mode: streaming
```

### Template not found

Check:
- Template exists in `src/main/resources/templates/`
- Template name matches config (without `.html` extension)

## 📞 Support

For issues or questions, check the logs:

```bash
tail -f logs/application.log
```

## 📄 License

Proprietary - Internal Use Only

---

**Built with ❤️ for scalable, maintainable parsing**
