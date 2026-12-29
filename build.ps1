$ErrorActionPreference = 'Stop'
$sdk = $env:ANDROID_HOME
if (-not $sdk) { $sdk = Join-Path $env:LOCALAPPDATA 'Android/Sdk' }
$jdk = $env:JAVA_HOME
if (-not $jdk) { $jdk = Join-Path $env:ProgramFiles 'Android/Android Studio/jbr' }
$tools = Get-ChildItem (Join-Path $sdk 'build-tools') -Directory | Sort-Object Name -Descending | Select-Object -First 1
$platform = Get-ChildItem (Join-Path $sdk 'platforms') -Directory | Sort-Object Name -Descending | Select-Object -First 1
$androidJar = Join-Path $platform.FullName 'android.jar'

function Invoke-BuildTool($executable, $arguments) {
    & $executable @arguments
    if ($LASTEXITCODE -ne 0) { throw "Build tool failed: $executable ($LASTEXITCODE)" }
}

$previousJava = $env:JAVA_HOME
Push-Location $PSScriptRoot
try {
    $env:JAVA_HOME = $jdk
    New-Item -ItemType Directory -Force build, build/classes, build/dex | Out-Null
    Invoke-BuildTool "$jdk/bin/javac.exe" @('--release', '8', '-encoding', 'UTF-8', '-cp', $androidJar, '-d', 'build/classes', 'src/MainActivity.java', 'src/Shoe.java')
    $classes = @(Get-ChildItem build/classes -Recurse -Filter '*.class' | Select-Object -ExpandProperty FullName)
    Invoke-BuildTool "$($tools.FullName)/d8.bat" (@('--min-api', '23', '--lib', $androidJar, '--output', 'build/dex') + $classes)
    Invoke-BuildTool "$($tools.FullName)/aapt2.exe" @('compile', '--dir', 'res', '-o', 'build/resources.zip')
    Invoke-BuildTool "$($tools.FullName)/aapt2.exe" @('link', '-I', $androidJar, '--manifest', 'AndroidManifest.xml', '-o', 'build/unsigned.apk', 'build/resources.zip')
    Invoke-BuildTool "$jdk/bin/jar.exe" @('uf', 'build/unsigned.apk', '-C', 'build/dex', 'classes.dex')
    Invoke-BuildTool "$($tools.FullName)/zipalign.exe" @('-f', '4', 'build/unsigned.apk', 'build/aligned.apk')
    if (-not (Test-Path 'build/debug.keystore')) {
        Invoke-BuildTool "$jdk/bin/keytool.exe" @('-genkeypair', '-keystore', 'build/debug.keystore', '-storepass', 'android', '-keypass', 'android', '-alias', 'androiddebugkey', '-dname', 'CN=Android Debug', '-keyalg', 'RSA', '-keysize', '2048', '-validity', '10000')
    }
    Invoke-BuildTool "$($tools.FullName)/apksigner.bat" @('sign', '--ks', 'build/debug.keystore', '--ks-pass', 'pass:android', '--out', 'build/BJCounter.apk', 'build/aligned.apk')
    Invoke-BuildTool "$($tools.FullName)/apksigner.bat" @('verify', 'build/BJCounter.apk')
    Copy-Item -LiteralPath 'build/BJCounter.apk' -Destination 'BJCounter.apk'
    Get-Item BJCounter.apk | Select-Object FullName, Length
} finally {
    $env:JAVA_HOME = $previousJava
    Pop-Location
}
