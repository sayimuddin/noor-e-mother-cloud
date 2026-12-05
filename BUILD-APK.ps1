$ErrorActionPreference = 'Stop'
try { [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12 } catch {}
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$Android = Join-Path $Root 'integration-source-v0.3\android'
$Log = Join-Path $Root 'BUILD-LOG.txt'
$Dist = Join-Path $Root 'dist'
New-Item -ItemType Directory -Force -Path $Dist | Out-Null
Start-Transcript -Path $Log -Force | Out-Null
function Stop-Build($Message) { Write-Host "`nERROR: $Message" -ForegroundColor Red; throw $Message }
try {
  Write-Host '1/7 Checking Android project...' -ForegroundColor Cyan
  if (!(Test-Path (Join-Path $Android 'settings.gradle.kts'))) { Stop-Build 'Android source folder is missing.' }
  if (!(Test-Path (Join-Path $Android 'app\src\main\AndroidManifest.xml'))) { Stop-Build 'AndroidManifest.xml is missing.' }

  Write-Host '2/7 Checking Java JDK...' -ForegroundColor Cyan
  # Prefer a compatible JDK 17/21. If only Java 25 (or no JDK) exists,
  # automatically download and use a project-local Temurin JDK 21.
  $JavaExe = $null
  $JavaHome = $null
  $JavaCandidates = @()
  if ($env:JAVA_HOME) { $JavaCandidates += (Join-Path $env:JAVA_HOME 'bin\java.exe') }
  if ($env:STUDIO_JDK) { $JavaCandidates += (Join-Path $env:STUDIO_JDK 'bin\java.exe') }
  if ($env:LOCALAPPDATA) {
    $JavaCandidates += (Join-Path $env:LOCALAPPDATA 'Programs\Android Studio\jbr\bin\java.exe')
    $JavaCandidates += (Join-Path $env:LOCALAPPDATA 'Android\Android Studio\jbr\bin\java.exe')
    $JavaCandidates += (Join-Path $env:LOCALAPPDATA 'Google\AndroidStudio\jbr\bin\java.exe')
  }
  $JavaCandidates += 'C:\Program Files\Android\Android Studio\jbr\bin\java.exe'
  $JavaCandidates += 'C:\Program Files\Android\Android Studio\jre\bin\java.exe'
  $JavaCandidates += 'C:\Program Files\Android Studio\jbr\bin\java.exe'
  $JavaCandidates += 'C:\Android\Android Studio\jbr\bin\java.exe'
  $PathJava = Get-Command java.exe -ErrorAction SilentlyContinue
  if ($PathJava) { $JavaCandidates += $PathJava.Source }

  foreach ($Candidate in ($JavaCandidates | Select-Object -Unique)) {
    if ($Candidate -and (Test-Path $Candidate)) {
      $CandidatePath = (Resolve-Path $Candidate).Path
      $VersionText = (& $CandidatePath -version 2>&1 | Out-String)
      if ($VersionText -match 'version\s+"(17|21)(\.|")') {
        $JavaExe = $CandidatePath
        $JavaHome = Split-Path (Split-Path $JavaExe -Parent) -Parent
        Write-Host $VersionText
        break
      }
    }
  }

  if (!$JavaExe) {
    Write-Host 'Compatible JDK 17/21 not found (Java 25 is not used). Downloading Temurin JDK 21 automatically...' -ForegroundColor Yellow
    $Tools = Join-Path $Root '.tools'
    New-Item -ItemType Directory -Force -Path $Tools | Out-Null
    $JdkZip = Join-Path $Tools 'temurin-jdk21-windows-x64.zip'
    $JdkDir = Join-Path $Tools 'temurin-jdk21'
    $JdkJava = Get-ChildItem -Path $JdkDir -Filter java.exe -Recurse -ErrorAction SilentlyContinue |
      Where-Object { $_.FullName -match '\\bin\\java\.exe$' } | Select-Object -First 1
    if (!$JdkJava) {
      if (!(Test-Path $JdkZip)) {
        try {
          Invoke-WebRequest -UseBasicParsing -Uri 'https://api.adoptium.net/v3/binary/latest/21/ga/windows/x64/jdk/hotspot/normal/eclipse' -OutFile $JdkZip
        } catch {
          Stop-Build "Automatic JDK 21 download failed: $($_.Exception.Message). Check internet connection and retry."
        }
      }
      try {
        Expand-Archive -Path $JdkZip -DestinationPath $JdkDir -Force
      } catch {
        Remove-Item $JdkZip -Force -ErrorAction SilentlyContinue
        Stop-Build 'JDK 21 ZIP extraction failed. Run START-APK.bat again to retry the download.'
      }
      $JdkJava = Get-ChildItem -Path $JdkDir -Filter java.exe -Recurse -ErrorAction SilentlyContinue |
        Where-Object { $_.FullName -match '\\bin\\java\.exe$' } | Select-Object -First 1
    }
    if (!$JdkJava) { Stop-Build 'Downloaded JDK 21 was not found after extraction.' }
    $JavaExe = $JdkJava.FullName
    $JavaHome = Split-Path (Split-Path $JavaExe -Parent) -Parent
    $VersionText = (& $JavaExe -version 2>&1 | Out-String)
    if ($VersionText -notmatch 'version\s+"21(\.|")') { Stop-Build "Downloaded Java is not JDK 21: $VersionText" }
    Write-Host $VersionText
  }

  $env:JAVA_HOME = $JavaHome
  $env:PATH = (Join-Path $env:JAVA_HOME 'bin') + ';' + $env:PATH
  Write-Host "Using compatible JAVA_HOME=$env:JAVA_HOME" -ForegroundColor Green

  Write-Host '3/7 Locating Android SDK...' -ForegroundColor Cyan
  $Sdk = $env:ANDROID_HOME
  if (!$Sdk) { $Sdk = $env:ANDROID_SDK_ROOT }
  if (!$Sdk -and $env:LOCALAPPDATA) { $Candidate = Join-Path $env:LOCALAPPDATA 'Android\Sdk'; if (Test-Path $Candidate) { $Sdk = $Candidate } }
  if (!$Sdk -or !(Test-Path $Sdk)) { Stop-Build 'Android SDK not found. Install Android SDK 35 using Android Studio, then run this BAT again.' }
  $Sdk = (Resolve-Path $Sdk).Path
  $SdkManager = Join-Path $Sdk 'cmdline-tools\latest\bin\sdkmanager.bat'
  if (Test-Path $SdkManager) {
    Write-Host 'Checking required Android SDK packages...'
    & $env:ComSpec /d /c ('call "' + $SdkManager + '" "platforms;android-35" "build-tools;35.0.0" "platform-tools"')
    if ($LASTEXITCODE -ne 0) { Write-Warning 'SDK package installation did not complete. Check Android Studio SDK Manager and accept SDK licenses.' }
  } else {
    Write-Warning 'sdkmanager not found; checking already-installed SDK packages.'
  }
  if (!(Test-Path (Join-Path $Sdk 'platforms\android-35\android.jar'))) { Stop-Build 'Android SDK Platform 35 missing. Android Studio > SDK Manager > SDK Platforms > Android 15 (API 35) install করুন.' }
  if (!(Test-Path (Join-Path $Sdk 'build-tools\35.0.0\aapt.exe'))) { Stop-Build 'Android Build Tools 35.0.0 missing. Install from Android Studio SDK Manager.' }
  $EscapedSdk = $Sdk.Replace('\','\\').Replace(':','\:')
  Set-Content -Path (Join-Path $Android 'local.properties') -Value "sdk.dir=$EscapedSdk" -Encoding ASCII

  Write-Host '4/7 Checking Firebase Android config...' -ForegroundColor Cyan
  $GoogleJson = Join-Path $Android 'app\google-services.json'
  if (!(Test-Path $GoogleJson)) {
    Write-Warning 'google-services.json not found. APK can still build, but native Firebase Google Login will remain unavailable until you download it from Firebase Console > Project settings > Your Android app and place it at android\app\google-services.json.'
  } else {
    try { Get-Content $GoogleJson -Raw | ConvertFrom-Json | Out-Null } catch { Stop-Build 'google-services.json is invalid JSON.' }
  }

  Write-Host '5/7 Preparing Gradle 8.9...' -ForegroundColor Cyan
  $Tools = Join-Path $Root '.tools'
  New-Item -ItemType Directory -Force -Path $Tools | Out-Null
  $GradleHome = Join-Path $Tools 'gradle-8.9'
  $GradleExe = Join-Path $GradleHome 'bin\gradle.bat'
  if (!(Test-Path $GradleExe)) {
    $Zip = Join-Path $Tools 'gradle-8.9-bin.zip'
    if (!(Test-Path $Zip)) {
      Write-Host 'Downloading Gradle 8.9 (first run only)...'
      Invoke-WebRequest -Uri 'https://services.gradle.org/distributions/gradle-8.9-bin.zip' -OutFile $Zip
    }
    Expand-Archive -Path $Zip -DestinationPath $Tools -Force
  }
  if (!(Test-Path $GradleExe)) { Stop-Build 'Gradle download/extraction failed.' }

  Write-Host '6/7 Building Noor-e-Mother APK...' -ForegroundColor Cyan
  Push-Location $Android
  try {
    & $env:ComSpec /d /c ('call "' + $GradleExe + '" --no-daemon --stacktrace :app:assembleDebug')
    if ($LASTEXITCODE -ne 0) { Stop-Build 'Gradle build failed. Details are in BUILD-LOG.txt.' }
  } finally { Pop-Location }

  Write-Host '7/7 Copying APK...' -ForegroundColor Cyan
  $Built = Join-Path $Android 'app\build\outputs\apk\debug\app-debug.apk'
  if (!(Test-Path $Built)) { Stop-Build 'Gradle reported success but APK file was not found.' }
  $Target = Join-Path $Dist 'Noor-e-Mother-debug.apk'
  Copy-Item $Built $Target -Force
  Write-Host "`nAPK READY: $Target" -ForegroundColor Green
  Write-Host 'This is a debug APK, not a Play Store release-signed APK.' -ForegroundColor Yellow
  Write-Host 'Install on your phone, then allow notification and exact-alarm permissions when requested.'
  Stop-Transcript | Out-Null
  exit 0
} catch {
  Write-Host "`nBUILD STOPPED: $($_.Exception.Message)" -ForegroundColor Red
  try { Stop-Transcript | Out-Null } catch {}
  exit 1
}
