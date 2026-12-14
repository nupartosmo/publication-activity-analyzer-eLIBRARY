@echo off
if exist out rmdir /s /q out
mkdir out
dir /s /b src\main\java\*.java > sources.txt
javac -encoding UTF-8 -cp "lib/*" -d out @sources.txt
if errorlevel 1 exit /b 1
if not exist manifest.txt (
  echo Main-Class: ru.course.elibrary.Main>manifest.txt
  echo Class-Path: lib/log4j-api-2.23.1.jar lib/log4j-core-2.23.1.jar>>manifest.txt
)
jar cfm elibrary-analyzer.jar manifest.txt -C out . -C src/main/resources .
if not exist javadoc mkdir javadoc
javadoc -quiet -d javadoc -encoding UTF-8 -charset UTF-8 -classpath "lib/*" -sourcepath src/main/java src/main/java/ru/course/elibrary/Main.java
del sources.txt
echo Build completed: elibrary-analyzer.jar
