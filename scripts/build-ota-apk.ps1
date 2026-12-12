param(
    [string]$OutputDir = ".\spakifix apk",
    [ValidateSet("debug", "release")]
    [string]$Variant = "debug"
)

$ErrorActionPreference = "Stop"

New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null
$AbsOutputDir = (Resolve-Path $OutputDir).Path

$Task = if ($Variant -eq "release") { "exportOtaReleaseApk" } else { "exportOtaDebugApk" }

Write-Host "Building OTA ($Variant) APK and exporting to: $AbsOutputDir"
& .\gradlew.bat $Task "-PapkOutputDir=$AbsOutputDir"
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}
