$ErrorActionPreference = 'Stop'

$projectRoot = $PSScriptRoot
$javaBin = Split-Path (Get-Command jpackage -ErrorAction Stop).Source
$javac = Join-Path $javaBin 'javac.exe'
$jar = Join-Path $javaBin 'jar.exe'
$jpackage = Join-Path $javaBin 'jpackage.exe'
$buildRoot = Join-Path $projectRoot 'build'
$classesDir = Join-Path $buildRoot 'classes'
$distDir = Join-Path $projectRoot 'dist'
$appJar = Join-Path $buildRoot 'Klar.jar'
$installer = Join-Path $distDir 'Klar-1.0.0.exe'
$localWixBin = Join-Path $buildRoot 'wix'

if (-not (Test-Path $javac) -or -not (Test-Path $jar) -or -not (Test-Path $jpackage)) {
    throw 'Ein vollständiges JDK mit javac, jar und jpackage wird benötigt.'
}
if ((Test-Path (Join-Path $localWixBin 'candle.exe')) -and (Test-Path (Join-Path $localWixBin 'light.exe'))) {
    $env:PATH = "$localWixBin;$env:PATH"
}

New-Item -ItemType Directory -Force -Path $classesDir, $distDir | Out-Null
$sources = Get-ChildItem (Join-Path $projectRoot 'src/main/java/de/todoapp') -Filter '*.java' -File | ForEach-Object { $_.FullName }
if ($sources.Count -eq 0) { throw 'Keine Java-Quelldateien gefunden.' }

& $javac --release 17 -encoding UTF-8 -d $classesDir $sources
if ($LASTEXITCODE -ne 0) { throw 'Java-Kompilierung fehlgeschlagen.' }

& $jar --create --file $appJar --main-class de.todoapp.TodoApp -C $classesDir .
if ($LASTEXITCODE -ne 0) { throw 'Erstellung der App-Datei fehlgeschlagen.' }

if (Test-Path $installer) { Remove-Item -LiteralPath $installer -Force }
& $jpackage `
    --type exe `
    --name Klar `
    --app-version 1.0.0 `
    --vendor Klar `
    --input $buildRoot `
    --main-jar Klar.jar `
    --main-class de.todoapp.TodoApp `
    --dest $distDir `
    --win-per-user-install `
    --win-menu `
    --win-menu-group Klar `
    --win-shortcut
if ($LASTEXITCODE -ne 0) { throw 'Installer-Erstellung fehlgeschlagen. Prüfe, ob WiX Toolset 3.x installiert ist.' }

Write-Host "Installer erstellt: $installer"
