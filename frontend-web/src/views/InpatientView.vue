<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">院前陪诊、院中陪护/免陪照护与出院衔接转化</h1>
        <p class="page-desc">统一归入商业账(COMMERCIAL) · 换班强制 bedside_handover 双人确认 · 出院前7天自动生成高意向线索（全部源自数据库）</p>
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
                    <button v-if="o.orderType === 'INPATIENT_BEDSIDE'" class="btn btn-soft btn-sm" @click="checkInShift(o)">下一班次签到</button>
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
          <button class="btn btn-soft btn-sm" @click="openHandoverModal">发起交接班</button>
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

    <div v-if="handoverOpen" class="modal-mask" @click.self="handoverOpen = false">
      <div class="modal">
        <h3 class="modal-title">发起院中陪护交接班记录</h3>
        <div class="form-grid">
          <div class="field">
            <label>陪护订单</label>
            <select v-model="hoForm.accompanyOrderId">
              <option v-for="o in orders" :key="o.id" :value="o.id">{{ o.orderNo }} · {{ o.customerName }}</option>
            </select>
          </div>
          <div class="field">
            <label>交班护理员</label>
            <select v-model="hoForm.fromStaffId">
              <option v-for="s in caregivers" :key="s.id" :value="s.id">{{ s.name }}</option>
            </select>
          </div>
          <div class="field">
            <label>接班护理员</label>
            <select v-model="hoForm.toStaffId">
              <option v-for="s in caregivers" :key="s.id" :value="s.id">{{ s.name }}</option>
            </select>
          </div>
          <div class="field"><label>生命体征交接</label><input v-model="hoForm.vitalsNote" /></div>
          <div class="field"><label>管路/压疮风险</label><input v-model="hoForm.riskNote" /></div>
          <div class="field"><label>物品交接</label><input v-model="hoForm.belongingsNote" /></div>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="handoverOpen = false">取消</button>
          <button class="btn btn-primary" @click="submitHandover">提交交接单</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { apiRequest } from '../api/client'
import { showToast } from '../stores/toast'

const orders = ref<any[]>([])
const handovers = ref<any[]>([])
const staffList = ref<any[]>([])
const handoverOpen = ref(false)
const hoForm = ref({
  accompanyOrderId: '',
  fromStaffId: '',
  toStaffId: '',
  vitalsNote: '',
  riskNote: '',
  belongingsNote: '',
})

const caregivers = computed(() => staffList.value.filter((s) => s.roleType === 'CAREGIVER'))

async function loadAll() {
  const [os, hs, st] = await Promise.all([
    apiRequest<any[]>('/api/inpatient/orders'),
    apiRequest<any[]>('/api/inpatient/handovers'),
    apiRequest<any[]>('/api/staff'),
  ])
  orders.value = os
  handovers.value = hs
  staffList.value = st
}

function openHandoverModal() {
  const inpatient = orders.value.find((o) => o.orderType === 'INPATIENT_BEDSIDE') || orders.value[0]
  if (inpatient) hoForm.value.accompanyOrderId = inpatient.id
  if (caregivers.value.length >= 2) {
    hoForm.value.fromStaffId = caregivers.value[0].id
    hoForm.value.toStaffId = caregivers.value[1].id
  } else if (caregivers.value.length === 1) {
    hoForm.value.fromStaffId = caregivers.value[0].id
    hoForm.value.toStaffId = caregivers.value[0].id
  }
  handoverOpen.value = true
}

async function submitHandover() {
  const fromS = staffList.value.find((s) => s.id === hoForm.value.fromStaffId)
  const toS = staffList.value.find((s) => s.id === hoForm.value.toStaffId)
  await apiRequest('/api/inpatient/handovers', {
    method: 'POST',
    body: JSON.stringify({
      ...hoForm.value,
      fromStaffName: fromS?.name || '',
      toStaffName: toS?.name || '',
    }),
  })
  showToast('已创建待确认交接单（未确认前将阻断下一班签到）')
  handoverOpen.value = false
  await loadAll()
}

async function confirmHandover(id: string) {
  await apiRequest(`/api/inpatient/handovers/${id}/confirm`, { method: 'POST' })
  showToast('已完成交接班双方电子确认')
  await loadAll()
}

async function checkInShift(order: any) {
  const related = handovers.value.filter((h) => h.accompanyOrderId === order.id)
  const targetStaffId = related.length ? related[related.length - 1].toStaffId : order.activeStaffId
  try {
    await apiRequest(`/api/inpatient/orders/${order.id}/check-in-shift`, {
      method: 'POST',
      body: JSON.stringify({ staffId: targetStaffId }),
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
