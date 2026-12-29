@echo off
setlocal

if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" (
    set "JAVAC_CMD=%JAVA_HOME%\bin\javac.exe"
    set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
    goto :build
)

if exist "C:\Program Files\Java\jdk-27.0.1.1\bin\javac.exe" (
    set "JAVAC_CMD=C:\Program Files\Java\jdk-27.0.1.1\bin\javac.exe"
    set "JAVA_CMD=C:\Program Files\Java\jdk-27.0.1.1\bin\java.exe"
    goto :build
)

if exist "C:\Program Files\Java\latest\bin\javac.exe" (
    set "JAVAC_CMD=C:\Program Files\Java\latest\bin\javac.exe"
    set "JAVA_CMD=C:\Program Files\Java\latest\bin\java.exe"
    goto :build
)

set "JAVAC_CMD=javac"
set "JAVA_CMD=java"

:build
if not exist out mkdir out
dir /s /b src\*.java > sources.txt
"%JAVAC_CMD%" -d out @sources.txt
set "COMPILE_ERR=%errorlevel%"
del sources.txt
if not "%COMPILE_ERR%"=="0" exit /b %COMPILE_ERR%

if /i "%~1"=="test" goto :run_test
if /i "%~1"=="demo" goto :run_demo

"%JAVA_CMD%" -cp out com.hospital.HospitalAppointmentApp
exit /b %errorlevel%

:run_test
"%JAVA_CMD%" -cp out com.hospital.AllTestsRunner
exit /b %errorlevel%

:run_demo
"%JAVA_CMD%" -cp out com.hospital.HospitalManagementDemo
exit /b %errorlevel%
