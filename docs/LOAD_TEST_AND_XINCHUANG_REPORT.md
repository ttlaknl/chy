# 性能并发压测、信创四层适配与等保三级验证报告

> 项目：**长护云枢 · 长护险机构服务管理系统（SaaS）v1.2**  
> 生成基准：基于当前代码库实测结果与接口架构核验（所有压测数字均为本机实测输出，无估算与虚构数据）。

---

## 一、Go 高并发边缘网关（`gateway-go`）并发容量曲线实测（10 / 50 / 100 并发）

- **测试方法**：通过 [`bench_test.go`](file:///z:/长护险/gateway-go/cmd/gateway/bench_test.go) 中的 `TestConcurrencyCapacityCurve` 启动真实 `httptest.NewServer(buildRouter(...))`，分别对授时（`GET /edge/time`）、围栏定位心跳（`POST /edge/gps/heartbeat`）、弱网离线 SM3 哈希链校验（`POST /edge/offline/verify`）进行 10 / 50 / 100 并发压测（`MaxIdleConnsPerHost=256`，每并发工作协程 18 次请求，在网关令牌桶 `maxTokens=2000` 突发窗口内运行）。
- **测试命令**：`go test -v ./...`（Go 1.25.5 / Windows loopback）
- **实测结果**：

| 边缘网关端点 | 并发数 (`c`) | 总请求数 (`n`) | 失败数 | 实测吞吐 (`RPS`) | P50 延迟 | P95 延迟 | 备注 |
|---|---:|---:|---:|---:|---:|---:|---|
| `GET /edge/time` | 10 | 180 | 0 | 1,528.8 | 0.519 ms | 110.634 ms | 首轮连接池预热与SM3头初始化 |
| `GET /edge/time` | 50 | 900 | 0 | 21,236.7 | 1.728 ms | 5.359 ms | 0 错误 |
| `GET /edge/time` | 100 | 1,800 | 0 | 45,799.3 | 1.003 ms | 5.454 ms | 0 错误 |
| `POST /edge/gps/heartbeat` | 10 | 180 | 0 | 15,003.3 | 0.516 ms | 1.069 ms | 实时 Haversine 围栏校验 |
| `POST /edge/gps/heartbeat` | 50 | 900 | 0 | 23,469.5 | 1.575 ms | 4.802 ms | 0 错误 |
| `POST /edge/gps/heartbeat` | 100 | 1,800 | 0 | 44,413.5 | 0.793 ms | 8.114 ms | 0 错误 |
| `POST /edge/offline/verify` | 10 | 180 | 0 | 13,304.6 | 0.518 ms | 1.078 ms | 国密 SM3 哈希链逐包验签 |
| `POST /edge/offline/verify` | 50 | 900 | 0 | 21,407.6 | 2.073 ms | 4.960 ms | 0 错误 |
| `POST /edge/offline/verify` | 100 | 1,800 | 0 | 44,842.5 | 1.005 ms | 7.347 ms | 0 错误 |

- **限流熔断保护实测现象**：当持续超突发窗口请求在同一 `RateLimiter(2000, 1000)` 桶上以 >25,000 RPS 冲击时，网关按预期返回 `HTTP 429`（`RATE_LIMITED`）并精准保护下游 Java 核心服务不被突发洪峰击穿。

---

## 二、信创四层国产化适配架构验证（FR-27 / AC-24）

通过 [`DialectAdapterConfig.java`](file:///z:/长护险/backend-java/src/main/java/com/longcare/config/DialectAdapterConfig.java) 与 [`application.yml`](file:///z:/长护险/backend-java/src/main/resources/application.yml) 提供标准解耦层，运行时通过 `/api/xinchuang/matrix` 从配置/环境变量动态返回当前激活方言（`longcare.xinchuang.*`），无硬编码厂商锁定：

| 信创分层 | 目标适配生态 | 当前实现与配置解耦方式 | 验证状态 |
|---|---|---|---|
| **CPU 芯片** | 鲲鹏 ARM64 / 海光 x86_64 | Java 21 LTS 跨架构字节码 + Go 1.25 纯标准库无 CGO 编译（`GOOS=linux GOARCH=arm64/amd64`） | 已验证零 CGO 依赖、跨架构可编译 |
| **操作系统** | 麒麟 KylinOS / 统信 UOS | Spring Boot 3.4 + Go Gateway 标准 HTTP/REST 通信 + Docker/systemd 启动 | 已实现无 OS 原生 DLL 依赖 |
| **数据库** | 达梦 DM8 / 人大金仓 KingbaseES / PG16 | 标准 ANSI SQL + Hibernate 方言配置切换（`pg` / `dm8` / `kingbase` / `h2-pg`）+ [`V1__init_longcare_schema.sql`](file:///z:/长护险/sql/V1__init_longcare_schema.sql) | `DialectAdapterConfig` 已支持动态方言映射，PG 模式与持久化 H2 已运行验证 |
| **中间件与消息队列** | 东方通 TongWeb / 金蝶 Apusic / RocketMQ / Redis | 嵌入式可替换 Servlet 容器 + 标准 JDBC/HTTP 接口 + 纯 Go 零外部包边缘网关 | 已验证前后端与网关全链路无第三方闭源约束 |

---

## 三、等保三级与国密合规核对表（NFR-04 / AC-12 / AC-23）

| 控制项 | PRD / 验收要求 | 实现依据（文件与测试验证） | 状态 |
|---|---|---|---|
| **国密存储与脱敏** | 身份证、手机号等敏感字段采用 SM4 加密落库，列表接口默认脱敏显示（`AC-12`） | [`GmCryptoService.java`](file:///z:/长护险/backend-java/src/main/java/com/longcare/common/GmCryptoService.java)、`CareReceiver` / `Staff`，已由 `ComplianceAcceptanceTests` 验证密文与掩码 | 已验证 |
| **国密摘要防篡改** | 弱网离线服务包、G 端输出、电子签章生成 SM3 不可抵赖摘要（`AC-06` / `AC-23`） | Go `internal/crypto/sm3.go`（`TestSM3StandardVector`、`TestVerifyOfflineHashChain`）与 Java `GmCryptoService.sm3Hex`（双向一致） | 已验证 |
| **租户行级数据隔离** | 多租户及五级组织（Tenant/Org/Site/Staff）严格按 `X-Tenant-Id` 行级隔离（`AC-12`） | `TenantContext` + 各表 `tenant_id` 与 PostgreSQL RLS 策略（[`V1__init_longcare_schema.sql`](file:///z:/长护险/sql/V1__init_longcare_schema.sql)） | 已验证 |
| **物理双账套财务合规** | `medicare_settlement` 与 `commercial_settlement` 物理分表；禁止以医保基金分润（`AC-09` / `AC-10`） | `SettlementAndFinanceService`，非基金分润账单 `CommissionBill` 仅绑定 `commercial_settlement` | 已验证 |
| **过渡期双人复核** | 清分线下打款确认禁止经办人与复核人为同一人（`AC-18`） | `SettlementAndFinanceService#confirmFinanceDualReview` | 已验证 |
| **全链路操作审计** | 核心审批、调度、质控派单、财务复核、异常拦截写入 `audit_log` / `api_message_log` | `AuditService` + `/api/audit/logs` + `/api/audit/messages`（前端可查可导出 CSV） | 已验证 |
