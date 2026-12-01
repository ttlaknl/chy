<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">内部质控工作台与 G 端单向数据输出（IF-08）</h1>
        <p class="page-desc">A/B/C 三类 60% 合格线与一票否决拦截 · 五层证据调阅 · IF-08 单向脱敏数据输出（不含政府侧操作界面）</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="runGovExport">触发 IF-08 单向脱敏输出</button>
        <button class="btn btn-soft" @click="openEval">录入质量评价表</button>
        <button class="btn btn-soft" @click="sampleOrders">随机抽检工单</button>
        <button class="btn btn-ghost" @click="exportCsv">导出稽核报告(CSV)</button>
      </div>
    </div>

    <div class="notice notice-teal" style="margin-bottom: 14px">
      <svg class="icon"><use href="#i-shield" /></svg>
      <div><b>监管边界（CON-13 / AC-16）：</b>本工作台服务机构内部质控；<code>IF-08</code> 仅向政府平台单向输出经 ETL 字段级授权过滤和脱敏的数据包，系统不接收监管操作指令。</div>
    </div>

    <div class="grid g2">
      <section class="card">
        <div class="card-head"><div class="card-title"><svg class="icon"><use href="#i-check" /></svg>国家质量评价表（A/B/C ≥60% & 硬否决项）</div></div>
        <div class="card-body">
          <div class="tbl-wrap">
            <table>
              <thead><tr><th>工单</th><th>长护师</th><th>A / B / C 得分率</th><th>否决项</th><th>结论</th></tr></thead>
              <tbody>
                <tr v-for="e in evals" :key="e.id">
                  <td class="mono">{{ e.workOrderId }}</td>
                  <td class="mono">{{ e.staffId }}</td>
                  <td class="num">{{ e.catAScore }}% / {{ e.catBScore }}% / {{ e.catCScore }}%</td>
                  <td><span class="badge" :class="e.vetoHit === 'NONE' ? 'b-gray' : 'b-red'">{{ e.vetoHit }}</span></td>
                  <td><span class="badge" :class="e.result === 'PASSED' ? 'b-green' : 'b-red'">{{ e.result }}</span></td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </section>

      <section class="card">
        <div class="card-head"><div class="card-title"><svg class="icon"><use href="#i-plug" /></svg>IF-08 G 端单向数据输出流水</div></div>
        <div class="card-body stack">
          <div v-for="b in govBatches" :key="b.id" class="mcard">
            <div class="mcard-h">
              <b class="mono">{{ b.batchNo }}</b>
              <span class="badge b-blue">{{ b.receiver }} · {{ b.recordCount }} 条</span>
            </div>
            <div class="mcard-b">
              <div class="hint" style="margin: 0">授权字段：{{ b.authorizedFieldsJson }}</div>
              <pre class="mono" style="font-size: 11px; background: var(--surface-2); padding: 8px; border-radius: 8px; overflow: auto; margin-top: 6px">{{ b.payloadSnapshotJson }}</pre>
            </div>
          </div>
        </div>
      </section>
    </div>

    <section class="card" style="margin-top: 14px">
      <div class="card-head">
        <div class="card-title"><svg class="icon"><use href="#i-settings" /></svg>内部质控预警规则库（qc_rule）</div>
        <button class="btn btn-soft btn-sm" @click="ruleOpen = true">新增质控规则</button>
      </div>
      <div class="card-body">
        <div class="tbl-wrap">
          <table>
            <thead><tr><th>规则名称</th><th>触发阶段</th><th>级别</th><th>规则表达式</th><th>命中数</th><th>状态</th></tr></thead>
            <tbody>
              <tr v-for="r in qcRules" :key="r.id">
                <td class="td-strong">{{ r.name }}</td>
                <td>{{ r.stage }}</td>
                <td><span class="badge" :class="r.severity === 'BLOCK' ? 'b-red' : 'b-amber'">{{ r.severity }}</span></td>
                <td class="mono">{{ r.expressionText }}</td>
                <td class="num">{{ r.hitCount }}</td>
                <td><span class="badge b-green">{{ r.status }}</span></td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <div v-if="evalOpen" class="modal-mask" @click.self="evalOpen = false">
      <div class="modal">
        <h3 class="modal-title">质量评价表评估（AC-08）</h3>
        <div class="form-grid">
          <div class="field">
            <label>选择工单（数据库 work_order）</label>
            <select v-model="evalForm.workOrderId">
              <option v-for="wo in orders" :key="wo.id" :value="wo.id">{{ wo.orderNo }} · {{ wo.customerName }}</option>
            </select>
          </div>
          <div class="field">
            <label>选择长护师（数据库 staff）</label>
            <select v-model="evalForm.staffId">
              <option v-for="s in staffList" :key="s.id" :value="s.id">{{ s.name }} ({{ s.ratingLevel }}级)</option>
            </select>
          </div>
          <div class="field"><label>A类得分率(%)</label><input v-model.number="evalForm.catAScore" type="number" /></div>
          <div class="field"><label>B类得分率(%)</label><input v-model.number="evalForm.catBScore" type="number" /></div>
          <div class="field"><label>C类得分率(%)</label><input v-model.number="evalForm.catCScore" type="number" /></div>
          <div class="field">
            <label>硬否决项</label>
            <select v-model="evalForm.vetoHit">
              <option value="NONE">无否决项</option>
              <option value="ABUSE_ELDERLY">打骂虐待参保人</option>
              <option value="UNCERTIFIED_MEDICAL_CARE">非持证人员提供医疗护理</option>
            </select>
          </div>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="evalOpen = false">取消</button>
          <button class="btn btn-primary" @click="submitEval">提交评价</button>
        </div>
      </div>
    </div>

    <div v-if="ruleOpen" class="modal-mask" @click.self="ruleOpen = false">
      <div class="modal">
        <h3 class="modal-title">新增内部质控规则</h3>
        <div class="form-grid">
          <div class="field"><label>规则名称</label><input v-model="ruleForm.name" /></div>
          <div class="field"><label>检查阶段</label><input v-model="ruleForm.stage" /></div>
          <div class="field">
            <label>严重级别</label>
            <select v-model="ruleForm.severity">
              <option value="BLOCK">BLOCK（阻断）</option>
              <option value="WARN">WARN（预警）</option>
              <option value="INFO">INFO（提示）</option>
            </select>
          </div>
          <div class="field full"><label>规则表达式</label><input v-model="ruleForm.expressionText" /></div>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="ruleOpen = false">取消</button>
          <button class="btn btn-primary" @click="submitRule">保存规则</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { apiRequest, getSession } from '../api/client'
import { showToast } from '../stores/toast'

const evals = ref<any[]>([])
const govBatches = ref<any[]>([])
const qcRules = ref<any[]>([])
const orders = ref<any[]>([])
const staffList = ref<any[]>([])
const evalOpen = ref(false)
const ruleOpen = ref(false)
const evalForm = ref({ workOrderId: '', staffId: '', catAScore: 90, catBScore: 90, catCScore: 90, vetoHit: 'NONE' })
const ruleForm = ref({ name: '', stage: '履约核查', severity: 'WARN', expressionText: 'durationMinutes < minDurationMinutes' })

async function loadAll() {
  const [ev, gb, rl, wos, st] = await Promise.all([
    apiRequest<any[]>('/api/qc/evaluations'),
    apiRequest<any[]>('/api/gov-export/batches'),
    apiRequest<any[]>('/api/qc/rules'),
    apiRequest<any[]>('/api/work-orders'),
    apiRequest<any[]>('/api/staff'),
  ])
  evals.value = ev
  govBatches.value = gb
  qcRules.value = rl
  orders.value = wos
  staffList.value = st
}

function openEval() {
  if (orders.value.length && !evalForm.value.workOrderId) evalForm.value.workOrderId = orders.value[0].id
  if (staffList.value.length && !evalForm.value.staffId) evalForm.value.staffId = staffList.value[0].id
  evalOpen.value = true
}

async function submitEval() {
  const res: any = await apiRequest('/api/qc/evaluations', { method: 'POST', body: JSON.stringify(evalForm.value) })
  showToast(`评价结果：${res.result}（已基于数据库重算长护师评分并留痕）`)
  evalOpen.value = false
  await loadAll()
}

async function submitRule() {
  try {
    await apiRequest('/api/qc/rules', { method: 'POST', body: JSON.stringify(ruleForm.value) })
    showToast('已保存质控规则至数据库')
    ruleOpen.value = false
    await loadAll()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function sampleOrders() {
  try {
    const list = await apiRequest<any[]>('/api/qc/sample', { method: 'POST', body: JSON.stringify({ count: 2 }) })
    showToast(`已随机抽取 ${list.length} 单生成内部质控抽检预警（可在驾驶舱派单）`)
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function exportCsv() {
  const session = getSession()
  const headers: Record<string, string> = {}
  if (session) {
    headers['X-Tenant-Id'] = session.tenantId
    headers['X-Org-Id'] = session.orgId
    headers['X-Site-Id'] = session.siteId
    headers['X-Role'] = session.role
    headers['X-User-Id'] = session.userId
  }
  const res = await fetch('/api/qc/report/export', { headers })
  const blob = await res.blob()
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = 'qc_audit_report.csv'
  a.click()
  URL.revokeObjectURL(url)
  showToast('已导出实时稽核报告 CSV')
}

async function runGovExport() {
  await apiRequest('/api/gov-export/batches', {
    method: 'POST',
    body: JSON.stringify({
      receiver: '湖北省医保监管平台(单向ETL)',
      authorizedFields: ['orderNo', 'fundingType', 'status', 'durationMinutes', 'maskedCustomer', 'sm3Digest'],
    }),
  })
  showToast('已按 ETL 授权过滤并单向输出至 IF-08')
  await loadAll()
}

onMounted(loadAll)
</script>
