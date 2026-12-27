@echo off
cd /d "%~dp0"
java -XX:-UsePerfData -jar "ExpenseTracker.jar"
if errorlevel 1 pause
