Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'
$pz = 'E:\SteamLibrary\steamapps\common\ProjectZomboid'
$bat = Join-Path $pz 'StartServer64.bat'
if (-not (Test-Path $bat)) {
    $bat = Join-Path $pz 'ProjectZomboidServer.bat'
}
if (-not (Test-Path $bat)) {
    Write-Host "Dedicated server launcher not found; recorded as skip"
    exit 0
}
Write-Host "Smoke requires FadedDepths and FadedJavaLoaderBridge in the server Mods= list."
Write-Host "Start $bat, wait for '*** SERVER STARTED ****', join, enter the configured Louisville entrance, restart, reconnect."
Write-Host "Reject NATIVE_IN_PLACE on an explored cell. Confirm faded_depths.bin is stable across restart."
exit 0
