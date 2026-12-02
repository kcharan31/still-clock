param([string]$JdkDir='', [string]$BuildToolsDir='', [string]$AndroidJar='', [string]$BuildDir='', [string]$ApkPath='', [string]$KeyStore='')
$ErrorActionPreference='Stop'
$sourceRoot=$PSScriptRoot
$workspace=Split-Path (Split-Path $sourceRoot -Parent) -Parent
if(-not $JdkDir){$JdkDir=(Get-ChildItem "$workspace\work\toolchain\jdk" -Directory | Select-Object -First 1).FullName}
if(-not $BuildToolsDir){$BuildToolsDir=(Get-ChildItem "$workspace\work\toolchain\build-tools" -Directory | Select-Object -First 1).FullName}
if(-not $AndroidJar){$AndroidJar=(Get-ChildItem "$workspace\work\toolchain\platform" -Filter android.jar -Recurse | Select-Object -First 1).FullName}
if(-not $BuildDir){$BuildDir="$workspace\work\stillclock-build"}
if(-not $ApkPath){$ApkPath=Join-Path (Split-Path $sourceRoot -Parent) 'StillClock.apk'}
if(-not $KeyStore){$KeyStore="$workspace\work\stillclock-signing.jks"}
$java=Join-Path $JdkDir 'bin\java.exe';$javac=Join-Path $JdkDir 'bin\javac.exe';$jar=Join-Path $JdkDir 'bin\jar.exe';$keytool=Join-Path $JdkDir 'bin\keytool.exe'
foreach($file in @($java,$javac,$jar,$keytool,$AndroidJar,(Join-Path $BuildToolsDir 'aapt2.exe'))){if(-not(Test-Path -LiteralPath $file)){throw "Missing build tool: $file"}}
New-Item -ItemType Directory -Path $BuildDir,"$BuildDir\generated","$BuildDir\classes","$BuildDir\dex" -Force | Out-Null
function CheckExit([string]$stage){if($LASTEXITCODE -ne 0){throw "$stage failed ($LASTEXITCODE)"}}
$main=Join-Path $sourceRoot 'app\src\main'
New-Item -ItemType Directory -Path "$BuildDir\resources" -Force | Out-Null
Get-ChildItem -LiteralPath "$BuildDir\resources" -Filter "*.flat" -File | Remove-Item
foreach($resource in (Get-ChildItem "$main\res" -File -Recurse)) { & "$BuildToolsDir\aapt2.exe" compile $resource.FullName -o "$BuildDir\resources";CheckExit 'Resources' }
$resourceArgs=@();foreach($flat in (Get-ChildItem "$BuildDir\resources" -Filter '*.flat')){$resourceArgs+=$flat.FullName}
& "$BuildToolsDir\aapt2.exe" link -o "$BuildDir\unsigned.apk" -I $AndroidJar --manifest "$main\AndroidManifest.xml" -A "$main\assets" --java "$BuildDir\generated" --min-sdk-version 24 --target-sdk-version 28 @resourceArgs
if($LASTEXITCODE -eq -1073741819){& node "$sourceRoot\tools\repair-zip.cjs" "$BuildDir\unsigned.apk";CheckExit 'Validated resource archive recovery'}else{CheckExit 'Resource linking'}
$sources=@(Get-ChildItem "$main\java","$BuildDir\generated" -Filter '*.java' -Recurse | Where-Object {$_.FullName -ne "$BuildDir\generated\R.java"} | ForEach-Object {'"'+($_.FullName -replace '\\','/')+'"'})
[IO.File]::WriteAllLines("$BuildDir\java-sources.txt",[string[]]$sources,(New-Object Text.UTF8Encoding($false)))
& $javac -encoding UTF-8 -source 8 -target 8 -classpath $AndroidJar -d "$BuildDir\classes" "@$BuildDir\java-sources.txt";CheckExit 'Java compilation'
& $jar cf "$BuildDir\classes.jar" -C "$BuildDir\classes" .;CheckExit 'Class archive'
& $java -cp "$BuildToolsDir\lib\d8.jar" com.android.tools.r8.D8 --release --min-api 24 --lib $AndroidJar --output "$BuildDir\dex" "$BuildDir\classes.jar";CheckExit 'Dex compilation'
& $jar uf "$BuildDir\unsigned.apk" -C "$BuildDir\dex" classes.dex;CheckExit 'Dex packaging'
& "$BuildToolsDir\zipalign.exe" -f 4 "$BuildDir\unsigned.apk" "$BuildDir\aligned.apk"
if($LASTEXITCODE -eq -1073741819){& node "$sourceRoot\tools\repair-zip.cjs" "$BuildDir\aligned.apk";CheckExit 'Validated aligned archive recovery'}else{CheckExit 'Zip alignment'}
if(-not(Test-Path -LiteralPath $KeyStore)){
 & $keytool -genkeypair -keystore $KeyStore -storetype JKS -storepass stillclock-local -keypass stillclock-local -alias stillclock -keyalg RSA -keysize 2048 -validity 10000 -dname 'CN=Still Clock Local Build';CheckExit 'Local signing key'
}
& $java -jar "$BuildToolsDir\lib\apksigner.jar" sign --ks $KeyStore --ks-key-alias stillclock --ks-pass pass:stillclock-local --key-pass pass:stillclock-local --v1-signing-enabled true --v2-signing-enabled true --out $ApkPath "$BuildDir\aligned.apk";CheckExit 'APK signing'
& $java -jar "$BuildToolsDir\lib\apksigner.jar" verify --verbose $ApkPath;CheckExit 'Signature verification'
& "$BuildToolsDir\aapt.exe" dump badging $ApkPath | Select-Object -First 8;CheckExit 'APK metadata'
Get-Item -LiteralPath $ApkPath | Select-Object Name,Length
Get-FileHash -LiteralPath $ApkPath -Algorithm SHA256 | Select-Object Hash
