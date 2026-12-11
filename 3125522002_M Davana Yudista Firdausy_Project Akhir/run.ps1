# Sistem Manajemen Rental Mobil - peluncur PowerShell
# Mahasiswa: M. Davana Yudista Firdausy (3125522002) - A D3 TI-SM

$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
Set-Location $ScriptDir

Write-Host "==================================================================" -ForegroundColor Green
Write-Host " SISTEM MANAJEMEN RENTAL MOBIL (PBO P1 - P15)" -ForegroundColor Cyan
Write-Host " Meja depan, pelanggan, kontrak sewa, parkir, armada, buku kas"
Write-Host " Mahasiswa: M. Davana Yudista Firdausy (3125522002) - A D3 TI-SM"
Write-Host "==================================================================" -ForegroundColor Green
Write-Host ""

$FX_LIB = "lib\javafx-sdk-17.0.12\lib"
$FX_BIN = "lib\javafx-sdk-17.0.12\bin"
$BIN_DIR = "SourceCode\bin"

if (-not (Test-Path $BIN_DIR)) { New-Item -ItemType Directory -Path $BIN_DIR | Out-Null }

Write-Host "Mengompilasi kode Java..." -ForegroundColor Yellow
$javaSources = (Get-ChildItem -Path "SourceCode" -Filter "*.java" -Recurse).FullName
javac -encoding UTF-8 -d $BIN_DIR --module-path $FX_LIB --add-modules javafx.controls,javafx.web $javaSources
if ($LASTEXITCODE -ne 0) {
    Write-Host "[ERROR] Kompilasi gagal. Periksa pesan di atas." -ForegroundColor Red
    pause
    exit $LASTEXITCODE
}

Write-Host "Kompilasi berhasil." -ForegroundColor Green
Write-Host ""
Write-Host "Pilih mode:" -ForegroundColor Cyan
Write-Host "  [1] Jendela desktop (JavaFX)"
Write-Host "  [2] Uji regresi otomatis (19 kasus)"
Write-Host "  [3] Server saja, buka http://localhost:8080 di browser"
Write-Host ""

$mode = Read-Host "Pilihan [1/2/3, default 1]"
if ([string]::IsNullOrWhiteSpace($mode)) { $mode = "1" }

switch ($mode) {
    "2" { java -cp $BIN_DIR SourceCode.TestSistemRental }
    "3" { java -cp $BIN_DIR server.ServerRental }
    default {
        java "-Djava.library.path=$FX_BIN" "-Dprism.order=sw" --module-path $FX_LIB --add-modules javafx.controls,javafx.web -cp $BIN_DIR SourceCode.Launcher
    }
}

Write-Host ""
pause
