@echo off
setlocal EnableExtensions
title TeqGastos - Detener microservicios
echo.
echo  Deteniendo microservicios de TeqGastos...
call :detener 8082 ms-gastos
call :detener 8081 ms-usuarios
echo.
echo  Listo.
timeout /t 3 >nul
exit /b 0

:detener
set "_encontrado="
for /f "tokens=5" %%P in ('netstat -ano ^| findstr /R /C:":%1 .*LISTENING"') do (
    if not defined _encontrado (
        taskkill /PID %%P /F >nul 2>nul
        echo  [OK] %2 detenido ^(puerto %1, proceso %%P^)
        set "_encontrado=1"
    )
)
if not defined _encontrado echo  [--] %2 no estaba corriendo ^(puerto %1^)
exit /b 0
