#!/usr/bin/env sh
set -eu
cd "$(dirname "$0")"
mkdir -p out
find src/main/java -name '*.java' > sources.txt
javac -encoding UTF-8 --release 17 -d out @sources.txt
if [ "${1:-}" = "test" ]; then
  find src/test/java -name '*.java' > test-sources.txt
  javac -encoding UTF-8 --release 17 -cp out -d out @test-sources.txt
  java -cp out shop.ShopTest
else
  java -cp out shop.Main
fi
