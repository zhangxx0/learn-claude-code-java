@echo off
set JAVA_HOME=C:\Users\zhangxinxin4\.vscode\extensions\redhat.java-1.54.0-win32-x64\jre\21.0.10-win32-x86_64
set PATH=%JAVA_HOME%\bin;%PATH%
echo Compiling project...
mvn clean install -DskipTests
echo.
echo Build complete!
pause
