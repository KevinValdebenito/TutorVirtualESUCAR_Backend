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
            $verOutput = & $javaExe -version 2>&1 | Out-String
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
Start-Process powershell -ArgumentList @(
    "-NoExit",
    "-Command",
    "`$env:JAVA_HOME='$jdk'; `$env:PATH=`"`$env:JAVA_HOME\bin;`$env:PATH`"; `$env:JWT_SECRET='$jwtSecret'; Set-Location '$usuariosDir'; .\mvnw.cmd spring-boot:run"
)

Write-Host "Iniciando academico-service en http://localhost:8082 ..." -ForegroundColor Cyan
Start-Process powershell -ArgumentList @(
    "-NoExit",
    "-Command",
    "`$env:JAVA_HOME='$jdk'; `$env:PATH=`"`$env:JAVA_HOME\bin;`$env:PATH`"; `$env:JWT_SECRET='$jwtSecret'; Set-Location '$academicoDir'; .\mvnw.cmd spring-boot:run"
)

Write-Host ""
Write-Host "Microservicios iniciándose en ventanas separadas:" -ForegroundColor Yellow
Write-Host "  - usuarios-service : http://localhost:8081/api/health  (H2 solo local: http://localhost:8081/h2-console)"
Write-Host "  - academico-service: http://localhost:8082/api/health  (H2 solo local: http://localhost:8082/h2-console)"
Write-Host "  - Emulador Android : http://10.0.2.2:8081/ y http://10.0.2.2:8082/"
