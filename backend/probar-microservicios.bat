@echo off
setlocal EnableExtensions
title TeqGastos - Pruebas unitarias del backend
cd /d "%~dp0"
echo.
echo  Ejecutando las pruebas unitarias de ms-usuarios y ms-gastos...
echo  (no necesitan MySQL encendido)
echo.
call "%~dp0scripts\entorno.bat"
if errorlevel 1 goto :fin

call "%MVN%" test
if errorlevel 1 (
    echo.
    echo  [ERROR] Alguna prueba fallo. Revisa el detalle arriba.
) else (
    echo.
    echo  [OK] Todas las pruebas pasaron.
    echo  Reportes: ms-usuarios\target\surefire-reports  y  ms-gastos\target\surefire-reports
)

:fin
echo.
pause
