param(
    [string]$Serial,
    [string]$Adb = "$env:LOCALAPPDATA/MeowJotPrototypeTools/sdk/platform-tools/adb.exe"
)
$ErrorActionPreference = 'Stop'
$apk = Join-Path $PSScriptRoot 'dist/Family-Slip-1.0.0-S22.apk'
if (!(Test-Path -LiteralPath $apk)) { throw 'Build the Android APK before installing.' }
if (!(Test-Path -LiteralPath $Adb)) { throw 'Pass -Adb with the path to Android SDK platform-tools/adb.exe.' }
$devices = @(& $Adb devices | Select-Object -Skip 1 | Where-Object { $_ -match '^\S+\s+device\s*$' -and $_ -notmatch '^emulator-' } | ForEach-Object { ($_ -split '\s+')[0] })
if (!$Serial) {
    if ($devices.Count -ne 1) { throw 'Connect and authorize one Samsung S22 with USB debugging, or pass -Serial.' }
    $Serial = $devices[0]
}
if ($Serial -notin $devices) { throw 'The selected physical device is unavailable or USB debugging is unauthorized.' }
$model = (& $Adb -s $Serial shell getprop ro.product.model).Trim()
if ($model -notmatch '^SM-S901') { throw "Expected a Galaxy S22 (SM-S901 family). Connected model is $model." }
& $Adb -s $Serial install -r $apk
if ($LASTEXITCODE -ne 0) { throw 'Android rejected the installation. Check the message on the phone.' }
& $Adb -s $Serial shell am start -n th.family.slipledger/th.family.slipledger.MainActivity
if ($LASTEXITCODE -ne 0) { throw 'Installed the APK but Android could not open the activity.' }
