<template>
  <view class="page-worker">
    <view class="header">长护师端 · 定位/打卡/授时水印/弱网SM3</view>
    <view class="card">
      <text>今日待执行工单：WO-20261201-002（王秀兰）</text>
      <button @click="onCheckIn">围栏定位签到</button>
      <button @click="onSyncOffline">联网同步弱网SM3队列</button>
    </view>
  </view>
</template>

<script setup lang="ts">
import { OfflineSm3Queue } from '../../utils/offlineSm3Chain'

const queue = new OfflineSm3Queue()

function onCheckIn() {
  // 调用 Go 边缘网关 /edge/gps/heartbeat 与 /api/work-orders/{id}/check-in
  queue.syncServerAnchor(Date.now(), Math.floor(performance.now()))
}

function onSyncOffline() {
  // 调用 /api/work-orders/{id}/offline-sync
  void queue.flushPayload('W002')
}
</script>
