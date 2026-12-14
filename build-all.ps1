# Runs "gradlew build" in each loader folder and stops at the first failure.
$ErrorActionPreference = 'Stop'
$gradlew = if ($IsLinux -or $IsMacOS) { './gradlew' } else { '.\gradlew.bat' }

# Gradle runs on JAVA_HOME (or java on PATH). If that is older than JDK 25, use one that Gradle has downloaded.
$jdk = 25
$java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin/java' } else { 'java' }
if (-not (Get-Command $java -ErrorAction Ignore) -or "$(& $java -version 2>&1)" -notmatch 'version "(\d+)' -or [int]$Matches[1] -lt $jdk) {
    $found = Get-ChildItem (Join-Path $HOME '.gradle/jdks') -Directory -Filter "*-$jdk-*" -ErrorAction Ignore | Select-Object -First 1
    if (-not $found) { throw "JDK $jdk or newer is needed: point JAVA_HOME to one." }
    $env:JAVA_HOME = $found.FullName
}

foreach ($loader in 'fabric', 'neoforge', 'forge') {
    Write-Host "== $loader"
    Push-Location (Join-Path $PSScriptRoot $loader)
    try {
        & $gradlew build
        if ($LASTEXITCODE -ne 0) { throw "Build failed: $loader" }
    } finally {
        Pop-Location
    }
}
