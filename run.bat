@echo off
setlocal DisableDelayedExpansion
cd /d "%~dp0" || exit /b 1
if not exist out (
    mkdir out || exit /b 1
)
(for /r src\main\java %%f in (*.java) do (
    set "source=%%f"
    setlocal EnableDelayedExpansion
    echo "!source:\=/!"
    endlocal
)) > sources.txt
javac -encoding UTF-8 --release 17 -d out @sources.txt
if errorlevel 1 exit /b 1
if "%1"=="test" goto test
java -cp out shop.Main
exit /b %errorlevel%
:test
(for /r src\test\java %%f in (*.java) do (
    set "source=%%f"
    setlocal EnableDelayedExpansion
    echo "!source:\=/!"
    endlocal
)) > test-sources.txt
javac -encoding UTF-8 --release 17 -cp out -d out @test-sources.txt
if errorlevel 1 exit /b 1
java -cp out shop.ShopTest
