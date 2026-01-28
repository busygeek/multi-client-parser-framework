# 📁 Sample Files & Postman Collection

This folder contains sample input files and a Postman collection for testing the Multi-Client Parser Framework.

## 📋 Files Included

### 1. Sample Input Files - Client A (Financial Services)

#### `sample-clientA.json` (JSON)
- **Size:** ~1.5 KB
- **Contains:** Transaction data, customer info, account details, order information
- **Matches Config:** `clientA.yml` JSON rules
- **Fields Extracted:**
  - `transactionId` from `$.transaction.id`
  - `transactionAmount` from `$.transaction.amount`
  - `customerName` from `$.customer.name`
  - `customerEmail` from `$.customer.email`
  - `accountNumber` from `$.account.number`

#### `sample-clientA.xlsx` (Excel)
- **Size:** ~8 KB
- **Sheets:** 3 sheets
  1. **Orders** - 25 rows of order data (Order ID, Amount, Date, Status)
  2. **Summary** - Summary metrics in specific cells (B2, C2, D2)
  3. **Customers** - 20 rows of customer data (Customer ID, Name, Email, Status)
- **Matches Config:** `clientA.yml` Excel rules
- **What Gets Parsed:**
  - Orders table with dynamic header detection
  - Summary cells (Total Orders, Total Amount, Average Order Value)
  - Customers table

#### `sample-clientA.html` (HTML)
- **Size:** ~3 KB
- **Contains:** Invoice with customer info, line items, totals
- **Matches Config:** `clientA.yml` HTML rules
- **Fields Extracted:**
  - `invoiceNumber` from CSS selector `#invoice-number`
  - `totalAmount` from CSS selector `.total-amount`
  - Invoice date, customer details, line items

### 2. Sample Input Files - Client B (Healthcare)

#### `sample-clientB.json` (JSON)
- **Size:** ~1 KB
- **Contains:** HEDIS quality measures, provider data, member information
- **Matches Config:** `clientB.yml` JSON rules
- **Fields Extracted:**
  - `providerId` from `$.provider.id`
  - `measureId`, `measureValue`, `numerator`, `denominator`
  - Report year and member data

### 3. Postman Collection

#### `Postman_Collection_Complete.json`
- **Complete API test suite** with 12+ pre-configured requests
- **Organized by category:**
  1. Health & Status checks
  2. Client A - JSON parsing
  3. Client A - Excel parsing
  4. Client A - HTML parsing
  5. Client B - Healthcare
  6. Advanced options

---

## 🚀 Quick Start Guide

### Step 1: Start the Application

```bash
cd multi-client-parser-framework
mvn spring-boot:run
```

Wait until you see:
```
Started ParserFrameworkApplication in X.XXX seconds
```

### Step 2: Import Postman Collection

1. Open Postman
2. Click **Import** button
3. Select `Postman_Collection_Complete.json`
4. Collection will appear in your sidebar

### Step 3: Update File Paths in Postman

For each request that uploads a file:

1. Click on the request
2. Go to **Body** tab
3. Find the `file` field
4. Click **Select Files**
5. Choose the appropriate sample file:
   - `sample-clientA.json`
   - `sample-clientA.xlsx`
   - `sample-clientA.html`
   - `sample-clientB.json`

### Step 4: Run Your First Request

**Easiest Test - JSON to HTML:**

1. Select: **"2. Client A - JSON Parsing" → "Parse JSON - HTML Only"**
2. Upload: `sample-clientA.json`
3. Click **Send**
4. See: Beautiful HTML output in the response

---

## 📊 What Each Request Does

### Health & Status

| Request | What It Does |
|---------|--------------|
| Health Check | Returns status, registered clients, parsers |
| Test Endpoint | Simple ping to verify API is up |

### Client A - JSON Parsing

| Request | Response Type | What You Get |
|---------|---------------|--------------|
| Parse JSON - Full Response | JSON | HTML + metadata + processing info |
| Parse JSON - HTML Only | HTML | Pure HTML (ready to display) |

### Client A - Excel Parsing

| Request | What Gets Parsed |
|---------|------------------|
| Parse Excel - Full Response | All 3 sheets: Orders (table), Summary (cells), Customers (table) |
| Parse Excel - HTML Only | Same data, but returns HTML directly |

### Client A - HTML Parsing

| Request | What Gets Extracted |
|---------|---------------------|
| Parse HTML | Invoice number, total amount, line items using CSS selectors |

---

## 🎯 Expected Responses

### ✅ Successful Response (Full Response)

```json
{
  "success": true,
  "html": "<html>...</html>",
  "clientId": "clientA",
  "filename": "sample-clientA.json",
  "timestamp": "2024-01-28T10:30:00",
  "processingTimeMs": 245,
  "metadata": {
    "parsing": {
      "sourceFile": "sample-clientA.json",
      "fileType": "JSON",
      "recordCount": 1,
      "processingTimeMs": 120
    }
  }
}
```

### ✅ Successful Response (HTML Only)

```html
<!DOCTYPE html>
<html>
<head>
    <title>Financial Services Client A</title>
    <style>...</style>
</head>
<body>
    <div class="container">
        <h1>Financial Services Client A</h1>
        <!-- Beautiful formatted data -->
    </div>
</body>
</html>
```

### ❌ Error Response

```json
{
  "success": false,
  "clientId": "clientA",
  "filename": "test.json",
  "timestamp": "2024-01-28T10:30:00",
  "processingTimeMs": 50,
  "errorMessage": "Failed to parse JSON file",
  "errorCode": "PARSING_ERROR"
}
```

---

## 🧪 Testing Scenarios

### Scenario 1: Basic JSON Parsing

**Request:** Parse JSON - HTML Only  
**File:** `sample-clientA.json`  
**Expected:** HTML with transaction details, customer info, account data

**Steps:**
1. Select request
2. Upload JSON file
3. Send
4. Copy HTML from response
5. Save as `output.html` and open in browser

### Scenario 2: Complex Excel with Multiple Sheets

**Request:** Parse Excel - Full Response  
**File:** `sample-clientA.xlsx`  
**Expected:** JSON response with 3 sections (orders, summary, customers)

**Verify:**
- Orders section has 25 rows
- Summary has totalOrders, totalAmount, averageOrderValue
- Customers section has 20 rows

### Scenario 3: HTML Data Extraction

**Request:** Parse HTML - Full Response  
**File:** `sample-clientA.html`  
**Expected:** Extracted invoice number, total amount

**Verify:**
- invoiceNumber: "INV-2024-5678"
- totalAmount: "$3,240.00"

### Scenario 4: Healthcare Data

**Request:** Parse JSON - Client B  
**File:** `sample-clientB.json`  
**Expected:** HEDIS measure data formatted

**Verify:**
- providerId extracted
- measureId, numerator, denominator present

---

## 🔧 Troubleshooting

### Issue: "No configuration found for client"

**Solution:** Check that `clientA.yml` or `clientB.yml` exists in:
```
src/main/resources/client-configs/
```

### Issue: File upload fails in Postman

**Solution:**
1. Don't use quotes around file path
2. Use **Select Files** button to browse
3. Make sure file exists at the path

### Issue: HTML output is empty

**Solution:**
1. Check if file matches config rules
2. Enable metadata to see what was parsed
3. Check application logs for errors

### Issue: "Port 8080 already in use"

**Solution:**
```bash
# Find process
netstat -ano | findstr :8080

# Kill process or change port in application.yml
```

---

## 📝 Customizing Sample Files

### To Create Your Own Test Files:

#### JSON:
```json
{
  "transaction": {
    "id": "YOUR-ID",
    "amount": 1000.00
  },
  "customer": {
    "name": "Your Name"
  }
}
```
Make sure JSON paths match `clientA.yml` rules.

#### Excel:
- Create sheet named "Orders"
- Add headers: Order ID, Amount, Date, Status
- Add data rows
- Matches `clientA.yml` excelRules

#### HTML:
- Add element: `<span id="invoice-number">INV-123</span>`
- Add element: `<span class="total-amount">$100</span>`
- Matches `clientA.yml` htmlRules

---

## 🎓 Learning Path

1. **Start Simple:** Test JSON parsing first
2. **Try Excel:** See multi-sheet handling
3. **Test HTML:** See CSS selector extraction
4. **Experiment:** Modify sample files
5. **Create Config:** Add your own client YAML

---

## 📚 Additional Resources

- **Full Documentation:** `README.md`
- **Quick Start:** `QUICKSTART.md`
- **Configuration Examples:** `EXAMPLES.md`
- **Client Configs:** `src/main/resources/client-configs/`

---

## ✅ Checklist for Testing

- [ ] Application is running (`mvn spring-boot:run`)
- [ ] Health check returns 200 OK
- [ ] Postman collection imported
- [ ] Sample files uploaded to requests
- [ ] First JSON parse successful
- [ ] Excel parse works with all 3 sheets
- [ ] HTML parse extracts invoice data
- [ ] Metadata option tested
- [ ] HTML output renders in browser

---

**Ready to parse! 🚀**

For questions or issues, check the main README.md or application logs.
