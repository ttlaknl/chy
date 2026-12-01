<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">院前陪诊、院中陪护/免陪照护与出院衔接转化</h1>
        <p class="page-desc">统一归入商业账(COMMERCIAL) · 换班强制 bedside_handover 双人确认 · 出院前7天自动生成高意向线索（AC-15 / AC-19）</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="triggerDischarge">触发出院前7天线索转化</button>
        <button class="btn btn-ghost" @click="loadAll">刷新</button>
      </div>
    </div>

    <div class="grid g2">
      <section class="card">
        <div class="card-head"><div class="card-title"><svg class="icon"><use href="#i-heart" /></svg>院前陪诊与院中陪护订单</div></div>
        <div class="card-body">
          <div class="tbl-wrap">
            <table>
              <thead><tr><th>订单号</th><th>客户</th><th>类型/计价</th><th>病区</th><th>预计出院</th><th>状态</th><th>操作</th></tr></thead>
              <tbody>
                <tr v-for="o in orders" :key="o.id">
                  <td class="mono td-strong">{{ o.orderNo }}</td>
                  <td>{{ o.customerName }}</td>
                  <td><span class="badge b-amber">{{ o.orderType }} / {{ o.billingMode }}</span></td>
                  <td>{{ o.hospitalWard }}</td>
                  <td class="mono">{{ o.expectedDischargeDate || '—' }}</td>
                  <td><span class="badge b-teal">{{ o.status }}</span></td>
                  <td>
                    <button v-if="o.orderType === 'INPATIENT_BEDSIDE'" class="btn btn-soft btn-sm" @click="checkInShift(o.id)">下一班次签到</button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </section>

      <section class="card">
        <div class="card-head">
          <div class="card-title"><svg class="icon"><use href="#i-link" /></svg>院中交接班清单（bedside_handover）</div>
          <button class="btn btn-soft btn-sm" @click="createHandover">发起交接班</button>
        </div>
        <div class="card-body stack">
          <div v-for="h in handovers" :key="h.id" class="mcard">
            <div class="mcard-h">
              <b>{{ h.fromStaffName || h.fromStaffId }} → {{ h.toStaffName || h.toStaffId }}</b>
              <span class="badge" :class="h.status === 'CONFIRMED' ? 'b-green' : 'b-amber'">{{ h.status }}</span>
            </div>
            <div class="mcard-b">
              <div>体征：{{ h.vitalsNote }}</div>
              <div>风险：{{ h.riskNote }}</div>
              <div>物品：{{ h.belongingsNote }}</div>
              <button v-if="h.status !== 'CONFIRMED'" class="btn btn-primary btn-sm" style="margin-top: 8px" @click="confirmHandover(h.id)">接班人双人电子确认</button>
            </div>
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

const orders = ref<any[]>([])
const handovers = ref<any[]>([])

async function loadAll() {
  orders.value = await apiRequest('/api/inpatient/orders')
  handovers.value = await apiRequest('/api/inpatient/handovers')
}

async function createHandover() {
  await apiRequest('/api/inpatient/handovers', {
    method: 'POST',
    body: JSON.stringify({
      accompanyOrderId: 'IP001',
      fromStaffId: 'ST002',
      fromStaffName: '陈勇',
      toStaffId: 'ST001',
      toStaffName: '周丽',
      vitalsNote: '体温36.7℃，血压125/76mmHg',
      riskNote: '卧床压疮低风险，每2小时翻身',
      belongingsNote: '医保卡、病历本、水杯齐全',
    }),
  })
  showToast('已创建待确认交接单（未确认前将阻断下一班签到）')
  await loadAll()
}

async function confirmHandover(id: string) {
  await apiRequest(`/api/inpatient/handovers/${id}/confirm`, { method: 'POST' })
  showToast('已完成交接班双方电子确认')
  await loadAll()
}

async function checkInShift(orderId: string) {
  try {
    await apiRequest(`/api/inpatient/orders/${orderId}/check-in-shift`, {
      method: 'POST',
      body: JSON.stringify({ staffId: 'ST001' }),
    })
    showToast('下一班次签到成功')
    await loadAll()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function triggerDischarge() {
  const leads: any[] = await apiRequest('/api/inpatient/check-discharge-conversion', { method: 'POST' })
  showToast(`已扫描出院前7天陪护订单，新生成受保护转化线索 ${leads.length} 条`)
}

onMounted(loadAll)
</script>
