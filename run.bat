@echo off
setlocal
cd /d "%~dp0"
if not exist out mkdir out
(for /r src\main\java %%f in (*.java) do @echo "%%f") > sources.txt
javac -encoding UTF-8 --release 17 -d out @sources.txt
if errorlevel 1 exit /b 1
if "%1"=="test" goto test
java -cp out shop.Main
exit /b %errorlevel%
:test
(for /r src\test\java %%f in (*.java) do @echo "%%f") > test-sources.txt
javac -encoding UTF-8 --release 17 -cp out -d out @test-sources.txt
if errorlevel 1 exit /b 1
java -cp out shop.ShopTest
