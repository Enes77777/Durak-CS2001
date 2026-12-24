@echo off
REM Compile, run the JUnit tests and build a runnable JAR (Windows).
cd /d "%~dp0"
set CP_TEST=lib\junit-4.13.2.jar;lib\hamcrest-core-1.3.jar

if exist out rmdir /s /q out
mkdir out\main out\test

dir /s /b src\main\java\*.java > out\main-sources.txt
javac -encoding UTF-8 -d out\main @out\main-sources.txt || exit /b 1

dir /s /b src\test\java\*.java > out\test-sources.txt
javac -encoding UTF-8 -cp "out\main;%CP_TEST%" -d out\test @out\test-sources.txt || exit /b 1

java -cp "out\main;out\test;%CP_TEST%" org.junit.runner.JUnitCore durak.CardAndRuleTest durak.PlayerTest durak.GameTest durak.GameFileStoreTest durak.AttackRanksThrowInRuleTest durak.TransferTest || exit /b 1

jar --create --file Durak.jar --main-class durak.app.Main -C out\main .
echo Done. Start the game with:  java -jar Durak.jar
