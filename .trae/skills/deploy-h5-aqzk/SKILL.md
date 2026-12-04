---
name: deploy-h5-aqzk
description: Build and deploy the UniApp H5 app to aqzk.cn/h5, with verification and rollback. Use when asked to 上线 H5 手机端, redeploy, roll back, or fix the H5 site. Not for the PC site or mini program.
---

# H5 手机端上线（aqzk.cn）

把 `wechatapps/RuoYi-Msds-App` 的 UniApp H5 产物发布到生产，只重建 Nginx。

## 固定事实

| 项 | 值 |
| --- | --- |
| 访问地址 | `https://www.aqzk.cn/h5/`（Hash 路由） |
| 服务器 | `root@101.201.253.5`，密钥 `C:\keys\yanxue.pem` |
| 生产目录 | `/opt/msds`，编排文件 `docker-compose.prod.yml` |
| 源码目录 | `wechatapps/RuoYi-Msds-App` |
| 构建产物 | `wechatapps/RuoYi-Msds-App/unpackage/dist/build/h5` |
| 容器挂载 | 宿主机 `/opt/msds/nginx/html/h5` → 容器 `/usr/share/nginx/h5`（只读） |
| 接口地址 | 同源 `/prod-api`，由 Nginx 反代 `msdsbackend:8080` |

只改动 `msdsnginx`。后端、MySQL、Redis、PC 端产物一律不动。

## 执行前

1. 生产变更前必须获得用户明确确认；只读排查可直接执行。
2. 检查密钥存在，缺失就请用户放置，不要猜凭据、不要在仓库里写密码。
3. SSH 等外网操作需关闭命令沙箱（`dangerouslyDisableSandbox`）。
4. 先用 TodoWrite 建立清单，同一时刻只保留一个 `in_progress`。

只读预检：

```powershell
ssh -i "C:\keys\yanxue.pem" -o BatchMode=yes -o ConnectTimeout=10 root@101.201.253.5 `
  "cd /opt/msds && docker compose -f docker-compose.prod.yml ps; curl -k -sS -o /dev/null -w 'H5=%{http_code}\n' https://www.aqzk.cn/h5/"
```

## 一、确认 H5 配置

`manifest.json` 的 `h5` 段必须是：

```json
"h5": {
  "title": "安全智库",
  "router": { "mode": "hash", "base": "/h5/" }
}
```

`config.js` 必须让 H5 生产走同源接口（`baseUrlList` 清空，`baseUrl` 为 `/prod-api`），并用条件编译隔离，避免影响小程序：

```js
let isH5Production = false
// #ifdef H5
isH5Production = process.env.NODE_ENV === 'production'
// #endif

module.exports = {
  baseUrlList: isH5Production ? [] : [ /* 局域网调试地址 */ ],
  baseUrl: isH5Production ? '/prod-api' : '',
  // ...
}
```

`base` 不能是 `./`，否则 `/h5/` 下静态资源会 404；也不要把局域网 IP 带进生产包（HTTPS 页面请求 HTTP 会被拦截）。

## 二、本地构建

不要用 `cli.exe publish web`：它会校验 DCloud 应用成员身份，当前账号对 `__UNI__25A9D80` 会报“不是这个应用的项目成员”并直接退出。改用 HBuilderX 自带编译器，无需登录、不改 AppID：

```powershell
$input  = 'd:\XUYIFEI\XUPROJECTS\msdsfullstack\wechatapps\RuoYi-Msds-App'
$output = Join-Path $input 'unpackage\dist\build\h5'
$env:NODE_ENV      = 'production'
$env:UNI_PLATFORM  = 'h5'
$env:UNI_INPUT_DIR = $input
$env:UNI_OUTPUT_DIR= $output
$env:UNI_CLI_CONTEXT = 'D:\Program Files\hbuilderx\plugins\uniapp-cli'
$env:VUE_CLI_CONTEXT = 'D:\Program Files\hbuilderx\plugins\uniapp-cli'
$env:UNI_MINIMIZE  = 'true'

& 'D:\Program Files\hbuilderx\plugins\node18\node.exe' `
  'D:\Program Files\hbuilderx\plugins\uniapp-cli\bin\uniapp-cli.js'
```

成功标志是末尾出现 `DONE Build complete.`。`terser-webpack-plugin` 的 `EPERM rmdir` 报错和模块大小写告警可忽略。

构建后校验：

```powershell
Test-Path "$output\index.html"
Select-String -Path "$output\index.html" -Pattern '/h5/static/' -SimpleMatch
(Get-ChildItem $output -Recurse -File | Measure-Object).Count
```

要求：入口 JS/CSS 引用为 `/h5/static/...`，产物约 80 个文件、3 MB 量级。

## 三、服务器目录与 Nginx

Nginx 配置位于 `/opt/msds/nginx/conf.d/default.conf`，HTTPS server 段需要：

```nginx
location = /h5 {
    return 301 /h5/;
}

location ^~ /h5/ {
    root /usr/share/nginx;
    index index.html;
    try_files $uri $uri/ /h5/index.html;
    add_header Cache-Control "no-cache, no-store, must-revalidate";
}
```

`^~` 必须保留，否则下方 `location ~* \.(js|css|png...)$` 正则会把 `root` 抢到 `/usr/share/nginx/html`，导致资源 404。

服务器 `docker-compose.prod.yml` 的 `msdsnginx.volumes` 增加一行：

```yaml
- ./nginx/html/h5:/usr/share/nginx/h5:ro
```

注意：服务器上的编排与仓库里的不同（服务器没有 `frontend-dist` 挂载，PC 静态文件在镜像内）。只能就地插入这一行，禁止把仓库整份 compose 覆盖到服务器，否则 PC 主站会 404。

## 四、发布（带备份与自动回滚）

`$stamp` 用 `yyyyMMdd-HHmmss`。所有上传先落 `.next` 后缀的暂存路径，校验通过后再切换。

1. 备份配置和旧 H5：`/opt/msds/backups/h5-$stamp/`（`default.conf`、`docker-compose.prod.yml`、旧 `h5/`）。
2. 上传产物到 `/opt/msds/nginx/html/h5-$stamp.next`，配置上传为 `default.conf.next`、`docker-compose.prod.yml.next`。
3. 校验暂存：`docker compose -f docker-compose.prod.yml.next config --quiet`，并用临时容器跑 `nginx -t`：

```bash
docker run --rm --network msds_msds_network \
  -v /opt/msds/nginx/conf.d/default.conf.next:/etc/nginx/conf.d/default.conf:ro \
  -v /opt/msds/nginx/ssl:/etc/nginx/ssl:ro \
  -v /opt/msds/nginx/html/h5-$stamp.next:/usr/share/nginx/h5:ro \
  msdsnginx:latest nginx -t
```

4. 切换：旧 `h5` 改名为 `h5-$stamp.previous`，`.next` 改名为正式路径，配置覆盖正式文件，然后执行：

```bash
cd /opt/msds && docker compose -f docker-compose.prod.yml up -d --no-deps msdsnginx
```

5. 启动失败时立即还原备份配置与旧 `h5`，再执行一次上面的 `up -d --no-deps msdsnginx`，并报告失败原因。

## 五、验证

```powershell
& 'd:\XUYIFEI\XUPROJECTS\msdsfullstack\.trae\skills\deploy-h5-aqzk\scripts\verify-h5-aqzk.ps1'
```

脚本只读，检查 H5、PC、`/prod-api/captchaImage` 返回 200 且 `msdsnginx` 健康。再补两项：

- 浏览器打开 `https://www.aqzk.cn/h5/`，确认标题“安全智库”、登录表单、验证码可见，无空白页或接口连接异常。
- 确认四个容器 `healthy`，`/h5` 返回 301 到 `/h5/`。

## 六、收尾

在 `aboutproject/部署实施/服务器信息/yanxue服务器信息.md` 记录：版本、访问地址、构建产物、服务器目录、备份路径、验证结果、回滚步骤。用户明确要求时才提交 Git。

## 回滚

```bash
cd /opt/msds
cp backups/h5-<stamp>/default.conf nginx/conf.d/default.conf
cp backups/h5-<stamp>/docker-compose.prod.yml docker-compose.prod.yml
mv nginx/html/h5 nginx/html/h5-failed && cp -a backups/h5-<stamp>/h5 nginx/html/h5
docker compose -f docker-compose.prod.yml up -d --no-deps msdsnginx
```

首次上线回滚后 `/h5/` 不再提供访问，属预期。

## 常见问题

- 构建无产物且提示“不是这个应用的项目成员”：改用第二节的本地编译器。
- 打开是空白页或资源 404：检查 `manifest.json` 的 `base` 是否为 `/h5/`，以及 Nginx 是否使用 `^~ /h5/`。
- 登录页提示接口连接异常：检查生产包是否仍请求 `192.168.x.x`/`localhost:18081`，以及 `/prod-api/` 反代是否正常。
- 改完配置不生效：`conf.d` 是只读挂载，改宿主机文件后需重建容器，`nginx -s reload` 不足以变更挂载。
- 服务器内存仅 1.6 GB：只重建 Nginx，不要随意重启后端。

与 `msds-cicd-builder` 的分工：该技能管 PC 端与 CI/CD 全流程，本技能只负责 H5 发布。
