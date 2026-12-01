<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">智能排班与服务工单全生命周期</h1>
        <p class="page-desc">硬约束+软评分 Top 3 派单 · 执行期快照冻结 · 五层证据链 · 纸质/电子双轨确认 · 住院熔断（AC-02~AC-07 / AC-25）</p>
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
                  <button v-if="wo.status === 'ACCEPTED'" class="btn btn-soft btn-sm" @click="checkIn(wo.id)">定位签到</button>
                  <button v-if="wo.status === 'IN_PROGRESS'" class="btn btn-soft btn-sm" @click="checkOut(wo.id)">SOP签退</button>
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
            <label>指定长护师（测试互斥可选 ST004 吴医生）</label>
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
          <div class="field full" v-if="signForm.signTrack === 'PAPER_QR'">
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
const candidates = ref<any[]>([])
const detail = ref<any>(null)
const dispatchOpen = ref(false)
const selectedPlanId = ref('PL001')
const selectedStaffId = ref('ST001')
const signTarget = ref<any>(null)
const signForm = ref({ signTrack: 'PAPER_QR', signerId: 'FAM-WANG', signerRole: 'FAMILY', paperQrCode: '' })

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
  plans.value = await apiRequest('/api/plans')
  staffList.value = await apiRequest('/api/staff')
  dispatchOpen.value = true
}

async function fetchTop3() {
  try {
    candidates.value = await apiRequest('/api/work-orders/recommend', {
      method: 'POST',
      body: JSON.stringify({ customerId: 'CU001', itemCodes: ['01.02.008', '01.04.012'] }),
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

async function checkIn(id: string) {
  await apiRequest(`/api/work-orders/${id}/check-in`, {
    method: 'POST',
    body: JSON.stringify({ lat: 30.553, lng: 114.219, monotonicClockMs: Date.now() }),
  })
  showToast('已完成电子围栏签到与授时水印存证')
  await loadOrders()
}

async function checkOut(id: string) {
  await apiRequest(`/api/work-orders/${id}/check-out`, {
    method: 'POST',
    body: JSON.stringify({ durationMinutes: 42, sopCompletedJson: '["协助进食","翻身拍背"]', vitalsJson: '{"bp":"124/76"}' }),
  })
  showToast('已签退，等待家属双轨确认')
  await loadOrders()
}

function openSign(wo: any) {
  signTarget.value = wo
  signForm.value.paperQrCode = wo.paperQrCode || ''
}

async function submitSign() {
  try {
    await apiRequest(`/api/work-orders/${signTarget.value.id}/confirm`, {
      method: 'POST',
      body: JSON.stringify({
        ...signForm.value,
        signerId: signForm.value.signerRole === 'CAREGIVER' ? signTarget.value.staffId : 'FAM-WANG',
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
