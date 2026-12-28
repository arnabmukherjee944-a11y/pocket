#Requires -Version 7.3
param(
    [string]$SdkRoot = $(if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA/Android/Sdk" }),
    [string]$BuildTools = '35.0.0'
)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
if (!$env:JAVA_HOME) { throw 'Set JAVA_HOME to your JDK 21 installation.' }
$env:Path = "$env:JAVA_HOME/bin;$env:Path"
$tools = "$SdkRoot/build-tools/$BuildTools"
$jar = "$SdkRoot/platforms/android-35/android.jar"
# Also support archives extracted directly from the Android SDK downloads.
if (!(Test-Path "$tools/aapt2.exe") -and (Test-Path "$SdkRoot/android-15/aapt2.exe")) { $tools = "$SdkRoot/android-15" }
if (!(Test-Path $jar)) { $jar = "$SdkRoot/android-35/android.jar" }
$tools = (Resolve-Path -LiteralPath $tools).Path
$jar = (Resolve-Path -LiteralPath $jar).Path
$build = Join-Path $PSScriptRoot 'build'
$run = Join-Path $build ([guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path "$run/classes" -Force | Out-Null
Push-Location $PSScriptRoot
try {
    javac -encoding UTF-8 --release 8 -cp $jar -d "$run/classes" Main.java Vault.java Ledger.java Plan.java Coach.java Bio.java BackGuard.java SideMenu.java
    jar cf "$run/app.jar" -C "$run/classes" .
    Set-Location $run
    & "$tools/d8.bat" --lib $jar --min-api 26 --output . app.jar
    & "$tools/aapt2.exe" compile --dir "$PSScriptRoot/res" -o resources.zip
    & "$tools/aapt2.exe" link resources.zip -A "$PSScriptRoot/assets" -I $jar --manifest "$PSScriptRoot/AndroidManifest.xml" -o app.apk
    & "$tools/aapt.exe" add app.apk classes.dex
    & "$tools/zipalign.exe" -f 4 app.apk aligned.apk
    # This key is for local development only. Never ship it.
    $key = "$PSScriptRoot/.local/preview.jks"
    if (!(Test-Path $key)) {
        New-Item -ItemType Directory -Path "$PSScriptRoot/.local" -Force | Out-Null
        keytool -genkeypair -keystore $key -storepass android -keypass android -alias preview -dname CN=PocketLocal -keyalg RSA -validity 5000
    }
    & "$tools/apksigner.bat" sign --ks $key --ks-pass pass:android --out "$build/Pocket.apk" aligned.apk
    & "$tools/apksigner.bat" verify --verbose "$build/Pocket.apk"
    Write-Output "Built $build/Pocket.apk"
} finally { Pop-Location }
