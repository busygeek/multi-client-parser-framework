# 🚀 Quick Start Guide

Get the Multi-Client Parser Framework up and running in 5 minutes!

## Step 1: Build the Project

```bash
cd multi-client-parser-framework
mvn clean install
```

## Step 2: Start the Server

### Option A: Using startup script
```bash
./start.sh
```

### Option B: Using Maven directly
```bash
mvn spring-boot:run
```

### Option C: Using JAR
```bash
mvn clean package
java -jar target/multi-client-parser-framework-1.0.0.jar
```

Server starts on: `http://localhost:8080`

## Step 3: Test the API

### Health Check
```bash
curl http://localhost:8080/api/parse/health
```

**Expected Response:**
```json
{
  "status": "UP",
  "timestamp": "2024-01-27T10:30:00",
  "registeredClients": 2,
  "registeredParsers": 4
}
```

### Test Endpoint
```bash
curl http://localhost:8080/api/parse/test
```

**Expected Response:**
```
Multi-Client Parser Framework is running!
```

## Step 4: Parse a File

### Create a sample JSON file

```bash
cat > sample.json << 'EOF'
{
  "transaction": {
    "id": "TXN-001",
    "amount": 1500.00,
    "date": "2024-01-27"
  },
  "customer": {
    "name": "John Doe",
    "email": "john@example.com"
  },
  "account": {
    "number": "ACC-123456"
  }
}
EOF
```

### Parse the file

```bash
curl -X POST \
  http://localhost:8080/api/parse/clientA \
  -F "file=@sample.json" \
  -F "includeMetadata=true"
```

### Get HTML output directly

```bash
curl -X POST \
  http://localhost:8080/api/parse/clientA/html \
  -H "Accept: text/html" \
  -F "file=@sample.json" \
  -o output.html

# Open in browser
open output.html   # Mac
xdg-open output.html   # Linux
start output.html  # Windows
```

## Step 5: Add Your Own Client

### Create client configuration

```bash
cat > src/main/resources/client-configs/myClient.yml << 'EOF'
client:
  id: myClient
  name: "My Company"
  supportedFileTypes:
    - JSON
    - EXCEL
  template: generic

parsing:
  json:
    mode: streaming
  excel:
    mode: streaming

rules:
  jsonRules:
    - name: orderId
      jsonPath: "$.order.id"
      required: true
    
    - name: amount
      jsonPath: "$.order.amount"
      required: true
  
  excelRules:
    - name: sales
      sheetMatch:
        byName: "Sales"
      table:
        headerRow:
          contains: ["Date", "Amount"]
        columns:
          date: "Date"
          amount: "Amount"
        readUntil:
          emptyRow: true

output:
  includeEmptyFields: false
  dateFormat: "yyyy-MM-dd"
EOF
```

### Restart the application

```bash
# Stop current server (Ctrl+C)
# Start again
./start.sh
```

### Test your new client

```bash
curl -X POST \
  http://localhost:8080/api/parse/myClient \
  -F "file=@your-file.json"
```

## Common Use Cases

### 1. Parse Excel with Multiple Sheets

**Excel File Structure:**
- Sheet 1: "Orders" - Table with headers [Order ID, Amount, Date]
- Sheet 2: "Summary" - Cells B2=Total Orders, C2=Total Amount

**Config:**
```yaml
excelRules:
  - name: orders
    sheetMatch:
      byName: "Orders"
    table:
      headerRow:
        contains: ["Order ID", "Amount", "Date"]
      columns:
        orderId: "Order ID"
        amount: "Amount"
        date: "Date"
      readUntil:
        emptyRow: true
  
  - name: summary
    sheetMatch:
      byName: "Summary"
    cells:
      cellReferences:
        totalOrders: "B2"
        totalAmount: "C2"
```

### 2. Parse HTML with CSS Selectors

```yaml
htmlRules:
  - name: invoiceNumber
    selector: "#invoice-number"
    required: true
  
  - name: items
    selector: ".item-row"
    required: false
  
  - name: total
    selector: "div.total-section span.amount"
    required: true
```

### 3. Add Derived Fields

```yaml
logic:
  derivedFields:
    - name: tax
      expression: "amount * 0.08"
    
    - name: discount
      condition: "amount > 1000"
      value: "10%"
    
    - name: finalAmount
      expression: "amount - discount + tax"
```

## Testing Tools

### Using Postman

1. Import `postman_collection.json`
2. Update file paths in requests
3. Test all endpoints

### Using cURL

See examples above or check `CURL_EXAMPLES.md`

### Using Browser

Navigate to `http://localhost:8080/api/parse/test`

## Troubleshooting

### Port Already in Use

Change port in `application.yml`:
```yaml
server:
  port: 8081
```

### File Too Large

Update limits in `application.yml`:
```yaml
spring:
  servlet:
    multipart:
      max-file-size: 300MB
      max-request-size: 300MB
```

### Client Config Not Loading

1. Check file location: `src/main/resources/client-configs/`
2. Verify YAML syntax
3. Check logs for errors
4. Ensure file ends with `.yml` (not `.yaml`)

### Out of Memory

For large files, ensure streaming is enabled:
```yaml
parsing:
  excel:
    mode: streaming  # Not "full"
```

## Next Steps

1. ✅ Review the full [README.md](README.md)
2. ✅ Check example configs in `client-configs/`
3. ✅ Customize HTML templates in `templates/`
4. ✅ Run tests: `mvn test`
5. ✅ Add your own clients (zero code!)

## Need Help?

- Check logs: Application logs printed to console
- Review configuration: `application.yml`
- Test with sample data: `src/test/resources/sample-data.json`
- Enable debug logging:
  ```yaml
  logging:
    level:
      com.framework.parser: DEBUG
  ```

---

**Happy Parsing! 🎉**
