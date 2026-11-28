$ErrorActionPreference='Continue'
$fontDir = 'D:\XUYIFEI\XUPROJECTS\msdsfullstack\msdsPC\ruoyi-MsdsPc-react\ruoyi-system\src\main\resources\fonts'
# 之前误命名：实际是 Noto Sans SC 可变字体，改名
try { Move-Item -Force (Join-Path $fontDir 'DroidSansFallbackFull.ttf') (Join-Path $fontDir 'NotoSansSC-VF.ttf'); 'RENAME_OK' } catch { 'RENAME_FAIL: ' + $_.Exception.Message }
$dl = @{
  'NotoSansSC-Regular.ttf' = 'https://cdn.jsdelivr.net/npm/@expo-google-fonts/noto-sans-sc@0.2.3/NotoSansSC_400Regular.ttf'
  'NotoSansSC-Bold.ttf'    = 'https://cdn.jsdelivr.net/npm/@expo-google-fonts/noto-sans-sc@0.2.3/NotoSansSC_700Bold.ttf'
}
foreach ($k in $dl.Keys) {
  $out = Join-Path $fontDir $k
  try {
    Invoke-WebRequest -Uri $dl[$k] -OutFile $out -TimeoutSec 240 -UseBasicParsing
    "FONT_OK $k bytes=$((Get-Item $out).Length)"
  } catch { "FONT_FAIL $k : $($_.Exception.Message)" }
}
Get-ChildItem $fontDir | ForEach-Object { "FILE $($_.Name) $($_.Length)" }
