$ErrorActionPreference = "Stop"

Set-Location $PSScriptRoot

$jarPath = "target/cmpe343-ecommerce-1.0.0.jar"
$schemaPath = "db/schema.sql"
$dbName = "cmpe343"
$dbHost = "localhost"
$dbPort = 3306

function Stop-WithError {
    param([string]$Message)

    Write-Host ""
    Write-Host $Message -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "     CMPE343 E-COMMERCE STARTER" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan

# 1. Check Java

Write-Host "[1/7] Checking Java..." -ForegroundColor Yellow

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    Stop-WithError "Java was not found. Install JDK 17 or newer."
}

Write-Host "Java found." -ForegroundColor Green

# 2. Check MySQL client

Write-Host "[2/7] Checking MySQL client..." -ForegroundColor Yellow

if (-not (Get-Command mysql -ErrorAction SilentlyContinue)) {
    Stop-WithError "MySQL client was not found in PATH."
}

Write-Host "MySQL client found." -ForegroundColor Green

# 3. Check MySQL server

Write-Host "[3/7] Checking MySQL server..." -ForegroundColor Yellow

$mysqlRunning = Test-NetConnection -ComputerName $dbHost -Port $dbPort -InformationLevel Quiet

if (-not $mysqlRunning) {
    Stop-WithError "MySQL is not running on port 3306."
}

Write-Host "MySQL port is available." -ForegroundColor Green

# 4. Check and build JAR

Write-Host "[4/7] Checking application JAR..." -ForegroundColor Yellow

if (-not (Test-Path $jarPath -PathType Leaf)) {

    Write-Host "JAR not found. Building the project..."

    if (-not (Get-Command mvn -ErrorAction SilentlyContinue)) {
        Stop-WithError "Maven was not found in PATH."
    }

    & mvn clean package

    if ($LASTEXITCODE -ne 0) {
        Stop-WithError "Maven build failed."
    }

    if (-not (Test-Path $jarPath -PathType Leaf)) {
        Stop-WithError "The expected JAR file was not created."
    }
}

Write-Host "Application JAR is ready." -ForegroundColor Green

# 5. Check database

Write-Host "[5/7] Checking database..." -ForegroundColor Yellow
Write-Host "Enter your MySQL root password."

$dbQuery = "SELECT SCHEMA_NAME FROM INFORMATION_SCHEMA.SCHEMATA WHERE SCHEMA_NAME='$dbName';"

$dbExists = & mysql --host=$dbHost --port=$dbPort --user=root --password --batch --skip-column-names --execute=$dbQuery

if ($LASTEXITCODE -ne 0) {
    Stop-WithError "Could not connect to MySQL as root."
}

# 6. Initialize database only on first setup

Write-Host "[6/7] Preparing database..." -ForegroundColor Yellow

if ($dbExists -notcontains $dbName) {

    Write-Host "First-time database setup."

    if (-not (Test-Path $schemaPath -PathType Leaf)) {
        Stop-WithError "Database schema file was not found."
    }

    Write-Host "Enter your MySQL root password again."

    & mysql --host=$dbHost --port=$dbPort --user=root --password --default-character-set=utf8mb4 --execute="source db/schema.sql"

    if ($LASTEXITCODE -ne 0) {
        Stop-WithError "Database initialization failed."
    }

    Write-Host "Database initialized successfully." -ForegroundColor Green

} else {

    Write-Host "Database already exists." -ForegroundColor Green
    Write-Host "Existing data will be preserved."
}

# Verify required database tables

$requiredTables = @(
    "users",
    "profile_changes",
    "admin_actions",
    "products",
    "cart_items",
    "orders",
    "order_items",
    "ratings",
    "coupons"
)

$tableQuery = "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA='$dbName' AND TABLE_TYPE='BASE TABLE';"

Write-Host "Verifying required database tables."
Write-Host "Enter your MySQL root password."

$existingTables = & mysql --host=$dbHost --port=$dbPort --user=root --password --batch --skip-column-names --execute=$tableQuery

if ($LASTEXITCODE -ne 0) {
    Stop-WithError "Could not verify database tables."
}

foreach ($table in $requiredTables) {

    if ($existingTables -notcontains $table) {
        Stop-WithError "Required table '$table' is missing."
    }
}

Write-Host "All required database tables are available." -ForegroundColor Green

# 7. Start Java application

Write-Host "[7/7] Starting E-Commerce Application..." -ForegroundColor Cyan
Write-Host ""

& java -jar $jarPath

if ($LASTEXITCODE -ne 0) {
    Stop-WithError "The application exited with an error."
}