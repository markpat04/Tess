param([string]$SigningDirectory = "$env:LOCALAPPDATA/FamilySlipSigning")
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
if (!$env:JAVA_HOME) { $env:JAVA_HOME = "$env:LOCALAPPDATA/MeowJotPrototypeTools/jdk-17.0.21.1+2" }
if (!(Test-Path "$env:JAVA_HOME/bin/java.exe")) { throw 'Install JDK 17 and set JAVA_HOME.' }
$config = Join-Path $SigningDirectory 'signing.json'
$key = Join-Path $SigningDirectory 'family-slip.p12'
New-Item -ItemType Directory -Force -Path $SigningDirectory | Out-Null
if (!(Test-Path -LiteralPath $config)) {
    if (Test-Path -LiteralPath $key) { throw 'An existing release key has no signing.json. Restore its configuration before continuing.' }
    $password = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
    $env:FAMILY_SLIP_KEY_PASSWORD = $password
    try {
        & "$env:JAVA_HOME/bin/keytool.exe" -genkeypair -keystore $key -storetype PKCS12 -storepass:env FAMILY_SLIP_KEY_PASSWORD -keypass:env FAMILY_SLIP_KEY_PASSWORD -alias familyslip -keyalg RSA -keysize 3072 -validity 10000 -dname 'CN=Family Slip Local Release'
        $settings = @{ storeFile = $key; storePassword = $password; keyAlias = 'familyslip'; keyPassword = $password }
        $settings | ConvertTo-Json | Set-Content -Encoding UTF8 -LiteralPath $config
    } finally { Remove-Item Env:FAMILY_SLIP_KEY_PASSWORD -ErrorAction SilentlyContinue }
}
if (!(Test-Path -LiteralPath $key)) { throw 'Restore the existing release keystore before building updates.' }
$previousSigningFile = $env:FAMILY_SLIP_SIGNING_FILE
try {
    $env:FAMILY_SLIP_SIGNING_FILE = $config
    & "$PSScriptRoot/gradlew.bat" -p $PSScriptRoot :app:assembleRelease :app:bundleRelease :app:lintRelease --console=plain
    $destination = New-Item -ItemType Directory -Force -Path "$PSScriptRoot/dist"
    Copy-Item -LiteralPath "$PSScriptRoot/app/build/outputs/apk/release/app-arm64-v8a-release.apk" -Destination "$destination/Family-Slip-1.0.0-S22.apk" -Force
    Copy-Item -LiteralPath "$PSScriptRoot/app/build/outputs/bundle/release/app-release.aab" -Destination "$destination/Family-Slip-1.0.0.aab" -Force
    Get-FileHash -Algorithm SHA256 -LiteralPath "$destination/Family-Slip-1.0.0-S22.apk" | Select-Object Algorithm,Hash | ConvertTo-Json | Set-Content -Encoding UTF8 -LiteralPath "$destination/SHA256.json"
    Write-Output "Signed APK ready in $destination"
} finally { $env:FAMILY_SLIP_SIGNING_FILE = $previousSigningFile }
