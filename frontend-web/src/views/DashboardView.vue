<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">运营驾驶舱</h1>
        <p class="page-desc">实时经营指标 · 物理双账套监控 · 渠道漏斗 · 预警一键派单闭环（数据全部源自数据库实时聚合）</p>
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
          <div class="card-title"><svg class="icon"><use href="#i-chart" /></svg>工单履约趋势 · 近 7 日（数据库实时统计）</div>
          <span class="card-sub">work_order 按日聚合</span>
        </div>
        <div class="card-body">
          <div class="chart-box" v-if="trendPoints.length">
            <div v-for="pt in trendPoints" :key="pt.date" style="flex: 1; display: flex; flex-direction: column; align-items: center; height: 100%; justify-content: flex-end; gap: 4px">
              <span class="mono" style="font-size: 10px; color: var(--muted)">{{ pt.total }}</span>
              <div class="bar" style="width: 100%" :style="{ height: barHeightPct(pt.total) + '%' }" :title="`${pt.date}: 总${pt.total}单 / 已完成${pt.completed}单`"></div>
              <span class="mono" style="font-size: 10px; color: var(--faint)">{{ pt.date }}</span>
            </div>
          </div>
          <div v-else class="hint">暂无工单趋势数据</div>
          <div class="legend">
            <span><i class="lg-dot" style="background: var(--primary)"></i>每日工单总数（来自数据库 work_order）</span>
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
              <button v-if="al.status === 'OPEN'" class="btn btn-primary btn-sm" @click="openDispatchModal(al)">
                派发核查
              </button>
            </div>
          </div>
          <div v-if="!(overview?.alerts || []).length" class="hint">暂无未处置预警</div>
        </div>
      </section>
    </div>

    <div v-if="dispatchTarget" class="modal-mask" @click.self="dispatchTarget = null">
      <div class="modal">
        <h3 class="modal-title">预警处置派单：{{ dispatchTarget.alertType }}</h3>
        <div class="form-grid">
          <div class="field">
            <label>处置动作</label>
            <select v-model="dispatchForm.taskType">
              <option value="INVESTIGATE">INVESTIGATE（现场/远程核查）</option>
              <option value="REASSIGN">REASSIGN（立即改派长护师）</option>
              <option value="RECTIFY">RECTIFY（限期质控整改）</option>
              <option value="FREEZE_CHANNEL">FREEZE_CHANNEL（冻结高风险推广物料）</option>
            </select>
          </div>
          <div class="field">
            <label>指定处置人</label>
            <input v-model="dispatchForm.handlerName" placeholder="如：质控专员 / 风控主管" />
          </div>
          <div v-if="dispatchForm.taskType === 'FREEZE_CHANNEL'" class="field full">
            <label>选择待冻结物料（从数据库 promo_material 读取）</label>
            <select v-model="dispatchForm.targetMaterialId">
              <option v-for="m in materials" :key="m.materialId" :value="m.materialId">
                {{ m.materialId }} · {{ m.promoterName }} ({{ m.shortCode }} / {{ m.status }})
              </option>
            </select>
          </div>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="dispatchTarget = null">取消</button>
          <button class="btn btn-primary" @click="submitDispatch">确认派单</button>
        </div>
      </div>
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
            <div>当前数据库适配：<b>{{ matrix?.activeDbVendor || '加载中...' }}</b> · 支持 SM2/SM3/SM4 与国产化库无缝切换。</div>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { apiRequest } from '../api/client'
import { showToast } from '../stores/toast'

interface TrendPoint {
  date: string
  total: number
  completed: number
}

const overview = ref<any>(null)
const matrix = ref<any>(null)
const materials = ref<any[]>([])
const dispatchTarget = ref<any>(null)
const dispatchForm = ref({ taskType: 'INVESTIGATE', handlerName: '质控专员', targetMaterialId: '' })
const stages = ['线索', '资格预审', '评估', '方案', '签约', '建档', '排班', '履约', '质控', '结算', '复评', '终止']

const trendPoints = computed<TrendPoint[]>(() => overview.value?.trend7Days || [])
const maxTrend = computed(() => Math.max(1, ...trendPoints.value.map((p) => p.total)))

function barHeightPct(val: number) {
  return val <= 0 ? 6 : Math.max(18, Math.round((val / maxTrend.value) * 88))
}

async function loadData() {
  try {
    overview.value = await apiRequest('/api/dashboard/overview')
    matrix.value = await apiRequest('/api/xinchuang/matrix')
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function openDispatchModal(alert: any) {
  dispatchTarget.value = alert
  dispatchForm.value = { taskType: 'INVESTIGATE', handlerName: '质控专员', targetMaterialId: '' }
  try {
    const mats = await apiRequest<any[]>('/api/promo/materials')
    materials.value = mats
    if (mats.length) dispatchForm.value.targetMaterialId = mats[0].materialId
  } catch {
    materials.value = []
  }
}

async function submitDispatch() {
  if (!dispatchTarget.value) return
  try {
    await apiRequest(`/api/dashboard/alerts/${dispatchTarget.value.id}/dispatch`, {
      method: 'POST',
      body: JSON.stringify(dispatchForm.value),
    })
    showToast(
      dispatchForm.value.taskType === 'FREEZE_CHANNEL'
        ? '已派发冻结风险渠道任务并剥离该物料分润资格'
        : '已派发预警处置工单并落库追踪'
    )
    dispatchTarget.value = null
    await loadData()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

onMounted(loadData)
</script>
