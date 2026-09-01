Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$dst = 'C:\Users\Luis\Zomboid\mods\FadedDepths'
New-Item -ItemType Directory -Force -Path $dst | Out-Null
& robocopy $root $dst /E /R:2 /W:1 /XF DESIGN.md README.md CHANGELOG.md AGENTS.md RELEASE_NOTES.md .gitignore /XD .git docs java-src tools tests dist runtime .gradle
if ($LASTEXITCODE -ge 8) { throw "robocopy failed: $LASTEXITCODE" }
Write-Host "Synced to $dst"
