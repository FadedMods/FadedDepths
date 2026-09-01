Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot

Push-Location (Join-Path $root 'java-src')
try {
    & .\gradlew.bat build installPlugin --quiet
    if ($LASTEXITCODE -ne 0) { throw "gradle build failed: $LASTEXITCODE" }
} finally {
    Pop-Location
}

$lua = Get-ChildItem (Join-Path $root '42\media\lua') -Recurse -Filter '*.lua'
$luac = Get-Command luac -ErrorAction SilentlyContinue
if ($luac) {
    foreach ($file in $lua) {
        & luac -p $file.FullName
        if ($LASTEXITCODE -ne 0) { throw "luac failed: $($file.FullName)" }
    }
} else {
    Write-Host "luac not on PATH; skipped Lua parse"
}

Get-ChildItem (Join-Path $root '42\media\lua\shared\Translate\EN') -Filter '*.json' | ForEach-Object {
    $null = Get-Content -Raw $_.FullName | ConvertFrom-Json -ErrorAction Stop
}

$jar = Join-Path $root '42\java\FadedDepths-1.0.0.jar'
if (-not (Test-Path -LiteralPath $jar)) {
    throw "plugin JAR missing: $jar"
}

Write-Host "Faded Depths validate OK"
