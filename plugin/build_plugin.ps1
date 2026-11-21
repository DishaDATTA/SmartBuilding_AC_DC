$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$srcDir = Join-Path $root "src"
$resDir = Join-Path $root "resources"
$buildDir = Join-Path $root "build"
$classesDir = Join-Path $buildDir "classes"
$sh3dJar = "C:\Program Files (x86)\Sweet Home 3D\lib\SweetHome3D.jar"
$outPlugin = Join-Path $buildDir "SmartBuildingSim.sh3p"
$pluginsDir = "$env:APPDATA\eTeks\Sweet Home 3D\plugins"

if (-not (Test-Path $sh3dJar)) {
    throw "SweetHome3D.jar not found at: $sh3dJar"
}

if (Test-Path $classesDir) { Remove-Item -Recurse -Force $classesDir }
New-Item -ItemType Directory -Force -Path $classesDir | Out-Null

$javaFiles = Get-ChildItem -Path $srcDir -Recurse -Filter "*.java" | Select-Object -ExpandProperty FullName
Write-Host "Compiling $($javaFiles.Count) Java file(s)..."
& javac --release 8 -encoding UTF-8 -cp $sh3dJar -d $classesDir $javaFiles
if ($LASTEXITCODE -ne 0) { throw "javac compilation failed" }

Copy-Item -Path (Join-Path $resDir "ApplicationPlugin.properties") -Destination $classesDir -Force

Write-Host "Packaging $outPlugin..."
if (Test-Path $outPlugin) { Remove-Item -Force $outPlugin }
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip = [System.IO.Compression.ZipFile]::Open($outPlugin, [System.IO.Compression.ZipArchiveMode]::Create)
try {
    $prefixLen = $classesDir.TrimEnd('\').Length + 1
    Get-ChildItem -Path $classesDir -Recurse -File | ForEach-Object {
        $entryName = $_.FullName.Substring($prefixLen).Replace('\', '/')
        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $_.FullName, $entryName) | Out-Null
    }
} finally {
    $zip.Dispose()
}

if (-not (Test-Path $pluginsDir)) { New-Item -ItemType Directory -Force -Path $pluginsDir | Out-Null }
Copy-Item -Path $outPlugin -Destination (Join-Path $pluginsDir "SmartBuildingSim.sh3p") -Force
Write-Host "Deployed to $pluginsDir\SmartBuildingSim.sh3p"

# Build & deploy platform-wide Smart Sensors & Actuators Furniture Library (.sh3f)
$libScript = Join-Path $root "build_furniture_library.py"
$outSh3f = Join-Path $buildDir "SmartBuildingDevices.sh3f"
$furnitureDir = "$env:APPDATA\eTeks\Sweet Home 3D\furniture"
if (Test-Path $libScript) {
    Write-Host "Building SmartBuildingDevices.sh3f furniture library..."
    & python $libScript
    if ($LASTEXITCODE -ne 0) { throw "build_furniture_library.py failed" }
    if (-not (Test-Path $furnitureDir)) { New-Item -ItemType Directory -Force -Path $furnitureDir | Out-Null }
    Copy-Item -Path $outSh3f -Destination (Join-Path $furnitureDir "SmartBuildingDevices.sh3f") -Force
    Write-Host "Deployed to $furnitureDir\SmartBuildingDevices.sh3f"
}
