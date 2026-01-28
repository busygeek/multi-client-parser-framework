#!/bin/bash

# Multi-Client Parser Framework - Startup Script

echo "========================================="
echo "Multi-Client Parser Framework"
echo "========================================="
echo ""

# Check Java version
echo "Checking Java version..."
java -version 2>&1 | grep -q "11\|17"
if [ $? -ne 0 ]; then
    echo "ERROR: Java 11 or 17 is required"
    echo "Current Java version:"
    java -version
    exit 1
fi
echo "✓ Java version OK"
echo ""

# Check if Maven is installed
echo "Checking Maven..."
if ! command -v mvn &> /dev/null; then
    echo "ERROR: Maven is not installed"
    exit 1
fi
echo "✓ Maven found"
echo ""

# Clean and build
echo "Building project..."
mvn clean package -DskipTests
if [ $? -ne 0 ]; then
    echo "ERROR: Build failed"
    exit 1
fi
echo "✓ Build successful"
echo ""

# Run the application
echo "Starting application..."
echo "Server will start on http://localhost:8080"
echo ""
echo "API Endpoints:"
echo "  - Health Check: GET  http://localhost:8080/api/parse/health"
echo "  - Test:         GET  http://localhost:8080/api/parse/test"
echo "  - Parse File:   POST http://localhost:8080/api/parse/{clientId}"
echo ""
echo "Press Ctrl+C to stop the server"
echo ""
echo "========================================="
echo ""

mvn spring-boot:run
