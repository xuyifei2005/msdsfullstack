$ErrorActionPreference = 'Continue'
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
$root = 'D:\XUYIFEI\XUPROJECTS\msdsfullstack'
$fontDir = Join-Path $root 'msdsPC\ruoyi-MsdsPc-react\ruoyi-system\src\main\resources\fonts'
$imgDir  = Join-Path $root 'msdsPC\ruoyi-MsdsPc-react\ruoyi-system\src\main\resources\ghs'
New-Item -ItemType Directory -Force -Path $fontDir | Out-Null
New-Item -ItemType Directory -Force -Path $imgDir  | Out-Null

# ---- 1) 中文字体（Apache-2.0 Droid Sans Fallback，静态 TTF，PDFBox 可子集内嵌）----
$fontUrls = @(
  'https://cdn.jsdelivr.net/gh/google/fonts@main/apache/droidsansfallback/DroidSansFallbackFull.ttf',
  'https://cdn.jsdelivr.net/gh/google/fonts@main/ofl/notosanssc/NotoSansSC%5Bwght%5D.ttf'
)
$fontOut = Join-Path $fontDir 'DroidSansFallbackFull.ttf'
$fontOk = $false
foreach ($u in $fontUrls) {
  $tmp = $fontOut + '.dl'
  try {
    Invoke-WebRequest -Uri $u -OutFile $tmp -TimeoutSec 240 -UseBasicParsing
    $len = (Get-Item $tmp).Length
    "FONT_TRY $u bytes=$len"
    if ($len -gt 500000) { Move-Item -Force $tmp $fontOut; $fontOk = $true; "FONT_OK=$fontOut"; break }
  } catch { "FONT_FAIL $u : $($_.Exception.Message)" }
}
if (-not $fontOk) { "FONT_MISSING" }

# ---- 2) 象形图 PNG（Commons 渲染的 UNECE 官方 SVG 位图）----
$map = @{
  GHS01='GHS-pictogram-explos'; GHS02='GHS-pictogram-flamme'; GHS03='GHS-pictogram-rondflam'
  GHS04='GHS-pictogram-bottle'; GHS05='GHS-pictogram-acid';   GHS06='GHS-pictogram-skull'
  GHS07='GHS-pictogram-exclam'; GHS08='GHS-pictogram-question'; GHS09='GHS-pictogram-pollu'
}
foreach ($k in ($map.Keys | Sort-Object)) {
  $title = 'File:' + $map[$k] + '.svg'
  $api = 'https://commons.wikimedia.org/w/api.php?action=query&format=json&prop=imageinfo&iiprop=url&iiurlwidth=1024&titles=' + [uri]::EscapeDataString($title)
  try {
    $j = Invoke-RestMethod -Uri $api -TimeoutSec 40 -UseBasicParsing
    $page = $j.query.pages.PSObject.Properties.Value | Select-Object -First 1
    $thumb = $page.imageinfo[0].thumburl
    $out = Join-Path $imgDir ($k + '.png')
    Invoke-WebRequest -Uri $thumb -OutFile $out -TimeoutSec 120 -UseBasicParsing
    "PNG_OK $k bytes=$((Get-Item $out).Length) $thumb"
  } catch { "PNG_FAIL $k : $($_.Exception.Message)" }
}
