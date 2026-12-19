#!/bin/sh
cd "$(dirname "$0")"
mkdir -p out
find src -name "*.java" > sources.txt
javac -encoding UTF-8 -cp "lib/*" -d out @sources.txt || exit 1
java -cp "out:lib/*" Main
