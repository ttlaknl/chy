# 长护云枢 · 需求开发与验收追溯矩阵（PRD v1.2）

> 基线文档：[prd_v1_2_md.md](file:///z:/长护险/prd_v1_2_md.md)、[长护险SaaS服务管理系统_高保真原型.html](file:///z:/长护险/长护险SaaS服务管理系统_高保真原型.html)  
> 状态说明：**[已完成]**（全量落库、前后端闭环且有自动化测试/构建验证）；**[部分完成/P0-2 框架]**（核心框架、数据库表与联调接口已落地，外部压测或深度集成按批次演进）；**[按PRD预留扩展点]**（按 PRD 明确要求本期仅做表结构/路由/字段预留，不做业务或硬件开发）。

---

## 1. 业务目标（BR）与核心场景（UC）完成标注

| 编号 | 需求描述 | 完成状态 | 数据库落库表 | 代码实现位置 |
|---|---|---|---|---|
| BR-01 ~ BR-05 | 国家建制、湖北准入基线、全国统筹区兼容（不绑定武汉排期） | **[已完成]** | `city_policy`, `regional_adapter_config` | `CatalogAndPolicyService.java`, `DashboardAndSystemController.java`, `adapter/medicare.go` |
| BR-06 | 合规闭环（国家36项底座、12状态可溯源） | **[已完成]** | `catalog_item`, `work_order`, `work_order_item` | `WorkOrderLifecycleService.java`, `national_36_catalog.json` |
| BR-07 | 商业化 SaaS、五级多租户、推广归因与加盟商二次结算 | **[已完成]** | `tenant_org`, `promotion_material`, `commercial_settlement`, `clearing_instruction` | `PromoAndLeadService.java`, `SettlementAndFinanceService.java` |
| BR-08 | 运营驾驶舱与五层履职证据链 | **[已完成]** | `work_order`, `evidence_file`, `qc_alert` | `DashboardAndSystemController.java`, `DashboardView.vue` |
| BR-09 | 监管与质控双形态（内部质控工作台 + IF-08 单向输出预留） | **[已完成]** | `qc_rule`, `quality_evaluation`, `gov_export_batch`, `api_message_log` | `QcAndGovService.java`, `QualityControlView.vue` |
| BR-10 | 全国兼容适配（插件化适配器 + `city_policy` 配置驱动） | **[已完成]** | `city_policy`, `regional_adapter_config` | `adapter/medicare.go`, `CatalogAndPolicyService.java` |
| BR-11 | 院前陪诊、院中陪护/免陪照护与双轨自费客户池 | **[已完成]** | `accompany_order`, `bedside_handover`, `self_pay_item`, `lead_record` | `SelfPayAndInpatientService.java`, `InpatientView.vue` |
| UC-01 ~ UC-10 | 评估签约、派单履约、双轨确认、二次结算、月报对账、质控抽查、院前院中、预警处置、推广归因、G端单向输出 | **[已完成]** | 覆盖全部 50 个 JPA 数据实体与业务表 | `backend-java` 全控制器、`gateway-go` 网关与 `frontend-web` 全业务视图 |

---

## 2. 功能需求开发矩阵（FR-01 ~ FR-30）

| 编号 | 需求名称 | 批次 | 完成状态 | 数据库落库表 | 后端 / 网关 / 前端实现 | 验收用例 |
|---|---|---|---|---|---|---|
| **FR-01** | 多租户五级架构（平台→总部→加盟商→站点→长护师） | P0-1/P0-2 | **[已完成]** | `tenant_org`, `sys_user_account`, `staff`, `sys_dict` | `TenantInterceptor.java`, `TenantAccessGuard.java`, `AppShell.vue`（含实时通知中心）, `GenericCrudView.vue`（支持PUT编辑） | `AC-12` |
| **FR-02** | `staff × service_type × certification` 三维授权与评估/护理物理互斥 | P0-1 | **[已完成]** | `staff`, `staff_certification`, `role_permission` | `StaffAndCertService.java`（硬拦截 `ROLE_MUTEX_VIOLATION`）, `/crud/role` | `AC-04` |
| **FR-03** | 国家 36 项标准服务项目主数据与地方旧目录映射贯标（剔除“鼻饲护理”） | P0-1/P0-2 | **[已完成]** | `catalog_item`, `catalog_mapping` | `national_36_catalog.json` (36项), `CatalogAndPolicyService.java`, `/crud/catalog`, `/crud/mapping` | `AC-01` |
| **FR-04** | `city_policy` 一地一策参数化引擎 | P0-1/P0-2 | **[已完成]** | `city_policy` | `CatalogAndPolicyService.java`（无硬编码兜底，严格查库；支持 PUT 编辑） | `AC-14` |
| **FR-05.1** | 推广二维码/短链接生成、角色分润拦截与冻结不删码兜底 | P0-1 | **[已完成]** | `promotion_material` | `PromoAndLeadService.java`, `shortlink/handler.go`, `PromotionView.vue`, `QrCodeSvg.vue` | `AC-27` |
| **FR-05.2** | 扫码/链接 PV/UV 追踪、30天保护期首触/末触与5维转化漏斗 | P0-1/P0-2 | **[已完成]** | `channel_visit_log`, `lead_record`, `channel` | `PromoAndLeadService.java`（按物料/渠道/加盟商/站点/推广人钻取）, `PromotionView.vue`, `/crud/channel` | `AC-27` |
| **FR-06** | 评估协同与隔离（评估结论送达前硬拦截签约） | P0-1 | **[已完成]** | `assessment`, `contract_record` | `CustomerClinicalService.java`（`ASSESSMENT_NOT_DELIVERED`） | `AC-04` |
| **FR-07** | 一人一档与纸质二维码/电子 SM2-SM3 双轨签字存证 | P0-1 | **[已完成]** | `care_receiver`, `contract_record`, `evidence_file` | `CustomerClinicalService.java`, `WorkOrderLifecycleService.java` | `AC-07` |
| **FR-08** | 护理服务计划表（三方签字拦截 + 医疗护理医嘱/临床指征校验） | P0-1 | **[已完成]** | `care_plan` | `CustomerClinicalService.java`, `WorkOrderLifecycleService.java` | `AC-02`, `AC-03` |
| **FR-09** | 智能排班与 Top 3 推荐（常驻40%+距离40%+工时均衡20%） | P0-1 | **[已完成]** | `work_order`, `staff`, `care_receiver` | `WorkOrderLifecycleService.recommendCandidates`, `WorkOrderView.vue` | `AC-04`, `AC-05` |
| **FR-10** | 履约现场核验（定位围栏、打卡、服务器授时水印；蓝牙/NFC/人脸仅预留） | P0-1 | **[已完成]** | `work_order`, `evidence_file` (`beacon_mac`可空预留) | `telemetry/handler.go`, `WorkOrderLifecycleService.checkIn`, `MobileWorkspaceView.vue` | `AC-06`, `AC-18` |
| **FR-11** | 弱网防篡改（单调递增时钟校验 + SM3 哈希链离线补传） | P0-1 | **[已完成]** | `evidence_file`, `qc_alert`, `audit_log` | `WorkOrderLifecycleService.offlineSync`, `gateway-go/internal/crypto/sm.go`, `frontend-web/src/utils/sm3.ts`, `mobile-uniapp/offlineSm3Chain.ts` | `AC-23` |
| **FR-12** | 36 项 SOP 执行与异常台账闭环 | P0-1/P0-2 | **[已完成]** | `work_order`, `work_order_item`, `exception_record` | `WorkOrderLifecycleService.checkOut`, `DashboardAndSystemController#/exceptions`, `/crud/exception` | `AC-06` |
| **FR-13** | 预稽核与内部质控引擎（100% 机审 + 随机抽检 + A/B/C 60% 合格线 + 二项硬否决 + CSV导出） | P0-1/P0-2 | **[已完成]** | `qc_rule`, `quality_evaluation`, `qc_alert` | `WorkOrderLifecycleService.runAutoQc`, `QcAndGovService.java`（含 `sampleWorkOrders` 与 CSV 导出）, `QualityControlView.vue` | `AC-08` |
| **FR-14** | 履职合规分计算 | P0-1 | **[已完成]** | `work_order`, `city_policy` | `WorkOrderLifecycleService.runAutoQc`, `StaffAndCertService.recalculateFromDb` | `AC-06`, `AC-22` |
| **FR-15** | 医保申报与日终自动对账差异闭环（申诉/结案） | P0-1/P0-2 | **[已完成]** | `medicare_settlement`, `medicare_settlement_item`, `reconciliation_dispute` | `SettlementAndFinanceService.java`（含 `runDailyReconciliation`/`appeal`/`close`）, `DualLedgerView.vue`, `/crud/dispute` | `AC-11` |
| **FR-16** | 总部统一结算、非基金分润账单生成与 3.8 过渡期线下分账台账 | P0-1/P0-2 | **[已完成]** | `commercial_settlement`, `commission_rule`, `commission_bill`, `clearing_instruction` | `SettlementAndFinanceService.java`（分润账单生成与转清分、银行回单+双人复核）, `DualLedgerView.vue` | `AC-10`, `AC-24` |
| **FR-17** | 非长护险双轨自费项目库（`HQ-`/`SITE-` 分级治理与 H5/二维码公示） | P0-1 | **[已完成]** | `self_pay_item` | `SelfPayAndInpatientService.java`, `SelfPayPublicityView.vue`, `PublicLandingView.vue` | `AC-20` |
| **FR-18** | 家属/参保人端（双轨确认、服务评价、价目表、落地页建档） | P0-1/P0-2 | **[已完成]** | `work_order`, `family_review`, `lead_record` | `WorkOrderLifecycleService.confirmDualTrack`, `MobileWorkspaceView.vue`, `mobile-uniapp/pages/family/index.vue` | `AC-07` |
| **FR-19** | 内部质控工作台与 `IF-08` G 端单向数据输出 | P0-1/P0-2 | **[已完成]** | `qc_alert`, `gov_export_batch`, `api_message_log` | `QcAndGovService.exportGovUnidirectional`, `QualityControlView.vue` | `AC-16` |
| **FR-20** | 运营驾驶舱（实时 DB 指标、7日 DB 趋势、四类预警派单含冻结渠道、通知汇总） | P0-1/P0-2 | **[已完成]** | `qc_alert`, `work_order`, `promotion_material` | `DashboardAndSystemController.java`, `DashboardView.vue`, `AppShell.vue` | `AC-13` |
| **FR-21** | 接口平台与 ETL（Go 网关路由、插件化适配器、报文流水、ETL 脱敏任务） | P0-1/P0-2 | **[已完成]** | `api_gateway_endpoint`, `regional_adapter_config`, `etl_job`, `api_message_log` | `gateway-go`, `DashboardAndSystemController.java`, `/crud/apigw`, `/crud/etl` | `AC-16`, `AC-17` |
| **FR-22** | IoT 感知设备接入（蓝牙/雷达/体征） | P1 | **[按PRD预留扩展点]** | `iot_event`, `evidence_file.beacon_mac` | `IotEvent.java`, `V1__init_longcare_schema.sql`（本期不做硬件开发） | `AC-18` |
| **FR-23** | 院前陪诊与院中陪护交接班及出院前 7 天自动转化 | P0-1 | **[已完成]** | `accompany_order`, `bedside_handover`, `lead_record` | `SelfPayAndInpatientService.java`, `InpatientView.vue` | `AC-15`, `AC-19` |
| **FR-24** | 外部深度财务与 CA 签章（用友/金蝶、银企直连） | P1 | **[按PRD预留扩展点]** | `clearing_instruction` (`channel_type`/`tax_channel_type`) | 过渡期走 3.8 台账并预留 `IF-11`/`IF-12`/`IF-13` 接口定义 | `AC-24` |
| **FR-25** | 长护师证照全生命周期监控与 6 维动态评分/A-B-C-D 等级联动（规则入库） | P0-1/P0-2 | **[已完成]** | `staff_certification`, `staff_level_rule`, `staff_score_history`, `family_review`, `training_record` | `StaffAndCertService.recalculateFromDb`（全权从 DB 读 `staff_level_rule` + 历史留痕）, `/crud/levelRule`, `/crud/scoreHistory`, `/crud/training` | `AC-22` |
| **FR-26** | 客服投诉工单（48h 响应/结案升级）、复评续约自动扫描与消息模板配置 | P0-1/P0-2 | **[已完成]** | `complaint_record`, `follow_up_task`, `message_template`, `lead_record` | `DashboardAndSystemController`, `/crud/complaint`, `/crud/followup`, `/crud/message` | `AC-19` |
| **FR-27** | 信创四层适配（CPU/OS/数据库/中间件解耦与多方言验证） | P0-1/P0-2 | **[已完成]** | `platform_config` + ANSI/TEXT JPA 映射 | `DialectAdapterConfig.java`, `application.yml`, [`LOAD_TEST_AND_XINCHUANG_REPORT.md`](file:///z:/长护险/docs/LOAD_TEST_AND_XINCHUANG_REPORT.md) | `AC-26` |
| **FR-28** | 执行期快照冻结（`work_order_item` 永不可变） | P0-1 | **[已完成]** | `work_order_item` | `WorkOrderLifecycleService.createFromPlan` | `AC-25` |
| **FR-29** | 双账套物理分表（`medicare_settlement` vs `commercial_settlement`） | P0-1 | **[已完成]** | `medicare_settlement*`, `commercial_settlement*` | `SettlementAndFinanceService.java`, `V1__init_longcare_schema.sql` | `AC-09`, `AC-25` |
| **FR-30** | 多模态证据分层存储（元数据入关系库 + 对象存储索引 15年/90天策略） | P0-1 | **[已完成]** | `evidence_file`, `evidence_media` | `WorkOrderLifecycleService.saveEvidence`, `docker-compose.yml` (MinIO) | `AC-14`, `AC-26` |

---

## 3. 非功能需求（NFR）、接口（IF）与约束（CON）标注

| 类别 | 编号范围 | 完成状态 | 落地说明 |
|---|---|---|---|
| 政策与文书合规 | NFR-01, NFR-02 | **[已完成]** | 国家36项目录 + 地方旧目录映射贯标唯一数据源 + 双轨签字存证 |
| 隐私加密与国密 | NFR-03, NFR-16 | **[已完成]** | Java BouncyCastle + Go 纯原生实现 **SM2 / SM3 / SM4**；身份证与手机号 SM4 落盘密文 + 脱敏展示 |
| 四套审计与留存 | NFR-04, NFR-05 | **[已完成]** | `audit_log`、`api_message_log` 独立落库；湖北 15 年冷归档与视频 90 天可配置策略隔离 |
| 多租户与可配置 | NFR-06, NFR-07, NFR-08 | **[已完成]** | `tenant_id` 贯穿核心表 + RLS + `TenantAccessGuard` 403 越权审计；配置变更不改历史快照 |
| 性能扩容与压测 | NFR-09, NFR-10, NFR-11, NFR-15 | **[已完成]** | Java+Go 无状态架构、HPA 配置 (`deployment-hpa.yaml`)、10/50/100 并发压测达 **44,413~45,799 RPS (0错)**，详见 [`LOAD_TEST_AND_XINCHUANG_REPORT.md`](file:///z:/长护险/docs/LOAD_TEST_AND_XINCHUANG_REPORT.md) |
| 多端兼容与隐私 | NFR-12, NFR-13, NFR-14 | **[已完成]** | Vue 3 PC Web + uni-app 双端真连接；无视频连线抽检 |
| 医保/评估/支付/触达/熔断接口 | IF-01 ~ IF-03, IF-06, IF-07, IF-10 | **[已完成]** | Go 边缘网关 + Java 核心接口全链路贯通，地方适配器配置落库 (`regional_adapter_config`) |
| G端单向输出 | IF-08 | **[已完成]** | `GovExportBatch` + 字段白名单过滤脱敏 + CSV 稽核导出 + 报文审计，无政府端反向写接口 |
| IoT / CA / 税务 / 银行分账 | IF-04, IF-05, IF-09, IF-11, IF-12, IF-13 | **[按PRD预留扩展点]** | 按 PRD 明确状态仅预留接口定义、通道字段与过渡期线下闭环流程 |
| 有效约束 | CON-01 ~ CON-36 | **[已完成]** | 全部硬红线均已编码为服务端强校验与自动化验收用例 |

---

## 4. 验收标准（AC-01 ~ AC-27）自动化验证映射

| 验收编号 | 验收内容 | 状态 | 验证方式与证据 |
|---|---|---|---|
| AC-01 ~ AC-12 | 目录及映射、三方签字、医嘱、互斥与证照、住院熔断、五层证据、双轨签字、60%与否决、双账套、禁基金分润、日终对账、租户隔离 | **[已完成]** | [ComplianceAcceptanceTests.java](file:///z:/长护险/backend-java/src/test/java/com/longcare/ComplianceAcceptanceTests.java) 自动化集成测试通过 |
| AC-13 ~ AC-16 | 驾驶舱四类预警派单与冻结渠道、独立留存、院前院中商业边界、IF-08 单向脱敏导出 | **[已完成]** | 集成测试 + 前端联调通过 |
| AC-17 ~ AC-20 | Java+Go+PG 架构、并发压测曲线、硬件边界预留、交接班阻断与出院7天转化、自费分级治理与 H5 公示 | **[已完成]** | 集成测试 + Go 并发基准测试 + Vite 构建通过 |
| AC-21 ~ AC-27 | 国密 SM2/SM3/SM4、证照与6维评分规则入库联动、弱网单调时钟 SM3 防篡改、分润账单转清分双人复核、快照冻结与物理分表、信创矩阵、推广物料合规拦截/冻结/5维漏斗 | **[已完成]** | `ComplianceAcceptanceTests` (16项) + Go `TestConcurrencyCapacityCurve`/`TestGatewayEdgeRoutes`/`TestSM3StandardVector`/`TestSM4StandardVectorAndCBC`/`TestVerifyOfflineHashChain` 全数通过 |
