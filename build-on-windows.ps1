$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$studioJava = Join-Path $env:ProgramFiles 'Android\Android Studio\jbr'
if (-not $env:JAVA_HOME -and (Test-Path (Join-Path $studioJava 'bin\java.exe'))) { $env:JAVA_HOME = $studioJava }
if ($env:JAVA_HOME) { $env:PATH = (Join-Path $env:JAVA_HOME 'bin') + ';' + $env:PATH }
$musicSdk = $env:ANDROID_HOME
if (-not $musicSdk) { $musicSdk = Join-Path $env:LOCALAPPDATA 'Android\Sdk' }
if (-not (Test-Path (Join-Path $musicSdk 'platforms\android-36\android.jar'))) { throw 'Android Studio > SDK Manager mein Android API 36 install karein.' }
$escapedSdk = $musicSdk.Replace('\','/')
[IO.File]::WriteAllText((Join-Path $PSScriptRoot 'local.properties'), "sdk.dir=$escapedSdk`n", [Text.UTF8Encoding]::new($false))
$musicCache = Join-Path $env:LOCALAPPDATA 'Mehfil\BuildTools'
$gradleExe = Join-Path $musicCache 'gradle-8.13\bin\gradle.bat'
if (-not (Test-Path $gradleExe)) {
 New-Item -ItemType Directory -Force -Path $musicCache | Out-Null
 $gradleZip = Join-Path $musicCache 'gradle-8.13-bin.zip'
 Invoke-WebRequest -UseBasicParsing 'https://services.gradle.org/distributions/gradle-8.13-bin.zip' -OutFile $gradleZip
 $expectedHash = (Invoke-WebRequest -UseBasicParsing 'https://services.gradle.org/distributions/gradle-8.13-bin.zip.sha256').Content.Trim().Split(' ')[0]
 if ((Get-FileHash $gradleZip -Algorithm SHA256).Hash.ToLower() -ne $expectedHash.ToLower()) { throw 'Gradle checksum mismatch. Download stopped.' }
 Expand-Archive -Force $gradleZip $musicCache
}
& $gradleExe --no-daemon :app:assembleDebug
if ($LASTEXITCODE -ne 0) { throw 'APK build failed. Upar actual compiler error dekhein.' }
Copy-Item -Force '.\app\build\outputs\apk\debug\app-debug.apk' '.\Mehfil-Music-debug.apk'
Write-Host "APK READY: $(Join-Path $PSScriptRoot 'Mehfil-Music-debug.apk')"
