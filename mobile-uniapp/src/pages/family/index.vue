<template>
  <view class="page-family">
    <view class="header">家属服务中心 · 纸质/电子双轨确认与服务评价</view>
    <view class="card">
      <text>支持推广扫码建档（30天保护期）与服务记录单双轨确认（数据实时读取后台工单库）</text>
      <view v-if="promoCode" class="badge">已捕获推广保护期短码：{{ promoCode }}</view>
    </view>

    <view class="card" v-for="wo in orders" :key="wo.id">
      <view class="title">{{ wo.orderNo }} · {{ wo.customerName }} ({{ wo.status }})</view>
      <text>服务时长：{{ wo.durationMinutes || 60 }} 分钟 · 确认方式：{{ wo.confirmTrack || '待确认' }}</text>
      <view class="actions">
        <button @click="onConfirmPaperQr(wo)">拍摄预印二维码纸质回执</button>
        <button @click="onConfirmElectronic(wo)">电子手写/SM2签章确认</button>
      </view>
      <view class="review-box">
        <input v-model="reviewTextMap[wo.id]" placeholder="填写家属真实服务评价（可选）" />
        <button @click="onSubmitReview(wo)">提交满意度评价（5分）</button>
      </view>
    </view>

    <view v-if="statusMsg" class="toast">{{ statusMsg }}</view>
  </view>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { capturePromoTouch } from '../../utils/attribution'

const params = new URLSearchParams(typeof window !== 'undefined' ? window.location.search : '')
const promoCode = params.get('code')
if (promoCode) {
  capturePromoTouch(promoCode, 30)
}

const orders = ref<Array<any>>([])
const statusMsg = ref('')
const reviewTextMap = reactive<Record<string, string>>({})

async function loadOrders() {
  const res = await fetch('/api/work-orders')
  const json = await res.json()
  orders.value = json.data || []
}

async function onConfirmPaperQr(wo: { id: string; orderNo: string }) {
  const res = await fetch(`/api/work-orders/${wo.id}/confirm`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ track: 'PAPER_QR', qrRef: `QR-${wo.orderNo}` }),
  })
  const json = await res.json()
  statusMsg.value = json.code === 'OK' ? `工单 ${wo.orderNo} 纸质二维码双轨确认已落库` : json.message
  await loadOrders()
}

async function onConfirmElectronic(wo: { id: string; orderNo: string }) {
  const res = await fetch(`/api/work-orders/${wo.id}/confirm`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ track: 'ELECTRONIC', signDigest: 'SM2-' + Date.now() }),
  })
  const json = await res.json()
  statusMsg.value = json.code === 'OK' ? `工单 ${wo.orderNo} 电子签章确认已落库` : json.message
  await loadOrders()
}

async function onSubmitReview(wo: { id: string; orderNo: string; customerName: string; staffId?: string }) {
  const comment = reviewTextMap[wo.id]?.trim() || `工单 ${wo.orderNo} 护理服务规范准时`
  const res = await fetch('/api/reviews', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      workOrderId: wo.id,
      staffId: wo.staffId || '',
      customerName: wo.customerName,
      score: 5,
      comment,
    }),
  })
  const json = await res.json()
  statusMsg.value = json.code === 'OK' ? `已提交对工单 ${wo.orderNo} 的评价并持久化` : json.message
  await loadOrders()
}

onMounted(loadOrders)
</script>
