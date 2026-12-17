@echo off
setlocal
set VERSION=8.13
if "%GRADLE_USER_HOME%"=="" set GRADLE_USER_HOME=%USERPROFILE%\.gradle
set BASE_DIR=%GRADLE_USER_HOME%\linebook-bootstrap
set GRADLE_HOME_DIR=%BASE_DIR%\gradle-%VERSION%
set GRADLE_BIN=%GRADLE_HOME_DIR%\bin\gradle.bat
if not exist "%GRADLE_BIN%" (
  if not exist "%BASE_DIR%" mkdir "%BASE_DIR%"
  echo Downloading Gradle %VERSION%...
  powershell -NoProfile -ExecutionPolicy Bypass -Command "Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-%VERSION%-bin.zip' -OutFile '%BASE_DIR%\gradle-%VERSION%-bin.zip'; Expand-Archive -Force '%BASE_DIR%\gradle-%VERSION%-bin.zip' '%BASE_DIR'; Remove-Item '%BASE_DIR%\gradle-%VERSION%-bin.zip'"
  if errorlevel 1 exit /b 1
)
call "%GRADLE_BIN%" %*
endlocal
