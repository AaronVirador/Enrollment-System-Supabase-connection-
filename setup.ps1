# Compiles the Enrollment System and starts it. Run from the project folder:
#   powershell -ExecutionPolicy Bypass -File .\setup.ps1
Set-Location $PSScriptRoot

if (-not (Get-Command javac -ErrorAction SilentlyContinue)) {
    Write-Host "javac was not found. Install JDK 21 or newer first (see README.md, 'Setup on Windows')."
    exit 1
}
$versionLine = (javac -version 2>&1 | ForEach-Object { "$_" } | Where-Object { $_ -match '^javac ' } | Select-Object -First 1)
$major = [int](($versionLine -replace '^javac ', '').Split('.')[0])
if ($major -lt 21) {
    Write-Host "JDK 21 or newer is needed. Found javac $major."
    exit 1
}

Write-Host "Compiling..."
Remove-Item -Recurse -Force out -ErrorAction SilentlyContinue
$sources = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d out -cp "lib/*" $sources
if ($LASTEXITCODE -ne 0) { Write-Host "Compile failed. Read the errors above."; exit 1 }

Write-Host "Starting the Enrollment System at http://localhost:8080  (press Ctrl+C to stop)"
java -cp "out;lib/*" app.Main
