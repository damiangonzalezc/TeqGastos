@echo off
setlocal EnableExtensions
title TeqGastos - Conectar celular por USB
echo.
echo  Conecta el celular por USB (con depuracion USB activa) y deja
echo  los microservicios corriendo. Este archivo redirige los puertos
echo  8081 y 8082 del celular a este PC, sin usar la Wi-Fi.
echo.

set "ADB=adb"
where adb >nul 2>nul || set "ADB=%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe"
if not "%ADB%"=="adb" if not exist "%ADB%" (
    echo  [ERROR] No se encontro adb. Instala "Android SDK Platform-Tools" desde Android Studio.
    goto :fin
)

"%ADB%" devices | findstr /R /C:"device$" >nul
if errorlevel 1 (
    echo  [ERROR] No hay ningun celular conectado o falta aceptar la depuracion USB en el telefono.
    goto :fin
)

"%ADB%" reverse tcp:8081 tcp:8081
"%ADB%" reverse tcp:8082 tcp:8082
if errorlevel 1 (
    echo  [ERROR] No se pudo redirigir los puertos.
    goto :fin
)

echo  [OK] Listo. En la app, en el login toca "Servidor" y escribe:  localhost
echo.
echo  (Si desconectas el cable, vuelve a ejecutar este archivo.)

:fin
echo.
pause
