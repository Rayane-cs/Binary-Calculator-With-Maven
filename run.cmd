@echo off
setlocal
pushd "%~dp0"

call mvnw.cmd --batch-mode --no-transfer-progress -pl calculator-core -am install
if errorlevel 1 exit /b %errorlevel%

pushd calculator-ui
call ..\mvnw.cmd --batch-mode --no-transfer-progress javafx:run
set "exitCode=%errorlevel%"
popd
popd
exit /b %exitCode%
