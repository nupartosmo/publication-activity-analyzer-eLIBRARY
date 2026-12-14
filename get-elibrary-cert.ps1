param(
    [string]$CertificateFile = (Join-Path $PSScriptRoot 'proxy-root-ca.cer')
)

$ErrorActionPreference = 'Stop'

$trustStore = Join-Path $PSScriptRoot 'elibrary-truststore.p12'
$keytool = Join-Path $env:JAVA_HOME 'bin\keytool.exe'

if (-not (Test-Path $keytool)) {
    $keytool = (Get-Command keytool.exe -ErrorAction Stop).Source
}

if (-not (Test-Path $CertificateFile)) {
    throw "Файл сертификата не найден: $CertificateFile`nЭкспортируйте корневой сертификат из модификатора трафика и передайте его первым параметром."
}

if (Test-Path $trustStore) {
    & $keytool -delete -alias traffic-modifier-root -keystore $trustStore `
        -storetype PKCS12 -storepass changeit 2>$null
}

& $keytool -importcert -noprompt -alias traffic-modifier-root -file $CertificateFile `
    -keystore $trustStore -storetype PKCS12 -storepass changeit

Write-Host "Сертификат сохранён в $trustStore"
Write-Host "Для запуска используйте команду из README.md"
