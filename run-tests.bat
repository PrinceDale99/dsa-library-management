@echo off
rem Compiles the app and the tests, then runs every test.
cd /d "%~dp0"
if not exist out mkdir out
javac -d out src\lms\ds\*.java src\lms\model\*.java src\lms\core\*.java src\lms\app\*.java test\*.java || (pause & exit /b 1)
java -cp out LibraryTests
