<#
.SYNOPSIS
    Generates the RSA key pair used to sign KlockLauncher release artifacts.

.DESCRIPTION
    Thin wrapper around the Gradle task :HMCL:generateKlockSigningKey. The task writes
    a PKCS#8 private key and an X.509 public key as DER files and prints the SHA-256
    fingerprint that must be pinned in HMCL/build.gradle.kts. The private key stays
    outside the repository; pass its path through HMCL_SIGNATURE_KEY for release builds.

.PARAMETER OutputDirectory
    Directory that receives klocklauncher-private.der and klocklauncher-public.der.
    Defaults to the Gradle task default, ~/.klocklauncher/keys.

.PARAMETER Force
    Rotates an existing key pair. This invalidates signatures made with the old key.
#>
[CmdletBinding()]
param(
    [string]$OutputDirectory,
    [switch]$Force
)

$arguments = @(':HMCL:generateKlockSigningKey', '--console=plain')
if ($OutputDirectory) {
    $arguments += "-PklockKeyDir=$OutputDirectory"
}
if ($Force) {
    $arguments += '-PklockKeyOverwrite=true'
}

& (Join-Path $PSScriptRoot '..\..\gradlew.bat') @arguments
exit $LASTEXITCODE
