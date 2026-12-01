<template>
  <view class="page-worker">
    <view class="header">长护师端 · 定位/打卡/授时水印/弱网SM3</view>
    <view class="card" v-for="wo in orders" :key="wo.id">
      <text>{{ wo.orderNo }} · {{ wo.customerName }} ({{ wo.status }})</text>
      <button @click="onCheckIn(wo)">围栏定位签到</button>
      <button @click="onSyncOffline(wo)">联网同步弱网SM3队列</button>
    </view>
  </view>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { OfflineSm3Queue } from '../../utils/offlineSm3Chain'
import { sm3Hex } from '../../utils/sm3'

const orders = ref<Array<{ id: string; orderNo: string; customerName: string; status: string }>>([])
const queue = new OfflineSm3Queue()

onMounted(async () => {
  const res = await fetch('/api/work-orders')
  const json = await res.json()
  orders.value = json.data || []
})

async function onCheckIn(wo: { id: string }) {
  const res = await fetch('/edge/time')
  const json = await res.json()
  queue.syncServerAnchor(json.data.serverEpochMs, Math.floor(performance.now()))
  queue.enqueue(Math.floor(performance.now()), { action: 'CHECK_IN', workOrderId: wo.id }, sm3Hex)
}

async function onSyncOffline(wo: { id: string }) {
  const body = queue.flushPayload(wo.id)
  await fetch(`/api/work-orders/${wo.id}/offline-sync`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  })
}
</script>
