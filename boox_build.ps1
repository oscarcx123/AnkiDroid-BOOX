# SPDX-License-Identifier: GPL-3.0-or-later
# Run from PowerShell. No installation, publishing or key upload.
param([switch]$Latest, [string]$InitScript, [string]$ExpectedCertificate)
$ErrorActionPreference = 'Stop'
function Assert-BooxExit {
    if ($LASTEXITCODE -ne 0) { throw "External command failed ($LASTEXITCODE)" }
}
if ($InitScript) { $InitScript = (Resolve-Path -LiteralPath $InitScript).Path }
Push-Location -LiteralPath $PSScriptRoot
try {
    if ($Latest) {
        $info = python boox_update.py latest
        Assert-BooxExit
        $info | Write-Host
        if (($info -join ' ') -match 'Latest stable: (v[0-9.]+) upgrade available') {
            $target = $Matches[1]
            python boox_update.py check $target
            Assert-BooxExit
            python boox_update.py stage $target
            Assert-BooxExit
            Set-Location -LiteralPath (Join-Path (Split-Path $PSScriptRoot) "boox-$target")
        }
    }
    $tag = git describe --tags --match 'v[0-9]*' --abbrev=0 --first-parent
    Assert-BooxExit
    $revision = git rev-parse --short HEAD
    Assert-BooxExit
    python prepare_boox.py
    Assert-BooxExit
    if (!(Test-Path local.properties)) {
        @('enable_coverage=false','enable_leak_canary=false') | Set-Content local.properties -Encoding ascii
    }
    $opts = @('--max-workers=3','--console=plain')
    if ($InitScript) { $opts += @('-I',$InitScript) }
    .\gradlew.bat :AnkiDroid:assembleFullDebug :AnkiDroid:testFullDebugUnitTest --tests '*BooxInk*' --tests '*Whiteboard*' --tests '*SelectStoragePermissions*' @opts
    Assert-BooxExit
    $tools = Get-ChildItem "$env:ANDROID_HOME/build-tools" -Directory | Where-Object Name -Match '^\d+\.\d+\.\d+$' | Sort-Object { [version]$_.Name } -Descending | Select-Object -First 1
    $apk = @(Get-ChildItem 'AnkiDroid/build/outputs/apk/full/debug/*arm64-v8a*.apk')
    if ($apk.Count -ne 1) { throw 'Expected one arm64 APK' }
    $badging = & "$($tools.FullName)/aapt.exe" dump badging $apk[0].FullName
    Assert-BooxExit
    if (!($badging -match "^package: name='com\.ichi2\.anki\.boox'")) { throw 'Package mismatch' }
    $signer = & "$($tools.FullName)/apksigner.bat" verify --print-certs $apk[0].FullName
    Assert-BooxExit
    $digest = ($signer | Select-String 'Signer #1 certificate SHA-256 digest: ([a-fA-F0-9]{64})').Matches.Groups[1].Value
    if (!$digest -or ($ExpectedCertificate -and $digest -ne $ExpectedCertificate)) { throw 'Signing certificate mismatch' }
    $output = New-Item -ItemType Directory -Force -Path 'AnkiDroid/build/outputs/boox'
    $dest = Join-Path $output.FullName "AnkiDroid-BOOX-$tag-$revision-arm64.apk"
    Copy-Item -LiteralPath $apk[0].FullName -Destination $dest
    Write-Output "Certificate: $digest" "Verified APK: $dest"
} finally {
    Pop-Location
}
