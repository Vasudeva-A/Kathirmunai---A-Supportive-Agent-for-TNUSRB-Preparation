# Kathirmunai (கதிர்முனை) - Disk space usage report (Windows PowerShell)
# Usage: .\scripts\report-space.ps1
# Generates a markdown summary of disk space used inside the project folder.

param(
    [switch]$Markdown
)

$ProjectRoot = Split-Path -Parent (Split-Path -Parent $MyInvocation.MyCommand.Path)

function Get-FolderSizeBytes {
    param([string]$Path)
    if (-not (Test-Path $Path)) { return 0L }
    $sum = (Get-ChildItem -Path $Path -Recurse -Force -File -ErrorAction SilentlyContinue | Measure-Object -Property Length -Sum).Sum
    if ($null -eq $sum) { return 0L }
    return [int64]$sum
}

function Format-Bytes {
    param([int64]$Bytes)
    if ($Bytes -ge 1GB) { return "{0:N2} GB" -f ($Bytes / 1GB) }
    if ($Bytes -ge 1MB) { return "{0:N2} MB" -f ($Bytes / 1MB) }
    if ($Bytes -ge 1KB) { return "{0:N2} KB" -f ($Bytes / 1KB) }
    return "$Bytes B"
}

$totalBytes = Get-FolderSizeBytes -Path $ProjectRoot
$toolsBytes = Get-FolderSizeBytes -Path (Join-Path $ProjectRoot ".tools")
$cacheBytes = Get-FolderSizeBytes -Path (Join-Path $ProjectRoot ".cache")
$modelsBytes = Get-FolderSizeBytes -Path (Join-Path $ProjectRoot "models")

# Sum all build/ directories (root build, app/build, modules/*/build)
$buildBytes = 0L
Get-ChildItem -Path $ProjectRoot -Recurse -Force -Directory -Filter "build" -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -notlike "$ProjectRoot\.tools\*" -and $_.FullName -notlike "$ProjectRoot\.cache\*" } |
    ForEach-Object {
        $buildBytes += Get-FolderSizeBytes -Path $_.FullName
    }

$gitBytes = Get-FolderSizeBytes -Path (Join-Path $ProjectRoot ".git")
$otherBytes = [Math]::Max(0L, $totalBytes - $toolsBytes - $cacheBytes - $modelsBytes - $buildBytes - $gitBytes)

$timestamp = (Get-Date).ToString("yyyy-MM-dd HH:mm:ss zzz")

if ($Markdown) {
    Write-Output "| Folder | Size |"
    Write-Output "|---|---:|"
    Write-Output "| ``.tools/`` (portable JDK, Android SDK, Gradle) | $(Format-Bytes $toolsBytes) |"
    Write-Output "| ``.cache/`` (Gradle, Android, tool caches) | $(Format-Bytes $cacheBytes) |"
    Write-Output "| ``models/`` (offline AI models) | $(Format-Bytes $modelsBytes) |"
    Write-Output "| ``build/`` (all project build outputs) | $(Format-Bytes $buildBytes) |"
    Write-Output "| ``.git/`` (repository metadata) | $(Format-Bytes $gitBytes) |"
    Write-Output "| Source, scripts & docs | $(Format-Bytes $otherBytes) |"
    Write-Output "| **Total project folder** | **$(Format-Bytes $totalBytes)** |"
    Write-Output ""
    Write-Output "_Generated on $timestamp by ``scripts/report-space.ps1``._"
} else {
    Write-Host "Kathirmunai Disk Usage Report ($timestamp)" -ForegroundColor Cyan
    Write-Host ("  .tools/ : {0,12}" -f (Format-Bytes $toolsBytes))
    Write-Host ("  .cache/ : {0,12}" -f (Format-Bytes $cacheBytes))
    Write-Host ("  models/ : {0,12}" -f (Format-Bytes $modelsBytes))
    Write-Host ("  build/  : {0,12}" -f (Format-Bytes $buildBytes))
    Write-Host ("  .git/   : {0,12}" -f (Format-Bytes $gitBytes))
    Write-Host ("  Other   : {0,12}" -f (Format-Bytes $otherBytes))
    Write-Host ("  TOTAL   : {0,12}" -f (Format-Bytes $totalBytes)) -ForegroundColor Green
}
