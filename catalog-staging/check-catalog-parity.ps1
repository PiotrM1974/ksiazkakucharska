$ErrorActionPreference='Stop'
$libs='.gradle-cache/caches/modules-2/files-2.1'
$jdk='../Gnomek/.tools/jdk21/jdk-21.0.13.1+2/bin/java.exe'
$android=(Resolve-Path '../Gnomek/.tools/android-sdk/platforms/android-36/android.jar').Path
$jars=@('org.jetbrains.kotlin/kotlin-compiler-embeddable/2.2.20','org.jetbrains.kotlin/kotlin-stdlib/2.2.20','org.jetbrains.kotlin/kotlin-script-runtime/2.2.20','org.jetbrains.kotlin/kotlin-reflect/*','org.jetbrains.kotlinx/kotlinx-coroutines-core-jvm/*','org.jetbrains/annotations/*','org.json/json/*','junit/junit/*','org.hamcrest/hamcrest-core/*')
$cp=(($jars | ForEach-Object { (Get-ChildItem "$libs/$_/*/*.jar" | Select-Object -First 1).FullName }) -join ';')+';'+$android
$k='app/src/main/java/pl/ksiazkakucharska'
$t='app/src/test/kotlin/pl/ksiazkakucharska'
$src=Get-ChildItem "$k/domain/catalog/*.kt","$k/data/demo/*.kt","$k/domain/nutrition/*.kt","$k/domain/matching/RecipeMatcher.kt","$t/domain/catalog/*.kt","$t/domain/nutrition/*.kt"
& $jdk -cp $cp org.jetbrains.kotlin.cli.jvm.K2JVMCompiler -no-stdlib -no-reflect -cp $cp -d build/test-catalog-parity $src.FullName
if($LASTEXITCODE){exit $LASTEXITCODE}
& $jdk -cp "build/test-catalog-parity;$cp" org.junit.runner.JUnitCore pl.ksiazkakucharska.domain.catalog.RecipeCatalogFilterTest pl.ksiazkakucharska.domain.nutrition.CalorieEstimatorTest pl.ksiazkakucharska.domain.catalog.CatalogNormalizationTest
if($LASTEXITCODE){exit $LASTEXITCODE}
& $jdk '-Dfile.encoding=UTF-8' -cp "build/test-catalog-parity;$cp" catalog-staging/CatalogParity.java
if($LASTEXITCODE){exit $LASTEXITCODE}
node catalog-staging/check-catalog-rules.js --android
