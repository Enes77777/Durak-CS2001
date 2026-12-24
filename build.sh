#!/usr/bin/env sh
# Compile, run the JUnit tests and build a runnable JAR (macOS / Linux).
set -e
cd "$(dirname "$0")"
CP_TEST="lib/junit-4.13.2.jar:lib/hamcrest-core-1.3.jar"

rm -rf out
mkdir -p out/main out/test
javac -encoding UTF-8 -d out/main $(find src/main/java -name "*.java")
javac -encoding UTF-8 -cp "out/main:$CP_TEST" -d out/test $(find src/test/java -name "*.java")

java -cp "out/main:out/test:$CP_TEST" org.junit.runner.JUnitCore \
  durak.CardAndRuleTest durak.PlayerTest durak.GameTest durak.GameFileStoreTest durak.AttackRanksThrowInRuleTest durak.TransferTest

jar --create --file Durak.jar --main-class durak.app.Main -C out/main .
echo "Done. Start the game with:  java -jar Durak.jar"
