$ErrorActionPreference='Stop'
$base='http://localhost:18081'
$cap = Invoke-RestMethod -Uri "$base/captchaImage" -Method Get
$uuid = $cap.uuid
$raw = (docker exec msdsredis redis-cli GET "captcha_codes:$uuid" | Out-String)
$code = ($raw -replace '[^0-9]','')
$body = @{ username='admin'; password='admin123'; code=$code; uuid=$uuid } | ConvertTo-Json
$login = Invoke-RestMethod -Uri "$base/login" -Method Post -Body $body -ContentType 'application/json'
$hdr = @{ Authorization = "Bearer $($login.token)" }
$r = Invoke-WebRequest -Uri "$base/system/msds/label/elements/batch-infer?limit=5&afterId=0" -Headers $hdr -Method Post -UseBasicParsing
Write-Host ('STATUS=' + $r.StatusCode)
Write-Host ('BODY=' + $r.Content)
