<#
.SYNOPSIS
    Builds and self-tests all MCphone Modern UI multi-version targets (or a filtered subset),
    and collects release jars into dist/.
.EXAMPLE
    .\build-all.ps1
    .\build-all.ps1 -Targets @('26.3-neoforge', '1.20.1-forge') -PublishMavenLocal
#>
param(
    [string[]]$Targets = @(),
    [switch]$PublishMavenLocal,
    [switch]$Offline
)

$ErrorActionPreference = 'Stop'
$repoRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$manifest = Get-Content (Join-Path $repoRoot 'targets.json') -Raw -Encoding UTF8 | ConvertFrom-Json

function Find-JdkHome([int]$Major) {
    $envVar = [Environment]::GetEnvironmentVariable("JAVA_HOME_$Major")
    if ($envVar -and (Test-Path (Join-Path $envVar 'bin\javac.exe'))) { return $envVar }

    $candidates = @()
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME 'bin\javac.exe'))) {
        $candidates += $env:JAVA_HOME
    }
    foreach ($root in @('C:\Program Files\Zulu', 'C:\Program Files\Eclipse Adoptium', 'C:\Program Files\Java', (Join-Path $env:USERPROFILE '.gradle\jdks'))) {
        if (Test-Path $root) {
            Get-ChildItem -Path $root -Filter 'javac.exe' -Recurse -Depth 3 -ErrorAction SilentlyContinue | ForEach-Object {
                $candidates += (Split-Path -Parent (Split-Path -Parent $_.FullName))
            }
        }
    }
    foreach ($jdkCandidate in ($candidates | Select-Object -Unique)) {
        $releaseFile = Join-Path $jdkCandidate 'release'
        if (Test-Path $releaseFile) {
            $relText = Get-Content $releaseFile -Raw
            if ($relText -match "JAVA_VERSION=`"$Major(\.|`")") {
                return $jdkCandidate
            }
        }
    }
    throw "JDK $Major not found. Set JAVA_HOME_$Major or install JDK $Major."
}

$distDir = Join-Path $repoRoot 'dist'
New-Item -ItemType Directory -Force -Path $distDir | Out-Null

$selected = $manifest.targets
if ($Targets.Count -gt 0) {
    $selected = $selected | Where-Object { $Targets -contains $_.id }
    if ($selected.Count -eq 0) { throw "No matching targets for: $($Targets -join ', ')" }
}

$jdkCache = @{}
$results = @()

foreach ($t in $selected) {
    # Gradle JVM requirement: 26.x -> JDK 25; 1.21.x & 1.20.1-fabric -> JDK 21; 1.20.1-forge (Gradle 8.8) -> JDK 17
    $gradleJava = if ($t.java -ge 25) { 25 } elseif ($t.id -eq '1.20.1-forge') { 17 } else { 21 }
    if (-not $jdkCache.ContainsKey($gradleJava)) {
        $jdkCache[$gradleJava] = Find-JdkHome $gradleJava
    }
    $jdkHome = $jdkCache[$gradleJava]
    $projDir = Join-Path $repoRoot "platforms\$($t.id)"

    Write-Host "`n==========================================" -ForegroundColor Cyan
    Write-Host "Building $($t.id) (Gradle JDK $gradleJava -> target Java $($t.java))" -ForegroundColor Cyan
    Write-Host "==========================================" -ForegroundColor Cyan

    $gradleArgs = @('check', 'build', '--no-daemon')
    if ($PublishMavenLocal) { $gradleArgs += 'publishToMavenLocal' }
    if ($Offline) { $gradleArgs += '--offline' }

    $prevJavaHome = $env:JAVA_HOME
    $prevPath = $env:Path
    try {
        $env:JAVA_HOME = $jdkHome
        $env:Path = "$jdkHome\bin;$prevPath"
        Push-Location $projDir
        & .\gradlew.bat @gradleArgs
        if ($LASTEXITCODE -ne 0) { throw "Gradle failed for $($t.id) (exit $LASTEXITCODE)" }
    } finally {
        Pop-Location
        $env:JAVA_HOME = $prevJavaHome
        $env:Path = $prevPath
    }

    $jar = Get-ChildItem (Join-Path $projDir 'build\libs') -Filter "mcphone-modern-ui-$($t.minecraft)-$($t.loader)-*.jar" |
            Where-Object { $_.Name -notmatch '-(sources|dev|slim)\.jar$' } |
            Sort-Object LastWriteTime -Descending |
            Select-Object -First 1
    if (-not $jar) { throw "Built jar not found for $($t.id)" }

    Copy-Item -Force $jar.FullName (Join-Path $distDir $jar.Name)
    $results += [PSCustomObject]@{
        Target = $t.id
        Java   = $t.java
        Jar    = $jar.Name
        SizeKB = [Math]::Round($jar.Length / 1024, 1)
    }
}

Write-Host "`n=== All $($results.Count) target(s) built and verified ===" -ForegroundColor Green
$results | Format-Table -AutoSize
