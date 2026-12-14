$ErrorActionPreference = 'Stop'
if (Test-Path out) { Remove-Item -Recurse -Force out }
New-Item -ItemType Directory out | Out-Null
$sources = Get-ChildItem -Recurse src\main\java -Filter *.java | ForEach-Object FullName
javac -encoding UTF-8 -cp 'lib/*' -d out $sources
jar cfm elibrary-analyzer.jar manifest.txt -C out . -C src/main/resources .
javadoc -quiet -d javadoc -encoding UTF-8 -charset UTF-8 -classpath 'lib/*' -sourcepath src/main/java src/main/java/ru/course/elibrary/Main.java
Write-Host 'Build completed: elibrary-analyzer.jar'
