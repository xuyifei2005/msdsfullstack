$ErrorActionPreference='Stop'
$repo='D:\XUYIFEI\XUPROJECTS\msdsfullstack'
Set-Location $repo
Write-Host '--- 1. 打包源码 ---'
tar -czf msds-src.tar.gz --exclude=target --exclude=node_modules -C 'msdsPC/ruoyi-MsdsPc-react' pom.xml ruoyi-admin ruoyi-common ruoyi-framework ruoyi-generator ruoyi-quartz ruoyi-system
docker cp msds-src.tar.gz msdsbackend:/tmp/msds-src.tar.gz
Write-Host '--- 2. 容器内编译 ---'
docker exec msdsbackend bash -lc 'rm -rf /tmp/build && mkdir -p /tmp/build && tar -xzf /tmp/msds-src.tar.gz -C /tmp/build && cd /tmp/build && mvn -B -DskipTests package > /tmp/build.log 2>&1; echo MVN_EXIT=$?'
docker exec msdsbackend bash -lc 'grep -E "BUILD FAIL|BUILD SUCCESS|ERROR.*java" /tmp/build.log | head -20'
Write-Host '--- 3. 部署并重启 ---'
docker exec msdsbackend bash -lc 'cp /tmp/build/ruoyi-admin/target/ruoyi-admin.jar /app/ruoyi-admin/target/ruoyi-admin.jar && touch /app/ruoyi-admin/target/ruoyi-admin.jar'
docker restart msdsbackend
for($i=0;$i -lt 50;$i++){ $s = docker ps --filter name=msdsbackend --format '{{.Status}}'; if($s -match 'healthy'){break}; Start-Sleep -Seconds 3 }
Write-Host ('backend: ' + (docker ps --filter name=msdsbackend --format '{{.Status}}'))
Write-Host '--- 4. 重置规则版本以强制重推 ---'
docker exec msdsmysql sh -c 'mysql -uroot -proot_password msds_dev -e "UPDATE msds_label_element SET rule_version=CHAR(39)||GB15258-2009.v8||CHAR(39) WHERE rule_version=CHAR(39)||GB15258-2009.v9||CHAR(39);" 2>/dev/null'
docker exec msdsmysql sh -c 'mysql -uroot -proot_password -B -t msds_dev -e "SELECT rule_version, COUNT(*) c FROM msds_label_element GROUP BY rule_version;" 2>/dev/null'
Write-Host '--- 5. 登录并全量重推 ---'
$base='http://localhost:18081'
$cap = Invoke-RestMethod -Uri "$base/captchaImage" -Method Get
$uuid = $cap.uuid
$raw = (docker exec msdsredis redis-cli GET "captcha_codes:$uuid" | Out-String)
$code = ($raw -replace '[^0-9]','')
$body = @{ username='admin'; password='admin123'; code=$code; uuid=$uuid } | ConvertTo-Json
$login = Invoke-RestMethod -Uri "$base/login" -Method Post -Body $body -ContentType 'application/json'
if(-not $login.token){ throw 'login failed' }
$hdr = @{ Authorization = "Bearer $($login.token)" }
$afterId = 0
for($i=0;$i -lt 20;$i++){
  $r = (Invoke-RestMethod -Uri "$base/system/msds/label/elements/batch-infer?limit=300&afterId=$afterId" -Headers $hdr -Method Post).data
  Write-Host ("round {0}: inferred={1} upToDate={2} lastId={3} done={4}" -f $i,$r.inferred,$r.upToDate,$r.lastId,$r.done)
  if($r.lastId){ $afterId = $r.lastId }
  if($r.done){ break }
}
Write-Host 'ALL DONE'
