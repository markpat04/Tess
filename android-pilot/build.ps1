# Run with PowerShell 7. Tool locations can be overridden for another SDK installation.
param(
    $Tools = "$env:LOCALAPPDATA/MeowJotPrototypeTools",
    $AndroidJar = "$Tools/platform/android-35/android.jar",
    $BuildTools = "$Tools/android-15",
    $Kotlin = "$Tools/k19/kotlinc",
    [switch]$Install
)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
if (!$env:JAVA_HOME) { $env:JAVA_HOME = (Get-ChildItem $Tools -Directory -Filter 'jdk-17*' | Select-Object -First 1).FullName }
$env:Path = "$env:JAVA_HOME/bin;$env:Path"
$work = New-Item -ItemType Directory -Path (Join-Path ([IO.Path]::GetTempPath()) ([guid]::NewGuid()))
$apk = "$PSScriptRoot/Family-Slip-Pilot.apk"
Push-Location $work
try {
    & "$Kotlin/bin/kotlinc.bat" "$PSScriptRoot/SlipActivity.kt" -classpath $AndroidJar -jvm-target 1.8 -d app.jar
    & "$BuildTools/d8.bat" --min-api 33 --lib $AndroidJar app.jar "$Kotlin/lib/kotlin-stdlib.jar" --output .
    & "$BuildTools/aapt2.exe" link -I $AndroidJar --manifest "$PSScriptRoot/AndroidManifest.xml" -A "$PSScriptRoot/assets" -o unsigned.apk
    & "$env:JAVA_HOME/bin/jar.exe" uf unsigned.apk classes.dex
    & "$BuildTools/zipalign.exe" -f 4 unsigned.apk aligned.apk
    $key = "$Tools/prototype-only.jks"
    if (!(Test-Path $key)) {
        & keytool -genkeypair -keystore $key -storepass android -keypass android -alias prototype -keyalg RSA -keysize 2048 -validity 3650 -dname 'CN=MeowJot Prototype'
    }
    & "$BuildTools/apksigner.bat" sign --v4-signing-enabled false --ks $key --ks-pass pass:android --out $apk aligned.apk
    & "$BuildTools/apksigner.bat" verify --verbose $apk
    if ($Install) {
        & "$Tools/platform-tools/adb.exe" install -r $apk
        & "$Tools/platform-tools/adb.exe" shell am start -n th.family.slipledger/.SlipActivity
    }
} finally {
    Pop-Location
    if ($work.Parent.FullName -eq [IO.Path]::TrimEndingDirectorySeparator([IO.Path]::GetTempPath())) { Remove-Item -LiteralPath $work.FullName -Recurse -Force }
}


