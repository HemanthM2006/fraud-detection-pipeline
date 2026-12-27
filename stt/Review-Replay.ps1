param([Parameter(Mandatory)][string]$Serial,[Parameter(Mandatory)][string]$Wav)
$ErrorActionPreference = 'Stop'
if ($Wav -notmatch '^[0-9]+-SPEAKER-MIXED\.wav$') { throw "Invalid fixture" }
$dir = (Resolve-Path "$PSScriptRoot/../build/phone-trial").Path
if (!(Test-Path "$dir/$Wav")) { throw 'Missing local WAV' }
$adb = "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
$rows = & $adb -s $Serial exec-out run-as com.scamcallguard.demo cat cache/review.transcript.tsv
if ($LASTEXITCODE -ne 0) { throw 'No replay result' }
$page = @'
<!doctype html><meta charset=utf-8><meta name=viewport content="width=device-width, initial-scale=1">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; media-src 'self' file:; style-src 'unsafe-inline'; script-src 'unsafe-inline'">
<title>Private speech review</title>
<style>body{background:#f3f6fc;color:#122445;max-width:850px;margin:auto;padding:24px;font:17px/1.5 system-ui}header{position:sticky;top:0;background:#122445;color:white;padding:16px;border-radius:16px}audio{width:100%}button{border:0;background:#d8e5ff;border-radius:10px;color:#123;padding:12px;cursor:pointer}article{display:grid;grid-template-columns:150px 1fr;align-items:center;gap:16px;background:white;padding:16px;margin:8px 0;border-radius:15px}article.active{background:#ccf4e6}input{width:74px;font:inherit}span{font-weight:bold}label{display:inline-block;margin:5px}</style>
<h1>Clip R · MIXED</h1><p>Private offline replay · Normalizer unverified. Play the full clip to catch words absent from the transcript. Click a timestamp to replay that passage. Count omitted words against actual spoken words for each voice you can identify. Leave uncertain words out of both counts. Rate substitutions separately when judging overall accuracy.</p>
<header><audio id="player" controls src="WAVNAME"></audio>
<div id="ratings"></div></header>
<script>
for(const name of ['You','Caller']){
 const row=document.createElement('div')
 row.innerHTML='<b>'+name+'</b> <label>Spoken <input type=number min=0></label><label> Missed <input type=number min=0></label> <span></span>'
 row.oninput=()=>{let [total,miss]=Array.from(row.querySelectorAll('input'),i=>i.valueAsNumber)
 row.querySelector('span').textContent=Number.isInteger(total)&&total>0&&Number.isInteger(miss)&&miss>=0&&miss<=total?(100*miss/total).toFixed(1)+'% missed':'Check counts'}
 document.querySelector('#ratings').append(row)
}
const audio=document.querySelector('audio')
audio.ontimeupdate=()=>document.querySelectorAll('article').forEach(r=>r.classList.toggle('active',audio.currentTime>=+r.dataset.s&&audio.currentTime<+r.dataset.e))
</script>
'@
$page = $page.Replace('WAVNAME',$Wav)
foreach ($row in $rows) {
    if ($row -notmatch '^(\d+)\t(\d+)\t(.+)$') { throw 'Unexpected replay format' }
    $s = [long]$Matches[1]/1000
    $e = [long]$Matches[2]/1000
    $safe = [Net.WebUtility]::HtmlEncode($Matches[3])
    $page += "<article data-s='$s' data-e='$e'><button onclick='audio.currentTime=$s;audio.play()'>$s – $e s</button><div>$safe</div></article>"
}
$path = "$dir/review.transcript.html"
$page | Set-Content -Encoding utf8 $path
Write-Output "Local review · $(@($rows).Count) segments"
Start-Process -FilePath $path
