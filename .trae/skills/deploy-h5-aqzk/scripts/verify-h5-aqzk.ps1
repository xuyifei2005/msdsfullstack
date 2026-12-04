# H5 上线只读验证脚本：检查构建产物、线上状态码和 Nginx 容器健康。
# 只读取信息，不修改服务器与本地文件。
[CmdletBinding()]
param(
    [string]$KeyPath = 'C:\keys\yanxue.pem',
    [string]$Server = 'root@101.201.253.5',
    [string]$ProjectRoot = 'd:\XUYIFEI\XUPROJECTS\msdsfullstack'
)

$ErrorActionPreference = 'Stop'
$failed = @()

# 1. 本地构建产物
$h5Dir = Join-Path $ProjectRoot 'wechatapps\RuoYi-Msds-App\unpackage\dist\build\h5'
if (-not (Test-Path -LiteralPath (Join-Path $h5Dir 'index.html'))) {
    $failed += "缺少构建产物 index.html: $h5Dir"
}
else {
    $indexHtml = Get-Content -LiteralPath (Join-Path $h5Dir 'index.html') -Raw
    if ($indexHtml -notmatch '/h5/static/') {
        $failed += 'index.html 未引用 /h5/static/，请检查 manifest.json 的 h5.router.base'
    }
    $count = (Get-ChildItem -LiteralPath $h5Dir -Recurse -File | Measure-Object).Count
    Write-Host "本地产物: $count 个文件"
}

# 2. 密钥
if (-not (Test-Path -LiteralPath $KeyPath)) {
    throw "SSH 密钥不存在: $KeyPath，请先放置密钥"
}

# 3. 线上只读检查
$remote = @'
curl -k -sS -o /dev/null -w 'H5=%{http_code}\n' https://www.aqzk.cn/h5/
curl -k -sS -o /dev/null -w 'H5_ROOT=%{http_code}\n' https://www.aqzk.cn/h5
curl -k -sS -o /dev/null -w 'PC=%{http_code}\n' https://www.aqzk.cn/
curl -k -sS -o /dev/null -w 'API=%{http_code}\n' https://www.aqzk.cn/prod-api/captchaImage
docker inspect -f 'NGINX_HEALTH={{.State.Health.Status}}' msdsnginx
'@

Write-Host '--- 线上检查 ---'
$output = & ssh -i $KeyPath -o BatchMode=yes -o ConnectTimeout=10 $Server $remote 2>&1
$output | ForEach-Object { Write-Host $_ }
$text = $output -join "`n"

foreach ($expect in @('H5=200', 'PC=200', 'API=200', 'NGINX_HEALTH=healthy')) {
    if ($text -notmatch [regex]::Escape($expect)) {
        $failed += "未通过: $expect"
    }
}
if ($text -notmatch 'H5_ROOT=301') {
    Write-Warning '/h5 未返回 301，跳转可能未生效'
}

# 4. 结果
if ($failed.Count -gt 0) {
    Write-Host '--- 失败项 ---'
    $failed | ForEach-Object { Write-Host "FAIL: $_" }
    exit 1
}

Write-Host 'PASS: H5、PC、API 与 Nginx 健康检查全部通过'
exit 0
