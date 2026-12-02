@echo off
setlocal EnableExtensions EnableDelayedExpansion
title TeqGastos - Microservicios
cd /d "%~dp0"
set "BASE=%~dp0"

echo.
echo  ==============================================
echo     TeqGastos - Iniciar microservicios
echo     ms-usuarios (8081)  +  ms-gastos (8082)
echo  ==============================================
echo.

rem ------------------------------------------------------------------
rem  1. Java 17 o superior
rem ------------------------------------------------------------------
call "%~dp0scripts\entorno.bat"
if errorlevel 1 goto :fin_error

rem ------------------------------------------------------------------
rem  2. MySQL de XAMPP encendido
rem ------------------------------------------------------------------
call :puerto_activo 3306
if errorlevel 1 (
    echo  [AVISO] MySQL no responde en el puerto 3306.
    echo          Abre el panel de XAMPP y presiona Start en MySQL.
    echo.
    choice /C SN /M "         Continuar de todas formas"
    if errorlevel 2 goto :fin_error
) else (
    echo  [OK] MySQL activo en el puerto 3306
)

rem ------------------------------------------------------------------
rem  3. Compilar ambos microservicios (un solo proyecto Maven)
rem ------------------------------------------------------------------
echo.
echo  Compilando el proyecto (la primera vez descarga dependencias, puede tardar)...
call "%MVN%" -q -DskipTests package
if errorlevel 1 (
    echo.
    echo  [ERROR] No se pudo compilar. Revisa los mensajes de arriba.
    goto :fin_error
)
echo  [OK] Compilacion terminada

rem ------------------------------------------------------------------
rem  4. Levantar ms-usuarios y esperar a que responda
rem ------------------------------------------------------------------
echo.
call :puerto_activo 8081
if not errorlevel 1 (
    echo  [OK] ms-usuarios ya estaba corriendo en el puerto 8081
) else (
    echo  Iniciando ms-usuarios en una ventana nueva...
    start "ms-usuarios 8081" cmd /k ""!JAVA_EXE!" -jar "!BASE!ms-usuarios\target\ms-usuarios-1.0.0.jar""
    call :esperar_puerto 8081
    if errorlevel 1 (
        echo  [ERROR] ms-usuarios no arranco. Revisa su ventana para ver el error.
        goto :fin_error
    )
    echo  [OK] ms-usuarios listo en http://localhost:8081
)

rem ------------------------------------------------------------------
rem  5. Levantar ms-gastos (consulta a ms-usuarios)
rem ------------------------------------------------------------------
echo.
call :puerto_activo 8082
if not errorlevel 1 (
    echo  [OK] ms-gastos ya estaba corriendo en el puerto 8082
) else (
    echo  Iniciando ms-gastos en una ventana nueva...
    start "ms-gastos 8082" cmd /k ""!JAVA_EXE!" -jar "!BASE!ms-gastos\target\ms-gastos-1.0.0.jar""
    call :esperar_puerto 8082
    if errorlevel 1 (
        echo  [ERROR] ms-gastos no arranco. Revisa su ventana para ver el error.
        goto :fin_error
    )
    echo  [OK] ms-gastos listo en http://localhost:8082
)

rem ------------------------------------------------------------------
rem  6. Resumen
rem ------------------------------------------------------------------
echo.
echo  ==============================================
echo   Microservicios corriendo
echo.
echo   Swagger usuarios : http://localhost:8081/swagger-ui.html
echo   Swagger gastos   : http://localhost:8082/swagger-ui.html
echo.
echo   Usuarios de prueba (clave: clave123):
echo     tecnico@teqmed.cl   jefe@teqmed.cl   finanzas@teqmed.cl
echo.
echo   IP para la app en el telefono (misma red Wi-Fi):
for /f "tokens=2 delims=:" %%I in ('ipconfig ^| findstr /C:"IPv4"') do echo     %%I
echo.
echo   Para detenerlos: detener-microservicios.bat
echo  ==============================================
echo.
start "" "http://localhost:8082/swagger-ui.html"
pause
exit /b 0

:fin_error
echo.
pause
exit /b 1

rem ==================================================================
rem  Subrutinas
rem ==================================================================

:puerto_activo
rem  errorlevel 0 si hay algo escuchando en el puerto %1
netstat -ano | findstr /R /C:":%1 .*LISTENING" >nul
exit /b %errorlevel%

:esperar_puerto
rem  Espera hasta 120 segundos a que el puerto %1 quede escuchando
set /a "_intentos=0"
:esperar_loop
call :puerto_activo %1
if not errorlevel 1 exit /b 0
set /a "_intentos+=1"
if !_intentos! geq 120 exit /b 1
timeout /t 1 /nobreak >nul
goto :esperar_loop
