param(
    [string]$VersionName = "2.2.0",
    [int]$VersionCode = 12
)

$ErrorActionPreference = "Stop"
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"

Push-Location $PSScriptRoot
try {
    if (Test-Path "$PSScriptRoot\node_modules") {
        npx cap sync android
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    }

    $useRelease = Test-Path "$PSScriptRoot\android\keystore.properties"
    $task = if ($useRelease) { "assembleRelease" } else { "assembleDebug" }
    $apkSource = if ($useRelease) {
        "$PSScriptRoot\android\app\build\outputs\apk\release\app-release.apk"
    } else {
        "$PSScriptRoot\android\app\build\outputs\apk\debug\app-debug.apk"
    }

    Set-Location "$PSScriptRoot\android"
    $prevPref = $ErrorActionPreference
    $ErrorActionPreference = "Continue"
    .\gradlew.bat $task "-PVERSION_NAME=$VersionName" "-PVERSION_CODE=$VersionCode" --no-daemon --stacktrace 2>&1 |
        Tee-Object -FilePath "$PSScriptRoot\build.log" |
        Select-Object -Last 40
    $gradleExit = $LASTEXITCODE
    $ErrorActionPreference = $prevPref
    if ($gradleExit -ne 0) { exit $gradleExit }

    Copy-Item -Path $apkSource -Destination "$PSScriptRoot\StepTracker.apk" -Force
    Write-Output "Built $task -> $PSScriptRoot\StepTracker.apk (v$VersionName, code $VersionCode)"
} finally {
    Pop-Location
}
