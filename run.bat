@echo off
if exist elibrary-truststore.p12 (
    java.exe "-Dfile.encoding=UTF-8" "-Dsun.stdout.encoding=UTF-8" "-Dsun.stderr.encoding=UTF-8" "-Djavax.net.ssl.trustStore=%CD%\elibrary-truststore.p12" "-Djavax.net.ssl.trustStorePassword=changeit" "-Djavax.net.ssl.trustStoreType=PKCS12" -jar elibrary-analyzer.jar author_ids.txt result.txt
) else (
    java.exe "-Dfile.encoding=UTF-8" "-Dsun.stdout.encoding=UTF-8" "-Dsun.stderr.encoding=UTF-8" -jar elibrary-analyzer.jar author_ids.txt result.txt
)
pause
