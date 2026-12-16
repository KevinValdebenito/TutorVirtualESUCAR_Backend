<#
.SYNOPSIS
    Inicia ambos microservicios de Tutor Virtual ESUCAR (usuarios-service en 8081 y academico-service en 8082).
.DESCRIPTION
    Detecta automáticamente un JDK >= 17, genera una clave JWT_SECRET aleatoria en memoria si no está definida
    (sin guardar secretos en el repositorio) y levanta cada microservicio en una ventana independiente.
#>

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $MyInvocation.MyCommand.Path

function Find-ModernJdk {
    $candidates = @()
    if ($env:JAVA_HOME) { $candidates += $env:JAVA_HOME }
    $candidates += (Get-ChildItem "C:\Program Files\Eclipse Adoptium\jdk-*" -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | ForEach-Object { $_.FullName })
    $candidates += (Get-ChildItem "C:\Program Files\Java\jdk-*" -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending | ForEach-Object { $_.FullName })
    $candidates += "C:\Program Files\Android\Android Studio\jbr"

    foreach ($dir in $candidates) {
        $javaExe = Join-Path $dir "bin\java.exe"
        if (Test-Path $javaExe) {
            # java -version escribe en stderr; en PowerShell 5.1 con ErrorActionPreference=Stop lanzaria NativeCommandError
            $prevEap = $ErrorActionPreference
            $ErrorActionPreference = "Continue"
            try {
                $verOutput = (& $javaExe -version 2>&1 | ForEach-Object { $_.ToString() }) -join "`n"
            } finally {
                $ErrorActionPreference = $prevEap
            }
            if ($verOutput -match '"(\d+)\.') {
                $major = [int]$matches[1]
                if ($major -ge 17) {
                    return $dir
                }
            }
        }
    }
    throw "No se encontró un JDK 17 o superior. Instala JDK 17+ o configura JAVA_HOME."
}

function New-RandomJwtSecret {
    $bytes = New-Object byte[] 48
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)
    $rng.Dispose()
    return [Convert]::ToBase64String($bytes)
}

function Start-MicroserviceWindow {
    param(
        [Parameter(Mandatory = $true)][string]$Nombre,
        [Parameter(Mandatory = $true)][string]$Directorio,
        [Parameter(Mandatory = $true)][string]$JdkPath,
        [Parameter(Mandatory = $true)][string]$Secret
    )
    $escapedJdk = $JdkPath.Replace("'", "''")
    $escapedDir = $Directorio.Replace("'", "''")
    $escapedSecret = $Secret.Replace("'", "''")
    $escapedTitle = $Nombre.Replace("'", "''")

    $script = @"
`$Host.UI.RawUI.WindowTitle = '$escapedTitle'
`$env:JAVA_HOME = '$escapedJdk'
`$env:PATH = "`$env:JAVA_HOME\bin;`$env:PATH"
`$env:JWT_SECRET = '$escapedSecret'
Set-Location -LiteralPath '$escapedDir'
.\mvnw.cmd spring-boot:run
"@
    $encoded = [Convert]::ToBase64String([System.Text.Encoding]::Unicode.GetBytes($script))
    Start-Process powershell -ArgumentList @("-NoExit", "-ExecutionPolicy", "Bypass", "-EncodedCommand", $encoded)
}

$jdk = Find-ModernJdk
Write-Host "Usando JDK: $jdk" -ForegroundColor Green

$jwtSecret = if ([string]::IsNullOrWhiteSpace($env:JWT_SECRET)) {
    Write-Host "Generando JWT_SECRET aleatorio efímero en memoria para ambos microservicios..." -ForegroundColor Yellow
    New-RandomJwtSecret
} else {
    $env:JWT_SECRET
}

$usuariosDir = Join-Path $root "usuarios-service"
$academicoDir = Join-Path $root "academico-service"

Write-Host "Iniciando usuarios-service en http://localhost:8081 ..." -ForegroundColor Cyan
Start-MicroserviceWindow -Nombre "usuarios-service (8081)" -Directorio $usuariosDir -JdkPath $jdk -Secret $jwtSecret

Write-Host "Iniciando academico-service en http://localhost:8082 ..." -ForegroundColor Cyan
Start-MicroserviceWindow -Nombre "academico-service (8082)" -Directorio $academicoDir -JdkPath $jdk -Secret $jwtSecret

# Configura adb reverse automaticamente si hay un emulador o dispositivo USB conectado
# (permite usar 127.0.0.1 sin problemas en Android 17 API 37 ni bloqueos de firewall/red local)
$adbCandidates = @(
    (Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"),
    "adb"
)
$adbExe = $adbCandidates | Where-Object {
    if ($_ -eq "adb") { $null -ne (Get-Command adb -ErrorAction SilentlyContinue) } else { Test-Path $_ }
} | Select-Object -First 1

if ($adbExe) {
    $prevEap = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    try {
        $devices = (& $adbExe devices 2>$null) | Where-Object { $_ -match "\tdevice$" }
        if ($devices) {
            & $adbExe reverse tcp:8081 tcp:8081 2>$null | Out-Null
            & $adbExe reverse tcp:8082 tcp:8082 2>$null | Out-Null
            Write-Host "Túnel ADB configurado automáticamente (127.0.0.1:8081 y 127.0.0.1:8082)." -ForegroundColor Green
        }
    } finally {
        $ErrorActionPreference = $prevEap
    }
}

Write-Host ""
Write-Host "Microservicios iniciándose en ventanas separadas:" -ForegroundColor Yellow
Write-Host "  - usuarios-service : http://localhost:8081/api/health  (H2 solo local: http://localhost:8081/h2-console)"
Write-Host "  - academico-service: http://localhost:8082/api/health  (H2 solo local: http://localhost:8082/h2-console)"
Write-Host "  - Emulador Android : http://10.0.2.2:8081/ (o http://127.0.0.1:8081/ con túnel ADB activo)"
