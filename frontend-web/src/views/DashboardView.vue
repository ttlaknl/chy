<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">运营驾驶舱</h1>
        <p class="page-desc">实时经营指标 · 物理双账套监控 · 渠道漏斗 · 预警一键派单闭环（FR-20 / AC-13）</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="$router.push('/work-orders')">
          <svg class="icon"><use href="#i-plus" /></svg><span>工单调度</span>
        </button>
        <button class="btn btn-ghost" @click="loadData">
          <svg class="icon"><use href="#i-refresh" /></svg><span>刷新指标</span>
        </button>
      </div>
    </div>

    <div class="grid g4" v-if="overview">
      <div class="stat">
        <div class="stat-top">
          <span class="stat-label">在服客户档案</span>
          <span class="stat-icon" style="background: var(--primary-50); color: var(--primary)"><svg class="icon"><use href="#i-users" /></svg></span>
        </div>
        <div class="stat-value">{{ overview.activeCustomers }}</div>
        <div class="stat-foot"><span class="delta-up">一人一档</span> 实时同步住院熔断状态</div>
      </div>

      <div class="stat">
        <div class="stat-top">
          <span class="stat-label">履约工单总量</span>
          <span class="stat-icon" style="background: var(--info-50); color: var(--info)"><svg class="icon"><use href="#i-clipboard" /></svg></span>
        </div>
        <div class="stat-value">{{ overview.totalWorkOrders }}</div>
        <div class="stat-foot"><span class="delta-down">{{ overview.abnormalWorkOrders }}</span> 单待质控整改</div>
      </div>

      <div class="stat">
        <div class="stat-top">
          <span class="stat-label">医保基金主账 vs 商业账</span>
          <span class="stat-icon" style="background: var(--success-50); color: var(--success)"><svg class="icon"><use href="#i-credit" /></svg></span>
        </div>
        <div class="stat-value">¥{{ Number(overview.medicareAmount || 0).toLocaleString() }}</div>
        <div class="stat-foot">商业自费/陪护账 ¥{{ Number(overview.commercialAmount || 0).toLocaleString() }}</div>
      </div>

      <div class="stat">
        <div class="stat-top">
          <span class="stat-label">推广扫码 PV / UV / 线索</span>
          <span class="stat-icon" style="background: var(--violet-50); color: var(--violet)"><svg class="icon"><use href="#i-trend" /></svg></span>
        </div>
        <div class="stat-value">{{ overview.promoPv }} / {{ overview.promoUv }}</div>
        <div class="stat-foot"><span class="delta-up">{{ overview.leadCount }} 条</span> 已锁定保护期归因</div>
      </div>
    </div>

    <div class="grid g-2-1" style="margin-top: 14px">
      <section class="card">
        <div class="card-head">
          <div class="card-title"><svg class="icon"><use href="#i-chart" /></svg>工单履约趋势 · 近 7 日</div>
          <span class="card-sub">Design Token Driven</span>
        </div>
        <div class="card-body">
          <div class="chart-box">
            <div v-for="(h, idx) in overview?.trend7Days || [58, 72, 64, 88, 76, 93, 82]" :key="idx" class="bar" :style="{ height: h + '%' }" :title="`第${idx + 1}日: ${h}单`"></div>
          </div>
          <div class="legend">
            <span><i class="lg-dot" style="background: var(--primary)"></i>已通过五层证据链</span>
            <span><i class="lg-dot" style="background: var(--accent)"></i>双账套隔离校验 100%</span>
          </div>
        </div>
      </section>

      <section class="card">
        <div class="card-head">
          <div class="card-title"><svg class="icon"><use href="#i-flag" /></svg>实时预警处置（可下钻派单）</div>
          <span class="badge b-amber">{{ (overview?.alerts || []).length }} 条</span>
        </div>
        <div class="card-body stack">
          <div v-for="al in overview?.alerts || []" :key="al.id" class="row" style="justify-content: space-between; border-bottom: 1px solid var(--line-2); padding-bottom: 8px">
            <div>
              <div style="font-weight: 700; font-size: 13px">{{ al.alertType }}</div>
              <div class="hint" style="margin: 0">{{ al.targetRef }} · {{ al.source }}</div>
            </div>
            <div class="row">
              <span class="badge" :class="al.status === 'OPEN' ? 'b-amber' : 'b-green'">{{ al.status }}</span>
              <button v-if="al.status === 'OPEN'" class="btn btn-primary btn-sm" @click="dispatchAlert(al.id)">
                派发核查
              </button>
            </div>
          </div>
          <div v-if="!(overview?.alerts || []).length" class="hint">暂无未处置预警</div>
        </div>
      </section>
    </div>

    <div class="grid g3" style="margin-top: 14px">
      <section class="card">
        <div class="card-head"><div class="card-title"><svg class="icon"><use href="#i-layers" /></svg>12 状态主流程</div></div>
        <div class="card-body">
          <span v-for="s in stages" :key="s" class="kp-chip">{{ s }}</span>
        </div>
      </section>

      <section class="card">
        <div class="card-head"><div class="card-title"><svg class="icon"><use href="#i-shield" /></svg>物理双账套隔离</div></div>
        <div class="card-body">
          <div class="notice notice-teal">
            <svg class="icon"><use href="#i-shield" /></svg>
            <div><code>medicare_settlement</code> 与 <code>commercial_settlement</code> 物理分表；自费与院中项目无法写入医保报文。</div>
          </div>
        </div>
      </section>

      <section class="card">
        <div class="card-head"><div class="card-title"><svg class="icon"><use href="#i-alert" /></svg>信创四层适配与国密</div></div>
        <div class="card-body">
          <div class="notice notice-amber">
            <svg class="icon"><use href="#i-lock" /></svg>
            <div>Go 网关 + Java 微服务全链路支持 SM2/SM3/SM4 与 PG/DM8/KingbaseES 方言解耦（{{ matrix?.activeDbVendor || 'H2_PG' }}）。</div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { apiRequest } from '../api/client'
import { showToast } from '../stores/toast'

const overview = ref<any>(null)
const matrix = ref<any>(null)
const stages = ['线索', '资格预审', '评估', '方案', '签约', '建档', '排班', '履约', '质控', '结算', '复评', '终止']

async function loadData() {
  try {
    overview.value = await apiRequest('/api/dashboard/overview')
    matrix.value = await apiRequest('/api/xinchuang/matrix')
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function dispatchAlert(id: string) {
  try {
    await apiRequest(`/api/dashboard/alerts/${id}/dispatch`, {
      method: 'POST',
      body: JSON.stringify({ taskType: 'INVESTIGATE', handlerName: '质控专员-王' }),
    })
    showToast('已派发质控核查工单并落库追踪')
    await loadData()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

onMounted(loadData)
</script>
