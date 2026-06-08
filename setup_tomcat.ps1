# Automated Apache Tomcat 9 Deployment Script for CabApp
$tomcatUrl = "https://archive.apache.org/dist/tomcat/tomcat-9/v9.0.98/bin/apache-tomcat-9.0.98-windows-x64.zip"
$destZip = "C:\Users\varse\OneDrive\Desktop\zoho\tomcat9.zip"
$tomcatDir = "C:\Users\varse\OneDrive\Desktop\tomcat9"
$projectDir = "C:\Users\varse\OneDrive\Desktop\zoho"

Write-Host "=== STARTING AUTOMATED APACHE TOMCAT 9 DEPLOYMENT ===" -ForegroundColor Cyan

# 1. Download Apache Tomcat 9.0.98
if (-not (Test-Path $destZip)) {
    Write-Host "[1/4] Downloading Apache Tomcat 9.0.98 from official archive..." -ForegroundColor Yellow
    try {
        Invoke-WebRequest -Uri $tomcatUrl -OutFile $destZip -UserAgent "Mozilla/5.0"
        Write-Host ">>> Download complete." -ForegroundColor Green
    } catch {
        Write-Error "Failed to download Tomcat zip: $_"
        Exit
    }
} else {
    Write-Host "[1/4] Tomcat ZIP already exists. Skipping download." -ForegroundColor Green
}

# 2. Extract Archive
if (-not (Test-Path $tomcatDir)) {
    Write-Host "[2/4] Extracting Tomcat 9 to Desktop..." -ForegroundColor Yellow
    New-Item -ItemType Directory -Force -Path $tomcatDir | Out-Null
    try {
        Expand-Archive -Path $destZip -DestinationPath $tomcatDir -Force
        Write-Host ">>> Extraction complete." -ForegroundColor Green
    } catch {
        Write-Error "Failed to extract Tomcat zip: $_"
        Exit
    }
} else {
    Write-Host "[2/4] Tomcat directory already exists. Skipping extraction." -ForegroundColor Green
}

$tomcatHome = "$tomcatDir\apache-tomcat-9.0.98"
$webappsDir = "$tomcatHome\webapps\cabapp"
$tomcatLibDir = "$tomcatHome\lib"

# 3. Deploy CabApp Web Directory
Write-Host "[3/4] Copying compiled web files into Tomcat webapps/cabapp..." -ForegroundColor Yellow
if (Test-Path $webappsDir) {
    Remove-Item -Recurse -Force $webappsDir | Out-Null
}
New-Item -ItemType Directory -Force -Path $webappsDir | Out-Null

Copy-Item -Path "$projectDir\web\*" -Destination $webappsDir -Recurse -Force
Write-Host ">>> Web files deployed successfully." -ForegroundColor Green

# 4. Copy MySQL JDBC Connector to Tomcat's global lib directory
Write-Host "[4/4] Injecting MySQL JDBC Connector to Tomcat lib..." -ForegroundColor Yellow
Copy-Item -Path "$projectDir\lib\mysql-connector-j-9.7.0.jar" -Destination $tomcatLibDir -Force
Write-Host ">>> JDBC Connector loaded." -ForegroundColor Green

Write-Host "`n=== DEPLOYMENT COMPLETED SUCCESSFULLY! ===" -ForegroundColor Green
Write-Host "Tomcat is located at: $tomcatHome" -ForegroundColor Cyan
Write-Host "To start the server, open PowerShell as Administrator and run:" -ForegroundColor Yellow
Write-Host "  cd '$tomcatHome\bin'; .\startup.bat" -ForegroundColor White
Write-Host "Once started, open your browser and navigate to:" -ForegroundColor Yellow
Write-Host "  http://localhost:8080/cabapp/" -ForegroundColor Cyan
Write-Host "=============================================" -ForegroundColor Green
