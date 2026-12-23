param([string]$ProjectRoot = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path)

$ErrorActionPreference = 'Stop'

$photoId = 'polish-pierogi-ruskie-01'
$photo = [ordered]@{
    status = 'Zebrano — gotowe zdjęcie bezpłatne'
    path = 'media/images/pexels-polish-pierogi-37616026.jpg'
    source = 'https://www.pexels.com/photo/close-up-of-traditional-polish-pierogi-on-plate-37616026/'
    author = 'Anh Nguyen'
    license = 'Pexels License; Free download'
    sha256 = '949EBA7F49A4BF233E7D703CC7C9FDF7CD51A776A1636628D2558844074CA41D'
    usage = 'Zdjęcie poglądowe pierogów z cebulką i śmietaną; wariant ruskich, bez potwierdzenia składu farszu ze zdjęcia.'
}
$photoMap = @{
    'bonus-airfryer-apple-cinnamon-tarts' = [ordered]@{ status='Zebrano — gotowe zdjęcie bezpłatne'; path='media/images/pexels-apple-tart-37126042.jpeg'; source='https://www.pexels.com/photo/freshly-baked-apple-tart-in-glass-pie-dish-37126042/'; author='Yana Kuyan'; license='Pexels License; Free download'; sha256=''; usage='Zdjęcie poglądowe tarty jabłkowej; pokazuje dużą tartę, nie osobne tartaletki ani urządzenie air fryer.' }
}

$recipes = [System.Collections.Generic.List[object]]::new()
# Reject duplicate built-ins before publishing to Android or the preview.
# All methods of preparing a dish belong under the same recipe ID.
$seenRecipeIds = @{}
$seenRecipeTitles = @{}
function Assert-UniqueCatalogRecipe($item) {
    $id = ([string]$item.id).Trim()
    $title = ([string]$item.title).ToLowerInvariant().Replace('ł','l').Normalize([Text.NormalizationForm]::FormD) -replace '[^\p{L}\p{Nd}]',''
    if (!$id -or !$title) { throw "Brak ID lub tytułu przepisu w katalogu ($id)." }
    if ($seenRecipeIds.ContainsKey($id)) { throw "Powtórzone ID przepisu $id." }
    if ($seenRecipeTitles.ContainsKey($title)) {
        throw "Powtórzony tytuł przepisu '$($item.title)' ($($seenRecipeTitles[$title]) i $id)."
    }
    $seenRecipeIds[$id] = $true
    $seenRecipeTitles[$title] = $id
}
foreach ($coreRecipe in (Get-Content -LiteralPath (Join-Path $ProjectRoot 'web-preview/data/recipes.json') -Raw | ConvertFrom-Json)) {
    Assert-UniqueCatalogRecipe $coreRecipe
}
$additionalPhotos = Join-Path $PSScriptRoot 'media/photo-assignments.json'
if (Test-Path $additionalPhotos) {
    foreach ($entry in (Get-Content $additionalPhotos -Raw | ConvertFrom-Json)) {
        $photoMap[$entry.recipeId] = $entry.photo
    }
}
foreach ($file in Get-ChildItem (Join-Path $PSScriptRoot '*.json') -File) {
    if ($file.Name -eq 'staged-recipes.json') { continue }
    $batch = Get-Content -LiteralPath $file.FullName -Raw | ConvertFrom-Json
    foreach ($recipe in @($batch.recipes)) {
        Assert-UniqueCatalogRecipe $recipe
        $recipe | Add-Member -NotePropertyName cuisine -NotePropertyValue $batch.cuisine -Force
        foreach ($variant in @($recipe.variants) + @($recipe.deviceVariants)) {
            if (-not $variant.stepTimersMinutes) { continue }
            foreach ($timer in $variant.stepTimersMinutes.PSObject.Properties) {
                if ($timer.Name -notmatch '^[1-9][0-9]*$' -or [int]$timer.Name -gt $variant.steps.Count -or
                    "$($timer.Value)" -notmatch '^[1-9][0-9]*$' -or
                    $variant.steps[[int]$timer.Name - 1] -notmatch "(?<![0-9])$($timer.Value) min") {
                    throw "Sprawdź minutnik w przepisie $($recipe.id), krok $($timer.Name)"
                }
            }
        }
        # Step media is now still illustrations only. Drop legacy video metadata
        # before it reaches either the Android asset catalog or web preview.
        if ($recipe.media) {
            foreach ($legacyProperty in @('stepVisuals', 'video', 'videos')) {
                $recipe.media.PSObject.Properties.Remove($legacyProperty)
            }
        }
        if ($recipe.id -eq $photoId) {
            if (-not $recipe.media) { $recipe | Add-Member -NotePropertyName media -NotePropertyValue ([pscustomobject]@{}) }
            $recipe.media | Add-Member -NotePropertyName dishPhoto -NotePropertyValue ([pscustomobject]$photo) -Force
        }
        if ($photoMap.ContainsKey($recipe.id)) {
            if (-not $recipe.media) { $recipe | Add-Member -NotePropertyName media -NotePropertyValue ([pscustomobject]@{}) }
            $p = $photoMap[$recipe.id]
            $p.sha256 = (Get-FileHash (Join-Path $ProjectRoot "catalog-staging/$($p.path)") -Algorithm SHA256).Hash
            $recipe.media | Add-Member -NotePropertyName dishPhoto -NotePropertyValue ([pscustomobject]$p) -Force
        }
        $recipes.Add($recipe)
        if ($recipe.media.dishPhoto.path) {
            $sourcePath = Join-Path $PSScriptRoot $recipe.media.dishPhoto.path
            foreach ($target in @('app/src/main/assets/recipes', 'web-preview/assets/recipes')) {
                $destination = Join-Path $ProjectRoot $target
                New-Item -ItemType Directory -Force -Path $destination | Out-Null
                Copy-Item -LiteralPath $sourcePath -Destination $destination -Force
            }
        }
    }
}

# Also copy licensed photos for the 27 active recipes that are outside staging.
foreach ($entry in $photoMap.GetEnumerator()) {
    $p = $entry.Value
    if (-not $p.path) { continue }
    $sourcePath = Join-Path $PSScriptRoot $p.path
    if (-not (Test-Path -LiteralPath $sourcePath)) { throw "Missing dish photo: $sourcePath" }
    foreach ($target in @('app/src/main/assets/recipes', 'web-preview/assets/recipes')) {
        $destination = Join-Path $ProjectRoot $target
        New-Item -ItemType Directory -Force -Path $destination | Out-Null
        Copy-Item -LiteralPath $sourcePath -Destination $destination -Force
    }
}

$catalog = [ordered]@{ format = 'ksiazkakucharska-staged-catalog'; version = 1; recipes = $recipes }
$json = ConvertTo-Json -InputObject $catalog -Depth 100
$assetDir = Join-Path $ProjectRoot 'app/src/main/assets'
New-Item -ItemType Directory -Force -Path $assetDir | Out-Null
Copy-Item -LiteralPath $additionalPhotos -Destination (Join-Path $assetDir 'photo-assignments.json') -Force
$stepPhotos = [System.Collections.Generic.List[object]]::new()
$stepPhotoAssignments = Join-Path $PSScriptRoot 'media/step-photo-assignments.json'
if (Test-Path $stepPhotoAssignments) {
    foreach ($asset in (Get-Content -LiteralPath $stepPhotoAssignments -Raw | ConvertFrom-Json)) {
        $sourcePath = Join-Path $PSScriptRoot $asset.path
        $hash = (Get-FileHash -LiteralPath $sourcePath -Algorithm SHA256).Hash
        foreach ($assignment in $asset.assignments) {
            $stepPhotos.Add([ordered]@{
                recipeId = $assignment.recipeId
                stepIndex = [int]$assignment.stepIndex
                deviceKind = $assignment.deviceKind
                variantId = $assignment.variantId
                path = "steps/$([System.IO.Path]::GetFileName($asset.path))"
                label = $assignment.label ?? $asset.label
                canvaMediaId = $asset.canvaMediaId
                dimensions = $asset.dimensions
                source = $asset.source
                author = $asset.author
                license = $asset.license
                sha256 = $hash
                usage = $asset.usage
            })
        }
        foreach ($target in @('app/src/main/assets/steps', 'web-preview/assets/steps')) {
            $destination = Join-Path $ProjectRoot $target
            New-Item -ItemType Directory -Force -Path $destination | Out-Null
            Copy-Item -LiteralPath $sourcePath -Destination $destination -Force
        }
    }
}
# The source manifest groups assignments by asset. Each step has its own sequence.
$queuePath = Join-Path $PSScriptRoot 'media/visual-review-queue.json'
if (Test-Path -LiteralPath $queuePath) {
    $galleryOrder = @{}
    foreach ($step in (Get-Content -LiteralPath $queuePath -Raw | ConvertFrom-Json).steps) {
        if ($step.gallery.Count -lt 2) { continue }
        $position = 0
        foreach ($frame in $step.gallery) {
            $filename = [IO.Path]::GetFileName($frame.path)
            $galleryOrder["$($step.key)|$filename"] = $position++
        }
    }
    $stepPhotos = @($stepPhotos | Sort-Object -Stable -Property recipeId, deviceKind, variantId, stepIndex, @{
        Expression = {
            $key = "$($_.recipeId)|$($_.deviceKind)|$($_.stepIndex)"
            if ($_.variantId) { $key += "|$($_.variantId)" }
            $galleryOrder["$key|$([IO.Path]::GetFileName($_.path))"] ?? [int]::MaxValue
        }
    })
}
$stepPhotoJson = ConvertTo-Json -InputObject @($stepPhotos) -Depth 20
Set-Content -LiteralPath (Join-Path $assetDir 'step-photo-assignments.json') -Value $stepPhotoJson -Encoding utf8NoBOM
Set-Content -LiteralPath (Join-Path $ProjectRoot 'web-preview/data/step-photo-assignments.js') -Value ("window.STEP_PHOTO_ASSIGNMENTS=" + (ConvertTo-Json -InputObject @($stepPhotos) -Depth 20 -Compress) + ';') -Encoding utf8NoBOM
Set-Content -LiteralPath (Join-Path $assetDir 'staged-recipes.json') -Value $json -Encoding utf8NoBOM
Set-Content -LiteralPath (Join-Path $ProjectRoot 'web-preview/data/staged-recipes.js') -Value ("window.STAGED_RECIPES=" + (ConvertTo-Json -InputObject $recipes -Depth 100 -Compress) + ';') -Encoding utf8NoBOM
Write-Output "Built staged catalog with $($recipes.Count) recipes."
