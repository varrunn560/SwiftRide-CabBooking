# ZOHO Cab Booking Application - Compiler Shortcut
Write-Host "Compiling ZOHO CabApp Java Backend..." -ForegroundColor Cyan

javac -d web/WEB-INF/classes -cp "lib/mysql-connector-j-9.7.0.jar;lib/gson-2.10.1.jar;lib/servlet-api.jar" config/*.java exception/*.java model/*.java util/*.java dao/*.java controller/*.java

if ($LASTEXITCODE -eq 0) {
    Write-Host "Compilation successful! Restart Tomcat to apply changes." -ForegroundColor Green
} else {
    Write-Host "Compilation failed! Check errors above." -ForegroundColor Red
}
