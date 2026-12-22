[CmdletBinding()]
param(
    [switch]$Profile,
    [switch]$UseBuildCache,
    [ValidateRange(26, 36)]
    [int]$DeviceApi = 36,
    [ValidateRange(1, 64)]
    [int]$Workers = 6
)

$ErrorActionPreference = 'Stop'
$timer = [System.Diagnostics.Stopwatch]::StartNew()

Push-Location $PSScriptRoot
try {
    # Local device checks skip release lint; normal assemble and release builds retain it.
    $gradleArguments = @(
        ':app:assembleFossPerformance',
        '-x', ':app:lintVitalFossPerformance',
        "--max-workers=$Workers",
        "-Piride.performanceMinSdk=$DeviceApi",
        '--console=plain'
    )
    # Keep incremental outputs in place without archiving the app after every local edit.
    # Use the build cache when restoring outputs after a clean or switching branches.
    if ($UseBuildCache) {
        $gradleArguments += '--build-cache'
        $gradleArguments += '-Piride.cacheAppCompilation=true'
    }
    else {
        $gradleArguments += '--no-build-cache'
    }
    if ($Profile) {
        $gradleArguments += '--profile'
    }

    & .\gradlew.bat @gradleArguments
    if ($LASTEXITCODE -ne 0) {
        throw "Performance build failed (exit code $LASTEXITCODE)."
    }

    $metadataPath = Join-Path $PSScriptRoot 'app/build/outputs/apk/foss/performance/output-metadata.json'
    $metadata = Get-Content -LiteralPath $metadataPath -Raw | ConvertFrom-Json
    foreach ($element in $metadata.elements) {
        $apkPath = Join-Path (Split-Path $metadataPath) $element.outputFile
        $apk = Get-Item -LiteralPath $apkPath
        Write-Host ('APK: {0} ({1:N1} MB)' -f $apk.FullName, ($apk.Length / 1MB))
    }
    Write-Host ('Tempo totale: {0:N1} s' -f $timer.Elapsed.TotalSeconds)
}
finally {
    Pop-Location
}
