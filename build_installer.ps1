$ErrorActionPreference = 'Stop'

function Find-JdkTool {
    param(
        [string]$ToolName,
        [string[]]$CandidateDirectories
    )

    foreach ($directory in $CandidateDirectories) {
        if ([string]::IsNullOrWhiteSpace($directory)) {
            continue
        }

        $candidate = Join-Path $directory "$ToolName.exe"
        if (Test-Path -LiteralPath $candidate) {
            return (Resolve-Path -LiteralPath $candidate).Path
        }
    }

    $command = Get-Command "$ToolName.exe" -ErrorAction SilentlyContinue
    if ($null -eq $command) {
        $command = Get-Command $ToolName -ErrorAction SilentlyContinue
    }
    if ($null -ne $command) {
        return $command.Source
    }

    throw "Could not find $ToolName.exe. Install JDK 17 or set JAVA_HOME to a JDK."
}

$candidateDirectories = @()
if ($env:JAVA_HOME) {
    $candidateDirectories += (Join-Path $env:JAVA_HOME 'bin')
}

$jpackageCommand = Get-Command 'jpackage.exe' -ErrorAction SilentlyContinue
if ($null -eq $jpackageCommand) {
    $jpackageCommand = Get-Command jpackage -ErrorAction SilentlyContinue
}
if ($null -ne $jpackageCommand) {
    $candidateDirectories += (Split-Path -Parent $jpackageCommand.Source)
}

$javac = Find-JdkTool -ToolName 'javac' -CandidateDirectories $candidateDirectories
$jar = Find-JdkTool -ToolName 'jar' -CandidateDirectories $candidateDirectories
$jpackage = Find-JdkTool -ToolName 'jpackage' -CandidateDirectories $candidateDirectories

$projectDirectory = $PSScriptRoot
$sourceDirectory = Join-Path $projectDirectory 'src'
$manifest = Join-Path $projectDirectory 'MANIFEST.MF'
$distributionDirectory = Join-Path $projectDirectory 'dist'
$archiveName = "PasswordGeneratorV2-Windows-$(Get-Date -Format 'yyyyMMdd-HHmmss').zip"
$archivePath = Join-Path $distributionDirectory $archiveName
$temporaryDirectory = Join-Path ([IO.Path]::GetTempPath()) "PasswordGeneratorV2-$([guid]::NewGuid().ToString('N'))"

if (-not (Test-Path -LiteralPath $manifest)) {
    throw "Application manifest was not found: $manifest"
}

New-Item -ItemType Directory -Path $temporaryDirectory | Out-Null
try {
    $classesDirectory = Join-Path $temporaryDirectory 'classes'
    $inputDirectory = Join-Path $temporaryDirectory 'input'
    $imageDirectory = Join-Path $temporaryDirectory 'image'
    $packageDirectory = Join-Path $temporaryDirectory 'package'
    New-Item -ItemType Directory -Path $classesDirectory, $inputDirectory, $imageDirectory, $packageDirectory | Out-Null

    $sources = @(Get-ChildItem -LiteralPath $sourceDirectory -Filter '*.java' -File)
    if ($sources.Count -eq 0) {
        throw "No Java source files were found in $sourceDirectory"
    }

    $compileArguments = @('--release', '11', '-encoding', 'UTF-8', '-d', $classesDirectory) + @($sources | ForEach-Object { $_.FullName })
    & $javac @compileArguments
    if ($LASTEXITCODE -ne 0) {
        throw "Java compilation failed with exit code $LASTEXITCODE."
    }

    $jarPath = Join-Path $inputDirectory 'PasswordGeneratorV2.jar'
    $jarArguments = @('cfm', $jarPath, $manifest, '-C', $classesDirectory, '.')
    & $jar @jarArguments
    if ($LASTEXITCODE -ne 0) {
        throw "JAR creation failed with exit code $LASTEXITCODE."
    }

    $packageArguments = @(
        '--type', 'app-image',
        '--name', 'PasswordGeneratorV2',
        '--input', $inputDirectory,
        '--main-jar', 'PasswordGeneratorV2.jar',
        '--main-class', 'Main',
        '--dest', $imageDirectory,
        '--app-version', '2.0.0'
    )
    & $jpackage @packageArguments
    if ($LASTEXITCODE -ne 0) {
        throw "Application packaging failed with exit code $LASTEXITCODE."
    }

    $applicationImage = Join-Path $imageDirectory 'PasswordGeneratorV2'
    if (-not (Test-Path -LiteralPath (Join-Path $applicationImage 'PasswordGeneratorV2.exe'))) {
        throw "The packaged application executable was not created."
    }

    Copy-Item -LiteralPath (Join-Path $projectDirectory 'Install.ps1') -Destination $applicationImage
    Copy-Item -LiteralPath $applicationImage -Destination (Join-Path $packageDirectory 'PasswordGeneratorV2') -Recurse
    Copy-Item -LiteralPath (Join-Path $projectDirectory 'Install.ps1') -Destination $packageDirectory
    Copy-Item -LiteralPath (Join-Path $projectDirectory 'Install.bat') -Destination $packageDirectory

    New-Item -ItemType Directory -Path $distributionDirectory -Force | Out-Null
    Compress-Archive -Path (Join-Path $packageDirectory '*') -DestinationPath $archivePath -Force
    Write-Output "Installer package created: $archivePath"
}
finally {
    Remove-Item -LiteralPath $temporaryDirectory -Recurse -Force
}
