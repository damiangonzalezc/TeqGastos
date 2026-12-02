@echo off
setlocal EnableExtensions
title TeqGastos - Subir a GitHub
cd /d "%~dp0"
set "REPO=https://github.com/damiangonzalezc/TeqGastos.git"
echo.
echo  Subiendo TeqGastos (app + backend + docs) a %REPO%
echo.

set "GIT=git"
where git >nul 2>nul || set "GIT=%ProgramFiles%\Git\cmd\git.exe"
if not "%GIT%"=="git" if not exist "%GIT%" (
    echo  [ERROR] Git no esta instalado. Descargalo desde https://git-scm.com/download/win
    echo          instalalo con las opciones por defecto y vuelve a ejecutar este archivo.
    goto :fin
)

rem Copia el APK firmado (si ya lo generaste) a la carpeta entregables
if exist "app\build\outputs\apk\release\app-release.apk" (
    if not exist "entregables" mkdir "entregables"
    copy /y "app\build\outputs\apk\release\app-release.apk" "entregables\TeqGastos-release.apk" >nul
    echo  [OK] APK firmado copiado a entregables\TeqGastos-release.apk
)

if not exist ".git" (
    "%GIT%" init -q -b main
    "%GIT%" remote add origin %REPO%
)
"%GIT%" remote set-url origin %REPO%

rem Nombre y correo para el commit (solo si no estan configurados)
"%GIT%" config user.name >nul 2>nul || "%GIT%" config user.name "Damian Gonzalez"
"%GIT%" config user.email >nul 2>nul || "%GIT%" config user.email "dam.gonzalezc@duocuc.cl"

echo  Descargando el historial de GitHub (puede pedirte iniciar sesion en el navegador)...
"%GIT%" fetch -q origin main
if errorlevel 1 (
    echo  [ERROR] No se pudo conectar con GitHub. Revisa internet o inicia sesion cuando se pida.
    goto :fin
)
rem Se continua sobre el historial existente, dejando los archivos tal como estan en este PC
"%GIT%" rev-parse --verify -q HEAD >nul || "%GIT%" reset -q --soft origin/main

"%GIT%" add -A
"%GIT%" commit -q -m "EFT: app con microservicios, mejoras de interfaz, pruebas, docs y video pitch"
if errorlevel 1 echo  (No habia cambios nuevos que guardar)

echo  Subiendo...
"%GIT%" push -u origin main
if errorlevel 1 (
    echo.
    echo  [ERROR] GitHub rechazo la subida. Copia el mensaje de arriba y enviaselo a Claude.
    goto :fin
)
echo.
echo  [OK] Listo: https://github.com/damiangonzalezc/TeqGastos
:fin
echo.
pause
