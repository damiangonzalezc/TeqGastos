@echo off
rem ==================================================================
rem  Prepara el entorno para los .bat de TeqGastos:
rem    JAVA_HOME / JAVA_EXE  -> un Java 17 o superior
rem    MVN                   -> un Maven para compilar
rem  Busca primero lo que ya tengas instalado (JAVA_HOME, Android Studio,
rem  IntelliJ, carpeta .jdks). Si no hay Maven, usa el que trae IntelliJ
rem  o descarga uno portable en la carpeta .herramientas (solo la 1a vez).
rem ==================================================================

set "RAIZ=%~dp0.."
set "JAVA_EXE="
set "MVN="

rem ------------------------- Java -------------------------
if defined JAVA_HOME call :probar_java "%JAVA_HOME%"
if not defined JAVA_EXE call :probar_java "%ProgramFiles%\Android\Android Studio\jbr"
if not defined JAVA_EXE for /d %%D in ("%ProgramFiles%\JetBrains\*") do if not defined JAVA_EXE call :probar_java "%%~D\jbr"
if not defined JAVA_EXE for /d %%D in ("%USERPROFILE%\.jdks\*") do if not defined JAVA_EXE call :probar_java "%%~D"
if not defined JAVA_EXE for /d %%D in ("%ProgramFiles%\Java\*") do if not defined JAVA_EXE call :probar_java "%%~D"
if not defined JAVA_EXE for /d %%D in ("%ProgramFiles%\Eclipse Adoptium\*") do if not defined JAVA_EXE call :probar_java "%%~D"

if not defined JAVA_EXE (
    echo  [ERROR] No se encontro Java 17 o superior.
    echo          Instala un JDK 17+ o define la variable JAVA_HOME.
    exit /b 1
)
echo  [OK] Java: %JAVA_HOME%

rem ------------------------- Maven -------------------------
where mvn >nul 2>nul && set "MVN=mvn"
if not defined MVN for /d %%D in ("%ProgramFiles%\JetBrains\*") do if not defined MVN if exist "%%~D\plugins\maven\lib\maven3\bin\mvn.cmd" set "MVN=%%~D\plugins\maven\lib\maven3\bin\mvn.cmd"

set "MAVEN_VER=3.9.9"
set "MAVEN_LOCAL=%RAIZ%\.herramientas\apache-maven-%MAVEN_VER%\bin\mvn.cmd"
if not defined MVN if exist "%MAVEN_LOCAL%" set "MVN=%MAVEN_LOCAL%"

if not defined MVN (
    echo  Maven no esta instalado: descargando Maven %MAVEN_VER% portable ^(solo la primera vez^)...
    if not exist "%RAIZ%\.herramientas" mkdir "%RAIZ%\.herramientas"
    powershell -NoProfile -ExecutionPolicy Bypass -Command ^
      "$ErrorActionPreference='Stop'; [Net.ServicePointManager]::SecurityProtocol='Tls12';" ^
      "$zip=Join-Path '%RAIZ%\.herramientas' 'maven.zip';" ^
      "Invoke-WebRequest -UseBasicParsing 'https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/%MAVEN_VER%/apache-maven-%MAVEN_VER%-bin.zip' -OutFile $zip;" ^
      "Expand-Archive -Force $zip '%RAIZ%\.herramientas'; Remove-Item $zip"
    if exist "%MAVEN_LOCAL%" set "MVN=%MAVEN_LOCAL%"
)

if not defined MVN (
    echo  [ERROR] No se encontro ni se pudo descargar Maven.
    echo          Revisa tu conexion a internet o abre el proyecto en IntelliJ.
    exit /b 1
)
echo  [OK] Maven: %MVN%
exit /b 0

rem ------------------------------------------------------------------
:probar_java
rem  Acepta la carpeta %1 si contiene un Java 17 o superior
if not exist "%~1\bin\java.exe" exit /b 0
"%~1\bin\java.exe" -version 2>&1 | findstr /R /C:"version \"1[7-9]" /C:"version \"2[0-9]" >nul
if errorlevel 1 exit /b 0
set "JAVA_HOME=%~1"
set "JAVA_EXE=%~1\bin\java.exe"
exit /b 0
