$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$gradleFile = Join-Path $root "app\build.gradle.kts"
$content = Get-Content $gradleFile -Raw
if ($content -notmatch 'versionName\s*=\s*"(\d+\.\d+\.\d+)"') {
    throw "Could not read versionName from app/build.gradle.kts"
}
$version = $Matches[1]

$env:JAVA_HOME = "C:\Users\mskyl\openjdk\jdk-17.0.11+9"
$env:ANDROID_HOME = "C:\Users\mskyl\android_sdk"
$env:ANDROID_SDK_ROOT = "C:\Users\mskyl\android_sdk"

Push-Location $root
try {
    .\gradlew.bat testDebugUnitTest assembleDebug --no-daemon
    if ($LASTEXITCODE -ne 0) { throw "Gradle build/tests failed" }

    $releasesDir = Join-Path $root "releases"
    New-Item -ItemType Directory -Force -Path $releasesDir | Out-Null
    $targetApk = Join-Path $releasesDir "NoteIt-$version.apk"
    Copy-Item (Join-Path $root "app\build\outputs\apk\debug\app-debug.apk") $targetApk -Force

    $readmePath = Join-Path $root "README.md"
    $readme = Get-Content $readmePath -Raw
    $pattern = '\*\*\[Download NoteIt \d+\.\d+\.\d+ for Android\]\(https://github\.com/nmohith22/NoteIt/releases/download/v\d+\.\d+\.\d+/NoteIt-\d+\.\d+\.\d+\.apk\)\*\*'
    $replacement = "**[Download NoteIt $version for Android](https://github.com/nmohith22/NoteIt/releases/download/v$version/NoteIt-$version.apk)**"
    if ($readme -notmatch $pattern) { throw "Could not find download link pattern in README.md" }
    $updated = [regex]::Replace($readme, $pattern, $replacement, 1)
    Set-Content -Path $readmePath -Value $updated -NoNewline

    Write-Host "Updated $targetApk and README.md for NoteIt $version"
} finally {
    Pop-Location
}
