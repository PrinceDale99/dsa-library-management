@echo off
rem Compiles and runs the console app. Add --fresh to start from the demo data.
cd /d "%~dp0"
if not exist out mkdir out
javac -d out src\lms\ds\*.java src\lms\model\*.java src\lms\core\*.java src\lms\app\*.java || (pause & exit /b 1)
java -cp out lms.app.Main %*
