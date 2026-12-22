# 生产环境部署与小程序接口修复清单

- 创建时间：2026-12-22
- 目标环境：真实生产环境（aqzk.cn / 101.201.253.5）
- 代码基线：develop 751c215，发布到 main 触发生产流水线
- 部署授权：用户已明确授权将本地最新版本部署到生产环境

## 执行清单

- [completed] 1. 恢复生产服务器 SSH 管理通道，确认 GitHub Actions 可连接 22 端口
- [completed] 2. 修复生产 Compose 与部署脚本的前端静态目录不一致，并保留协议页
- [completed] 3. 校验工作流与 Compose 配置，将最新代码发布到 main 并监控生产流水线
- [completed] 4. 验证 PC、H5、协议页、健康检查及验证码接口
- [completed] 5. 结合生产日志、微信合法域名与 TLS 检查定位小程序正式版接口异常
- [completed] 6. 记录验证结果、影响范围与回滚方式，完成交付

## 执行记录

- 2026-12-22：确认最近 CI 的前端、后端和 Docker 镜像构建成功，上传配置阶段因服务器 22 端口连接超时失败。
- 2026-12-22：本机到 39.107.211.72:22 同样连接超时，开始排查现有云服务器管理通道。
- 2026-12-22：发现 Compose 挂载 nginx/html/frontend-dist，而部署脚本解压到 nginx/html，且解压前会删除协议页，纳入发布前修复。
- 2026-12-22：确认 aqzk.cn 当前公网 IP 为 101.201.253.5，现有密钥可登录；已将 GitHub Actions SSH_HOST 更新为该地址。
- 2026-12-22：确认生产目录为 /opt/msds，四个容器健康，数据卷为 msds_*；已备份线上 Compose 与 Nginx 到 /opt/msds/backups/pre-cicd-20261222-141656。
- 2026-12-22：已合并低内存 Compose、HTTPS/iOS 配置和静态目录修复；生产段禁止非空库删库，CI 保留 H5、微信校验文件和服务器现有证书。
- 2026-12-22：新 Nginx 配置已通过当前生产镜像 nginx -t；数据库预备份成功，18MB，现有83张表且 sys_menu 存在。
- 2026-12-22：main aedd692 已推送，生产流水线 run 50991379618 已触发。
- 2026-12-22：生产库增量迁移完成：新增4张配伍表、5张储存表、4个化学标识字段和会员/配伍/储存菜单，20条配伍规则已就位；未执行完整初始化或删表。
- 2026-12-22：发布前日志确认正式版 iPhone 微信（/0/page-frame.html）访问 categories、statistics、notice、captchaImage 均返回200；FORCE_PROD=true 且生产地址为 https://aqzk.cn/prod-api。
- 2026-12-22：H5 发布前基线为79个文件、3.1MB，index.html SHA256=d1b27c01a9473ed6df48eb6fcb1f98cc1d6ec2368152b555c8b7d677074dd610。
- 2026-12-22：首次配置上传因 GitHub SSH 公钥认证失败终止，未停服；同步 SSH_USER=root 和已验证的 yanxue.pem 后重跑成功。
- 2026-12-22：生产流水线 50991379618 全部成功，后端49秒完成启动，四个业务容器健康，本机及公网HTTPS检查通过。
- 2026-12-22：确认后端使用新镜像92e4fa88b53a和Xmx512m，原msds_*数据卷全部复用；H5哈希与发布前一致，生产库92张表，回滚备份为/opt/msds/backups/deploy-20261222-145425。
- 2026-12-22：PC/H5静态资源、privacy/terms/member-terms、health、captchaImage、配伍建议和库位查询均返回200；二维码API恢复image/png，HTTP正确301至HTTPS。
- 2026-12-22：发布后模拟iPhone微信独立TLS连接请求验证码12次全部成功，平均0.202秒；TLS1.3 + HTTP/1.1握手正常，h2-only按预期拒绝，后端及新Nginx无新增错误。
- 2026-12-22：稳定运行资源占用：后端417MiB、MySQL149MiB、Redis11MiB、Nginx13MiB，可用内存约684MiB。
- 2026-12-22：回滚保留/opt/msds/backups/pre-cicd-20261222-141656（原配置及迁移前数据库）和/opt/msds/backups/deploy-20261222-145425（发布时配置、前端及数据库），旧镜像标签为msds-rollback/<容器名>:20261222-145425；应用回滚可恢复原Compose/Nginx/前端并重打旧镜像标签，新增表无需随应用回滚删除，数据库仅在必要时从备份恢复。
- 2026-12-22：本次未再复现正式版接口异常；正式版iPhone请求日志发布前已为200，发布后连续HTTPS验证通过，无需重新发布小程序。隐私政策和用户服务协议原文仍有运营主体占位符，需运营方后续补充。
