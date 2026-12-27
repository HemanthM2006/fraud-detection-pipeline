param([Parameter(Mandatory)][string]$Serial)
$ErrorActionPreference = 'Stop'
$adb = "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
& "$PSScriptRoot/../testkit/Prepare-Whisper.ps1"
foreach ($name in 'silero_vad.onnx','tokens.txt','encoder.onnx','decoder.onnx') {
    $source = (Resolve-Path "$PSScriptRoot/../build/whisper/$name").Path
    $expected = (Get-FileHash -LiteralPath $source).Hash
    function Get-InstalledHash {
        (& $adb -s $Serial shell run-as com.scamcallguard.demo sha256sum "files/$name" | Out-String).Split(' ')[0]
    }
    if ((Get-InstalledHash) -eq $expected) { continue }
    $info = [Diagnostics.ProcessStartInfo]::new($adb)
    foreach ($arg in '-s',$Serial,'exec-in',"run-as com.scamcallguard.demo sh -c 'cat > files/$name'") {
        $info.ArgumentList.Add($arg)
    }
    $info.UseShellExecute = $false
    $info.CreateNoWindow = $true
    $info.RedirectStandardInput = $true
    $p = [Diagnostics.Process]::Start($info)
    $stream = [IO.File]::OpenRead($source)
    try { $stream.CopyTo($p.StandardInput.BaseStream) }
    finally { $stream.Dispose(); $p.StandardInput.Close() }
    $p.WaitForExit()
    if ($p.ExitCode -ne 0 -or (Get-InstalledHash) -ne $expected) { throw "Failed to verify $name" }
    Write-Output "Installed $name"
}
