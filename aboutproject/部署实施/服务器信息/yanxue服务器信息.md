

# 服务器信息：
邮箱：yx20260000001@163.com
手机号：15029980836

---
## 服务器信息：68￥
Alibaba Cloud Linux4
101.201.253.5
![1796280238150](assets/yanxue服务器信息/1796280238150.png)
![1796280486935](assets/yanxue服务器信息/1796280486935.png)


```
root
Yanxue123@
```
101.201.253.5


## 密钥对：
yanxue
有秘钥！
---

## 电脑端部署记录（2026-12-04）

### 部署环境
- 操作系统：Alibaba Cloud Linux 4（2核 / 1.6GB 内存 / 40GB 磁盘）
- Docker：24.0.9，Docker Compose：2.26.1
- 内存策略：新增 2GB Swap（`/swapfile`），`vm.swappiness=60`
- 部署目录：`/opt/msds`

### 服务清单（docker-compose.prod.yml）
| 服务 | 镜像 | 端口 | 说明 |
| --- | --- | --- | --- |
| msdsnginx | msdsnginx:latest | 80 | 前端静态资源 + 反向代理 |
| msdsbackend | msdsbackend-prod:latest | 18080→8080 | Spring Boot（prod profile，-Xmx512m） |
| msdsmysql | msdsmysql:latest (MySQL 8.0.42) | 3306 | 缓冲池 64M，关闭 performance_schema |
| msdsredis | msdsredis:latest | 内部 6379 | maxmemory 64mb |

### 访问地址
- 前端：http://101.201.253.5/
- 健康检查：http://101.201.253.5/health
- 后端 API（经 Nginx）：http://101.201.253.5/prod-api/

### 运维命令
```bash
cd /opt/msds
docker compose -f docker-compose.prod.yml ps
docker compose -f docker-compose.prod.yml logs -f msdsbackend
docker compose -f docker-compose.prod.yml restart msdsbackend
```

### HTTPS 配置（2026-12-04 完成）
- 证书：DigiCert DV，CN=aqzk.cn，SAN 覆盖 `aqzk.cn` / `www.aqzk.cn`
- 有效期：2026-12-04 至 2027-03-03（到期前需续期替换）
- 证书路径（服务器）：`/opt/msds/nginx/ssl/aqzk.cn.pem`、`aqzk.cn.key`
- 端口：80（HTTP 301 跳转 HTTPS，保留 `/health`）、443（HTTPS）
- Nginx 配置：`/opt/msds/nginx/conf.d/default.conf`

### 访问地址（HTTPS）
- 主站：https://www.aqzk.cn/
- 健康检查：https://www.aqzk.cn/health

### 备注
- 主域名 `aqzk.cn` 当前无 A 记录解析，需在域名控制台添加 A 记录指向 `101.201.253.5`（`www` 已解析）。
- 安全建议：3306、18080 建议在阿里云安全组限制为内网或指定 IP 访问。
- 数据库初始化数据来自本地开发库导出（83 张表，业务数据已同步）。
- SSL 证书 2027-03-03 到期，需提前续期并替换证书文件后 `docker compose restart msdsnginx`。






