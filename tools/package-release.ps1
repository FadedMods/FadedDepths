param(
    [string]$OutputPath
)
Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
if ([string]::IsNullOrWhiteSpace($OutputPath)) {
    $OutputPath = Join-Path $root 'dist\FadedDepths-v1.0.0.zip'
}
$OutputPath = [System.IO.Path]::GetFullPath($OutputPath)
$outDir = Split-Path -Parent $OutputPath
New-Item -ItemType Directory -Force -Path $outDir | Out-Null
if (Test-Path -LiteralPath $OutputPath) {
    throw "Refusing to overwrite $OutputPath"
}

$stage = Join-Path $root 'dist\stage-FadedDepths'
if (Test-Path $stage) { Remove-Item -Recurse -Force $stage }
New-Item -ItemType Directory -Force -Path (Join-Path $stage 'FadedDepths') | Out-Null
Copy-Item (Join-Path $root 'mod.info') (Join-Path $stage 'FadedDepths\mod.info')
Copy-Item (Join-Path $root 'workshop.txt') (Join-Path $stage 'FadedDepths\workshop.txt')
Copy-Item (Join-Path $root '42') (Join-Path $stage 'FadedDepths\42') -Recurse
Copy-Item (Join-Path $root 'common') (Join-Path $stage 'FadedDepths\common') -Recurse
foreach ($name in @('poster.png','preview.png','icon.png')) {
    $src = Join-Path $root $name
    if (Test-Path $src) {
        Copy-Item $src (Join-Path $stage "FadedDepths\$name")
        Copy-Item $src (Join-Path $stage "FadedDepths\42\$name")
    }
}

Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$partial = "$OutputPath.partial"
if (Test-Path $partial) { Remove-Item -Force $partial }
$fileStream = [System.IO.File]::Open($partial, [System.IO.FileMode]::CreateNew, [System.IO.FileAccess]::ReadWrite, [System.IO.FileShare]::None)
$archive = [System.IO.Compression.ZipArchive]::new($fileStream, [System.IO.Compression.ZipArchiveMode]::Create, $false)
try {
    $sourceRoot = Join-Path $stage 'FadedDepths'
    $files = Get-ChildItem -LiteralPath $sourceRoot -File -Recurse | Sort-Object FullName
    foreach ($sourceFile in $files) {
        $relative = $sourceFile.FullName.Substring($sourceRoot.Length + 1).Replace('\', '/')
        $entryName = "FadedDepths/$relative"
        $entry = $archive.CreateEntry($entryName, [System.IO.Compression.CompressionLevel]::Optimal)
        $entry.LastWriteTime = $sourceFile.LastWriteTime
        $inputStream = $sourceFile.OpenRead()
        $entryStream = $entry.Open()
        try { $inputStream.CopyTo($entryStream) }
        finally { $entryStream.Dispose(); $inputStream.Dispose() }
    }
} finally {
    $archive.Dispose()
    $fileStream.Dispose()
}
Move-Item $partial $OutputPath
Write-Host "Wrote $OutputPath"
