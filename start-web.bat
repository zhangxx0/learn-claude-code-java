@echo off
set JAVA_HOME=C:\Users\zhangxinxin4\.vscode\extensions\redhat.java-1.54.0-win32-x64\jre\21.0.10-win32-x86_64
set PATH=%JAVA_HOME%\bin;%PATH%
echo Starting Web Backend on port 8080...
start "Web API" cmd /c "mvn spring-boot:run -pl web-api"
echo Starting Web Frontend on port 5173...
cd web-ui
start "Web UI" cmd /c "npx vite --port 5173"
echo.
echo ============================================
echo   Backend: http://localhost:8080
echo   Frontend: http://localhost:5173
echo ============================================
echo.
echo Press any key to open browser...
pause >nul
start http://localhost:5173
