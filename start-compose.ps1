ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$dockerCommand = Get-Command docker -ErrorAction SilentlyContinue
if (-not $dockerCommand) {
    $dockerCandidates = @(
        (Join-Path $env:LOCALAPPDATA 'Programs\DockerDesktop\resources\bin\docker.exe'),
        (Join-Path $env:ProgramFiles 'Docker\Docker\resources\bin\docker.exe')
    )
    $dockerExecutable = $dockerCandidates | Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
    if (-not $dockerExecutable) { throw 'Install Docker Desktop and start it.' }
    $env:Path = (Split-Path -Parent $dockerExecutable) + ';' + $env:Path
}
if (-not (Test-Path -LiteralPath '.env')) {
    $dbPassword = 'Db1!' + [guid]::NewGuid().ToString('N')
    @(
        'POSTGRES_DB=relogo', 'POSTGRES_USER=relogo_app', "POSTGRES_PASSWORD=$dbPassword",
        'POSTGRES_PORT=55432', 'APP_PORT=8080',
        'CORS_ALLOWED_ORIGINS=http://localhost:8080'
    ) | Set-Content -LiteralPath '.env' -Encoding ascii
    Write-Host 'Created .env with unique local credentials. Do not commit this file.'
}
$envFile = Join-Path $PSScriptRoot '.env'
$lines = Get-Content -LiteralPath $envFile
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
try {
    foreach ($name in 'ADMIN_PASSWORD', 'JWT_SECRET') {
        if ($lines -match "^$name=") { continue }
        $bytes = New-Object byte[] 32
        $rng.GetBytes($bytes)
        $value = [BitConverter]::ToString($bytes).Replace('-', '')
        if ($name -eq 'ADMIN_PASSWORD') { $value = 'Rg1!' + $value }
        Add-Content -LiteralPath $envFile -Value "`n$name=$value" -Encoding ascii
    }
} finally {
    $rng.Dispose()
}

& docker info *> $null
if ($LASTEXITCODE -ne 0) { throw 'Docker engine is not ready. Start Docker Desktop and wait for Engine running.' }
& docker compose --env-file .env up -d --build --wait --wait-timeout 1200
if ($LASTEXITCODE -ne 0) { throw 'Startup failed. Run: docker compose logs --tail 100' }
Write-Host 'Ready. Open /swagger-ui.html on the configured port. First login: admin@example.org, ADMIN_PASSWORD in .env.'
