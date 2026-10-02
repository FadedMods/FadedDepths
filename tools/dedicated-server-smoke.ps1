Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
& python (Join-Path $root 'tools\dedicated-smoke.py')
if ($LASTEXITCODE -ne 0) { throw 'Isolated dedicated smoke failed; see runtime\dedicated-smoke-*\result.json' }
