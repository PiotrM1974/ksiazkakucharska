#requires -Version 7.3
[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidateLength(3,240)][string]$Note,
    [string]$Python = 'python',
    [string]$Gradle = 'gradle',
    [string]$KeyStore = $env:COOKBOOK_KEYSTORE,
    [string]$KeyAlias = 'androiddebugkey'
)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
Push-Location (Split-Path $PSScriptRoot)
try {
    if ((git branch --show-current) -ne 'main' -or
        (git remote get-url --push origin) -ne 'https://github.com/PiotrM1974/ksiazkakucharska.git') { throw 'Sprawdź repozytorium i gałąź main.' }
    if (git diff --cached --name-only) { throw 'Indeks zawiera inne zmiany. Sprawdź git status.' }
    if (!$env:COOKBOOK_SIGN_PASSWORD -or !$KeyStore) { throw 'Brak lokalnego klucza lub hasła.' }
    $java = "$env:JAVA_HOME/bin/java.exe"
    $cfg = Get-Content app/build.gradle.kts -Raw
    $code = [int]([regex]::Match($cfg, 'versionCode\s*=\s*(\d+)').Groups[1].Value)
    $version = [regex]::Match($cfg, 'versionName\s*=\s*"([0-9.]+)"').Groups[1].Value
    $oldCode = 0
    if (Test-Path updates/stable.json) {
        $raw = (Get-Content updates/stable.json -Raw | ConvertFrom-Json).payload
        $previous = [Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($raw)) | ConvertFrom-Json
        $oldCode = $previous.code
    }
    if (!$version -or $code -lt $oldCode) { throw 'Sprawdź wersję.' }
    $app = $code -gt $oldCode
    $paths = @('app/src','app/schemas','app/build.gradle.kts','web-preview','tools','README.md','.gitattributes',
        'build.gradle.kts','gradle','gradle.properties','settings.gradle.kts',':(glob)catalog-staging/*.json')
    if (!$app) {
        # Compare with the last shipped APK, including changes already committed on main.
        $inputs = @('app/src/main','app/build.gradle.kts','gradle','build.gradle.kts','settings.gradle.kts','gradle.properties')
        $changes = @(git diff --name-only --no-renames $previous.app.ref -- @inputs)
        $changes += @(git ls-files --others --exclude-standard -- @inputs)
        if ($changes | Where-Object { $_ -notmatch '^app/src/main/(assets/|resources/portion-rules\.json$)' }) {
            throw 'Dla zmian aplikacji zwiększ versionCode i versionName.'
        }
    }
    New-Item build -ItemType Directory -Force | Out-Null
    node catalog-staging/export-catalog-rules.js --check
    node --test app/src/test/room-shopping-migration.cjs web-preview/tests/*.test.js > build/test-web.txt
    node catalog-staging/media/check-step-assignment-sync.js
    node catalog-staging/media/check-gallery-order.js
    node catalog-staging/media/verify-step-media-integrity.js
    $sign = (Get-ChildItem "$env:ANDROID_HOME/build-tools" -Recurse -Filter apksigner.bat | Sort-Object FullName | Select-Object -Last 1).FullName
    if ($app) {
        & $Python tools/channel.py bootstrap
        & $Gradle --offline --console=plain '-Dorg.gradle.jvmargs=-Xmx1792m -XX:MaxMetaspaceSize=768m -Dfile.encoding=UTF-8' :app:testDebugUnitTest :app:assembleRelease :app:lintRelease > build/test-android.txt
        $apk = "build/Ksiazka-Kucharska-$version.apk"
        & $sign sign --ks $KeyStore --ks-key-alias $KeyAlias --ks-pass env:COOKBOOK_SIGN_PASSWORD --out $apk app/build/outputs/apk/release/app-release-unsigned.apk
        $cert = & $sign verify --print-certs $apk
        if (!($cert -match '2a0bd45ed399671a2e1f095850de6ae27a49e0664fa008eafe0faa3fa2ae6b63')) { throw 'Nieprawidłowy podpis' }
        & $Python tools/channel.py pack $apk
    } else {
        & $Python tools/channel.py catalog
    }
    & $Python tools/channel.py stage
    git add -u -- catalog-staging
    git add -- @paths updates/android.json updates/android.pack updates/content.json
    $staged = git diff --cached --name-only
    if ($staged | Where-Object { $_ -match '(?i)(\.keystore|\.jks|\.pem|\.key|\.env|local\.properties|credentials|\.apk$)' }) {
        throw 'Sprawdź zakres zmian przed publikacją.'
    }
    if ($staged) { git commit -q -m "$version – $Note" }
    elseif (!$app -and (Get-FileHash updates/content.json).Hash -eq $previous.content) {
        throw 'Brak zmian aplikacji i katalogu do wydania.'
    }
    $ref = git rev-parse HEAD
    & $Python tools/channel.py manifest $ref $code $version ([DateTimeOffset]::UtcNow.ToUnixTimeSeconds()) $Note
    & $java '-Dfile.encoding=UTF-8' tools/SignChannel.java $KeyStore $KeyAlias
    git add -- updates/stable.json
    git commit -q -m "Podpisz aktualizację $version ($ref)"
    git push origin HEAD:main
    $head = git rev-parse HEAD
    if ((git ls-remote origin refs/heads/main) -notmatch "^$head\s") { throw 'Nie potwierdzono publikacji.' }
    Write-Output "GitHub main $head"
} finally {
    Pop-Location
}
