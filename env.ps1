# Kathirmunai (கதிர்முனை) - Session-only portable environment setup (Windows PowerShell)
# Usage: . .\env.ps1
# Does NOT modify system PATH, registry, or user-level folders.

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path

# Ensure local directories exist
$LocalDirs = @(
    "$ProjectRoot\.tools",
    "$ProjectRoot\.cache",
    "$ProjectRoot\.cache\gradle",
    "$ProjectRoot\.cache\android",
    "$ProjectRoot\.cache\home",
    "$ProjectRoot\.cache\temp",
    "$ProjectRoot\.cache\pip",
    "$ProjectRoot\.cache\npm",
    "$ProjectRoot\.cache\xdg\cache",
    "$ProjectRoot\.cache\xdg\data",
    "$ProjectRoot\.cache\xdg\config",
    "$ProjectRoot\models"
)
foreach ($d in $LocalDirs) {
    if (-not (Test-Path $d)) {
        New-Item -ItemType Directory -Path $d -Force | Out-Null
    }
}

# Portable toolchain paths (current session only)
$env:KATHIRMUNAI_ROOT     = $ProjectRoot
$env:JAVA_HOME            = "$ProjectRoot\.tools\jdk-17"
$env:ANDROID_HOME         = "$ProjectRoot\.tools\android-sdk"
$env:ANDROID_SDK_ROOT     = "$ProjectRoot\.tools\android-sdk"
$env:GRADLE_HOME          = "$ProjectRoot\.tools\gradle-8.13"

# Pin ALL caches and user-level tool state inside the project folder
$env:GRADLE_USER_HOME     = "$ProjectRoot\.cache\gradle"
$env:ANDROID_USER_HOME    = "$ProjectRoot\.cache\android"
$env:ANDROID_EMULATOR_HOME = "$ProjectRoot\.cache\android\emulator"
$env:ANDROID_AVD_HOME     = "$ProjectRoot\.cache\android\avd"
$env:PIP_CACHE_DIR        = "$ProjectRoot\.cache\pip"
$env:NPM_CONFIG_CACHE     = "$ProjectRoot\.cache\npm"
$env:XDG_CACHE_HOME       = "$ProjectRoot\.cache\xdg\cache"
$env:XDG_DATA_HOME        = "$ProjectRoot\.cache\xdg\data"
$env:XDG_CONFIG_HOME      = "$ProjectRoot\.cache\xdg\config"
$env:TEMP                 = "$ProjectRoot\.cache\temp"
$env:TMP                  = "$ProjectRoot\.cache\temp"
$env:JAVA_TOOL_OPTIONS    = "-Duser.home=$ProjectRoot\.cache\home -Djava.io.tmpdir=$ProjectRoot\.cache\temp"

# Prepend portable binaries to current session PATH only (avoid duplicate entries)
$PortableBins = @(
    "$env:JAVA_HOME\bin",
    "$env:ANDROID_HOME\cmdline-tools\latest\bin",
    "$env:ANDROID_HOME\platform-tools",
    "$env:GRADLE_HOME\bin"
)
$ExistingPathParts = $env:PATH -split ';' | Where-Object { $_ -and ($PortableBins -notcontains $_) }
$env:PATH = (($PortableBins + $ExistingPathParts) -join ';')

# Disable telemetry/analytics for tools where supported
$env:DOTNET_CLI_TELEMETRY_OPTOUT = "1"
$env:DO_NOT_TRACK = "1"

Write-Host "[Kathirmunai] Portable session environment loaded." -ForegroundColor Cyan
Write-Host "  Project Root     : $env:KATHIRMUNAI_ROOT"
Write-Host "  JAVA_HOME        : $env:JAVA_HOME"
Write-Host "  ANDROID_HOME     : $env:ANDROID_HOME"
Write-Host "  GRADLE_USER_HOME : $env:GRADLE_USER_HOME"
Write-Host "  ANDROID_USER_HOME: $env:ANDROID_USER_HOME"
