<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">物理双账套结算、合规分润与 3.8 过渡期清分台账</h1>
        <p class="page-desc">medicare_settlement 严禁写入自费项目 · 严禁以医保基金为基数分润 · 银行回单与财务双人复核（全部源自数据库实时工单与台账）</p>
      </div>
      <div class="page-actions">
        <select v-model="selectedOrderId" style="border:1px solid var(--line);border-radius:8px;padding:6px 10px;background:#fff">
          <option v-for="wo in orders" :key="wo.id" :value="wo.id">{{ wo.orderNo }} ({{ wo.fundingType }} / {{ wo.status }})</option>
        </select>
        <button class="btn btn-primary" @click="submitSelectedToMedicare">提交医保结算账套</button>
        <button class="btn btn-soft" @click="runReconciliation">执行日终对账</button>
      </div>
    </div>

    <div class="grid g2">
      <section class="card">
        <div class="card-head">
          <div class="card-title"><svg class="icon"><use href="#i-shield" /></svg>医保基金主账（medicare_settlement）</div>
          <span class="badge b-blue">物理独立表</span>
        </div>
        <div class="card-body">
          <div class="tbl-wrap">
            <table>
              <thead><tr><th>批次号</th><th>所属期</th><th>金额</th><th>规则版本</th><th>状态</th></tr></thead>
              <tbody>
                <tr v-for="m in medicare" :key="m.id">
                  <td class="mono td-strong">{{ m.batchNo }}</td>
                  <td>{{ m.billingMonth }}</td>
                  <td class="num">¥{{ Number(m.totalAmount).toLocaleString() }}</td>
                  <td class="mono">{{ m.policyVersion }}</td>
                  <td><span class="badge b-green">{{ m.status }}</span></td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </section>

      <section class="card">
        <div class="card-head">
          <div class="card-title"><svg class="icon"><use href="#i-credit" /></svg>商业自费与陪护账（commercial_settlement）</div>
          <span class="badge b-amber">物理独立表</span>
        </div>
        <div class="card-body">
          <div class="tbl-wrap">
            <table>
              <thead><tr><th>批次号</th><th>所属期</th><th>总金额</th><th>可分配毛利</th><th>状态</th></tr></thead>
              <tbody>
                <tr v-for="c in commercial" :key="c.id">
                  <td class="mono td-strong">{{ c.batchNo }}</td>
                  <td>{{ c.billingMonth }}</td>
                  <td class="num">¥{{ Number(c.totalAmount).toLocaleString() }}</td>
                  <td class="num">¥{{ Number(c.distributableMargin).toLocaleString() }}</td>
                  <td><span class="badge b-green">{{ c.status }}</span></td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </section>
    </div>

    <section class="card" style="margin-top: 14px">
      <div class="card-head">
        <div class="card-title"><svg class="icon"><use href="#i-file" /></svg>3.8 清分指令与过渡期线下打款台账（SaaS 不碰资金池 · 预留 IF-12/IF-13）</div>
        <button class="btn btn-soft btn-sm" @click="openClearingModal">生成清分指令</button>
      </div>
      <div class="card-body">
        <div class="tbl-wrap">
          <table>
            <thead>
              <tr><th>指令号</th><th>收款方</th><th>金额</th><th>通道类型</th><th>银行回单号</th><th>经办 / 复核人</th><th>状态</th><th>操作</th></tr>
            </thead>
            <tbody>
              <tr v-for="cl in clearings" :key="cl.id">
                <td class="mono td-strong">{{ cl.instructionNo }}</td>
                <td>{{ cl.payeeName }}</td>
                <td class="num">¥{{ Number(cl.amount).toLocaleString() }}</td>
                <td><span class="badge b-gray">{{ cl.channelType }}</span></td>
                <td class="mono">{{ cl.bankReceiptNo || '待补录' }}</td>
                <td class="mono">{{ cl.operatorId || '—' }} / {{ cl.reviewerId || '—' }}</td>
                <td><span class="badge" :class="cl.status === 'FINANCE_CONFIRMED' || cl.status === 'RECONCILED' ? 'b-green' : 'b-amber'">{{ cl.status }}</span></td>
                <td>
                  <div class="row-actions">
                    <button v-if="cl.status === 'GENERATED'" class="btn btn-soft btn-sm" @click="recordPay(cl.id)">补录银行回单</button>
                    <button v-if="cl.status === 'OFFLINE_EXECUTED'" class="btn btn-primary btn-sm" @click="dualReview(cl.id, 'finance_reviewer2')">双人复核</button>
                    <button v-if="cl.status === 'OFFLINE_EXECUTED'" class="btn btn-danger btn-sm" @click="dualReview(cl.id, cl.operatorId)">测试同人拦截</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <section class="card" style="margin-top: 14px">
      <div class="card-head">
        <div class="card-title"><svg class="icon"><use href="#i-link" /></svg>非基金分润规则与分润账单（AC-10 硬拦截基金基数 · 联动清分）</div>
        <div class="row" style="gap: 8px">
          <button class="btn btn-primary btn-sm" @click="generateBills">生成非基金分润账单</button>
          <button class="btn btn-danger btn-sm" @click="testForbiddenCommission">测试创建基金基数分润(拦截)</button>
        </div>
      </div>
      <div class="card-body">
        <div class="row" v-for="r in rules" :key="r.id" style="justify-content: space-between; padding: 6px 0; border-bottom: 1px solid var(--line-2)">
          <span><b>{{ r.name }}</b> · 基数：<code>{{ r.baseType }}</code></span>
          <span class="badge b-teal">{{ (Number(r.rate) * 100).toFixed(0) }}%</span>
        </div>
        <div class="tbl-wrap" style="margin-top: 12px">
          <table>
            <thead>
              <tr><th>账单号</th><th>账期</th><th>推广人</th><th>可分配毛利</th><th>比例</th><th>质控扣减</th><th>应付金额</th><th>状态</th><th>操作</th></tr>
            </thead>
            <tbody>
              <tr v-for="b in commissionBills" :key="b.id">
                <td class="mono td-strong">{{ b.billNo }}</td>
                <td>{{ b.billingMonth }}</td>
                <td>{{ b.promoterName }}</td>
                <td class="num">¥{{ Number(b.distributableMargin).toLocaleString() }}</td>
                <td class="num">{{ (Number(b.commissionRate) * 100).toFixed(1) }}%</td>
                <td class="num">¥{{ Number(b.qualityDeduction || 0).toLocaleString() }}</td>
                <td class="num td-strong">¥{{ Number(b.payableAmount).toLocaleString() }}</td>
                <td><span class="badge" :class="b.status === 'CLEARED' ? 'b-green' : 'b-blue'">{{ b.status }}</span></td>
                <td>
                  <button v-if="b.status !== 'CLEARED'" class="btn btn-soft btn-sm" @click="billToClearing(b.id)">转清分指令</button>
                  <span v-else class="mono hint" style="margin: 0">{{ b.clearingInstructionId }}</span>
                </td>
              </tr>
              <tr v-if="!commissionBills.length">
                <td colspan="9" class="hint" style="text-align: center">暂无非基金分润账单</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <div v-if="clearingOpen" class="modal-mask" @click.self="clearingOpen = false">
      <div class="modal">
        <h3 class="modal-title">生成清分指令（选择数据库站点/人员作为收款方）</h3>
        <div class="form-grid">
          <div class="field">
            <label>收款方</label>
            <select v-model="clearingForm.payeeName">
              <option v-for="p in payeeOptions" :key="p" :value="p">{{ p }}</option>
            </select>
          </div>
          <div class="field">
            <label>清分金额（元）</label>
            <input v-model.number="clearingForm.amount" type="number" />
          </div>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="clearingOpen = false">取消</button>
          <button class="btn btn-primary" @click="submitClearing">确认生成</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { apiRequest, getSession } from '../api/client'
import { showToast } from '../stores/toast'

const medicare = ref<any[]>([])
const commercial = ref<any[]>([])
const clearings = ref<any[]>([])
const rules = ref<any[]>([])
const commissionBills = ref<any[]>([])
const orders = ref<any[]>([])
const tenants = ref<any[]>([])
const staffList = ref<any[]>([])
const selectedOrderId = ref('')
const clearingOpen = ref(false)
const clearingForm = ref({ payeeName: '', amount: 1000 })

const payeeOptions = computed(() => [
  ...tenants.value.map((t) => t.name),
  ...staffList.value.map((s) => s.name),
])

async function loadAll() {
  const [ms, cs, cl, rl, cb, wos, ts, st] = await Promise.all([
    apiRequest<any[]>('/api/settlements/medicare'),
    apiRequest<any[]>('/api/settlements/commercial'),
    apiRequest<any[]>('/api/clearing/instructions'),
    apiRequest<any[]>('/api/commissions/rules'),
    apiRequest<any[]>('/api/commissions/bills'),
    apiRequest<any[]>('/api/work-orders'),
    apiRequest<any[]>('/api/tenants'),
    apiRequest<any[]>('/api/staff'),
  ])
  medicare.value = ms
  commercial.value = cs
  clearings.value = cl
  rules.value = rl
  commissionBills.value = cb
  orders.value = wos
  tenants.value = ts
  staffList.value = st
  if (wos.length && !selectedOrderId.value) selectedOrderId.value = wos[0].id
}

async function runReconciliation() {
  try {
    const created = await apiRequest<any[]>('/api/reconciliation/run', { method: 'POST', body: '{}' })
    showToast(`日终自动对账完成，新识别差异工单 ${created.length} 条（可在“日终对账差异”处理）`)
    await loadAll()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function generateBills() {
  try {
    const bills = await apiRequest<any[]>('/api/commissions/bills/generate', { method: 'POST', body: '{}' })
    showToast(`已基于商业可分配毛利生成 ${bills.length} 笔分润账单`)
    await loadAll()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function billToClearing(billId: string) {
  try {
    await apiRequest(`/api/commissions/bills/${billId}/to-clearing`, { method: 'POST', body: '{}' })
    showToast('分润账单已转为过渡期清分指令')
    await loadAll()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function submitSelectedToMedicare() {
  if (!selectedOrderId.value) return
  try {
    await apiRequest('/api/settlements/medicare', {
      method: 'POST',
      body: JSON.stringify({
        billingMonth: new Date().toISOString().slice(0, 7),
        workOrderIds: [selectedOrderId.value],
        policyVersion: 'v2026.12',
      }),
    })
    showToast(`工单 ${selectedOrderId.value} 已写入医保基金结算主账`)
    await loadAll()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

function openClearingModal() {
  if (payeeOptions.value.length) clearingForm.value.payeeName = payeeOptions.value[0]
  clearingOpen.value = true
}

async function submitClearing() {
  await apiRequest('/api/clearing/instructions', {
    method: 'POST',
    body: JSON.stringify(clearingForm.value),
  })
  showToast('已生成清分指令（不沉淀资金池）')
  clearingOpen.value = false
  await loadAll()
}

async function recordPay(id: string) {
  const op = getSession()?.userId || 'finance_op1'
  await apiRequest(`/api/clearing/instructions/${id}/offline-pay`, {
    method: 'POST',
    body: JSON.stringify({ bankReceiptNo: 'BANK-' + Date.now(), operatorId: op }),
  })
  showToast('已录入线下银行回单')
  await loadAll()
}

async function dualReview(id: string, reviewerId: string) {
  try {
    await apiRequest(`/api/clearing/instructions/${id}/finance-confirm`, {
      method: 'POST',
      body: JSON.stringify({ reviewerId }),
    })
    showToast('财务双人复核确认成功')
    await loadAll()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function testForbiddenCommission() {
  try {
    await apiRequest('/api/commissions/rules', {
      method: 'POST',
      body: JSON.stringify({ name: '违规基金返佣', baseType: 'MEDICARE_FUND', rate: 0.1 }),
    })
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

onMounted(loadAll)
</script>
