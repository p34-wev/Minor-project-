$projectDirectory = $PSScriptRoot
$jarPath = Join-Path $projectDirectory 'PasswordGeneratorV2.jar'
$javaw = Join-Path $projectDirectory 'src\oracleJdk-27\bin\javaw.exe'
if (-not (Test-Path -LiteralPath $javaw)) {
    if ($env:JAVA_HOME) {
        $candidate = Join-Path $env:JAVA_HOME 'bin\javaw.exe'
        if (Test-Path -LiteralPath $candidate) {
            $javaw = $candidate
        } else {
            $javaw = $null
        }
    } else {
        $javaw = $null
    }
}
if (-not $javaw) {
    $command = Get-Command javaw.exe -ErrorAction SilentlyContinue
    if ($null -eq $command) {
        throw "Could not find javaw.exe. Include the bundled JDK or set JAVA_HOME."
    }
    $javaw = $command.Source
}

$WshShell = New-Object -comObject WScript.Shell
$Shortcut = $WshShell.CreateShortcut("$env:USERPROFILE\Desktop\Password Generator v2.lnk")
$Shortcut.TargetPath = $javaw
$Shortcut.Arguments = "-jar `"$jarPath`""
$Shortcut.WorkingDirectory = $projectDirectory
$Shortcut.Description = "Password Generator v2 - Secure Password Tool"
$Shortcut.Save()
Write-Host "Desktop shortcut created successfully!"
