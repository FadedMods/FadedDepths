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
$luaRunner = Get-Command lua -ErrorAction SilentlyContinue
if ($luaRunner) {
    & lua (Join-Path $root 'tests\lua-client-smoke.lua')
    if ($LASTEXITCODE -ne 0) { throw 'Lua client smoke failed' }
}

Get-ChildItem (Join-Path $root '42\media\lua\shared\Translate\EN') -Filter '*.json' | ForEach-Object {
    $null = Get-Content -Raw $_.FullName | ConvertFrom-Json -ErrorAction Stop
}

$info = Get-Content -LiteralPath (Join-Path $root '42\mod.info')
$version = ($info | Where-Object { $_ -match '^modversion=' }) -replace '^modversion=', ''
$jar = Join-Path $root "42\java\FadedDepths-$version.jar"
if (-not (Test-Path -LiteralPath $jar)) {
    throw "plugin JAR missing: $jar"
}

Write-Host "Faded Depths validate OK"
