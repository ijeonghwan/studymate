@echo off
setlocal
cd /d "%~dp0"
set "JAVA_CMD=java"
if defined JAVA_HOME set "JAVA_CMD=%JAVA_HOME%\bin\java.exe"
echo StudyMate - Java 17 or later required.
echo Swagger: http://localhost:8080/swagger-ui/index.html
"%JAVA_CMD%" -jar "%~dp0app\studymate.jar" --spring.profiles.active=demo
if errorlevel 1 pause
