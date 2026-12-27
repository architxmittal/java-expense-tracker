@echo off
cd /d "%~dp0"
javac -J-XX:-UsePerfData --release 17 -d build ExpenseTracker.java Ui.java
if errorlevel 1 goto failed
jar --create --file ExpenseTracker.jar --main-class ExpenseTracker -C build .
if errorlevel 1 goto failed
echo Built ExpenseTracker.jar
exit /b 0
:failed
pause
exit /b 1

