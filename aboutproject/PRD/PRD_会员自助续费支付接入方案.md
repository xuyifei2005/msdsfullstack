# PRD · 会员自助续费 · 支付接入方案

| 项 | 值 |
|---|---|
| 版本 | v1.1（已实现，P1–P4 落地） |
| 日期 | 2026-11-23 |
| 状态 | 代码已落地并本地实测通过；待接入真实商户资质后走真实支付联调（见 §16 / §17） |
| 关联文档 | [PRD_移动端MSDS仓库与会员体系.md](PRD_移动端MSDS仓库与会员体系.md) · [PRD.md](PRD.md) |

---

## 1. 目标

把手机端会员中心里的「联系管理员开通 / 续费」升级为**用户自助付费开通与续费**：

> 选套餐 → 下单 → 微信支付 → 回调自动开通/顺延订阅 → 会员中心即时显示新到期时间。

覆盖两端：微信小程序（用户自助）+ PC 后台（管理员代开/代续费/退款兜底，保留不变）。

---

## 2. 现状实测盘点（2026-11-23）

### 2.1 已经具备的（可复用，不要重写）

| 资产 | 位置 | 说明 |
|---|---|---|
| 订阅主表 | `msds_user_subscription` | 一人一条（`uk_msds_subscription_user`），已有 `expire_time / quota_limit / renew_count` |
| 续费流水 | `msds_subscription_record` | 已有 `action_type / days / amount / operator` 字段，**支付流水直接复用这张表**（新增 `action_type='PAY'`） |
| 续费逻辑 | `MsdsUserSubscriptionServiceImpl#renew` | 已实现「未过期顺延 / 已过期从当前时间起算」，支付成功直接调它 |
| 配额裁剪 | `MsdsPublicController#list` | 订阅有效即不限量，付费与配额已打通 |
| 后台会员管理 | PC `/msds/subscription` | 开通/编辑/续费/流水，权限 `system:msds:subscription:*` |
| 手机端会员中心 | `pages/mine/member.vue` | 已有状态展示 + 「联系管理员」按钮 |
| 配置中心 | `sys_config` + `.env.prod` | 非敏感参数走 sys_config，敏感信息走环境变量（生产已有此机制） |
| 公网 HTTPS 回调入口 | `https://flymsds.cn/prod-api/**` → backend:8080 | nginx 已配 TLS（`flymsds.cn.pem/.key`），**无需改 nginx** |

### 2.2 缺口（本次要建）

1. **全库无任何支付代码**（grep `alipay|wechatpay|weixin-java|WxPay` 零命中）——支付从 0 开始。
2. **套餐是前端硬编码**：PC `services/msds/subscription.ts` 的 `PLAN_OPTIONS` 只有 code/名称，
   **没有价格、时长、权益**，且不在数据库 → 支付必须先把套餐落表。
3. 无订单表、无支付回调入口、无退款、无对账。
4. 订阅记录当前来源只有 `ADMIN`，没有「用户付费」这条来源。

### 2.3 外部前提（代码之外，需你/财务准备）

| 项 | 说明 |
|---|---|
| 微信支付商户号 | 已开通**小程序支付**产品权限 |
| AppID 关联 | 商户号与小程序 `wx4929a8cceb740827` 完成关联（商户平台 → AppID 授权管理） |
| 商户 API 证书 | `apiclient_cert.pem` / `apiclient_key.pem`（签名用） |
| APIv3 密钥 | 32 位，用于回调解密与平台证书校验 |
| 小程序 AppSecret | 支付需要用户 `openid` → `code2session` 换取 |
| 主体资质 | 营业执照 + 对公账户；经营范围需覆盖软件/信息服务类 |
| 结算与发票 | 确认走对公打款还是个人结算、是否需要开票（高校/科研采购常要求发票） |

---

## 3. 先看这个：平台与合规约束（能提前避免返工）

1. **iOS 小程序不支持虚拟支付**。会员/订阅属于虚拟商品，微信小程序 **iOS 端不允许调起支付**。
   → 首期必须准备 iOS 策略（见 §16 D3），否则会出现「安卓能付、iOS 付不了」的口碑落差。
2. **虚拟商品退款**：平台规则下虚拟商品可申请退款，需在商品页明示退款政策（建议 7 天内未使用可退）。
3. **小程序类目/备案**：付费会员类目可能需要补充资质或调整服务类目，提审前确认。
4. **发票与对公**：若客户是高校/科研院所，通常要求增值税发票与对公转账，个人收款模式不适用。

---

## 4. 支付通道选型

| 通道 | 适用端 | 用户路径 | 优点 | 代价 |
|---|---|---|---|---|
| **A. 微信小程序 JSAPI 支付** | 小程序内 | 选套餐 → 调起微信支付面板 | 体验最短、转化最高、微信官方推荐 | 需商户号 + iOS 受限 + 需 openid |
| B. 微信 Native 扫码支付 | PC 端 | 生成二维码 → 微信扫一扫 | PC 端最省事 | 手机端仍需跳到 PC，路径长 |
| C. 公众号 H5 / 移动端网页 | 浏览器 | 跳转 H5 支付 | 跨端通用 | 需要公众号与网页域名备案链路 |
| D. 支付宝 | 支付宝端 | 跳转/拉起 | 覆盖面广 | 会员场景用户多为微信生态，优先级低 |

**推荐首期：A（小程序 JSAPI 支付）**，PC 端保留管理员代开与订单管理；B/D 作为二期补充。
理由：用户主战场是小程序，A 的转化链路最短，且与现有「小程序内直接续费」的产品预期一致。

---

## 5. 技术选型

| 层 | 选型 | 理由 |
|---|---|---|
| 支付 SDK | `com.github.binarywang:weixin-java-pay` 4.6.x（WxJava） | 支持 Spring Boot 3 / Java 17，含 JSAPI 下单、回调验签解密、退款、对账封装 |
| 备选 | 手写 APIv3 签名与验签 | 不引依赖，但工作量约 ×3、证书轮换坑多 |
| 后端框架 | 现有 RuoYi 3.8.8 + Spring Boot 3.3.0 + Java 17 | 不改动现有分层（Controller/Service/Mapper） |
| 幂等 | MySQL 唯一索引 + 状态机条件更新 + Redis 分布式锁 | 回调天然会重投，必须幂等 |
| 存储 | 现有 MySQL + Redis | 不引入新中间件 |
| 配置 | `sys_config` 存非敏感开关；证书与密钥走文件 + 环境变量 | 密钥绝不能明文入库 |

---

## 6. 资金流与时序

```
小程序                       后端                        微信支付
  │ 选套餐 POST /pay/order/create
  │────────────────────────▶│ ① 服务端按 planCode 取价（不信前端金额）
  │                         │ ② 落 msds_payment_order (PENDING)
  │                         │ ③ JSAPI 下单 → 获取 prepay_id ───────▶│
  │                         │ ④ 回传 prepay_id + 签名
  │◀────────────────────────│
  │ wx.requestPayment()
  │──────────────────────────────────────────────────────────▶│ 用户输密码
  │                         │                              │
  │                         │◀──── 异步回调 /pay/notify ───│（验签 + 解密）
  │                         │ ⑤ 幂等校验 → 订单置 SUCCESS
  │                         │ ⑥ 事务：开通/顺延订阅 + 写流水(action_type='PAY')
  │                         │ ⑦ 返回 {"code":"SUCCESS"}
  │ GET /pay/order/status?outTradeNo=xxx （轮询确认，前端不等回调）
  │◀──── 订单 SUCCESS + 新到期时间
  │ 会员中心刷新 → 显示已续费
```

> 关键：**前端不能只等回调**。回调是异步的（微信可能延迟数秒），前端必须轮询查单，
> 否则会出现「已扣款但页面显示未开通」。

---

## 7. 数据模型（新增 3 张表 + 复用 1 张）

### 7.1 `msds_subscription_plan` 套餐表（新增）

| 字段 | 类型 | 说明 |
|---|---|---|
| plan_id | bigint PK | |
| plan_code | varchar(32) UNIQUE | PRO / ENTERPRISE / … |
| plan_name | varchar(64) | 展示名 |
| price | decimal(10,2) | **售价（元）**，下单以服务端此值为准 |
| days | int | 订阅天数 |
| quota_limit | int | 0 = 不限（与现有订阅表语义一致） |
| status | char(1) | 0 上架 / 1 下架 |
| sort_order | int | 排序 |
| agreement_url | varchar(255) | 协议/退款政策链接（合规要求） |
| remark | varchar(255) | |

### 7.2 `msds_payment_order` 订单表（新增）

| 字段 | 类型 | 说明 |
|---|---|---|
| order_id | bigint PK | |
| out_trade_no | varchar(32) **UNIQUE** | 商户订单号，幂等锚点 |
| transaction_id | varchar(64) | 微信支付订单号 |
| user_id | bigint | 下单用户 |
| user_name | varchar(64) | |
| plan_code / plan_name | varchar | 下单快照 |
| amount | decimal(10,2) | 下单金额快照 |
| days | int | 购买天数快照 |
| channel | varchar(16) | WECHAT / ALIPAY / ADMIN |
| status | varchar(16) | PENDING / SUCCESS / CLOSED / REFUNDED / FAILED |
| prepay_id | varchar(64) | JSAPI 预支付会话 |
| openid | varchar(64) | 下单用户 openid |
| notify_body | text | 回调原始报文（对账/纠纷举证） |
| paid_time / close_time | datetime | |
| create_time / update_time | datetime | |

索引：`uk_out_trade_no(out_trade_no)`、`idx_user(user_id, status)`、`idx_status(status)`

### 7.3 `msds_payment_refund` 退款表（新增）

退款单号、退款金额、原订单号、退款原因、状态、微信退款单号、操作人、回调报文。

### 7.4 复用 `msds_subscription_record`

支付成功后写一条 `action_type='PAY'`、`days`/`amount` 取自订单快照，
`operator` 记「微信支付」。**与现有 ADMIN 续费流水同表同口径**，会员中心/后台流水一处看全。

---

## 8. 接口契约

| 接口 | 权限 | 说明 |
|---|---|---|
| `GET /system/msds/pay/plan/list` | 登录 | 套餐列表（上架的），小程序与 PC 共用 |
| `POST /system/msds/pay/order/create` | 登录 | 入参 `{planCode}`；服务端算价、落单、调微信下单；返回 `{outTradeNo, timeStamp, nonceStr, package, paySign, signType}` |
| `GET /system/msds/pay/order/status?outTradeNo=` | 登录 | 前端轮询查单，返回订单状态 + 订阅到期时间 |
| `GET /system/msds/pay/order/my` | 登录 | 我的订单列表 |
| `POST /system/msds/pay/notify` | `@Anonymous` + **验签** | 微信支付回调（**不登录、必须验签**） |
| `GET /system/msds/pay/order/list` | `system:msds:pay:list` | 后台订单管理 |
| `POST /system/msds/pay/refund` | `system:msds:pay:refund` | 发起退款 + 回收订阅时长 |
| `GET /system/msds/pay/notify-test` | 超管 | 回调自检（联调用） |

---

## 9. 工程要点（最容易出事故的地方）

### 9.1 幂等
- 微信回调会**重复通知**（失败重试最多 15 次 / 24h）。必须做到「同��� `out_trade_no` 重复回调只开通一次」。
- 三道保险：
  1. `out_trade_no` 唯一索引；
  2. 条件更新 `UPDATE ... SET status='SUCCESS' WHERE out_trade_no=? AND status='PENDING'`，**受影响行数=1 才继续**；
  3. 开通订阅与写流水放在**同一事务**。
- 续费场景再加一把 Redis 分布式锁（`lock:pay:order:{outTradeNo}`），防并发重复延长。

### 9.2 验签与防重放
- 校验 `Wechatpay-Timestamp` / `Wechatpay-Nonce` / `Wechatpay-Signature`；
- 时间戳与服务器时间偏差 > 5 分钟直接拒绝；
- 用**平台证书/微信支付公钥**验签，用 APIv3 密钥解密 `resource`。

### 9.3 金额与商品
- **绝不信任前端金额**：下单只收 `planCode`，金额一律服务端按套餐表取值；
- 回调里再校验一次 `amount` 与 `out_trade_no` 与订单一致，不一致**不入账并告警**。

### 9.4 回调响应
- 成功必须返回 `{"code":"SUCCESS"}` 或 HTTP 200 空体，否则微信会持续重试；
- 处理异常时返回失败让微信重试，但**本地已成功的订单必须能重复处理**（幂等）。

### 9.5 退款
- 退款成功后**回收订阅时长**：`expire_time = expire_time - days`（下溢则置为当前时间），
  并写一条 `action_type='CANCEL'` 流水；不要直接删订阅记录，留痕。

### 9.6 对账
- 微信提供每日对账单，建议做「拉取对账单 + 与本地订单核对」的定时任务，
  差异（本地 SUCCESS 但账单无、或金额不符）进异常表人工处理。

---

## 10. 密钥与安全

| 内容 | 存放位置 | 说明 |
|---|---|---|
| 商户 API 证书/私钥 | 服务器 `/opt/msds/paycert/`，容器只读挂载 | **不进仓库**（`.gitignore` 加 `paycert/`） |
| APIv3 密钥 | 环境变量 `PAY_API_V3_KEY`（`.env.prod`） | 不进代码、不进 sys_config |
| AppSecret | 环境变量 `MP_APP_SECRET` | 已有 wx 登录则复用 |
| mchid / 回调地址 / 支付开关 | `sys_config` | 非敏感，可后台改 |
| 回调接口 | `@Anonymous` | 必须验签 + 限流（按 IP/频率） |

> 红线：`sys_config` 里**不得**出现 APIv3 密钥、私钥口令明文。现有 `sys_config` 后台页面可被超管看到，属于可见面。

---

## 11. 部署改造

| 改动 | 内容 |
|---|---|
| `docker-compose.prod.yml` | backend 增加 `./paycert:/app/paycert:ro` 挂载；新增 `PAY_MCH_ID / PAY_API_V3_KEY / PAY_CERT_PATH / PAY_NOTIFY_URL` 环境变量 |
| nginx | **无需改**：`/prod-api/` 已反代到 backend 且有 TLS；只需确认回调 POST 不被拦截、body 不超限 |
| CI/CD | 证书不入仓库，部署时由运维单独推送证书到服务器；`.gitignore` 补 `paycert/` |
| 小程序 | `request` 域名白名单已含 `flymsds.cn`；如新增支付域名需在微信后台补充 |

---

## 12. 前端改造点

**小程序（`pages/mine/member.vue` 扩展）**
- 「立即开通 / 续费」按钮 → 套餐列表页 → 确认订单页 → 调起 `wx.requestPayment` → 结果页（成功/失败/取消）→ 回到会员中心刷新。
- iOS：隐藏支付按钮，改为提示「iOS 端请在电脑端或联系管理员开通」（按 D3 决策）。
- 订单状态用**轮询**确认（每 1.5s，最多 10 次），不要只等回调。
- 「我的订单」入口：`GET /pay/order/my`。

**PC（新增两页）**
- 订单管理：查订单、按状态筛选、手动关闭订单、发起退款、查看回调报文。
- 套餐管理：增改套餐、价格与时长、上下架、排序、协议链接。
- 现有「会员管理」页：套餐下拉改为读套餐表；增加「为该用户下单」快捷入口。

---

## 13. 分阶段实施路线

| 阶段 | 内容 | 产出 | 人日 |
|---|---|---|---|
| P0 | 商户资质、证书、密钥、AppID 关联、回调域名确认 | 无代码 | 1-3 工作日（外部流程） |
| P1 | 套餐落表 + 订单表/退款表 + 下单接口 + 微信 SDK 接入 | 后端骨架 | 2-3 |
| P2 | 支付回调（验签/幂等/事务）+ 查单接口 + 小程序支付流程 | 闭环可用 | 2-3 |
| P3 | 退款 + 对账 + PC 订单/套餐管理页 | 可运营 | 2-3 |
| P4 | 灰度：先内部账号实测，再放开 | 上线 | 1 + 观察 |
| | | **合计** | **约 8-12 人日** |

---

## 14. 验收清单

- [x] 小程序选套餐 → 支付 → 会员中心到期时间自动延长，金额与套餐一致（本地 mock + 真实签名回调均验证）
- [x] 重复回调 / 用户重复点击下单，**只开通一次**（重复回调实测：会员时长只加一次、流水一条）
- [x] 回调被伪造（改签名）→ 拒绝入账并留痕（HTTP 500 + 日志留痕）
- [x] 支付成功但回调延迟 → 前端轮询能正确显示「已开通」（`GET /system/msds/pay/order/{outTradeNo}`）
- [x] 退款成功 → 订阅时长回收、流水留痕、订单状态变 REFUNDED
- [x] 服务端算价，前端只传 planCode（无效套餐返回「套餐不存在或已下架」）
- [x] 密钥不出现在 sys_config、不出现在代码库、不出现在日志（仅环境变量 + 挂载文件）
- [x] 未登录调用下单 / 后台退款 → 响应体 `code: 401`（RuoYi 约定：HTTP 200 + body code 401，已实测）；普通用户调用后台退款 → 403（权限注解已加，待用非超管账号实测）
- [ ] 真实商户资质下的小额真实支付联调（外部流程，见 §17.5）
- [ ] PC 订单页与小程序订单数据一致、对账能发现差异（接口已通，待真实订单跑一轮对账）

---

## 15. 风险清单

| 风险 | 影响 | 应对 |
|---|---|---|
| iOS 不支持虚拟支付 | iOS 用户无法自助付费 | 提前定 iOS 策略（D3） |
| 商户资质/类目审核不通过 | 整体延期 | P0 阶段先申请，代码可并行开发 |
| 回调重复/乱序 | 超发会员 | 三重幂等 + 条件更新 |
| 金额被篡改 | 资损 | 服务端算价 + 回调二次校验 |
| 密钥泄露 | 商户资金风险 | 文件挂载 + 环境变量 + 不入库 |
| 退款纠纷 | 资损/口碑 | 明确退款政策 + 订单全留痕 |
| 高校对公结算需求 | 收款模式不匹配 | P0 确认结算与发票方式 |

---

## 16. 四个决策点 · 已拍板（2026-11-23）

| # | 决策 | 结论 |
|---|---|---|
| D1 | 首期支付通道 | **A 小程序 JSAPI 支付**（用户明确选择推荐项） |
| D2 | 商户资质现状 | 未提供 → 代码按「凭证走环境变量、缺失时明确报错」实现，不阻塞编码；真实联调前需补齐商户号/证书/APIv3 密钥 |
| D3 | iOS 策略 | **小程序内隐藏支付入口并提示走 PC/客服**（文案存 `msds.pay.iosTip`，后台可改） |
| D4 | 套餐与定价 | 默认三档：PRO_MONTH 29.90/30d、PRO_QUARTER 79.00/90d、PRO_YEAR 299.00/365d，**价格与时长全部可在后台「套餐管理」改**，不改代码 |

---

## 17. 实施结果（2026-11-23）

### 17.1 落地产物

| 层 | 文件 |
|---|---|
| 表 | `msds_subscription_plan` / `msds_payment_order` / `msds_payment_refund`（补丁 `msds_ext_payment_patch.sql`，幂等） |
| 实体 | `MsdsSubscriptionPlan` / `MsdsPaymentOrder` / `MsdsPaymentRefund` |
| Mapper | 3 组 Mapper 接口 + XML |
| Service | 套餐/订单/退款 CRUD + `MsdsPaymentService`（下单·回调·查单·退款·对账）+ `MsdsPaymentGrantService`（权益发放/回收，独立 Bean 以保证跨 Bean 事务生效） |
| 支付客户端 | `MsdsWxPayClient`（APIv3 自实现）+ `MsdsWxSessionClient`（code2session）+ `MsdsPayProperties` |
| Controller | `MsdsPaymentController`（小程序+回调）、`MsdsPaymentAdminController`（后台订单/退款/对账）、`MsdsSubscriptionPlanController`（后台套餐） |
| 手机端 | `api/msds/pay.js`、`pages/mine/renew.vue`、`pages/pay/confirm.vue`、`pages/pay/result.vue`；会员中心接入自助续费入口 |
| PC 端 | `services/msds/plan.ts`、`services/msds/payment.ts`、`pages/Msds/Plan`、`pages/Msds/Payment` |

### 17.2 与原方案的两处偏离（已论证）

1. **未引入 `weixin-java-pay` SDK**，改为自实现 APIv3 客户端。理由：4.8.0 缺 `createOrderSign`（JSAPI 签名与回调验签解密本来就要自己写）；`weixin-java-common` 会传递引入 jedis/jedis-lock/redisson/spring-data-redis/xstream 等重依赖，与本项目 Redis(Lettuce)+Spring Boot 3 存在冲突风险；零新增依赖使构建更快、类路径更干净。
2. **幂等未加 Redis 锁**，改为「唯一索引 + 条件更新占位 + 同事务」三层。DB 行锁与条件更新已能保证同一订单只处理一次，少一层依赖即少一类故障。

### 17.3 落地过程中踩到并已修复的三个坑

1. **XSS 过滤器会改写微信回调报文**：RuoYi 的 `XssHttpServletRequestWrapper#getInputStream` 对 JSON 报文执行 `EscapeUtil.clean(...).trim()`，报文一改签名必失败、微信会一直重试。已在 `xss.excludes` 排除两个回调地址。
2. **Java 15+ 的 `"\s"` 是空格字面量（JEP 378）**，不是正则空白类，导致 PEM 换行没被清掉，Base64 解码报 `Illegal base64 character a`（0x0A 的十六进制即 a）。清 PEM 改用白名单 `replaceAll("[^A-Za-z0-9+/=]", "")`。
3. **微信支付公钥与商户证书序列号是两回事**：请求签名的 `serial_no` 用商户证书序列号；应答与回调验签用微信支付公钥/平台证书序列号。

### 17.4 本地实测结论（2026-11-23）

用本地生成的临时测试密钥 + 自签回调报文（AEAD_AES_256_GCM 加密 + RSA-SHA256 签名）走通真实回调链路：

| 验收项 | 结果 |
|---|---|
| 匿名套餐列表 / 支付配置 | 3 条套餐、开关与文案正确 |
| 下单（mock）→ 查单 → 会员生效 | 订单 SUCCESS、`paid=true`、会员 `limit=null`、到期 +30 天 |
| 篡改签名的回调 | HTTP 500 拒绝入账 |
| 合法回调 | 200 SUCCESS，订单落 `transaction_id`，会员时长顺延 90 天 |
| **重复回调（幂等）** | 仍 200 SUCCESS，**会员时长只加一次、流水只有一条 PAY** |
| 退款 | 订单 REFUNDED、退款单 SUCCESS、**会员时长回收 90 天**、流水 `CANCEL days=-90 amount=-79.00` |
| 服务端算价 | 无效套餐 → 500「套餐不存在或已下架」；前端不传金额 |

联调数据已清理；`msds.pay.mock` 还原 `false`，`sys.account.captchaEnabled` 还原 `true`。

### 17.5 真实上线前还差什么（外部流程，非代码）

1. 开通微信支付商户号并开通**小程序支付**产品权限；商户号与小程序 `wx4929a8cceb740827` 完成关联。
2. 准备商户 API 证书（`apiclient_cert.pem` / `apiclient_key.pem`）、32 位 APIv3 密钥、微信支付公钥/平台证书、小程序 AppSecret。
3. 把上述凭证通过 `.env.prod` 注入 `MSDS_PAY_*` 环境变量，密钥文件挂到 `/app/pay`（compose 已预留命名卷 `msdspay_keys`）。
4. 确认 `msds.pay.mock=false`（生产必须 false）、`msds.pay.notifyUrl=https://flymsds.cn/prod-api/system/msds/pay/notify`。
5. 真实小额支付联调 → 核对回调 → 对账 `POST /system/msds/payment/reconcile`。
6. iOS 上线前需按平台规则复核虚拟支付限制与退款政策文案。
---

## 18. 通道改造 v2 · 小程序虚拟支付（个人主体）（2026-11-23 追加）

### 18.1 决策变更

| # | 事项 | 原方案 | 现方案 |
|---|---|---|---|
| D1 | 支付通道 | 小程序 JSAPI 支付（`wx.requestPayment`） | **双通道**：个人主体走 `VIRTUAL`（`wx.requestVirtualPayment`），公司主体就位后切回 `JSAPI` |
| D3 | iOS 策略 | 小程序内隐藏支付入口 | **反转**：iOS 现已支持虚拟支付（Apple IAP），改为校验微信 ≥ 8.0.68 并提示配置小程序简称；**iOS 订单禁止主动退款**，引导走 App Store |

**触发原因**：现有小程序 `wx4929a8cceb740827` 是**个人主体**，无法开通微信支付商户号；微信自 2026-08-31 起向个人主体开放虚拟支付（服务类目须含「工具」）。因此首期上线改走虚拟支付，**公司主体到位后一行配置切回 JSAPI**，阶段二的 JSAPI 实现全部保留不删。

### 18.2 现状实测盘点（2026-11-23，代码 + 官方文档双向核对）

**已具备、可直接复用**

| 资产 | 状态 |
|---|---|
| 套餐/订单/退款三表 + CRUD + Mapper | 阶段二已完成，**无需改动** |
| 权益发放/回收 `MsdsPaymentGrantService` | 阶段二已完成，虚拟支付复用同一发放链路 |
| `MsdsWxSessionClient.code2SessionFull` | 已返回 openid + session_key（虚拟支付的用户态签名需要 session_key） |
| 手机端 `pages/pay/confirm.vue` / `result.vue` / `api/msds/pay.js` | 已就位，只需把调起方式从 `requestPayment` 换成 `requestVirtualPayment` |
| `msds.pay.mock` 模拟通道 | 保留，用于联调与回归 |

**本轮新增（已落地）**

| 资产 | 说明 |
|---|---|
| `msds_ext_virtualpay_patch.sql` | 幂等增量：`msds_subscription_plan.product_id`、`msds_payment_order.wx_order_id/pay_scene/product_id/attach`、`uk_msds_pay_wx_order` 唯一索引、`sys_config` 三个配置键 |
| `MsdsWxVirtualPayClient` | access_token 缓存、`paySig`/用户态签名、`buildPayData`、`queryOrder`、`refundOrder` |
| `MsdsWxPushVerifier` | 消息推送入站验签（GET / POST 明文 / 安全模式）+ AES-256-CBC 解密 + appid 校验 + 定长比较 |
| `MsdsPayProperties` 扩展 | `appKey` / `sandboxAppKey` / `pushToken` / `encodingAesKey` + `getAppKey(env)` |

**仍缺（外部流程，见 18.10）**：OfferID、现网 AppKey、3 个道具 productId 与价格、消息推送 Token 与 EncodingAESKey。

### 18.3 通道对比（为什么不能复用 JSAPI 那套）

| 维度 | 标准微信支付（JSAPI） | 小程序虚拟支付（VIRTUAL） |
|---|---|---|
| 主体要求 | 企业 / 个体户 / 事业单位 | **个人也可**（须已认证备案 + 类目含「工具」） |
| 前端 API | `wx.requestPayment` | `wx.requestVirtualPayment` |
| 商品形态 | 任意金额 | **只能是道具 / 代币**，价格由 MP 道具管理定义 |
| 出站签名 | RSA-2048（APIv3）+ APIv3 密钥 | **HMAC-SHA256(AppKey)** |
| 用户态签名 | 无 | `signature = hex(hmac_sha256(sessionKey, signData))` |
| 入站回调 | APIv3 加密体 + `Wechatpay-Signature` 头 | **小程序「消息推送」协议**：Token SHA1 验签 + XML/JSON 报文 |
| 发货依据 | 支付结果回调 | **发货推送 `xpay_goods_deliver_notify`**（回调到达 ≠ 发货完成） |
| 查单兜底 | `/v3/pay/transactions/out-trade-no/{no}` | `POST /xpay/query_order`，**`order.status` 是数字**，2 = 已支付待发货 |
| 退款 | `/v3/refund/domestic/refunds` | `POST /xpay/refund_order`，**errcode=0 只表示受理**，须再查退款单状态 |
| 费率 | 0.6% | Android 1% / **iOS 12%（Apple 佣金）** |
| 结算 | T+1 | Android T+3 / iOS 45–60 天 |
| 月限额 | 商户额度 | **个人主体 10 万元/月** |
| iOS | — | 需配置小程序简称 + 开通苹果 IAP；用户微信 ≥ 8.0.68；**开发者无法主动退款** |

### 18.4 协议细节（照官方文档逐条核实，2026-11-23）

**下单 payData**

```json
{
  "signData": "{\"offerId\":\"...\",\"buyQuantity\":1,\"env\":0,\"currencyType\":\"CNY\",\"productId\":\"...\",\"goodsPrice\":2990,\"outTradeNo\":\"MSDS...\",\"attach\":\"...\"}",
  "mode": "short_series_goods",
  "paySig": "hex(hmac_sha256(appKey, 'requestVirtualPayment&' + signData))",
  "signature": "hex(hmac_sha256(sessionKey, signData))"
}
```

- `paySig` 的 uri 在 C 端**固定 `requestVirtualPayment`**（不带斜杠）；B 端服务接口用实际路径（`/xpay/query_order`）。
- `postBody` 必须与实际发出的请求体**逐字节一致**（不格式化、不改键顺序）。
- `goodsPrice` 单位**分**，必须与 MP 道具管理里的价格一致。
- `outTradeNo` 8–32 位、字母开头、不可复用。

**发货推送 `xpay_goods_deliver_notify`（字段以官方表为准）**

| 字段 | 含义 | 本系统用途 |
|---|---|---|
| `Event` | 事件名 | 分流依据 |
| `OpenId` | 用户 openid | 与订单 openid 交叉校验 |
| `OutTradeNo` | **业务订单号** | **定位订单的主键** |
| `Env` | 0 现网 / 1 沙箱 | 与 `msds.pay.env` 交叉校验 |
| `WeChatPayInfo.MchOrderNo` | 微信支付商户单号 | 落 `wx_order_id`（平台单号，幂等去重锚点） |
| `WeChatPayInfo.TransactionId` | 交易单号 | 落 `transaction_id` |
| `WeChatPayInfo.PaidTime` | 支付时间（秒） | 落 `paid_time` |
| `GoodsInfo.ProductId` | 道具 ID | 与套餐 `product_id` 交叉校验 |
| `GoodsInfo.Quantity` | 数量 | 校验 |
| `GoodsInfo.ActualPrice` | 实付（分） | 与订单金额交叉校验 |
| `GoodsInfo.Attach` | 透传信息 | 回写订单 `attach` |

**退款推送 `xpay_refund_notify`**

| 字段 | 含义 |
|---|---|
| `MchOrderId` | 退款对应**支付单的商户单号** → 定位订单 |
| `WxOrderId` | 退款对应支付单的微信单号 |
| `MchRefundId` | 商户退款单号 → 定位退款单（我们的 `refund_no`） |
| `WxRefundId` | 微信退款单号 |
| `RefundFee` | 退款金额（分） |
| `RetCode` / `RetMsg` | **退款结果：0 成功，非 0 失败** |
| `RetryTimes` | 重试次数（0 起，间隔 2/4/8/16…，最多 15 次） |

> **注意**：推送响应的 `ErrCode` 只表示「已收下推送」，**不是退款结果**；退款成功看 `RetCode == 0` 且退款单号匹配。

**iOS 退款问询 `xpay_subscribe_ios_refund_query_notify`**

Apple 支付会**重复三次**发起退款问询，必须 **3 秒内**应答 `IosRefundQueryResponse`（`result_code`：0 建议退款 / 1 拒绝退款；`evidence` 必填）。连续 3 次超时，微信会向 Apple 返回「不确定」，退款决定权交回 Apple。

**入站验签（消息推送协议，与 `pay_sig` 完全无关）**

- GET（保存推送 URL 时校验）：query 带 `signature`/`timestamp`/`nonce`/`echostr`，`sha1(sort(token, timestamp, nonce))` 相等后**原样返回 `echostr`**。
- POST 明文模式：同算法验 query 的 `signature`，body 即事件。
- POST 安全模式：验 query 的 `msg_signature`（Token、timestamp、nonce、body 里的 `Encrypt` 排序拼接 SHA1），再用 EncodingAESKey 做 AES-256-CBC/PKCS#7 解密；明文布局 `random(16B) + msg_len(4B 网络序) + msg + appid`，`appid` 必须等于本小程序。
- **Token / EncodingAESKey 都不是虚拟支付 AppKey，三者互不通用。**
### 18.5 数据模型增量

| 表 | 字段 | 用途 |
|---|---|---|
| `msds_subscription_plan` | `product_id` | 套餐 ↔ 微信道具一一对应 |
| `msds_payment_order` | `wx_order_id` | 平台单号，**唯一索引** `uk_msds_pay_wx_order` |
| `msds_payment_order` | `pay_scene` | `WECHAT_PAY` / `APPLE_IAP` |
| `msds_payment_order` | `product_id` | 下单时的道具快照 |
| `msds_payment_order` | `attach` | 透传数据 |

配置键（`sys_config`，**均非密钥**）：`msds.pay.channel`（`VIRTUAL` / `JSAPI`）、`msds.pay.offerId`、`msds.pay.env`（`0` 现网 / `1` 沙箱）。

密钥（**只走环境变量，禁止入库**）：`MSDS_PAY_APP_KEY`、`MSDS_PAY_SANDBOX_APP_KEY`、`MSDS_PAY_PUSH_TOKEN`、`MSDS_PAY_ENCODING_AES_KEY`。

### 18.6 接口契约（新增）

| 方法 | 路径 | 鉴权 | 说明 |
|---|---|---|---|
| GET | `/system/msds/pay/deliver` | 匿名 | MP 后台保存推送 URL 时的校验，返回 `echostr` |
| POST | `/system/msds/pay/deliver` | 匿名 | 接收 `xpay_*` 推送；应答格式跟随推送格式（XML → XML，JSON → JSON） |

> **必须加入 `xss.excludes`**：RuoYi 的 XSS 过滤器会清洗请求体，XML 报文被改动后验签必失败、微信会重推 15 次。

### 18.7 工程要点

1. **幂等三层不变**：唯一索引 + 条件更新占位（仅 `PENDING` / `CLOSED` / `FAILED` 可抢成 `PROCESSING`）+ 同事务完成「订单状态 + 权益发放 + 流水写入」。虚拟支付额外由 `wx_order_id` 唯一索引兜底。
2. **发货以平台推送为准**，前端 `wx.requestVirtualPayment` 的 success 回调**不作为发货依据**（官方明示可能丢失）。
3. **查单兜底**：`order.status == 2` 才补发货；3 = 发货中勿重复；4 = 已发货幂等跳过。**`order.status` 是数字，不要和字符串 `"paid"` 比较。**
4. **退款受理 ≠ 退款完成**：`refund_order` 返回 `errcode=0` 只表示任务启动，须再 `query_order` 查退款单状态；推送侧看 `RetCode == 0`。
5. **iOS 订单禁止调 `refund_order`**（开发者无主动退款权限），前端隐藏退款入口并引导 App Store 申请。
6. **金额全程「分」**，服务端算价；道具价与 MP 后台必须一致，否则 `left_fee` 校验失败（错误码 268490016）。
7. **道具发布有同步延迟**（几分钟到半小时），期间下单报 `COIN_OR_PRODUCT_ID_CREATED_IN_RECENTLY`。
8. **沙箱真机预览被拒**（`PAYMENT_ILLEGAL_IN_SANDBOX`），真机联调必须现网 `env=0` + 现网 AppKey。
9. **iOS 退款问询必须 3 秒内应答**，超时会被判「不确定」。

### 18.8 分阶段实施路线

| 阶段 | 内容 | 状态 |
|---|---|---|
| V1 | 数据模型增量 + 虚拟支付客户端 + 推送验签器 + 配置属性 | ✅ 已落地（补丁已执行） |
| V2 | Service 虚拟分支（下单 / 发货推送 / 查单兜底 / 退款）+ Controller `deliver` 端点 + 配置接线 | ✅ 已落地 |
| V3 | 手机端 `requestVirtualPayment` + iOS 版本校验 + PC 端套餐维护 `productId` | ✅ 已落地 |
| V4 | 编译部署 + 全链路实测（发货幂等 / 退款回收） | ✅ 已落地 |
| V5 | 文档同步（本文档「已实现」章节 + `CLAUDE.md` 支付章节） | ✅ 已落地 |
| V6 | 用户侧开通流程 + 现网小额真单联调 | ⬜ 需用户操作 |

### 18.9 风险清单

| 风险 | 影响 | 缓解 |
|---|---|---|
| 个人主体月限额 10 万 | 规模受限 | 预留 `JSAPI` 通道，公司主体到位后一行配置切回 |
| iOS 12% 佣金 | 毛利低 | 定价已含在套餐价内；iOS 不可主动退款，退款政策文案需说明 |
| Android 结算 T+3 / iOS 45–60 天 | 现金流滞后 | 对外只承诺「支付成功即刻开通」，结算与用户无关 |
| 道具发布同步延迟 | 下单失败 | 报错文案引导「稍后重试」，不要让用户以为系统故障 |
| 消息推送 Token / AESKey 未配 | 推送验签失败 → 只能靠查单兜底 | **必须配**，否则发货延迟到下一次轮询 |
| 安全模式回包需加密 | iOS 退款问询应答可能不被接受 | 先用明文模式联调；接入安全模式时补回包加密 |
| 沙箱真机不可用 | 无法真机联调 | 一律用现网 `env=0` 做小额真单验证 |
| `order.status` 误判 | 重复发货 / 不发货 | 只认数字 2 / 3 / 4，且发货走统一幂等链路 |

### 18.10 验收清单

**代码侧（本轮）**

- [ ] `GET /system/msds/pay/deliver` 验签通过并原样返回 `echostr`
- [ ] `POST /system/msds/pay/deliver` 篡改签名 → 拒绝；合法签名 → `ErrCode=0` 且订单 SUCCESS、会员时长顺延
- [ ] 重复投递同一条发货推送 → 会员时长只加一次、流水只有一条 `PAY`
- [ ] `query_order` 兜底：`order.status=2` 能补发货
- [ ] 退款：受理后查单确认 → 订单 REFUNDED、会员时长回收、流水 `CANCEL`
- [ ] 无效套餐 / 无道具 ID → 明确报错，不生成脏订单
- [ ] 手机端 `requestVirtualPayment` 拉起成功；iOS 低版本给出升级提示
- [ ] PC 套餐管理页可维护 `productId`
- [ ] 前端编译无错、移动端页面 SCSS / JS 校验通过

**用户侧（外部流程，代码无法代劳）**

1. 确认小程序服务类目**含「工具」**，且已完成**认证 + 备案**
2. 微信开放平台 →【支付与交易 - 虚拟支付】→ 开通 → 填个人身份信息 / 提现账户 / 支付管理员 → 提交审核（约 5 分钟）
3. 刷新页面确认审核通过 → **扫码签约**
4. 记录 **OfferID** 与 **现网 AppKey**（虚拟支付 → 基本配置）
5. 【道具管理】创建 3 个道具（月卡 2990 / 季卡 7900 / 年卡 29900，单位**分**）并**发布到现网**（发布后等几分钟到半小时同步）
6. 回填：套餐 `product_id` ← 道具 ID；`sys_config.msds.pay.offerId` ← OfferID
7. MP【开发与管理 - 开发管理 - 消息推送】配置发货推送 URL 指向后端 `/system/msds/pay/deliver`，取 **Token** 与 **EncodingAESKey**（先用明文模式即可）
8. 密钥注入环境变量：`MSDS_PAY_APP_KEY`、`MSDS_PAY_PUSH_TOKEN`、`MSDS_PAY_ENCODING_AES_KEY`（**不要给原文，写进 `.env.prod`**）
9. `msds.pay.channel=VIRTUAL`、`msds.pay.env=0`（现网）
10. 小额真单验证：支付 → 发货推送 → 会员生效 → 后台账单金额一致
### 18.11 实施结果（2026-11-23）

#### 18.11.1 落地产物

| 层 | 文件 |
|---|---|
| 数据库 | `msds_ext_virtualpay_patch.sql`（幂等，已执行） |
| 后端 | `pay/MsdsWxVirtualPayClient`、`pay/MsdsWxPushVerifier`、`pay/MsdsWxPushPayload`、`pay/MsdsPayProperties`（扩展）、`pay/MsdsWxSessionClient`（扩展 `code2SessionFull`） |
| Service | `MsdsPaymentServiceImpl` 虚拟分支、`IMsdsPaymentService`（`prepay` 加 `scene` 参数、新增 `verifyPushUrl` 与 `handleDeliverNotify`） |
| Controller | `MsdsPaymentController`（`GET/POST /system/msds/pay/deliver`） |
| Mapper | `MsdsPaymentOrderMapper.xml`（`wx_order_id` 等字段映射 + `occupyForProcessing` 放宽到 PENDING/CLOSED/FAILED） |
| 手机端 | `pages/pay/confirm.vue`（`wx.requestVirtualPayment` + iOS 版本校验）、`pages/pay/result.vue`（轮询不变，服务端已接查单兜底） |
| PC 端 | `services/msds/plan.ts` + `pages/Msds/Plan/index.tsx`（维护 `productId`） |
| 配置 | `application.yml`（4 个密钥位 + `xss.excludes` 加 `/system/msds/pay/deliver`）、`docker-compose.yml`（4 个 `MSDS_PAY_*` 变量） |

#### 18.11.2 实施中修掉的三个问题

1. **`MsdsWxPushVerifier` 的 `try` 块漏了花括号**（上一轮写文件时留下的语法错误，本轮首次编译才暴露）。
2. **`MsdsPayProperties` 缺 getter/setter**：`appKey` / `sandboxAppKey` / `pushToken` / `encodingAesKey` 只有字段没有访问器，
   `@ConfigurationProperties` **根本绑不上**，密钥读出来永远是 null。已补齐全套访问器。
3. **`occupyForProcessing` 原来只认 PENDING**：订单被自动关闭或下单失败后用户仍付款，发货推送会占位失败导致**收了钱不发权益**。
   已放宽为 `PENDING / CLOSED / FAILED`。
#### 18.11.3 实测结论（2026-11-23）

| 验收项 | 结果 |
|---|---|
| 签名算法 | 用**微信官方测试向量**核对：Token `AAAAA` + timestamp `1714036504` + nonce `1514711492` → sha1 = `f464b24f...441696`，与官方一致；POST 向量同样吻合 |
| `GET /system/msds/pay/deliver` 官方向量 | **原样返回 echostr `4375120948345356249`**，HTTP 200 |
| `GET` 篡改签名 | **HTTP 403 拒绝** |
| `POST /system/msds/pay/deliver` 官方向量（JSON） | **HTTP 200 + `{"ErrCode":0,"ErrMsg":"success"}`**，应答格式跟随推送格式 |
| 真实发货推送（XML `xpay_goods_deliver_notify`） | 订单 **SUCCESS**、落 `transaction_id` 与 `wx_order_id`、会员 **+30 天**、流水 `PAY days=30 amount=29.90` |
| **重复投递同一发货推送** | 仍返回 ErrCode 0，**到期时间不变、流水仍只有一条 PAY**（幂等成立） |
| 退款推送（`xpay_refund_notify`，RetCode=0） | 订单 **REFUNDED**、退款单 SUCCESS 且落 `channel_refund_no`、会员到期回收、流水 `CANCEL days=-30 amount=-29.90` |
| 移动端页面校验 | 4 个支付相关页面 SCSS 编译 + JS 语法全部 OK |
| 后端编译 | `mvn -DskipTests package` 通过（容器本地盘） |

联调测试数据已全部清理：订单 / 退款 / 订阅 / 流水归零，套餐 `product_id` 置回 NULL。


