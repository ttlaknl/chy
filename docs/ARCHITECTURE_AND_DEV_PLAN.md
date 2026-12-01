# 长护云枢 · 长护险机构服务管理系统（SaaS）架构设计与开发方案

> 文档基线：`prd_v1_2_md.md`（v1.2）及 `长护险SaaS服务管理系统_高保真原型.html`  
> 编制日期：2026-12-01

---

## 1. 总体架构设计（Java 业务主栈 + Go 边缘网关 + 双账套多租户）

系统严格遵循 PRD v1.2 第 6.6 节技术栈契约：
- **边缘网关与高并发接入层（`gateway-go/` · Go 1.25）**：统一反向代理路由、令牌桶限流、国密 SM3/SM4 校验与报文摘要、推广短链接 `/s/{code}` 高并发 302 重定向与扫码埋点异步回传、高频 GPS 电子围栏打卡与服务器授时 `/edge/time`、弱网离线 SM3 哈希链预检 `/edge/offline/verify`、地方医保插件化适配器（`wuhan` / `qianjiang` 模拟适配器）。**不承载复杂领域事务**。
- **核心业务微服务层（`backend-java/` · Java 21 + Spring Boot 3.4.3）**：承载国家 36 项目录规则引擎、`city_policy` 一地一策、12 状态客户主流程与工单生命周期状态机、100% 机审质控与 A/B/C 质量评价、物理双账套清算与过渡期线下清分台账、推广物料合规生成与 30 天保护期首触/末触归因引擎、院前陪诊与院中交接班转化、IF-08 G 端单向数据过滤输出。
- **多方言数据库适配层（`sql/V1__init_longcare_schema.sql` + `DialectAdapterConfig`）**：生产基线 PostgreSQL 16（`tenant_id` 行级安全策略 RLS + 声明式物理双账套表），兼容达梦（DM8）、人大金仓（KingbaseES）、openGauss 及本地开发验证 H2 PostgreSQL 模式。
- **前端与多端工程（`frontend-web/` + `mobile-uniapp/`）**：
  - `frontend-web`（Vue 3 + TypeScript + Vite）：完整还原高保真原型“长护云枢” Design Token 与四端角色分层配色，覆盖机构后台、加盟商视角、内部质控端、运营驾驶舱、推广二维码/漏斗、双账套清算、院前院中、H5 公开落地页与双端交互式手机预览。
  - `mobile-uniapp`（uni-app Vue 3）：一套代码面向微信小程序、支付宝小程序、H5、Android/iOS，内置断网单调时钟 + SM3 哈希链缓存队列 SDK 与 30 天渠道归因缓存 SDK。

```text
[PC Web / 内部质控 / 运营驾驶舱]     [长护师 App/小程序]     [家属小程序/H5落地页]
               │                             │                          │
               └─────────────────────────────┼──────────────────────────┘
                                             ▼
                    ┌─────────────────────────────────────────────────┐
                    │   Go 1.25 高并发边缘网关 (:8090)                 │
                    │  - /s/{code} 302 重定向 & PV/UV 埋点             │
                    │  - /edge/time 授时 & /edge/gps/heartbeat 围栏    │
                    │  - /edge/offline/verify SM3哈希链预检            │
                    │  - /edge/adapter/{city}/* 地方医保插件化适配器   │
                    │  - SM3/SM4 国密校验 & /api/* 无状态反向代理      │
                    └────────────────────────┬────────────────────────┘
                                             ▼
                    ┌─────────────────────────────────────────────────┐
                    │   Java 21 + Spring Boot 3 核心服务 (:8080)       │
                    │  - 多租户行级隔离拦截器 + 四套独立审计留痕       │
                    │  - 国家36项目录 + city_policy + 住院状态熔断     │
                    │  - 工单状态机 + 执行期快照冻结 + 100%机审质控    │
                    │  - 推广物料合规拦截 + 30天保护期首末触归因       │
                    │  - 物理双账套 (medicare vs commercial) + 过渡清分│
                    │  - 院前陪诊/院中交接班 + IF-08 单向脱敏导出      │
                    └───────────┬────────────────────────┬────────────┘
                                │                        │
                                ▼                        ▼
                  PostgreSQL 16 / 信创库         MinIO 对象存储 / Redis / Kafka
                (RLS + 物理双账套 + 快照)       (15年冷归档证据 vs 90天视频策略)
```

---

## 2. TOP 0 全局合规红线与架构落地映射

| 红线 / 验收项 | 架构与代码落地机制 |
|---|---|
| **AC-01 国家 36 项目录唯一口径** | 预置 `national_36_catalog.json`（20 生活照护 + 16 医疗护理），后端硬拦截“鼻饲护理”等非标准项写入 |
| **AC-02 计划三方签字生效拦截** | `CarePlan.signStatus` 必须为 `THREE_PARTY_SIGNED` 方可生成可执行 `WorkOrder` |
| **AC-03 医疗护理临床指征校验** | `requiresDoctorOrder=true` 的医疗护理项目强制校验 `clinicalIndication` 与 `doctorOrderRef` |
| **AC-04 资质与评估护理物理互斥** | `Staff.roleType` 互斥校验（`ASSESSOR` 不可兼任 `CAREGIVER`）；`staff × service_type × certification` 校验过期自动冻结派单 |
| **AC-05 住院状态四重熔断** | 支持实时接口/轮询/主动上报触发 `HOSPITALIZED_PAUSED`，自动冻结待执行医保排班与结算申报，出院恢复 |
| **AC-06/07 五层证据链与双轨签字** | 定位围栏 + 打卡 + 服务器授时水印照 + SOP + 体征；支持电子 SM3 签名与预印 `work_order_id` 二维码纸质单校验，硬禁止长护师代签 |
| **AC-08 质量评价 60% 与一票否决** | A/B/C 任一类别 <60% 或命中 `ABUSE_ELDERLY` / `UNCERTIFIED_MEDICAL_CARE` 即判定不合格，降为 D 级并暂停派单 |
| **AC-09/25 物理双账套与快照冻结** | `medicare_settlement` 与 `commercial_settlement` 物理分表；`work_order_item` 冗余冻结编码/名称/SOP JSON/单价/规则版本；医保账严禁写入自费/陪诊/陪护 |
| **AC-10/27 获客物料合规与归因** | 硬拦截评估员/经办人员/参保人创建 `commission_eligible=true` 物料；冻结物料仅剥离分润不删码、客户仍可建档；保护期按 `FIRST_TOUCH`/`LAST_TOUCH` 归因且保护 `INPATIENT_CONVERSION` |
| **AC-12 多租户行级隔离** | `TenantInterceptor` + `assertTenantAccess` 校验 `tenant_id`/`org_id`/`site_id`，越权返回 HTTP 403 并写入 `audit_log` |
| **AC-14 独立留存策略** | `city_policy.archiveRetentionYears`（湖北 ≥15 年）与 `videoRetentionDays`（默认 90 天）物理独立参数化 |
| **AC-15/19 院前院中交接与转化** | 陪诊按次、陪护按天/班次统一进商业账；换班须 `bedside_handover` 双方确认方可签到下一班；出院前 7 天自动生成高意向线索 |
| **AC-16 IF-08 单向数据输出** | 仅向政府接收方按字段授权白名单脱敏导出，留存 `api_message_log`，无政府端操作写接口 |
| **AC-20 自费分级治理与公示** | 总部 `HQ-` 全租户可见且分站不可改价；分站 `SITE-{code}-` 校验重名与价格上下限；自动生成公开 H5 价目表与二维码 |
| **AC-23 弱网单调时钟 SM3 链** | 基于 `elapsedRealtime` 单调递增时钟推算时间，逐条校验 `SM3(prevHash + payload)`，时钟回拨或哈希不匹配自动转 `QC_RECTIFYING` |
| **AC-24 清分指令与过渡期闭环** | SaaS 仅生成清分指令，不设资金池；过渡期要求录入银行回单/流水号并由**不同人员（`operator != reviewer`）**完成财务双人复核 |

---

## 3. 信创四层适配矩阵与国密体系（FR-27 / NFR-15 / NFR-16）

| 适配层级 | 默认开发/标准栈 | 信创扩展矩阵 | 解耦实现方式 |
|---|---|---|---|
| **CPU** | x86_64 | 鲲鹏 ARM64 / 飞腾 / 海光 / 兆芯 | 无状态容器多架构构建（Java 21 + Go 1.25 交叉编译） |
| **操作系统** | Linux / Windows | 银河麒麟 V10 / 统信 UOS / openEuler | 容器基础镜像切换 + 不依赖 OS 私有特性 |
| **数据库** | PostgreSQL 16（dev: H2 PG 模式） | 达梦 DM8 / 人大金仓 KingbaseES / openGauss | `DialectAdapterConfig` + 标准 ANSI/TEXT 实体映射，无厂商绑定 SQL |
| **中间件** | Tomcat 10 / Redis / Kafka | 东方通 TongWeb / 金蝶 Apusic / RocketMQ | Spring Boot 嵌入式与外置 Servlet 容器双适配 |
| **国密体系** | BouncyCastle + Pure Go | SM2（验签）/ SM3（摘要与哈希链）/ SM4（CBC 加解密） | Java `GmCryptoService` + Go `internal/crypto/sm.go` 双端互通 |

---

## 4. 分期交付路线（P0-1 / P0-2 / P1）

- **P0-1（首期合规业务闭环版 — 本期已落地实现）**：
  多租户五级组织、三维资质授权、国家 36 项标准目录、`city_policy` 一地一策、推广二维码/短链与 30 天归因、评估隔离与三方签字计划、智能 Top-3 排班、定位/打卡/授时水印/弱网 SM3 离线补传、双轨确认、100% 机审 + A/B/C 质量评价、物理双账套结算与过渡期线下清分台账、自费分级价目公示、院前陪诊/院中交接班与出院转化。
- **P0-2（商业增强与信创等保验收版 — 框架与核心逻辑已预留并实现关键通路）**：
  IF-08 G 端单向脱敏批量输出、驾驶舱六维下钻闭环、长护师 6 维评分自动重算与 A/B/C/D 联动、Go 网关可插拔地方医保适配器与 K8s HPA 水平扩容配置。
- **P1（远期扩展 — 仅保留扩展点）**：
  `iot_event` 表与 `evidence_file.beacon_mac` 字段、IF-04 MQTT 蓝牙/毫米波网关路由占位、IF-12/IF-13 银行分账与税务代征直连协议字段（过渡期严格走 3.8 线下台账）。
