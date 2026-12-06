# Build ChaosCapture.msix from the PyInstaller EXE.
#
#   powershell -ExecutionPolicy Bypass -File packaging\build_msix.ps1
#
# Steps: build the EXE (build_exe.ps1) -> generate assets -> stage the
# package folder -> makeappx pack. With -TestSign it also creates a
# throwaway self-signed cert, signs the MSIX, and tells you how to install
# it locally. For the Store build Ren supplies the real Partner Center
# identity and skips signing (Microsoft signs on submission).
#
# Requires the Windows SDK (makeappx.exe / signtool.exe); the script finds
# the newest installed SDK on its own.

param(
    [string]$Version  = "1.5.0.0",
    [string]$Publisher = "CN=ChaosCaptureDev",
    [string]$PublisherDisplay = "Silicon Scaffolding (dev)",
    [switch]$TestSign,
    [switch]$SkipExeBuild
)

$ErrorActionPreference = "Stop"
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root

# --- 1. EXE -----------------------------------------------------------------
if (-not $SkipExeBuild) {
    & powershell -ExecutionPolicy Bypass -File "$root\build_exe.ps1"
}
$exe = "$root\dist\ChaosCapture.exe"
if (-not (Test-Path $exe)) { throw "dist\ChaosCapture.exe missing" }

# --- 2. SDK tools -----------------------------------------------------------
$sdkBin = Get-ChildItem "C:\Program Files (x86)\Windows Kits\10\bin" -Directory |
    Where-Object { $_.Name -match '^10\.0\.' } | Sort-Object Name -Descending |
    Select-Object -First 1
$makeappx = Join-Path $sdkBin.FullName "x64\makeappx.exe"
$signtool = Join-Path $sdkBin.FullName "x64\signtool.exe"
if (-not (Test-Path $makeappx)) { throw "makeappx.exe not found under $($sdkBin.FullName)" }

# --- 3. Assets ---------------------------------------------------------------
$py = ".\build_venv\Scripts\python.exe"
if (-not (Test-Path $py)) { $py = "python" }
& $py packaging\make_assets.py

# --- 4. Stage ----------------------------------------------------------------
$stage = "$root\dist_msix_stage"
if (Test-Path $stage) { Remove-Item -Recurse -Force $stage }
New-Item -ItemType Directory -Path "$stage\ChaosCapture" | Out-Null
Copy-Item $exe "$stage\ChaosCapture\ChaosCapture.exe"
Copy-Item -Recurse "$root\art" "$stage\ChaosCapture\art"
Copy-Item "$root\dictionary.example.txt" "$stage\ChaosCapture\dictionary.example.txt"
Copy-Item -Recurse "$PSScriptRoot\Assets" "$stage\Assets"

# manifest with tokens filled
$manifest = Get-Content "$PSScriptRoot\AppxManifest.xml" -Raw
$manifest = $manifest.Replace("__PUBLISHER__", $Publisher).
                      Replace("__PUBLISHER_DISPLAY__", $PublisherDisplay).
                      Replace("__VERSION__", $Version)
Set-Content "$stage\AppxManifest.xml" $manifest -Encoding UTF8

# --- 5. Pack -----------------------------------------------------------------
$msix = "$root\dist_msix\ChaosCapture_$($Version)_x64.msix"
New-Item -ItemType Directory -Force -Path "$root\dist_msix" | Out-Null
if (Test-Path $msix) { Remove-Item $msix }
& $makeappx pack /d $stage /p $msix /nv
if ($LASTEXITCODE -ne 0) { throw "makeappx failed ($LASTEXITCODE)" }
Write-Host "Packed: $msix"

# --- 6. Optional local test-sign --------------------------------------------
if ($TestSign) {
    $cert = New-SelfSignedCertificate -Type Custom `
        -Subject $Publisher `
        -KeyUsage DigitalSignature -KeyAlgorithm RSA -KeyLength 2048 `
        -CertStoreLocation "Cert:\CurrentUser\My" `
        -FriendlyName "Chaos Capture dev signing (throwaway)" `
        -TextExtension @("2.5.29.37={text}1.3.6.1.5.5.7.3.3", "2.5.29.19={text}")
    $thumb = $cert.Thumbprint
    & $signtool sign /fd SHA256 /sha1 $thumb /s My $msix
    if ($LASTEXITCODE -ne 0) { throw "signtool failed ($LASTEXITCODE)" }
    $cerFile = "$root\dist_msix\ChaosCapture_dev.cer"
    Export-Certificate -Cert $cert -FilePath $cerFile | Out-Null
    Write-Host ""
    Write-Host "Signed with throwaway dev cert ($thumb)."
    Write-Host "To test-install, ONCE (admin PowerShell):"
    Write-Host "  Import-Certificate -FilePath '$cerFile' -CertStoreLocation Cert:\LocalMachine\TrustedPeople"
    Write-Host "Then, as the normal user:"
    Write-Host "  Add-AppxPackage '$msix'"
}
