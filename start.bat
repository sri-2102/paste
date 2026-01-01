@echo off
echo ========================================
echo Starting Pastebin Application
echo ========================================
echo.

echo Checking prerequisites...
where java >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Java is not installed or not in PATH
    echo Please install Java 17 or higher from https://adoptium.net/
    pause
    exit /b 1
)

where node >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Node.js is not installed or not in PATH
    echo Please install Node.js from https://nodejs.org/
    pause
    exit /b 1
)

where mvn >nul 2>nul
if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Maven is not installed or not in PATH
    echo Please install Maven from https://maven.apache.org/download.cgi
    pause
    exit /b 1
)

echo.
echo Prerequisites OK!
echo.

echo Starting Backend...
cd backend
start "Pastebin Backend" cmd /k "mvn spring-boot:run"
cd ..

echo Waiting for backend to initialize...
timeout /t 10 /nobreak >nul

echo.
echo Starting Frontend...
cd frontend
start "Pastebin Frontend" cmd /k "npm start"
cd ..

echo.
echo ========================================
echo Application is starting!
echo ========================================
echo Backend:  http://localhost:8080
echo Frontend: http://localhost:3000
echo.
echo Press any key to exit (this will NOT stop the servers)
pause >nul
