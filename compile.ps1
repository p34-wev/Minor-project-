$src = Join-Path $PSScriptRoot 'src'
$out = Join-Path $PSScriptRoot 'out'
New-Item -ItemType Directory -Path $out -Force | Out-Null
$javac = $null
if ($env:JAVA_HOME) {
    $candidate = Join-Path $env:JAVA_HOME 'bin\javac.exe'
    if (Test-Path -LiteralPath $candidate) {
        $javac = $candidate
    }
}
if (-not $javac) {
    $candidate = Join-Path $env:ProgramFiles 'Java\jdk17\bin\javac.exe'
    if (Test-Path -LiteralPath $candidate) {
        $javac = $candidate
    }
}
if (-not $javac) {
    $command = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($null -eq $command) {
        $command = Get-Command javac -ErrorAction SilentlyContinue
    }
    if ($null -eq $command) {
        throw "Could not find javac.exe. Install JDK 17 or set JAVA_HOME to a JDK."
    }
    $javac = $command.Source
}
$files = Get-ChildItem "$src\*.java" | ForEach-Object { $_.FullName }
$result = & $javac --release 11 -d $out @files 2>&1
$exitCode = $LASTEXITCODE
if ($exitCode -ne 0) {
    $result
    throw "Java compilation failed with exit code $exitCode."
}
$result
Write-Host "Compile successful."
