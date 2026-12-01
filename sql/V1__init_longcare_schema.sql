-- ============================================================================
-- 长护云枢 · 长护险机构服务管理系统 (SaaS) PostgreSQL 16 核心库 DDL
-- 依据：prd_v1_2_md.md 第 6.1 节 & 第 7 章硬约束
-- 特性：
--   1. tenant_id 贯穿核心业务表，启用 PostgreSQL Row-Level Security (RLS)
--   2. 物理双账套：medicare_settlement 与 commercial_settlement 独立建表
--   3. work_order_item 执行期快照冻结（编码/名称/SOP JSON/单价/规则版本）
--   4. 推广物料 promotion_material & channel_visit_log 全链路归因
--   5. 多模态证据分层与独立留存（15年冷归档 vs 90天视频策略）
--   6. IoT 扩展字段与预留表 (beacon_mac, iot_event)
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- 1. 组织与多租户五级架构
CREATE TABLE IF NOT EXISTS tenant_org (
    id              VARCHAR(64) PRIMARY KEY,
    tenant_id       VARCHAR(64) NOT NULL,
    parent_id       VARCHAR(64),
    org_code        VARCHAR(64) NOT NULL,
    name            VARCHAR(128) NOT NULL,
    org_level       VARCHAR(32) NOT NULL CHECK (org_level IN ('PLATFORM', 'HQ', 'FRANCHISEE', 'SITE')),
    owner_name      VARCHAR(64),
    contact_phone   VARCHAR(64),
    staff_count     INTEGER DEFAULT 0,
    status          VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS role_permission (
    id              VARCHAR(64) PRIMARY KEY,
    tenant_id       VARCHAR(64) NOT NULL,
    role_name       VARCHAR(64) NOT NULL,
    data_scope      VARCHAR(32) NOT NULL,
    permissions_json TEXT NOT NULL,
    status          VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS staff (
    id              VARCHAR(64) PRIMARY KEY,
    tenant_id       VARCHAR(64) NOT NULL,
    org_id          VARCHAR(64) NOT NULL,
    site_id         VARCHAR(64) NOT NULL,
    name            VARCHAR(64) NOT NULL,
    phone_encrypted VARCHAR(256),
    phone_masked    VARCHAR(32),
    role_type       VARCHAR(32) NOT NULL CHECK (role_type IN ('CAREGIVER', 'ASSESSOR', 'STATION_MANAGER', 'HQ_ADMIN', 'QC_AUDITOR', 'FINANCE')),
    rating_score    NUMERIC(5,2) NOT NULL DEFAULT 90.00,
    rating_level    VARCHAR(8) NOT NULL DEFAULT 'A',
    monthly_orders  INTEGER NOT NULL DEFAULT 0,
    monthly_hours   NUMERIC(8,2) NOT NULL DEFAULT 0,
    dispatch_status VARCHAR(32) NOT NULL DEFAULT 'ELIGIBLE',
    home_lat        NUMERIC(10,6),
    home_lng        NUMERIC(10,6),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS staff_certification (
    id              VARCHAR(64) PRIMARY KEY,
    tenant_id       VARCHAR(64) NOT NULL,
    staff_id        VARCHAR(64) NOT NULL REFERENCES staff(id),
    cert_type       VARCHAR(64) NOT NULL,
    service_type    VARCHAR(32) NOT NULL CHECK (service_type IN ('LIFE_CARE', 'MEDICAL_CARE', 'REHAB_GUIDANCE', 'ASSESSMENT')),
    cert_no         VARCHAR(64) NOT NULL,
    expire_date     DATE NOT NULL,
    file_url        VARCHAR(512),
    status          VARCHAR(32) NOT NULL DEFAULT 'VALID',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 2. 国家 36 项标准目录与一地一策配置
CREATE TABLE IF NOT EXISTS catalog_item (
    id                      VARCHAR(64) PRIMARY KEY,
    code                    VARCHAR(32) NOT NULL UNIQUE,
    name                    VARCHAR(128) NOT NULL,
    category                VARCHAR(64) NOT NULL,
    sub_category            VARCHAR(64) NOT NULL,
    service_content         TEXT NOT NULL,
    sop_json                TEXT NOT NULL,
    reference_price         NUMERIC(10,2) NOT NULL,
    min_duration_minutes    INTEGER NOT NULL DEFAULT 30,
    requires_doctor_order   BOOLEAN NOT NULL DEFAULT FALSE,
    catalog_version         VARCHAR(64) NOT NULL,
    status                  VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS city_policy (
    id                      VARCHAR(64) PRIMARY KEY,
    tenant_id               VARCHAR(64) NOT NULL,
    city_code               VARCHAR(32) NOT NULL,
    city_name               VARCHAR(64) NOT NULL,
    pay_ratio               NUMERIC(5,4) NOT NULL DEFAULT 0.7500,
    monthly_cap             NUMERIC(10,2) NOT NULL DEFAULT 1200.00,
    weekly_freq_limit       INTEGER NOT NULL DEFAULT 4,
    archive_retention_years INTEGER NOT NULL DEFAULT 15,
    video_retention_days    INTEGER NOT NULL DEFAULT 90,
    declaration_cutoff_day  INTEGER NOT NULL DEFAULT 5,
    attribution_mode        VARCHAR(32) NOT NULL DEFAULT 'FIRST_TOUCH',
    attribution_window_days INTEGER NOT NULL DEFAULT 30,
    default_sign_track      VARCHAR(32) NOT NULL DEFAULT 'PAPER_QR',
    duty_weights_json       TEXT NOT NULL,
    policy_version          VARCHAR(32) NOT NULL,
    status                  VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

-- 3. 渠道推广物料与全链路归因
CREATE TABLE IF NOT EXISTS channel (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    name                VARCHAR(128) NOT NULL,
    channel_type        VARCHAR(32) NOT NULL,
    attribution_rule    VARCHAR(32) NOT NULL DEFAULT 'FIRST_TOUCH',
    commission_rate     NUMERIC(5,4) NOT NULL DEFAULT 0.0800,
    status              VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS promotion_material (
    material_id         VARCHAR(64) PRIMARY KEY,
    short_code          VARCHAR(32) NOT NULL UNIQUE,
    tenant_id           VARCHAR(64) NOT NULL,
    org_id              VARCHAR(64) NOT NULL,
    site_id             VARCHAR(64) NOT NULL,
    channel_id          VARCHAR(64) NOT NULL,
    promoter_id         VARCHAR(64) NOT NULL,
    promoter_name       VARCHAR(64) NOT NULL,
    promoter_role       VARCHAR(32) NOT NULL,
    material_type       VARCHAR(32) NOT NULL CHECK (material_type IN ('MINIAPP_QR', 'H5_QR', 'SHORT_LINK')),
    landing_scene       VARCHAR(64) NOT NULL,
    target_url          VARCHAR(512) NOT NULL,
    commission_eligible BOOLEAN NOT NULL DEFAULT TRUE,
    pv_count            BIGINT NOT NULL DEFAULT 0,
    uv_count            BIGINT NOT NULL DEFAULT 0,
    status              VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'FROZEN')),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS channel_visit_log (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    material_id         VARCHAR(64) NOT NULL REFERENCES promotion_material(material_id),
    short_code          VARCHAR(32) NOT NULL,
    visitor_key         VARCHAR(128) NOT NULL,
    touch_type          VARCHAR(32) NOT NULL,
    is_new_visitor      BOOLEAN NOT NULL DEFAULT TRUE,
    converted_lead_id   VARCHAR(64),
    visited_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS lead (
    id                      VARCHAR(64) PRIMARY KEY,
    tenant_id               VARCHAR(64) NOT NULL,
    org_id                  VARCHAR(64) NOT NULL,
    site_id                 VARCHAR(64) NOT NULL,
    name                    VARCHAR(64) NOT NULL,
    phone_encrypted         VARCHAR(256) NOT NULL,
    phone_masked            VARCHAR(32) NOT NULL,
    id_no_hash              VARCHAR(128),
    source_type             VARCHAR(32) NOT NULL,
    source_material_id      VARCHAR(64),
    touch_type              VARCHAR(32),
    channel_id              VARCHAR(64),
    promoter_id             VARCHAR(64),
    commission_eligible     BOOLEAN NOT NULL DEFAULT TRUE,
    attribution_expire_at   TIMESTAMPTZ,
    stage                   VARCHAR(32) NOT NULL DEFAULT 'NEW',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 4. 评估、客户一人一档、护理计划与合同
CREATE TABLE IF NOT EXISTS care_receiver (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    org_id              VARCHAR(64) NOT NULL,
    site_id             VARCHAR(64) NOT NULL,
    archive_no          VARCHAR(64) NOT NULL,
    name                VARCHAR(64) NOT NULL,
    id_no_encrypted     VARCHAR(256) NOT NULL,
    id_no_masked        VARCHAR(32) NOT NULL,
    phone_encrypted     VARCHAR(256),
    phone_masked        VARCHAR(32),
    disability_level    VARCHAR(32) NOT NULL,
    funding_type        VARCHAR(32) NOT NULL CHECK (funding_type IN ('MEDICARE', 'COMMERCIAL', 'SELF_PAY')),
    address             VARCHAR(256),
    lat                 NUMERIC(10,6),
    lng                 NUMERIC(10,6),
    status              VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'HOSPITALIZED_PAUSED', 'TERMINATED')),
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS assessment (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    customer_id         VARCHAR(64) NOT NULL REFERENCES care_receiver(id),
    assessor_id         VARCHAR(64) NOT NULL,
    disability_level    VARCHAR(32) NOT NULL,
    scale_summary       TEXT,
    service_advice      TEXT NOT NULL,
    status              VARCHAR(32) NOT NULL DEFAULT 'PENDING_REVIEW',
    delivered_at        TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS care_plan (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    org_id              VARCHAR(64) NOT NULL,
    site_id             VARCHAR(64) NOT NULL,
    customer_id         VARCHAR(64) NOT NULL REFERENCES care_receiver(id),
    assessment_id       VARCHAR(64) NOT NULL REFERENCES assessment(id),
    items_json          TEXT NOT NULL,
    weekly_frequency    INTEGER NOT NULL,
    clinical_indication TEXT,
    doctor_order_ref    VARCHAR(128),
    sign_status         VARCHAR(32) NOT NULL DEFAULT 'DRAFT' CHECK (sign_status IN ('DRAFT', 'PENDING_FAMILY', 'THREE_PARTY_SIGNED')),
    status              VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS contract (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    customer_id         VARCHAR(64) NOT NULL REFERENCES care_receiver(id),
    contract_type       VARCHAR(64) NOT NULL,
    sign_track          VARCHAR(32) NOT NULL CHECK (sign_track IN ('ELECTRONIC', 'PAPER_QR', 'DUAL_TRACK')),
    sm3_digest          VARCHAR(128),
    paper_qr_code       VARCHAR(128),
    status              VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    signed_at           TIMESTAMPTZ
);

-- 5. 工单全生命周期、执行期快照冻结、五层证据链（含弱网与 IoT 预留字段）
CREATE TABLE IF NOT EXISTS work_order (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    org_id              VARCHAR(64) NOT NULL,
    site_id             VARCHAR(64) NOT NULL,
    order_no            VARCHAR(64) NOT NULL UNIQUE,
    plan_id             VARCHAR(64),
    customer_id         VARCHAR(64) NOT NULL REFERENCES care_receiver(id),
    staff_id            VARCHAR(64),
    funding_type        VARCHAR(32) NOT NULL CHECK (funding_type IN ('MEDICARE', 'COMMERCIAL', 'SELF_PAY')),
    scheduled_start     TIMESTAMPTZ,
    scheduled_end       TIMESTAMPTZ,
    check_in_time       TIMESTAMPTZ,
    check_out_time      TIMESTAMPTZ,
    duration_minutes    INTEGER DEFAULT 0,
    geofence_passed     BOOLEAN DEFAULT FALSE,
    watermark_photo_hash VARCHAR(128),
    sop_completed_json  TEXT,
    vitals_json         TEXT,
    sign_track          VARCHAR(32),
    signer_id           VARCHAR(64),
    paper_qr_code       VARCHAR(128),
    offline_sync_status VARCHAR(32) DEFAULT 'NONE',
    duty_score          NUMERIC(5,2),
    exception_reason    TEXT,
    status              VARCHAR(32) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 执行期快照冻结表：规则与价格修改不影响已生成历史工单明细
CREATE TABLE IF NOT EXISTS work_order_item (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    work_order_id       VARCHAR(64) NOT NULL REFERENCES work_order(id),
    item_code           VARCHAR(32) NOT NULL,
    item_name           VARCHAR(128) NOT NULL,
    sop_snapshot_json   TEXT NOT NULL,
    unit_price          NUMERIC(10,2) NOT NULL,
    policy_version      VARCHAR(32) NOT NULL,
    requires_doctor_order BOOLEAN NOT NULL DEFAULT FALSE,
    clinical_indication TEXT,
    doctor_order_ref    VARCHAR(128),
    frozen_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS evidence_file (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    work_order_id       VARCHAR(64) NOT NULL REFERENCES work_order(id),
    evidence_type       VARCHAR(32) NOT NULL,
    lat                 NUMERIC(10,6),
    lng                 NUMERIC(10,6),
    server_timestamp    BIGINT NOT NULL,
    monotonic_clock_ms  BIGINT,
    sm3_hash            VARCHAR(128) NOT NULL,
    prev_sm3_hash       VARCHAR(128),
    clock_anomaly       BOOLEAN NOT NULL DEFAULT FALSE,
    beacon_mac          VARCHAR(64), -- P1 IoT 蓝牙信标预留扩展字段（可空）
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS evidence_media (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    evidence_file_id    VARCHAR(64) NOT NULL REFERENCES evidence_file(id),
    bucket_prefix       VARCHAR(128) NOT NULL,
    object_key          VARCHAR(256) NOT NULL,
    media_category      VARCHAR(32) NOT NULL CHECK (media_category IN ('PERFORMANCE_EVIDENCE', 'VIDEO_MONITOR')),
    retention_days      INTEGER NOT NULL, -- 履约证据 5475天(15年)冷归档；视频监控 90天可配
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 6. 质控规则、质量评价与内部预警
CREATE TABLE IF NOT EXISTS qc_rule (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    name                VARCHAR(128) NOT NULL,
    stage               VARCHAR(32) NOT NULL,
    severity            VARCHAR(32) NOT NULL,
    expression_text     TEXT NOT NULL,
    hit_count           INTEGER NOT NULL DEFAULT 0,
    status              VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS quality_evaluation (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    work_order_id       VARCHAR(64) NOT NULL,
    staff_id            VARCHAR(64) NOT NULL,
    cat_a_score         NUMERIC(5,2) NOT NULL,
    cat_b_score         NUMERIC(5,2) NOT NULL,
    cat_c_score         NUMERIC(5,2) NOT NULL,
    veto_hit            VARCHAR(64) NOT NULL DEFAULT 'NONE',
    result              VARCHAR(32) NOT NULL,
    evaluated_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS qc_alert (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    alert_type          VARCHAR(64) NOT NULL,
    target_ref          VARCHAR(128) NOT NULL,
    source              VARCHAR(64) NOT NULL,
    dispatched_task_type VARCHAR(32),
    status              VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 7. 物理双账套（严禁共用通用 settlement 表）
CREATE TABLE IF NOT EXISTS medicare_settlement (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    batch_no            VARCHAR(64) NOT NULL UNIQUE,
    billing_month       VARCHAR(16) NOT NULL,
    total_amount        NUMERIC(12,2) NOT NULL DEFAULT 0,
    policy_version      VARCHAR(32) NOT NULL,
    status              VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS medicare_settlement_item (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    settlement_id       VARCHAR(64) NOT NULL REFERENCES medicare_settlement(id),
    work_order_id       VARCHAR(64) NOT NULL REFERENCES work_order(id),
    amount              NUMERIC(12,2) NOT NULL
);

CREATE TABLE IF NOT EXISTS commercial_settlement (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    batch_no            VARCHAR(64) NOT NULL UNIQUE,
    billing_month       VARCHAR(16) NOT NULL,
    total_amount        NUMERIC(12,2) NOT NULL DEFAULT 0,
    distributable_margin NUMERIC(12,2) NOT NULL DEFAULT 0,
    status              VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS commercial_settlement_item (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    settlement_id       VARCHAR(64) NOT NULL REFERENCES commercial_settlement(id),
    source_order_id     VARCHAR(64) NOT NULL,
    source_type         VARCHAR(32) NOT NULL,
    amount              NUMERIC(12,2) NOT NULL
);

-- 8. 自费分级目录、分润规则与清分过渡台账
CREATE TABLE IF NOT EXISTS self_pay_item (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    item_code           VARCHAR(64) NOT NULL UNIQUE,
    scope               VARCHAR(16) NOT NULL CHECK (scope IN ('HQ', 'SITE')),
    site_code           VARCHAR(32) NOT NULL,
    name                VARCHAR(128) NOT NULL,
    price               NUMERIC(10,2) NOT NULL,
    min_price           NUMERIC(10,2) NOT NULL DEFAULT 0,
    max_price           NUMERIC(10,2) NOT NULL DEFAULT 99999,
    category            VARCHAR(64) NOT NULL,
    publicity_channel   VARCHAR(32) NOT NULL DEFAULT 'BOTH',
    status              VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS commission_rule (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    name                VARCHAR(128) NOT NULL,
    base_type           VARCHAR(32) NOT NULL CHECK (base_type IN ('NON_FUND_MARGIN', 'SELF_PAY_MARGIN', 'INPATIENT_MARGIN')),
    rate                NUMERIC(5,4) NOT NULL,
    status              VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS clearing_instruction (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    instruction_no      VARCHAR(64) NOT NULL UNIQUE,
    payee_name          VARCHAR(128) NOT NULL,
    amount              NUMERIC(12,2) NOT NULL,
    channel_type        VARCHAR(32) NOT NULL DEFAULT 'OFFLINE_TRANSITION',
    tax_channel_type    VARCHAR(32) NOT NULL DEFAULT 'OFFLINE_TAX',
    bank_receipt_no     VARCHAR(128),
    operator_id         VARCHAR(64),
    reviewer_id         VARCHAR(64),
    tax_proof_no        VARCHAR(128),
    status              VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- 9. 院前陪诊与院中陪护交接
CREATE TABLE IF NOT EXISTS accompany_order (
    id                      VARCHAR(64) PRIMARY KEY,
    tenant_id               VARCHAR(64) NOT NULL,
    org_id                  VARCHAR(64) NOT NULL,
    site_id                 VARCHAR(64) NOT NULL,
    order_no                VARCHAR(64) NOT NULL UNIQUE,
    customer_id             VARCHAR(64) NOT NULL,
    customer_name           VARCHAR(64) NOT NULL,
    order_type              VARCHAR(32) NOT NULL CHECK (order_type IN ('PRE_ACCOMPANY', 'INPATIENT_BEDSIDE')),
    billing_mode            VARCHAR(32) NOT NULL CHECK (billing_mode IN ('PER_VISIT', 'PER_DAY_SHIFT')),
    funding_type            VARCHAR(32) NOT NULL DEFAULT 'COMMERCIAL' CHECK (funding_type = 'COMMERCIAL'),
    hospital_ward           VARCHAR(128) NOT NULL,
    days_or_visits          INTEGER NOT NULL DEFAULT 1,
    amount                  NUMERIC(10,2) NOT NULL,
    expected_discharge_date DATE,
    conversion_triggered    BOOLEAN NOT NULL DEFAULT FALSE,
    status                  VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS bedside_handover (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    accompany_order_id  VARCHAR(64) NOT NULL REFERENCES accompany_order(id),
    from_staff_id       VARCHAR(64) NOT NULL,
    to_staff_id         VARCHAR(64) NOT NULL,
    vitals_note         TEXT NOT NULL,
    risk_note           TEXT NOT NULL,
    belongings_note     TEXT NOT NULL,
    from_confirmed      BOOLEAN NOT NULL DEFAULT FALSE,
    to_confirmed        BOOLEAN NOT NULL DEFAULT FALSE,
    status              VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    confirmed_at        TIMESTAMPTZ
);

-- 10. 等保三级四套独立审计日志 & G 端输出 & IoT 预留表
CREATE TABLE IF NOT EXISTS audit_log (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    operator_id         VARCHAR(64) NOT NULL,
    module              VARCHAR(64) NOT NULL,
    action              VARCHAR(64) NOT NULL,
    detail              TEXT,
    result              VARCHAR(32) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS api_message_log (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    interface_code      VARCHAR(32) NOT NULL,
    direction           VARCHAR(16) NOT NULL,
    receiver            VARCHAR(128),
    payload_sm3         VARCHAR(128) NOT NULL,
    payload_snapshot    TEXT NOT NULL,
    status              VARCHAR(32) NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- P1 IoT 设备事件预留表（本期仅建表预留，不开发采集逻辑）
CREATE TABLE IF NOT EXISTS iot_event (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    device_type         VARCHAR(32) NOT NULL,
    beacon_mac          VARCHAR(64),
    work_order_id       VARCHAR(64),
    raw_payload         TEXT,
    received_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ============================================================================
-- 行级安全策略 (RLS) 示例：强制按 app.current_tenant_id 隔离
-- ============================================================================
ALTER TABLE care_receiver ENABLE ROW LEVEL SECURITY;
ALTER TABLE work_order ENABLE ROW LEVEL SECURITY;
ALTER TABLE medicare_settlement ENABLE ROW LEVEL SECURITY;
ALTER TABLE commercial_settlement ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS tenant_isolation_care_receiver ON care_receiver;
CREATE POLICY tenant_isolation_care_receiver ON care_receiver
    USING (tenant_id = current_setting('app.current_tenant_id', true));

DROP POLICY IF EXISTS tenant_isolation_work_order ON work_order;
CREATE POLICY tenant_isolation_work_order ON work_order
    USING (tenant_id = current_setting('app.current_tenant_id', true));

DROP POLICY IF EXISTS tenant_isolation_medicare_settlement ON medicare_settlement;
CREATE POLICY tenant_isolation_medicare_settlement ON medicare_settlement
    USING (tenant_id = current_setting('app.current_tenant_id', true));

DROP POLICY IF EXISTS tenant_isolation_commercial_settlement ON commercial_settlement;
CREATE POLICY tenant_isolation_commercial_settlement ON commercial_settlement
    USING (tenant_id = current_setting('app.current_tenant_id', true));

-- 11. 系统账号、评分历史追溯、家属评价与地方适配配置
CREATE TABLE IF NOT EXISTS sys_user_account (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    org_id              VARCHAR(64) NOT NULL,
    site_id             VARCHAR(64) NOT NULL,
    user_id             VARCHAR(64) NOT NULL UNIQUE,
    role                VARCHAR(32) NOT NULL,
    tab_label           VARCHAR(64) NOT NULL,
    display_name        VARCHAR(64) NOT NULL,
    short_label         VARCHAR(16) NOT NULL,
    default_route       VARCHAR(128) NOT NULL,
    linked_staff_id     VARCHAR(64),
    linked_customer_id  VARCHAR(64),
    sort_order          INTEGER NOT NULL DEFAULT 1,
    status              VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS staff_score_history (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    staff_id            VARCHAR(64) NOT NULL REFERENCES staff(id),
    duty_score          NUMERIC(5,2),
    eval_score          NUMERIC(5,2),
    satisfaction_score  NUMERIC(5,2),
    complaint_score     NUMERIC(5,2),
    cert_train_score    NUMERIC(5,2),
    volume_score        NUMERIC(5,2),
    composite_score     NUMERIC(5,2),
    rating_level        VARCHAR(8),
    veto_hit            VARCHAR(64) NOT NULL DEFAULT 'NONE',
    calculated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS family_review (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    work_order_id       VARCHAR(64) NOT NULL,
    staff_id            VARCHAR(64) NOT NULL,
    customer_id         VARCHAR(64) NOT NULL,
    score               NUMERIC(5,2) NOT NULL,
    comment             TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS regional_adapter_config (
    id                  VARCHAR(64) PRIMARY KEY,
    adapter_key         VARCHAR(64) NOT NULL UNIQUE,
    city_code           VARCHAR(32) NOT NULL,
    city_name           VARCHAR(64) NOT NULL,
    protocol            VARCHAR(128) NOT NULL,
    endpoint_url        VARCHAR(256),
    status              VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

-- 12. P0-2 扩展落库表：地方目录映射、评分等级规则、分润账单、复评续约任务、现场异常上报
CREATE TABLE IF NOT EXISTS catalog_mapping (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    city_code           VARCHAR(32) NOT NULL,
    city_name           VARCHAR(64) NOT NULL,
    legacy_code         VARCHAR(64) NOT NULL,
    legacy_name         VARCHAR(128) NOT NULL,
    national_code       VARCHAR(32) NOT NULL,
    national_name       VARCHAR(128) NOT NULL,
    effective_date      DATE NOT NULL,
    status              VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS staff_level_rule (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    city_code           VARCHAR(32) NOT NULL,
    rule_name           VARCHAR(128) NOT NULL,
    duty_weight         NUMERIC(5,4) NOT NULL DEFAULT 0.3000,
    eval_weight         NUMERIC(5,4) NOT NULL DEFAULT 0.2000,
    satisfaction_weight NUMERIC(5,4) NOT NULL DEFAULT 0.1500,
    complaint_weight    NUMERIC(5,4) NOT NULL DEFAULT 0.1500,
    cert_train_weight   NUMERIC(5,4) NOT NULL DEFAULT 0.1000,
    volume_weight       NUMERIC(5,4) NOT NULL DEFAULT 0.1000,
    threshold_a         NUMERIC(5,2) NOT NULL DEFAULT 90.00,
    threshold_b         NUMERIC(5,2) NOT NULL DEFAULT 80.00,
    threshold_c         NUMERIC(5,2) NOT NULL DEFAULT 70.00,
    status              VARCHAR(32) NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS commission_bill (
    id                              VARCHAR(64) PRIMARY KEY,
    tenant_id                       VARCHAR(64) NOT NULL,
    bill_no                         VARCHAR(64) NOT NULL UNIQUE,
    billing_month                   VARCHAR(16) NOT NULL,
    channel_id                      VARCHAR(64) NOT NULL,
    promoter_id                     VARCHAR(64) NOT NULL,
    promoter_name                   VARCHAR(64) NOT NULL,
    source_commercial_settlement_id VARCHAR(64) NOT NULL,
    distributable_margin            NUMERIC(12,2) NOT NULL,
    commission_rate                 NUMERIC(5,4) NOT NULL,
    quality_deduction               NUMERIC(12,2) NOT NULL DEFAULT 0,
    payable_amount                  NUMERIC(12,2) NOT NULL,
    clearing_instruction_id         VARCHAR(64),
    status                          VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    created_at                      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS follow_up_task (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    task_type           VARCHAR(32) NOT NULL,
    customer_id         VARCHAR(64) NOT NULL,
    customer_name       VARCHAR(64) NOT NULL,
    due_date            DATE NOT NULL,
    owner_name          VARCHAR(64) NOT NULL,
    note                TEXT,
    status              VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS exception_record (
    id                  VARCHAR(64) PRIMARY KEY,
    tenant_id           VARCHAR(64) NOT NULL,
    code                VARCHAR(64) NOT NULL UNIQUE,
    work_order_id       VARCHAR(64),
    exception_type      VARCHAR(64) NOT NULL,
    reporter_name       VARCHAR(64) NOT NULL,
    customer_name       VARCHAR(64) NOT NULL,
    detail              TEXT NOT NULL,
    measure             TEXT,
    status              VARCHAR(32) NOT NULL DEFAULT 'OPEN',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
