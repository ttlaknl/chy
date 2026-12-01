<template>
  <view class="page-family">
    <view class="header">家属服务中心 · 纸质/电子双轨确认与自费加购</view>
    <view class="card">
      <text>支持推广扫码建档（30天保护期）与服务记录单双轨确认</text>
      <button @click="onConfirmPaperQr">拍摄预印二维码纸质回执</button>
      <button @click="onConfirmElectronic">电子手写/SM2签章确认</button>
    </view>
  </view>
</template>

<script setup lang="ts">
import { capturePromoTouch } from '../../utils/attribution'

capturePromoTouch('QINGCHUAN01', 30)

function onConfirmPaperQr() {
  // 调用 /api/work-orders/{id}/confirm (PAPER_QR)
}

function onConfirmElectronic() {
  // 调用 /api/work-orders/{id}/confirm (ELECTRONIC)
}
</script>
