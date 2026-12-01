<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">智能排班与服务工单全生命周期</h1>
        <p class="page-desc">硬约束+软评分 Top 3 派单 · 执行期快照冻结 · 五层证据链 · 纸质/电子双轨确认 · 住院熔断（全量数据源自数据库）</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="openDispatchModal">
          <svg class="icon"><use href="#i-calendar" /></svg><span>计划生成工单 & Top3推荐</span>
        </button>
        <button class="btn btn-ghost" @click="loadOrders">
          <svg class="icon"><use href="#i-refresh" /></svg><span>刷新</span>
        </button>
      </div>
    </div>

    <section class="card card-pad">
      <div class="tbl-wrap">
        <table>
          <thead>
            <tr>
              <th>工单号</th>
              <th>客户</th>
              <th>长护师</th>
              <th>资金类型</th>
              <th>履约时长 / 围栏</th>
              <th>签字轨道</th>
              <th>状态</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="wo in orders" :key="wo.id">
              <td class="mono td-strong">{{ wo.orderNo }}</td>
              <td>{{ wo.customerName }}</td>
              <td>{{ wo.staffName || '待派单' }}</td>
              <td><span class="badge" :class="wo.fundingType === 'MEDICARE' ? 'b-blue' : 'b-amber'">{{ wo.fundingType }}</span></td>
              <td class="num">{{ wo.durationMinutes || 0 }}分 / {{ wo.geofencePassed ? '围栏内' : '未校验' }}</td>
              <td>{{ wo.signTrack || '待确认' }}</td>
              <td><span class="badge" :class="statusTone(wo.status)">{{ wo.status }}</span></td>
              <td>
                <div class="row-actions">
                  <button class="btn btn-ghost btn-sm" @click="viewDetail(wo.id)">快照与证据链</button>
                  <button v-if="wo.status === 'DISPATCHED'" class="btn btn-soft btn-sm" @click="runStep(wo.id, 'accept')">接单</button>
                  <button v-if="wo.status === 'ACCEPTED'" class="btn btn-soft btn-sm" @click="openCheckIn(wo)">定位签到</button>
                  <button v-if="wo.status === 'IN_PROGRESS'" class="btn btn-soft btn-sm" @click="openCheckOut(wo)">SOP签退</button>
                  <button v-if="wo.status === 'SIGN_PENDING'" class="btn btn-primary btn-sm" @click="openSign(wo)">双轨确认</button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <div v-if="detail" class="drawer-overlay" @click.self="detail = null">
      <aside class="drawer">
        <div class="row" style="justify-content: space-between">
          <h3 class="modal-title">工单详情与执行期冻结快照</h3>
          <button class="icon-btn" @click="detail = null"><svg class="icon"><use href="#i-close" /></svg></button>
        </div>
        <dl>
          <div class="kv"><dt>工单号</dt><dd class="mono">{{ detail.workOrder.orderNo }}</dd></div>
          <div class="kv"><dt>状态</dt><dd>{{ detail.workOrder.status }}</dd></div>
          <div class="kv"><dt>离线防篡改</dt><dd>{{ detail.workOrder.offlineSyncStatus }}</dd></div>
          <div class="kv"><dt>异常说明</dt><dd>{{ detail.workOrder.exceptionReason || '无' }}</dd></div>
        </dl>
        <h4 style="margin: 14px 0 8px">执行期快照冻结明细（AC-25 永不随目录变价而改）</h4>
        <div v-for="it in detail.items" :key="it.id" class="mcard">
          <div class="mcard-h"><b>{{ it.itemCode }} · {{ it.itemName }}</b><span class="badge b-teal">¥{{ it.unitPrice }}</span></div>
          <div class="mcard-b">
            <div class="hint" style="margin: 0">政策版本：{{ it.policyVersion }}</div>
            <div class="mono" style="font-size: 11px; margin-top: 6px">{{ it.sopSnapshotJson }}</div>
          </div>
        </div>
        <h4 style="margin: 14px 0 8px">五层证据链存证（SM3 哈希链）</h4>
        <div v-for="ev in detail.evidences" :key="ev.id" class="mcard">
          <div class="mcard-h"><b>{{ ev.evidenceType }}</b><span class="badge b-gray">{{ ev.clockAnomaly ? '时钟异常' : '校验正常' }}</span></div>
          <div class="mcard-b mono" style="font-size: 11px">SM3: {{ ev.sm3Hash }}</div>
        </div>
      </aside>
    </div>

    <div v-if="dispatchOpen" class="modal-mask" @click.self="dispatchOpen = false">
      <div class="modal">
        <h3 class="modal-title">计划生成工单 & 智能排班 Top 3 推荐</h3>
        <div class="form-grid">
          <div class="field">
            <label>选择护理计划（未三方签字计划将被硬拦截）</label>
            <select v-model="selectedPlanId">
              <option v-for="p in plans" :key="p.id" :value="p.id">{{ p.id }} · {{ p.customerName }} ({{ p.signStatus }})</option>
            </select>
          </div>
          <div class="field">
            <label>指定长护师</label>
            <select v-model="selectedStaffId">
              <option v-for="s in staffList" :key="s.id" :value="s.id">{{ s.name }} ({{ s.roleType }} / {{ s.ratingLevel }}级 / {{ s.dispatchStatus }})</option>
            </select>
          </div>
        </div>
        <div class="row" style="margin-top: 12px">
          <button class="btn btn-soft btn-sm" @click="fetchTop3">计算 Top 3 推荐评分</button>
          <span v-for="c in candidates" :key="c.staffId" class="kp-chip">{{ c.staffName }} · {{ c.matchScore }}分 ({{ c.distanceKm }}km)</span>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="dispatchOpen = false">取消</button>
          <button class="btn btn-primary" @click="createOrder">生成并派单</button>
        </div>
      </div>
    </div>

    <!-- 签到坐标录入弹窗 -->
    <div v-if="checkInTarget" class="modal-mask" @click.self="checkInTarget = null">
      <div class="modal">
        <h3 class="modal-title">现场电子围栏签到（{{ checkInTarget.orderNo }}）</h3>
        <div class="form-grid">
          <div class="field"><label>现场采集纬度 (lat)</label><input v-model.number="checkInForm.lat" type="number" step="0.0001" /></div>
          <div class="field"><label>现场采集经度 (lng)</label><input v-model.number="checkInForm.lng" type="number" step="0.0001" /></div>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="checkInTarget = null">取消</button>
          <button class="btn btn-primary" @click="submitCheckIn">确认定位签到</button>
        </div>
      </div>
    </div>

    <!-- 签退 SOP 与体征录入弹窗 -->
    <div v-if="checkOutTarget" class="modal-mask" @click.self="checkOutTarget = null">
      <div class="modal">
        <h3 class="modal-title">SOP 完成勾选与生命体征签退（{{ checkOutTarget.orderNo }}）</h3>
        <div class="form-grid">
          <div class="field"><label>服务时长（分钟）</label><input v-model.number="checkOutForm.durationMinutes" type="number" /></div>
          <div class="field"><label>生命体征 JSON</label><input v-model="checkOutForm.vitalsJson" placeholder='{"bp":"124/76","hr":72}' /></div>
          <div class="field full"><label>已完成 SOP 步骤 JSON</label><textarea v-model="checkOutForm.sopCompletedJson"></textarea></div>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="checkOutTarget = null">取消</button>
          <button class="btn btn-primary" @click="submitCheckOut">提交签退</button>
        </div>
      </div>
    </div>

    <div v-if="signTarget" class="modal-mask" @click.self="signTarget = null">
      <div class="modal">
        <h3 class="modal-title">双轨服务记录单确认（{{ signTarget.orderNo }}）</h3>
        <div class="form-grid">
          <div class="field">
            <label>确认方式</label>
            <select v-model="signForm.signTrack">
              <option value="PAPER_QR">纸质二维码回传</option>
              <option value="ELECTRONIC">电子手写/SM2签章</option>
            </select>
          </div>
          <div class="field">
            <label>确认人角色（选 CAREGIVER 将拦截代签）</label>
            <select v-model="signForm.signerRole">
              <option value="FAMILY">家属本人</option>
              <option value="CUSTOMER">参保人本人</option>
              <option value="CAREGIVER">长护师代签（测试拦截）</option>
            </select>
          </div>
          <div class="field">
            <label>确认人账号ID</label>
            <input v-model="signForm.signerId" />
          </div>
          <div class="field" v-if="signForm.signTrack === 'PAPER_QR'">
            <label>预印纸质单二维码（应为 {{ signTarget.paperQrCode }}）</label>
            <input v-model="signForm.paperQrCode" />
          </div>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="signTarget = null">取消</button>
          <button class="btn btn-primary" @click="submitSign">提交确认并触发机审</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { apiRequest } from '../api/client'
import { showToast } from '../stores/toast'

const orders = ref<any[]>([])
const plans = ref<any[]>([])
const staffList = ref<any[]>([])
const customers = ref<any[]>([])
const candidates = ref<any[]>([])
const detail = ref<any>(null)
const dispatchOpen = ref(false)
const selectedPlanId = ref('')
const selectedStaffId = ref('')

const checkInTarget = ref<any>(null)
const checkInForm = ref({ lat: 0, lng: 0 })

const checkOutTarget = ref<any>(null)
const checkOutForm = ref({ durationMinutes: 30, sopCompletedJson: '', vitalsJson: '' })

const signTarget = ref<any>(null)
const signForm = ref({ signTrack: 'PAPER_QR', signerId: '', signerRole: 'FAMILY', paperQrCode: '' })

function statusTone(s: string) {
  if (['PENDING_SETTLEMENT', 'SETTLEMENT_LOCKED', 'SETTLED'].includes(s)) return 'b-green'
  if (['QC_RECTIFYING', 'PAUSED_HOSPITAL', 'REJECTED'].includes(s)) return 'b-red'
  return 'b-amber'
}

async function loadOrders() {
  try {
    orders.value = await apiRequest('/api/work-orders')
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function openDispatchModal() {
  const [pl, st, cu] = await Promise.all([
    apiRequest<any[]>('/api/plans'),
    apiRequest<any[]>('/api/staff'),
    apiRequest<any[]>('/api/customers'),
  ])
  plans.value = pl
  staffList.value = st
  customers.value = cu
  if (pl.length && !selectedPlanId.value) selectedPlanId.value = pl[0].id
  if (st.length && !selectedStaffId.value) selectedStaffId.value = st[0].id
  dispatchOpen.value = true
}

async function fetchTop3() {
  const plan = plans.value.find((p) => p.id === selectedPlanId.value)
  if (!plan) return
  try {
    const itemCodes = JSON.parse(plan.itemsJson || '[]')
    candidates.value = await apiRequest('/api/work-orders/recommend', {
      method: 'POST',
      body: JSON.stringify({ customerId: plan.customerId, itemCodes }),
    })
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function createOrder() {
  try {
    await apiRequest(`/api/work-orders/from-plan/${selectedPlanId.value}`, {
      method: 'POST',
      body: JSON.stringify({ staffId: selectedStaffId.value }),
    })
    showToast('已生成工单并冻结执行期快照')
    dispatchOpen.value = false
    await loadOrders()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function viewDetail(id: string) {
  detail.value = await apiRequest(`/api/work-orders/${id}`)
}

async function runStep(id: string, action: string) {
  await apiRequest(`/api/work-orders/${id}/${action}`, { method: 'POST' })
  showToast('工单状态已流转')
  await loadOrders()
}

async function openCheckIn(wo: any) {
  checkInTarget.value = wo
  const cust = await apiRequest<any>(`/api/customers/${wo.customerId}`)
  checkInForm.value.lat = cust.lat || 0
  checkInForm.value.lng = cust.lng || 0
}

async function submitCheckIn() {
  try {
    await apiRequest(`/api/work-orders/${checkInTarget.value.id}/check-in`, {
      method: 'POST',
      body: JSON.stringify({ ...checkInForm.value, monotonicClockMs: Math.floor(performance.now()) }),
    })
    showToast('已完成电子围栏签到与授时水印存证')
    checkInTarget.value = null
    await loadOrders()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function openCheckOut(wo: any) {
  checkOutTarget.value = wo
  const d = await apiRequest<any>(`/api/work-orders/${wo.id}`)
  const sopSteps = (d.items || []).flatMap((it: any) => {
    try { return JSON.parse(it.sopSnapshotJson || '[]') } catch { return [] }
  })
  checkOutForm.value = {
    durationMinutes: 35,
    sopCompletedJson: JSON.stringify(sopSteps),
    vitalsJson: '{"bp":"122/76","hr":74}',
  }
}

async function submitCheckOut() {
  try {
    await apiRequest(`/api/work-orders/${checkOutTarget.value.id}/check-out`, {
      method: 'POST',
      body: JSON.stringify(checkOutForm.value),
    })
    showToast('已签退，等待家属双轨确认')
    checkOutTarget.value = null
    await loadOrders()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

function openSign(wo: any) {
  signTarget.value = wo
  signForm.value = {
    signTrack: 'PAPER_QR',
    signerId: wo.customerId || '',
    signerRole: 'FAMILY',
    paperQrCode: wo.paperQrCode || '',
  }
}

async function submitSign() {
  try {
    await apiRequest(`/api/work-orders/${signTarget.value.id}/confirm`, {
      method: 'POST',
      body: JSON.stringify({
        ...signForm.value,
        signerId: signForm.value.signerRole === 'CAREGIVER' ? signTarget.value.staffId : signForm.value.signerId,
      }),
    })
    showToast('双轨确认成功并已通过 100% 机审')
    signTarget.value = null
    await loadOrders()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

onMounted(loadOrders)
</script>
