@echo off
setlocal enabledelayedexpansion
title Sistem Manajemen Rental Mobil

cd /d "%~dp0"

echo ==================================================================
echo  SISTEM MANAJEMEN RENTAL MOBIL (PBO P1 - P15)
echo  Meja depan, pelanggan, kontrak sewa, parkir, armada, buku kas
echo  Mahasiswa: M. Davana Yudista Firdausy (3125522002) - A D3 TI-SM
echo ==================================================================
echo.

set "FX_LIB=lib\javafx-sdk-17.0.12\lib"
set "FX_BIN=lib\javafx-sdk-17.0.12\bin"
set "BIN_DIR=SourceCode\bin"

if not exist "%BIN_DIR%" mkdir "%BIN_DIR%"

echo Mengompilasi kode Java...
javac -encoding UTF-8 -d "%BIN_DIR%" --module-path "%FX_LIB%" --add-modules javafx.controls,javafx.web SourceCode\model\exception\*.java SourceCode\model\*.java SourceCode\server\*.java SourceCode\*.java
if errorlevel 1 goto compile_error

echo Kompilasi berhasil.
echo.
echo Pilih mode:
echo   [1] Jendela desktop (JavaFX)
echo   [2] Uji regresi otomatis (19 kasus)
echo   [3] Server saja, buka http://localhost:8080 di browser
echo.

set "MODE=1"
set /p "MODE=Pilihan [1/2/3, default 1]: "

if "%MODE%"=="2" goto run_test
if "%MODE%"=="3" goto run_server
goto run_gui

:run_gui
java "-Djava.library.path=%FX_BIN%" -Dprism.order=sw --module-path "%FX_LIB%" --add-modules javafx.controls,javafx.web -cp "%BIN_DIR%" SourceCode.Launcher
goto end

:run_test
java -cp "%BIN_DIR%" SourceCode.TestSistemRental
goto end

:run_server
java -cp "%BIN_DIR%" server.ServerRental
goto end

:compile_error
echo.
echo [ERROR] Kompilasi gagal. Periksa pesan di atas.
goto end

:end
echo.
pause
