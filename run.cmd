@echo off
setlocal
pushd "%~dp0"

call mvnw.cmd -pl calculator-core install
if errorlevel 1 exit /b %errorlevel%

pushd calculator-ui
call ..\mvnw.cmd javafx:run
set "exitCode=%errorlevel%"
popd
popd
exit /b %exitCode%
