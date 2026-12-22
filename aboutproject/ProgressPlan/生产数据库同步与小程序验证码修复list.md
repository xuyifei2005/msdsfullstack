# 生产数据库同步与小程序验证码修复清单

- 创建时间：2026-12-22
- 目标：以本地开发库为数据源完整更新生产数据库，并解决正式版小程序验证码及接口连接异常
- 数据基线：本地 msds_main=3138、95张表；生产 msds_main=2846、92张表

## 执行清单

- [completed] 1. 对比本地与生产数据库，生成双端全量备份
- [completed] 2. 将本地全量数据库导入生产临时同步库并核验
- [completed] 3. 短暂停止后端，切换正式数据库并验证数据与接口
- [completed] 4. 核对正式版小程序构建包、请求日志和验证码失败阶段
- [completed] 5. 修复并验证小程序验证码和接口连接问题
- [pending] 6. 记录同步结果、影响范围与回滚方式

## 执行记录

- 2026-12-22：确认本地 msds_main=3138、95张表，生产 msds_main=2846、92张表，生产少292条MSDS。
- 2026-12-22：本地另有 msds_transportation_pg_backup_20261207、msds_transportation_psn_backup_20261207、msds_transportation_un77_backup_20261207 三张备份表；两端均有2个视图，无存储过程和触发器。
- 2026-12-22：用户最新测试时生产未出现新的正式版 captchaImage 请求，故障发生在请求到达服务器之前，转为核对发布包和微信客户端错误。
- 2026-12-22：本地全量备份21MB，生产同步前备份18MB，位于/opt/msds/backups/db-sync-20261222-local-3138；本地上传文件SHA256=6124eb28880cea54effad3912aac0fb18c4b76f3b28af5297b5a09ef9316c4ea，与生产一致。
- 2026-12-22：生产临时库msds_dev_sync导入成功，95张表、2个视图、msds_main=3138，校验值2065963545与本地完全一致。
- 2026-12-22：正式库 msds_dev 已切换为本地全量，msds_main=3138、95张表，backend healthy；公网 captchaImage 200 且返回图片（uuid 有效），statistics 接口可达（未登录返回401属正常鉴权）。
- 2026-12-22：用 HBuilderX CLI `publish mp-weixin --upload false` 重新发行生产包（17:03），核验 vendor.js 含 https://aqzk.cn/prod-api 与 captchaImage/重试逻辑，不含 192.168.x/localhost 局域网地址。
- 2026-12-22：HBuilderX 内置 miniprogram-ci 因系统代理 127.0.0.1:10808 上传失败；改用微信开发者工具 CLI 直连上传成功：版本 1.2.1、robot 1、总包 1.6MB，AppID wx21b64a36872ee2d8。
- 回滚方式：数据库恢复 /opt/msds/backups/db-sync-20261222-local-3138/prod_pre_sync 备份；小程序可在微信后台版本回退。
- 2026-12-22（晚）：版本号对齐：manifest.json versionName 1.2.3 / versionCode 103，config.js appInfo.version 1.2.3；重新编译（22:53）并经微信开发者工具 CLI 上传 robot 1 成功。注意 HBuilderX publish 需先 `cli open --project`，否则产物不刷新。
- 2026-12-22（晚）：注册审批排查：生产库存在两条注册待审核账号（user_id=3 17518660953 于17:47、user_id=4 闫雪 于22:13，status=停用、备注「注册待审核」、dept_id=NULL）；selectUserList SQL 不按 status 过滤，数据层正常，PC 用户管理刷新即可见。审核操作：用户管理中把状态切换为「正常」并分配角色。
