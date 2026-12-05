$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$Root = Split-Path -Parent $MyInvocation.MyCommand.Path
$Dist = Join-Path $Root 'dist'
$Tools = Join-Path $Root '.tools'
$Log = Join-Path $Root 'SETUP-LOG.txt'
New-Item -ItemType Directory -Force -Path $Dist,$Tools | Out-Null
Start-Transcript -Path $Log -Append | Out-Null

function Say($Message) { Write-Host "`n==> $Message" -ForegroundColor Cyan }
function Warn($Message) { Write-Host "WARNING: $Message" -ForegroundColor Yellow }
function Fail($Message) { throw $Message }
function Set-EnvValue([string]$File,[string]$Key,[string]$Value) {
  $lines = @(); if (Test-Path $File) { $lines = @(Get-Content -LiteralPath $File) }
  $escaped = $Value.Replace('\','/')
  $pattern = '^\s*' + [regex]::Escape($Key) + '=' 
  $found = $false
  for ($i=0; $i -lt $lines.Count; $i++) { if ($lines[$i] -match $pattern) { $lines[$i] = "$Key=$escaped"; $found = $true } }
  if (-not $found) { $lines += "$Key=$escaped" }
  Set-Content -LiteralPath $File -Value $lines -Encoding UTF8
}
function Get-NodeVersion {
  $v = (& node --version 2>$null | Out-String).Trim()
  if ($v -match '^v?(\d+)\.') { return [int]$Matches[1] }
  return 0
}
function Get-JavaVersionText([string]$JavaExe) {
  if (-not (Test-Path -LiteralPath $JavaExe)) { return '' }
  # Java writes version information to STDERR. Windows PowerShell 5.1 may
  # turn native STDERR into a terminating error when ErrorActionPreference=Stop.
  # Capture it through cmd.exe as ordinary text instead.
  $commandLine = '"' + $JavaExe + '" -version 2>&1'
  $text = (& $env:ComSpec /d /c $commandLine | Out-String)
  return $text
}
function Get-JavaMajor([string]$JavaExe) {
  $txt = Get-JavaVersionText $JavaExe
  if ($txt -match 'version\s+"(?<major>\d+)') { return [int]$Matches['major'] }
  if ($txt -match 'openjdk\s+(?<major>\d+)') { return [int]$Matches['major'] }
  return 0
}
function Find-CompatibleJavaHome {
  $candidates = New-Object System.Collections.Generic.List[string]
  if ($env:JAVA_HOME) { $candidates.Add($env:JAVA_HOME) }
  if ($env:ProgramFiles) {
    $candidates.Add((Join-Path $env:ProgramFiles 'Android\Android Studio\jbr'))
    $candidates.Add((Join-Path $env:ProgramFiles 'Eclipse Adoptium\jdk-17*'))
    $candidates.Add((Join-Path $env:ProgramFiles 'Eclipse Adoptium\jdk-21*'))
    $candidates.Add((Join-Path $env:ProgramFiles 'Java\jdk-17*'))
    $candidates.Add((Join-Path $env:ProgramFiles 'Java\jdk-21*'))
  }
  if ($env:LOCALAPPDATA) {
    $candidates.Add((Join-Path $env:LOCALAPPDATA 'Programs\Android Studio\jbr'))
    $candidates.Add((Join-Path $env:LOCALAPPDATA 'Programs\Eclipse Adoptium\jdk-17*'))
  }
  # Also scan standard Adoptium/Java install directories; wildcard entries may return multiple JDKs.
  $expanded = New-Object System.Collections.Generic.List[string]
  foreach ($candidate in $candidates) {
    if ($candidate -and $candidate.Contains('*')) {
      Get-ChildItem -Path $candidate -Directory -ErrorAction SilentlyContinue | ForEach-Object { $expanded.Add($_.FullName) }
    } elseif ($candidate) { $expanded.Add($candidate) }
  }
  foreach ($base in @("$env:ProgramFiles\Eclipse Adoptium", "$env:ProgramFiles\Java", "$env:LOCALAPPDATA\Programs\Eclipse Adoptium")) {
    if ($base -and (Test-Path $base)) {
      Get-ChildItem -Path $base -Directory -ErrorAction SilentlyContinue | ForEach-Object { $expanded.Add($_.FullName) }
    }
  }
  $pathJava = Get-Command java.exe -ErrorAction SilentlyContinue
  if ($pathJava) {
    $bin = Split-Path -Parent $pathJava.Source
    $expanded.Add((Split-Path -Parent $bin))
  }
  $seen = @{}
  foreach ($candidateHome in $expanded) {
    if (-not $candidateHome -or $seen.ContainsKey($candidateHome)) { continue }
    $seen[$candidateHome] = $true
    $resolved = $null
    try { if (Test-Path $candidateHome) { $resolved = (Resolve-Path $candidateHome).Path } } catch {}
    if (-not $resolved) { continue }
    $javaExe = Join-Path $resolved 'bin\java.exe'
    $major = Get-JavaMajor $javaExe
    if ($major -ge 17 -and $major -le 21) { return $resolved }
  }
  return $null
}

try {
  Say 'Windows, Node.js and Java checks'
  if ($env:OS -ne 'Windows_NT') { Fail 'এই Setup BAT Windows 10/11-এর জন্য তৈরি।' }
  $nodeCmd = Get-Command node.exe -ErrorAction SilentlyContinue
  if (-not $nodeCmd) {
    $winget = Get-Command winget.exe -ErrorAction SilentlyContinue
    if ($winget) {
      Warn 'Node.js পাওয়া যায়নি; winget দিয়ে Node.js LTS ইনস্টল করার চেষ্টা করছি।'
      & winget install --id OpenJS.NodeJS.LTS --exact --silent --accept-package-agreements --accept-source-agreements
      if ($LASTEXITCODE -ne 0) { Fail 'Node.js স্বয়ংক্রিয় ইনস্টল ব্যর্থ। https://nodejs.org থেকে Node.js 20+ ইনস্টল করে BAT আবার চালান।' }
      $machinePath = [Environment]::GetEnvironmentVariable("Path", "Machine")
      $userPath = [Environment]::GetEnvironmentVariable("Path", "User")
      $env:Path = $machinePath + ';' + $userPath
    } else { Fail 'Node.js 20+ প্রয়োজন। https://nodejs.org থেকে LTS ইনস্টল করে আবার চালান।' }
  }
  $nodeMajor = Get-NodeVersion
  if ($nodeMajor -lt 20) { Fail "Node.js 20+ প্রয়োজন; পাওয়া গেছে: $(node --version). আপডেট করে আবার চালান।" }
  Write-Host "Node.js: $(node --version)"

  # Android Gradle Plugin 8.7.3 is built with JDK 17; do not use a newer
  # system Java (e.g. 25) just because it is first on PATH.
  $javaHome = Find-CompatibleJavaHome
  if (-not $javaHome) {
    $winget = Get-Command winget.exe -ErrorAction SilentlyContinue
    if ($winget) {
      Warn 'Compatible JDK 17/21 পাওয়া যায়নি। Temurin JDK 17 ইনস্টল করছি; আপনার Java 25 মুছে ফেলা হবে না।'
      & winget install --id EclipseAdoptium.Temurin.17.JDK --exact --silent --accept-package-agreements --accept-source-agreements
      $installExit = $LASTEXITCODE
      # Refresh common install locations after winget installation.
      $javaHome = Find-CompatibleJavaHome
      if (-not $javaHome) {
        $adoptiumBase = Join-Path $env:ProgramFiles 'Eclipse Adoptium'
        if (Test-Path $adoptiumBase) {
          $jdk17 = Get-ChildItem $adoptiumBase -Directory -Filter 'jdk-17*' -ErrorAction SilentlyContinue | Select-Object -First 1
          if ($jdk17 -and (Get-JavaMajor (Join-Path $jdk17.FullName 'bin\java.exe')) -eq 17) { $javaHome = $jdk17.FullName }
        }
      }
      if (-not $javaHome) { Warn "Temurin JDK 17 install exit code: $installExit" }
    }
  }
  $javaCompatible = $false
  if ($javaHome) {
    $env:JAVA_HOME = $javaHome
    $env:Path = (Join-Path $javaHome 'bin') + ';' + $env:Path
    $javaExe = Join-Path $javaHome 'bin\java.exe'
    $javaMajor = Get-JavaMajor $javaExe
    $javaText = (Get-JavaVersionText $javaExe).Trim()
    Write-Host "Selected JAVA_HOME: $javaHome"
    Write-Host "Java: $javaText"
    $javaCompatible = ($javaMajor -ge 17 -and $javaMajor -le 21)
    if (-not $javaCompatible) { Warn 'Compatible JDK 17–21 পাওয়া যায়নি; Android APK build বাদ যাবে, কিন্তু PWA ও Quran setup চলবে।' }
  } else {
    Warn 'Compatible JDK 17–21 পাওয়া যায়নি; Android APK build বাদ যাবে, কিন্তু PWA ও Quran setup চলবে।'
  }

  Say 'QuranEnc থেকে ১১৪ সূরার Arabic + বাংলা অনুবাদ + টীকা ডাউনলোড'
  Push-Location $Root
  try { & node '.\prepare-tafsir.mjs'; if ($LASTEXITCODE -ne 0) { Fail 'Quran ডাউনলোড সম্পূর্ণ হয়নি। ইন্টারনেট/DNS পরীক্ষা করে আবার BAT চালান।' } }
  finally { Pop-Location }
  $reportPath = Join-Path $Root 'QURAN-TAFSIR-BUNDLE-REPORT.json'
  if (-not (Test-Path $reportPath)) { Fail 'QURAN-TAFSIR-BUNDLE-REPORT.json তৈরি হয়নি।' }
  $report = Get-Content -Raw -LiteralPath $reportPath | ConvertFrom-Json
  if (-not $report.complete -or [int]$report.surahsPrepared -ne 114 -or [int]$report.verses -ne 6236) { Fail 'Quran bundle যাচাই ব্যর্থ: ১১৪ সূরা / ৬২৩৬ আয়াত পূর্ণ হয়নি।' }
  foreach ($n in 1..114) {
    if (-not (Test-Path (Join-Path $Root "app\data\quran\$n.json"))) { Fail "Quran file missing: $n.json" }
    if (-not (Test-Path (Join-Path $Root "app\data\tafsir\bengali_zakaria\$n.json"))) { Fail "Tafsir file missing: $n.json" }
  }
  Write-Host 'PASS: 114/114 surahs, 6,236 verses.' -ForegroundColor Green

  Say 'JavaScript syntax checks'
  $jsFiles = Get-ChildItem $Root -Recurse -File | Where-Object { ($_.Extension -in '.js','.mjs') -and $_.FullName -notmatch '[\\/]node_modules[\\/]|[\\/]dist[\\/]|[\\/]\.tools[\\/]' }
  foreach ($f in $jsFiles) { & node --check $f.FullName; if ($LASTEXITCODE -ne 0) { Fail "JavaScript syntax error: $($f.FullName)" } }
  Write-Host "PASS: $($jsFiles.Count) JavaScript files checked." -ForegroundColor Green

  Say 'Backend dependencies and checks'
  $Backend = Join-Path $Root 'admin-content-backend-v0.4\backend'
  $envFile = Join-Path $Backend '.env'
  if (-not (Test-Path $envFile)) { Copy-Item (Join-Path $Backend '.env.example') $envFile }
  Push-Location $Backend
  try {
    & npm install --no-audit --no-fund
    if ($LASTEXITCODE -ne 0) { Warn 'Backend npm install ব্যর্থ; Backend check/build বাদ দেওয়া হবে।' }
    else { & npm run check; if ($LASTEXITCODE -ne 0) { Fail 'Backend source check ব্যর্থ।' } }
  } finally { Pop-Location }

  Say 'Firebase / Gemini server configuration (optional now; needed for Cloud, Admin and Noor AI)'
  Write-Host 'Firebase Project এখনো না থাকলে প্রশ্নগুলো ফাঁকা রেখে Enter চাপুন।'
  $projectId = Read-Host 'Firebase Project ID (না থাকলে ফাঁকা রাখুন)'
  if ($projectId.Trim()) { Set-EnvValue $envFile 'FIREBASE_PROJECT_ID' $projectId.Trim() }
  $adminUid = Read-Host 'Admin Firebase UID (না থাকলে ফাঁকা রাখুন)'
  if ($adminUid.Trim()) { Set-EnvValue $envFile 'ADMIN_UIDS' $adminUid.Trim() }
  $geminiSecure = Read-Host 'Gemini API Key (না থাকলে ফাঁকা রাখুন; key screen-এ দেখা যাবে না)' -AsSecureString
  if ($geminiSecure.Length -gt 0) {
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($geminiSecure)
    try { $geminiPlain = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr); Set-EnvValue $envFile 'GEMINI_API_KEY' $geminiPlain; $geminiPlain = $null }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
  }
  $servicePath = Read-Host 'Firebase service-account JSON file path (না থাকলে ফাঁকা রাখুন)'
  if ($servicePath.Trim() -and (Test-Path $servicePath.Trim())) {
    $serviceJson = Get-Content -Raw -LiteralPath $servicePath.Trim() | ConvertFrom-Json
    if ($serviceJson.type -ne 'service_account' -or -not $serviceJson.project_id) { Fail 'নির্বাচিত JSON service-account credential নয়।' }
    $secureDir = Join-Path $Backend 'secure'; New-Item -ItemType Directory -Force $secureDir | Out-Null
    $destCred = Join-Path $secureDir 'firebase-service-account.json'
    Copy-Item -LiteralPath $servicePath.Trim() -Destination $destCred -Force
    Set-EnvValue $envFile 'GOOGLE_APPLICATION_CREDENTIALS' $destCred
    if (-not $projectId.Trim()) { Set-EnvValue $envFile 'FIREBASE_PROJECT_ID' $serviceJson.project_id }
  } elseif ($servicePath.Trim()) { Warn 'Service-account file path পাওয়া যায়নি; backend cloud admin চালু হবে না।' }

  Say 'PWA URL এবং Android Firebase configuration'
  $pwaUrl = Read-Host 'PWA-এর deployed HTTPS URL (না থাকলে ফাঁকা রাখুন; APK build বাদ যাবে)'
  $validPwa = $false
  if ($pwaUrl.Trim()) {
    if ($pwaUrl.Trim() -notmatch '^https://[^\s/]+') { Warn 'URL অবশ্যই https:// দিয়ে শুরু হতে হবে; APK build বাদ যাবে।' }
    else {
      $validPwa = $true
      $stringsFile = Join-Path $Root 'integration-source-v0.3\android\app\src\main\res\values\noor_strings.xml'
      $escapedUrl = [System.Security.SecurityElement]::Escape($pwaUrl.Trim())
      Set-Content -LiteralPath $stringsFile -Encoding UTF8 -Value "<resources>`n    <string name=`"noor_pwa_url`">$escapedUrl</string>`n</resources>"
      $pwaOrigin = ([Uri]$pwaUrl.Trim()).GetLeftPart([UriPartial]::Authority)
      Set-EnvValue $envFile 'ALLOWED_ORIGINS' $pwaOrigin
    }
  }
  $apiBaseUrl = Read-Host 'Deployed Noor backend API base URL (যেমন https://api.example.com; না থাকলে ফাঁকা রাখুন)'
  if ($apiBaseUrl.Trim() -match '^https://[^\s/]+') {
    $gradleFile = Join-Path $Root 'integration-source-v0.3\android\app\build.gradle.kts'
    $gradleText = Get-Content -Raw -LiteralPath $gradleFile
    $safeApi = $apiBaseUrl.Trim().Replace('\','\\').Replace('"','\"')
    $replacement = 'buildConfigField("String", "NOOR_API_BASE_URL", "\"' + $safeApi + '\"")'
    $gradleText = [regex]::Replace($gradleText, '(?m)^\s*buildConfigField\("String",\s*"NOOR_API_BASE_URL".*$', [System.Text.RegularExpressions.MatchEvaluator]{ param($m) return $replacement })
    Set-Content -LiteralPath $gradleFile -Value $gradleText -Encoding UTF8
  }
  $googleJsonPath = Read-Host 'Firebase Console থেকে Android google-services.json path (না থাকলে ফাঁকা রাখুন)'
  $androidDir = Join-Path $Root 'integration-source-v0.3\android'
  if ($googleJsonPath.Trim() -and (Test-Path $googleJsonPath.Trim())) {
    $googleConfig = Get-Content -Raw -LiteralPath $googleJsonPath.Trim() | ConvertFrom-Json
    Copy-Item -LiteralPath $googleJsonPath.Trim() -Destination (Join-Path $androidDir 'app\google-services.json') -Force
    if (-not $projectId.Trim() -and $googleConfig.project_info.project_id) { Set-EnvValue $envFile 'FIREBASE_PROJECT_ID' $googleConfig.project_info.project_id }
  }

  Say 'PWA deploy ZIP তৈরি'
  $pwaZip = Join-Path $Dist 'Noor-e-Mother-PWA.zip'
  if (Test-Path $pwaZip) { Remove-Item $pwaZip -Force }
  Compress-Archive -Path (Join-Path $Root 'app\*') -DestinationPath $pwaZip -CompressionLevel Optimal
  Write-Host "Created: $pwaZip" -ForegroundColor Green

  Say 'Android SDK and Gradle build (PWA HTTPS URL + SDK + JDK থাকলে)'
  $sdk = $env:ANDROID_SDK_ROOT
  if (-not $sdk) { $sdk = $env:ANDROID_HOME }
  if (-not $sdk -and $env:LOCALAPPDATA) { $candidate = Join-Path $env:LOCALAPPDATA 'Android\Sdk'; if (Test-Path $candidate) { $sdk = $candidate } }
  $canAndroid = $validPwa -and $javaCompatible -and $sdk -and (Test-Path $sdk)
  if ($canAndroid) {
    $sdkmanager = Get-ChildItem (Join-Path $sdk 'cmdline-tools') -Filter 'sdkmanager.bat' -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($sdkmanager) {
      & $sdkmanager.FullName "--sdk_root=$sdk" 'platforms;android-35' 'build-tools;35.0.0' 'platform-tools'
      if ($LASTEXITCODE -ne 0) { Warn 'Android SDK package auto-install হয়নি; Android Studio SDK Manager দিয়ে API 35 ও Build Tools 35 ইনস্টল করুন।' }
      'y' | & $sdkmanager.FullName "--sdk_root=$sdk" --licenses | Out-Null
    }
    $platform = Join-Path $sdk 'platforms\android-35\android.jar'
    $buildTools = Join-Path $sdk 'build-tools\35.0.0\aapt.exe'
    if ((Test-Path $platform) -and (Test-Path $buildTools)) {
      $gradleHome = Join-Path $Tools 'gradle-8.9'
      $gradleExe = Join-Path $gradleHome 'bin\gradle.bat'
      if (-not (Test-Path $gradleExe)) {
        $gradleZip = Join-Path $Tools 'gradle-8.9-bin.zip'
        Say 'Gradle 8.9 download'
        Invoke-WebRequest 'https://services.gradle.org/distributions/gradle-8.9-bin.zip' -OutFile $gradleZip
        Expand-Archive -LiteralPath $gradleZip -DestinationPath $Tools -Force
      }
      $sdkLocal = $sdk.Replace('\','/')
      Set-Content -LiteralPath (Join-Path $androidDir 'local.properties') -Value "sdk.dir=$sdkLocal" -Encoding ASCII
      Push-Location $androidDir
      try {
        & $gradleExe --no-daemon --stacktrace assembleDebug
        if ($LASTEXITCODE -ne 0) { Warn 'Android Gradle build ব্যর্থ। SETUP-LOG.txt-এর শেষ অংশ দেখুন; APK তৈরি হয়নি।' }
        else {
          $apk = Join-Path $androidDir 'app\build\outputs\apk\debug\app-debug.apk'
          if (Test-Path $apk) { Copy-Item $apk (Join-Path $Dist 'Noor-e-Mother-debug.apk') -Force; Write-Host 'Android APK তৈরি হয়েছে।' -ForegroundColor Green }
        }
      } finally { Pop-Location }
    } else { Warn 'Android SDK API 35 / Build Tools 35 পাওয়া যায়নি; APK build বাদ। Android Studio > SDK Manager থেকে ইনস্টল করুন।' }
  } else { Warn 'APK build বাদ: HTTPS PWA URL, Java JDK এবং Android SDK—তিনটিই প্রয়োজন। PWA ZIP তৈরি হয়েছে।' }

  Say 'Final source ZIP তৈরি (secret files বাদ দিয়ে)'
  $stage = Join-Path $Dist '_source_stage'
  if (Test-Path $stage) { Remove-Item $stage -Recurse -Force }
  New-Item -ItemType Directory -Force $stage | Out-Null
  $robocopy = Get-Command robocopy.exe -ErrorAction SilentlyContinue
  if ($robocopy) {
    & robocopy $Root $stage /E /NFL /NDL /NJH /NJS /NP /XD 'node_modules' '.tools' 'dist' 'build' '.gradle' 'secure' /XF '.env' 'google-services.json' 'local.properties' 'firebase-service-account.json' 'SETUP-LOG.txt' | Out-Null
    if ($LASTEXITCODE -ge 8) { Fail 'Source staging copy failed.' }
  } else { Copy-Item (Join-Path $Root '*') $stage -Recurse -Force }
  $sourceZip = Join-Path $Dist 'Noor-e-Mother-v0.8.7-COMPLETE-SOURCE.zip'
  if (Test-Path $sourceZip) { Remove-Item $sourceZip -Force }
  Compress-Archive -Path (Join-Path $stage '*') -DestinationPath $sourceZip -CompressionLevel Optimal
  Remove-Item $stage -Recurse -Force

  $summary = @"
NOOR-E-MOTHER SETUP SUMMARY
===========================
Quran bundle: COMPLETE (114 surahs / 6,236 ayahs)
PWA package: $pwaZip
Source package: $sourceZip
Android APK: $(if (Test-Path (Join-Path $Dist 'Noor-e-Mother-debug.apk')) { 'dist\Noor-e-Mother-debug.apk' } else { 'NOT BUILT - requires deployed HTTPS PWA URL, JDK 17+, Android SDK API 35 and Build Tools 35' })

IMPORTANT EXTERNAL REQUIREMENTS
- Firebase project, Web config, Google sign-in provider and Firestore rules must be created/enabled in your Google account.
- Android Google login additionally needs google-services.json and SHA fingerprints registered in Firebase.
- Noor AI needs a valid Gemini API key in backend/.env and the backend deployed with Firebase Admin service-account JSON.
- Cloud Sync/Admin/AI cannot become live until Firebase and backend are deployed and configured.
- Upload the contents of app/ (or Noor-e-Mother-PWA.zip) to an HTTPS host. Set that exact URL in the Android app by rerunning this setup.
- Test GPS, compass, exact alarms, notifications and sign-in on the actual phone before public release.

Secrets (.env, service-account JSON, google-services.json) are deliberately excluded from the source ZIP.
"@
  Set-Content -LiteralPath (Join-Path $Dist 'SETUP-SUMMARY-BN.txt') -Value $summary -Encoding UTF8
  Write-Host "`nSUCCESS: Setup stage finished. See dist folder." -ForegroundColor Green
  Write-Host $summary
}
catch {
  Write-Host "`nSETUP ERROR: $($_.Exception.Message)" -ForegroundColor Red
  Write-Host "Log file: $Log" -ForegroundColor Yellow
  Stop-Transcript | Out-Null
  exit 1
}
finally {
  try { Stop-Transcript | Out-Null } catch {}
}
