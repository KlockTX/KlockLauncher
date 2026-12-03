<#
.SYNOPSIS
    Builds the KlockLauncher Windows installer with Inno Setup.

.DESCRIPTION
    Locates the portable exe produced by Gradle, sets the version/exe environment
    variables expected by klocklauncher.iss, and invokes ISCC.

.PARAMETER Version
    Launcher version, for example 0.1.SNAPSHOT.

.PARAMETER Iscc
    Optional path to ISCC.exe. Defaults to the command on PATH.
#>
[CmdletBinding()]
param(
    [string]$Version = '0.1.SNAPSHOT',
    [string]$Iscc
)

$ErrorActionPreference = 'Stop'
$repo = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..'))
$exe = Join-Path $repo "HMCL\build\libs\KlockLauncher-$Version.exe"
$iss = Join-Path $PSScriptRoot 'klocklauncher.iss'

if (-not (Test-Path $exe)) {
    throw "Portable executable not found: $exe. Run .\gradlew.bat makeExecutables first."
}
if (-not $Iscc -and $env:KLOCK_ISCC) {
    $Iscc = $env:KLOCK_ISCC
}
if (-not $Iscc) {
    $command = Get-Command iscc -ErrorAction SilentlyContinue
    if ($command) { $Iscc = $command.Source }
}
if (-not $Iscc -or -not (Test-Path $Iscc)) {
    throw "ISCC.exe not found. Install Inno Setup 6 or pass -Iscc 'C:\Program Files (x86)\Inno Setup 6\ISCC.exe'."
}

$env:KLOCK_VERSION = $Version
$env:KLOCK_EXE = $exe
& $Iscc /Qp $iss
if ($LASTEXITCODE -ne 0) {
    throw "ISCC failed with exit code $LASTEXITCODE"
}

$setup = Join-Path $repo "HMCL\build\installer\KlockLauncher-$Version-setup.exe"
if (Test-Path $setup) {
    foreach ($algorithm in @('SHA1', 'SHA256', 'SHA512')) {
        $hash = (Get-FileHash -Path $setup -Algorithm $algorithm).Hash.ToLowerInvariant()
        Set-Content -Path "$setup.$($algorithm.ToLowerInvariant())" -Value $hash -NoNewline -Encoding ascii
        Add-Content -Path "$setup.$($algorithm.ToLowerInvariant())" -Value ''
    }
}
Write-Output "Installer written to $(Join-Path $repo 'HMCL\build\installer')"
