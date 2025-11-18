@echo off
REM Temporary runner to set JAVA_HOME safely and run mvnw
set "JAVA_HOME=C:\Program Files\Java\jdk-24"
echo JAVA_HOME=%JAVA_HOME%
cd /d "%~dp0"
call mvnw.cmd -v
call mvnw.cmd -f pom.xml test -DtrimStackTrace=false
pause

