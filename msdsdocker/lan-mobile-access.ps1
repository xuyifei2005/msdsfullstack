<#
  MSDS 手机端「局域网真机调试」一键体检 / 放行脚本

  用法：
    # 仅体检（只读，不改任何系统设置）
    powershell -ExecutionPolicy Bypass -File .\msdsdocker\lan-mobile-access.ps1

    # 体检 + 放行防火墙端口（需要「以管理员身份运行」PowerShell）
    powershell -ExecutionPolicy Bypass -File .\msdsdocker\lan-mobile-access.ps1 -OpenFirewall

    # 手动指定电脑局域网 IP（自动识别不准时用）
    powershell -ExecutionPolicy Bypass -File .\msdsdocker\lan-mobile-access.ps1 -Ip 192.168.1.215

  背景：
    手机端（微信小程序）直连后端容器发布的宿主机端口 18081。
    docker-compose 里 msdsbackend 的 ports 已是 "18081:8080"，绑定 0.0.0.0，
    因此只要「手机和电脑在同一 Wi-Fi + 电脑防火墙不拦」就能直接访问。
#>
param(
    [switch]$OpenFirewall,
    [string]$Ip = ''
)

$ErrorActionPreference = 'Continue'

function Write-Section([string]$title) {
    Write-Host ''
    Write-Host "=== $title ===" -ForegroundColor Cyan
}

# ---------------------------------------------------------------- 1. 局域网 IP
Write-Section '1. 本机局域网地址'

$lanIp = $Ip
if (-not $lanIp) {
    # 优先：拿默认路由所在网卡的 IPv4
    $defaultAlias = (Get-NetRoute -DestinationPrefix '0.0.0.0/0' -ErrorAction SilentlyContinue |
        Sort-Object -Property RouteMetric |
        Select-Object -First 1).InterfaceAlias
    if ($defaultAlias) {
        $cfg = Get-NetIPConfiguration -InterfaceAlias $defaultAlias -ErrorAction SilentlyContinue
        if ($cfg -and $cfg.IPv4Address) {
            $lanIp = $cfg.IPv4Address[0].IPAddress
            Write-Host ("  默认路由网卡: {0}" -f $defaultAlias) -ForegroundColor DarkGray
        }
    }
    if (-not $lanIp) {
        # 兜底：所有 Up 状态、排除虚拟网卡的 IPv4
        $cfg = Get-NetIPConfiguration -ErrorAction SilentlyContinue |
            Where-Object { $_.NetAdapter -and $_.NetAdapter.Status -eq 'Up' -and $_.IPv4Address } |
            Where-Object { $_.InterfaceAlias -notmatch 'VMware|Tailscale|WSL|VirtualBox|Loopback|vEthernet|Npcap' } |
            Select-Object -First 1
        if ($cfg) {
            $lanIp = $cfg.IPv4Address[0].IPAddress
            Write-Host ("  兜底网卡: {0}" -f $cfg.InterfaceAlias) -ForegroundColor DarkGray
        }
    }
}

if (-not $lanIp) {
    Write-Host '  [FAIL] 未找到局域网 IPv4，请用 -Ip 手动指定。' -ForegroundColor Red
    exit 1
}
Write-Host ("  局域网 IP: {0}" -f $lanIp) -ForegroundColor Green
Write-Host '  （若手机连的是别的 Wi-Fi，或本机 IP 变了，请用 -Ip 覆盖并同步改 config.js）' -ForegroundColor DarkGray

# ------------------------------------------------------- 2. 容器与端口发布状态
Write-Section '2. 后端容器与端口发布'

$container = docker ps --filter "name=msdsbackend" --format "{{.Names}}|{{.Status}}|{{.Ports}}" 2>$null
if (-not $container) {
    Write-Host '  [FAIL] msdsbackend 容器未运行，请先：cd msdsdocker; docker compose up -d' -ForegroundColor Red
} else {
    $container | ForEach-Object { Write-Host ("  {0}" -f $_) -ForegroundColor DarkGray }
    if ($container -match '0\.0\.0\.0:18081->8080') {
        Write-Host '  [OK]   18081 已发布到 0.0.0.0（局域网可达）' -ForegroundColor Green
    } else {
        Write-Host '  [WARN] 18081 未绑定 0.0.0.0，检查 docker-compose.yml 的 ports 段' -ForegroundColor Yellow
    }
}

# ------------------------------------------------------------ 3. 连通性自测
Write-Section '3. 局域网连通性自测（本机经局域网 IP 回环访问）'

$targets = @(
    @{ Name = '直连后端     '; Url = "http://${lanIp}:18081/captchaImage" },
    @{ Name = 'Nginx 备用入口'; Url = "http://${lanIp}:180/prod-api/captchaImage" }
)
$anyOk = $false
foreach ($t in $targets) {
    try {
        $r = Invoke-WebRequest -Uri $t.Url -UseBasicParsing -TimeoutSec 10
        Write-Host ("  [OK]   {0}  {1}  (HTTP {2})" -f $t.Name, $t.Url, $r.StatusCode) -ForegroundColor Green
        $anyOk = $true
    } catch {
        Write-Host ("  [FAIL] {0}  {1}  ({2})" -f $t.Name, $t.Url, $_.Exception.Message) -ForegroundColor Red
    }
}

# ------------------------------------------------------------ 4. 防火墙状态
Write-Section '4. Windows 防火墙'

$profiles = Get-NetFirewallProfile -ErrorAction SilentlyContinue
foreach ($p in $profiles) {
    Write-Host ("  {0,-8} Enabled={1}" -f $p.Name, $p.Enabled)
}
$firewallOn = @($profiles | Where-Object { $_.Enabled }).Count -gt 0

if ($firewallOn -and $OpenFirewall) {
    foreach ($port in @(18081, 180)) {
        $ruleName = "MSDS-LAN-$port"
        if (Get-NetFirewallRule -DisplayName $ruleName -ErrorAction SilentlyContinue) {
            Write-Host ("  规则已存在，保持不变: {0}" -f $ruleName) -ForegroundColor DarkGray
        } else {
            New-NetFirewallRule -DisplayName $ruleName -Direction Inbound -Action Allow `
                -Protocol TCP -LocalPort $port -Profile Any -ErrorAction Continue | Out-Null
            Write-Host ("  已新增入站放行规则: {0}" -f $ruleName) -ForegroundColor Green
        }
    }
} elseif ($firewallOn) {
    Write-Host '  提示: 防火墙处于启用状态。需放行请以管理员身份重跑并加 -OpenFirewall。' -ForegroundColor Yellow
} else {
    Write-Host '  防火墙全部关闭，无需放行。' -ForegroundColor Green
}

# ---------------------------------------------------------- 5. 手机端操作指引
Write-Section '5. 手机端操作'

Write-Host '  1) 手机连接与电脑相同的 Wi-Fi（不能用访客网络/移动数据）' -ForegroundColor White
Write-Host '  2) 先用手机浏览器打开下列地址做连通性验证：' -ForegroundColor White
Write-Host ("       http://{0}:18081/captchaImage" -f $lanIp) -ForegroundColor Green
Write-Host '     能看到 {"code":200,...} 即说明手机到电脑通了' -ForegroundColor DarkGray
Write-Host '  3) 微信开发者工具：详情 → 本地设置 → 勾选「不校验合法域名、web-view、TLS 版本以及 HTTPS 证书」' -ForegroundColor White
Write-Host '     （manifest.json 的 mp-weixin.setting.urlCheck 已为 false，编译后会自动带上）' -ForegroundColor DarkGray
Write-Host '  4) HBuilderX：运行 → 运行到小程序模拟器 → 微信开发者工具 → 预览/真机调试扫码' -ForegroundColor White
Write-Host '  5) 小程序「我的 → 设置 → 网络」里确认当前后端地址为下面这个：' -ForegroundColor White
Write-Host ("       http://{0}:18081" -f $lanIp) -ForegroundColor Green
Write-Host '     地址不对就点「自动探测最佳地址」重新探测，或用「自定义后端地址」手动填' -ForegroundColor DarkGray
Write-Host '  6) 若微信真机预览仍报「不在以下 request 合法域名列表中」，说明 urlCheck 没生效：' -ForegroundColor White
Write-Host '     删掉 unpackage/dist/dev/mp-weixin 重新编译，让 HBuilderX 重新生成 project.config.json' -ForegroundColor DarkGray

Write-Host ''
if ($anyOk) {
    Write-Host '体检结论: 电脑侧已就绪，可直接在手机上扫码真机调试。' -ForegroundColor Green
} else {
    Write-Host '体检结论: 本机经局域网 IP 访问失败，请先解决上面的 [FAIL] 项。' -ForegroundColor Red
}
Write-Host ''