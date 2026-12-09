param(
    [switch]$Launch
)

$ErrorActionPreference = 'Stop'

$applicationName = 'PasswordGeneratorV2'
$executableName = 'PasswordGeneratorV2.exe'
$bundledApplication = Join-Path $PSScriptRoot $applicationName
if (Test-Path -LiteralPath (Join-Path $bundledApplication $executableName)) {
    $applicationDirectory = $bundledApplication
} elseif (Test-Path -LiteralPath (Join-Path $PSScriptRoot $executableName)) {
    $applicationDirectory = $PSScriptRoot
} else {
    throw "Packaged application was not found. Extract the complete Windows ZIP before installing."
}

$installDirectory = Join-Path $env:LOCALAPPDATA "Programs\$applicationName"
New-Item -ItemType Directory -Path $installDirectory -Force | Out-Null

$sourcePath = [IO.Path]::GetFullPath($applicationDirectory).TrimEnd('\')
$destinationPath = [IO.Path]::GetFullPath($installDirectory).TrimEnd('\')
if ($sourcePath -ine $destinationPath) {
    Copy-Item -Path (Join-Path $applicationDirectory '*') -Destination $installDirectory -Recurse -Force
}

$desktop = [Environment]::GetFolderPath('Desktop')
$shortcutPath = Join-Path $desktop 'Password Generator v2.lnk'
$shortcut = (New-Object -ComObject WScript.Shell).CreateShortcut($shortcutPath)
$shortcut.TargetPath = Join-Path $installDirectory $executableName
$shortcut.WorkingDirectory = $installDirectory
$shortcut.Description = 'Password Generator v2'
$shortcut.Save()

Write-Output "Password Generator v2 installed to $installDirectory"
Write-Output "A desktop shortcut was created at $shortcutPath"
if ($Launch) {
    Start-Process -FilePath (Join-Path $installDirectory $executableName)
    Write-Output "Opening Password Generator v2."
}
