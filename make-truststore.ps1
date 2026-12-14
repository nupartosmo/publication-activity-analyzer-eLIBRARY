param(
    [string]$HostName = 'www.elibrary.ru'
)

$ErrorActionPreference = 'Stop'

$trustStore = Join-Path $PSScriptRoot 'elibrary-truststore.p12'
$password = 'changeit'

$java = (Get-Command java.exe).Source
$javaHome = Split-Path (Split-Path $java)
$keytool = Join-Path $javaHome 'bin\keytool.exe'
$cacerts = Join-Path $javaHome 'lib\security\cacerts'

function Invoke-Keytool([string[]]$Arguments) {
    $ErrorActionPreference = 'Continue'
    $output = & $keytool $Arguments 2>&1
    return [pscustomobject]@{ Code = $LASTEXITCODE; Output = ($output -join ' ') }
}

function Get-ServerCertificate([string]$Name) {
    $client = New-Object Net.Sockets.TcpClient($Name, 443)
    $callback = [Net.Security.RemoteCertificateValidationCallback] { return $true }
    $ssl = New-Object Net.Security.SslStream($client.GetStream(), $false, $callback)
    try {
        $ssl.AuthenticateAsClient($Name, $null, [Security.Authentication.SslProtocols]::Tls12, $false)
        return New-Object Security.Cryptography.X509Certificates.X509Certificate2($ssl.RemoteCertificate)
    } finally {
        $ssl.Dispose()
        $client.Close()
    }
}

Write-Host "Подключение к ${HostName}..."
$certificate = Get-ServerCertificate $HostName

$chain = New-Object Security.Cryptography.X509Certificates.X509Chain
$chain.ChainPolicy.RevocationMode = 'NoCheck'
if (-not $chain.Build($certificate)) {
    $reasons = ($chain.ChainStatus | ForEach-Object { $_.StatusInformation.Trim() }) -join '; '
    throw "Windows не доверяет сертификату ${HostName}: $reasons"
}

if (Test-Path $trustStore) {
    Remove-Item $trustStore -Force
}

$result = Invoke-Keytool @('-importkeystore', '-noprompt',
    '-srckeystore', $cacerts, '-srcstorepass', $password,
    '-destkeystore', $trustStore, '-deststoretype', 'PKCS12', '-deststorepass', $password)
if ($result.Code -ne 0) {
    throw "Не удалось скопировать сертификаты JDK: $($result.Output)"
}

$tempFile = Join-Path $env:TEMP 'elibrary-chain.cer'
$number = 0
foreach ($element in $chain.ChainElements) {
    $number++
    [IO.File]::WriteAllBytes($tempFile, $element.Certificate.RawData)
    $result = Invoke-Keytool @('-importcert', '-noprompt', '-alias', "elibrary-chain-$number",
        '-file', $tempFile, '-keystore', $trustStore, '-storetype', 'PKCS12', '-storepass', $password)
    if ($result.Code -eq 0) {
        Write-Host "Добавлен сертификат: $($element.Certificate.Subject)"
    } else {
        Write-Host "Пропущен сертификат: $($element.Certificate.Subject)"
    }
}
Remove-Item $tempFile -Force

Write-Host "Хранилище создано: $trustStore"
Write-Host "Теперь запустите .\run.bat"
