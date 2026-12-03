# Builds sala-giochi.apk with the Android SDK tools directly. Needs a JDK on PATH and the SDK below.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$sdk = "$env:LOCALAPPDATA\Android\Sdk"
$bt = "$sdk\build-tools\36.0.0"
$jar = "$sdk\platforms\android-36\android.jar"
function Run {
    $rest = @($args[1..($args.Count - 1)] | ForEach-Object { $_ }) # flattens file lists
    & $args[0] @rest
    if ($LASTEXITCODE) { throw "failed: $($args[0])" }
}

if (Test-Path build) { Remove-Item -Recurse -Force build }
New-Item -ItemType Directory build\classes, build\dex, build\test | Out-Null
$src = 'src\com\salagiochi'

# Rule checks: no Android classes needed.
Run javac -nowarn --release 11 -d build\test "$src\Game.java" "$src\Games.java" "$src\Fiori.java" "$src\Jigsaw.java" "$src\Colori.java" "$src\Regions.java" "$src\Scala.java" "$src\Canasta.java" "$src\Burraco.java" "$src\Scopa.java" "$src\Ramino.java" "$src\Tavolo.java" "$src\Parole.java" "$src\Words.java" "$src\Clues.java" "$src\Rules.java" "$src\Room.java" "$src\Mesh.java" "$src\Quests.java" test\Check.java
Run java -ea -cp build\test com.salagiochi.Check

Run "$bt\aapt2.exe" compile --dir res -o build\res.zip
$sources = (Get-ChildItem "$src\*.java").FullName
Run "$bt\aapt2.exe" link -I $jar --manifest AndroidManifest.xml --min-sdk-version 23 --target-sdk-version 36 --version-code 1 --version-name 1.0 -A assets -0 wav -o build\base.apk build\res.zip
Run javac -nowarn --release 11 -cp $jar -d build\classes $sources
Run "$bt\d8.bat" --release --lib $jar --min-api 23 --output build\dex (Get-ChildItem -Recurse build\classes -Filter *.class).FullName
Push-Location build\dex
Run "$bt\aapt.exe" add ..\base.apk classes.dex
Pop-Location
Run "$bt\zipalign.exe" -f -p 4 build\base.apk build\aligned.apk

# Same key every build, so new versions install over old ones and saved games survive.
if (-not (Test-Path sala-giochi.jks)) {
    Run keytool -genkeypair -keystore sala-giochi.jks -storepass android -keypass android -alias carte -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Sala Giochi"
}
Run "$bt\apksigner.bat" sign --ks sala-giochi.jks --ks-pass pass:android --out sala-giochi.apk build\aligned.apk
Get-Item sala-giochi.apk | Select-Object Name, Length
