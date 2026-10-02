Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$dst = 'C:\Users\Luis\Zomboid\mods\FadedDepths'
New-Item -ItemType Directory -Force -Path $dst | Out-Null
& robocopy $root $dst /E /R:2 /W:1 /XF DESIGN.md README.md CHANGELOG.md AGENTS.md RELEASE_NOTES.md .gitignore /XD .git docs java-src tools tests dist runtime .gradle .vscode .idea
if ($LASTEXITCODE -ge 8) { throw "robocopy failed: $LASTEXITCODE" }
$sourceJars = @(Get-ChildItem -LiteralPath (Join-Path $root '42\java') -Filter 'FadedDepths-*.jar' | Select-Object -ExpandProperty Name)
if ($sourceJars.Count -ne 1) { throw 'Expected exactly one source FadedDepths plugin JAR' }
$oldJars = @(Get-ChildItem -LiteralPath (Join-Path $dst '42\java') -Filter 'FadedDepths-*.jar' | Where-Object Name -NotIn $sourceJars)
foreach ($oldJar in $oldJars) {
    $resolvedJar = [System.IO.Path]::GetFullPath($oldJar.FullName)
    $allowedJarRoot = [System.IO.Path]::GetFullPath((Join-Path $dst '42\java')) + [System.IO.Path]::DirectorySeparatorChar
    if (-not $resolvedJar.StartsWith($allowedJarRoot, [System.StringComparison]::OrdinalIgnoreCase)) { throw 'Unsafe stale plugin path' }
    Remove-Item -LiteralPath $resolvedJar
}
Write-Host "Synced to $dst"
