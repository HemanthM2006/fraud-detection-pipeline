# Downloads only model files to this PC. The Android application never fetches speech models.
$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$folder = Join-Path $PSScriptRoot '../build/whisper'
New-Item -ItemType Directory -Force -Path $folder | Out-Null
$base = 'https://huggingface.co/parismitaglobalsolutions/indicconformer-sherpa-onnx/resolve/9721eb71eea141fae0982cfcdb9dd2e3d4953c4a/hi-hinglish-swift'
$hashes = @{
    'tokens.txt' = 'B34B360DBB493E781E479794586D661700670D65564001F23024971D1F2FA126'
    'encoder.int8.onnx' = '817F10919051BA8C784935A54DA22683FCEEFD45A8C3547E68369204FC36C5FF'
    'decoder.int8.onnx' = '19E88530A38A00AF1744BC2C9340E72D4687F017E19B37B1B6C69C2B5128FC12'
}
foreach ($name in $hashes.Keys) {
    $file = Join-Path $folder $name.Replace('.int8','')
    if (!(Test-Path -LiteralPath $file) -or (Get-FileHash -LiteralPath $file).Hash -ne $hashes[$name]) {
        Invoke-WebRequest -UseBasicParsing -Uri "$base/$name" -OutFile $file
    }
    if ((Get-FileHash -LiteralPath $file).Hash -ne $hashes[$name]) { throw "Invalid checksum for $name" }
    Write-Output "Verified $name"
}
