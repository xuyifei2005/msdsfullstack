$ErrorActionPreference='Stop'
$base='http://localhost:18081'
$cap = Invoke-RestMethod -Uri "$base/captchaImage" -Method Get
$uuid = $cap.uuid
$raw = (docker exec msdsredis redis-cli GET "captcha_codes:$uuid" | Out-String)
$code = ($raw -replace '[^0-9]','')
$body = @{ username='admin'; password='admin123'; code=$code; uuid=$uuid } | ConvertTo-Json
$login = Invoke-RestMethod -Uri "$base/login" -Method Post -Body $body -ContentType 'application/json'
$hdr = @{ Authorization = "Bearer $($login.token)" }
$afterId = 0
for($i=0;$i -lt 20;$i++){
  $r = (Invoke-RestMethod -Uri "$base/system/msds/label/elements/batch-infer?limit=300&afterId=$afterId" -Headers $hdr -Method Post).data
  Write-Host ("round {0}: total={1} inferred={2} upToDate={3} skipped={4} lastId={5} done={6}" -f $i,$r.total,$r.inferred,$r.upToDate,$r.skipped,$r.lastId,$r.done)
  if($r.lastId){ $afterId = $r.lastId }
  if($r.done){ break }
}
