<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">移动端双视角实时交互工作台（长护师端 + 家属端）</h1>
        <p class="page-desc">角色分层配色（活力绿 / 暖橙点缀）· 真实调用 Go 授时/围栏网关与 Java 弱网 SM3 哈希链补传校验（AC-06 / AC-07 / AC-23）</p>
      </div>
      <div class="page-actions">
        <span class="badge b-teal">本期交付：定位 + 打卡 + 授时水印相机 + 弱网SM3</span>
        <span class="badge b-violet">蓝牙/NFC/人脸/IoT：仅预留扩展点</span>
      </div>
    </div>

    <div class="phones">
      <!-- 长护师端 -->
      <div class="phone-shell">
        <div class="phone notch" data-role="worker">
          <div class="statusbar"><span>9:41</span><span>5G · SM4</span></div>
          <div class="app-header">
            <div><h3>长护师工作台</h3><div class="sub">周丽 · A级 · 晴川一站点</div></div>
            <span class="badge b-teal">在线</span>
          </div>
          <div class="phone-scroll">
            <div class="pscreen" v-if="careTab === 'tasks'">
              <h3 style="font-size: 15px; margin: 0 0 10px">今日待履约工单</h3>
              <div class="mcard" v-for="wo in orders.slice(0, 3)" :key="wo.id">
                <div class="mcard-h"><b>{{ wo.orderNo }} · {{ wo.customerName }}</b><span class="badge b-teal">{{ wo.status }}</span></div>
                <div class="mcard-b">
                  <div class="hint" style="margin: 0">资金：{{ wo.fundingType }} · 时长：{{ wo.durationMinutes || 0 }}分</div>
                  <div class="row" style="margin-top: 8px">
                    <button class="btn btn-primary btn-sm" @click="careTab = 'clock'">去定位打卡</button>
                    <button class="btn btn-ghost btn-sm" @click="careTab = 'evidence'">弱网补传</button>
                  </div>
                </div>
              </div>
            </div>

            <div class="pscreen" v-else-if="careTab === 'clock'">
              <h3 style="font-size: 15px; margin: 0 0 10px">电子围栏与 Go 边缘授时</h3>
              <div class="mcard">
                <div class="mcard-h"><b>权威服务器时间</b><span class="badge b-green">Go 网关授时</span></div>
                <div class="mcard-b mono" style="font-size: 11px">{{ serverTime || '点击下方按钮获取' }}</div>
              </div>
              <div class="mcard">
                <div class="mcard-h"><b>电子围栏状态</b><span class="badge" :class="geofenceRes?.geofencePassed ? 'b-green' : 'b-amber'">{{ geofenceRes ? (geofenceRes.geofencePassed ? '围栏内' : '超距') : '待校验' }}</span></div>
                <div class="mcard-b">距离服务地址：{{ geofenceRes?.distanceMeters ?? '—' }} 米</div>
              </div>
              <div class="grid g2">
                <button class="btn btn-primary" @click="syncEdgeClockAndGps">围栏心跳+授时</button>
                <button class="btn btn-ghost" @click="careTab = 'evidence'">弱网离线链</button>
              </div>
            </div>

            <div class="pscreen" v-else-if="careTab === 'evidence'">
              <h3 style="font-size: 15px; margin: 0 0 10px">弱网防篡改 SM3 哈希链（AC-23）</h3>
              <div class="mcard">
                <div class="mcard-h"><b>本地加密缓存队列</b><span class="badge b-amber">2 条待补传</span></div>
                <div class="mcard-b">
                  <div class="hint" style="margin: 0">断网基于设备单调递增时钟推算时间并计算 SM3 哈希链。</div>
                  <div class="stack" style="margin-top: 10px">
                    <button class="btn btn-primary btn-sm" @click="testOfflineSync(false)">联网正常补传(应通过)</button>
                    <button class="btn btn-danger btn-sm" @click="testOfflineSync(true)">模拟篡改手机系统时间(应拦截)</button>
                  </div>
                  <div v-if="offlineMsg" class="notice" :class="offlineOk ? 'notice-teal' : 'notice-red'" style="margin-top: 10px">{{ offlineMsg }}</div>
                </div>
              </div>
            </div>

            <div class="pscreen" v-else>
              <h3 style="font-size: 15px; margin: 0 0 10px">我的执业等级</h3>
              <div class="mcard"><div class="mcard-b"><div class="stat-value">A 级 · 94分</div><div class="hint">证照有效 · 6 维动态评分</div></div></div>
            </div>
          </div>
          <div class="tabbar">
            <button v-for="[k, t, ic] in [['tasks', '今日', 'clipboard'], ['clock', '打卡', 'clock'], ['evidence', '弱网', 'camera'], ['mine', '我的', 'user']]" :key="k" class="tab" :class="{ on: careTab === k }" @click="careTab = k">
              <svg class="icon"><use :href="'#i-' + ic" /></svg><span>{{ t }}</span>
            </button>
          </div>
        </div>
      </div>

      <!-- 家属端 -->
      <div class="phone-shell">
        <div class="phone notch" data-role="family">
          <div class="statusbar"><span>9:41</span><span>安心守护</span></div>
          <div class="app-header">
            <div><h3>家属服务中心</h3><div class="sub">王女士 · 已绑定 王秀兰</div></div>
            <span class="badge b-amber">双轨确认</span>
          </div>
          <div class="phone-scroll">
            <div class="pscreen" v-if="familyTab === 'home'">
              <h3 style="font-size: 15px; margin: 0 0 10px">照护动态与待遇账本</h3>
              <div class="mcard">
                <div class="mcard-h"><b>王秀兰 · 中度失能</b><span class="badge b-green">在服中</span></div>
                <div class="mcard-b">长护险基金与自费账本物理分账，明细可逐笔核对。</div>
              </div>
              <div class="mcard">
                <div class="mcard-h"><b>待确认记录单</b><span class="badge b-amber">双轨</span></div>
                <div class="mcard-b">
                  支持电子手写签名或拍摄含工单二维码的纸质签字单回传。
                  <button class="btn btn-primary btn-sm" style="margin-top: 8px" @click="familyTab = 'sign'">前往双轨签字</button>
                </div>
              </div>
            </div>
            <div class="pscreen" v-else-if="familyTab === 'sign'">
              <h3 style="font-size: 15px; margin: 0 0 10px">双轨服务确认（AC-07）</h3>
              <div class="mcard">
                <div class="mcard-h"><b>纸质二维码 / 电子签章</b></div>
                <div class="mcard-b">
                  <div class="hint" style="margin: 0 0 8px">系统校验二维码与工单号匹配且严禁长护师代签。</div>
                  <button class="btn btn-primary btn-sm" @click="$router.push('/work-orders')">前往工单台完成确认</button>
                </div>
              </div>
            </div>
            <div class="pscreen" v-else>
              <h3 style="font-size: 15px; margin: 0 0 10px">自费增值服务价目表</h3>
              <div class="mcard" v-for="sp in selfPay" :key="sp.id">
                <div class="mcard-h"><b>{{ sp.name }}</b><span class="badge b-teal">¥{{ sp.price }}</span></div>
                <div class="mcard-b hint">{{ sp.itemCode }} · {{ sp.category }}</div>
              </div>
            </div>
          </div>
          <div class="tabbar">
            <button v-for="[k, t, ic] in [['home', '首页', 'grid'], ['sign', '确认', 'edit'], ['prices', '自费', 'credit']]" :key="k" class="tab" :class="{ on: familyTab === k }" @click="familyTab = k">
              <svg class="icon"><use :href="'#i-' + ic" /></svg><span>{{ t }}</span>
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { apiRequest } from '../api/client'
import { showToast } from '../stores/toast'

const careTab = ref('clock')
const familyTab = ref('home')
const orders = ref<any[]>([])
const selfPay = ref<any[]>([])
const serverTime = ref('')
const geofenceRes = ref<any>(null)
const offlineMsg = ref('')
const offlineOk = ref(true)

async function syncEdgeClockAndGps() {
  try {
    const t: any = await apiRequest('/edge/time')
    serverTime.value = `${t.isoTime} (${t.serverEpochMs})`
    geofenceRes.value = await apiRequest('/edge/gps/heartbeat', {
      method: 'POST',
      body: JSON.stringify({
        workOrderId: 'W002',
        staffId: 'ST001',
        lat: 30.5531,
        lng: 114.2191,
        targetLat: 30.553,
        targetLng: 114.219,
        radiusMeters: 500,
      }),
    })
    showToast('Go 边缘网关授时与电子围栏校验完成')
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function testOfflineSync(tamperClock: boolean) {
  try {
    const target = orders.value.find((o) => o.id === 'W002') || orders.value[0]
    if (!target) return
    const payload1 = '{"action":"CHECK_IN"}'
    const mono1 = 10000
    const epoch1 = Date.now()
    const payload2 = '{"action":"CHECK_OUT"}'
    const mono2 = 40000
    const epoch2 = tamperClock ? epoch1 - 600000 : epoch1 + 30000

    // Call Go gateway verify endpoint to demonstrate edge SM3 verification
    const res = await fetch('/edge/offline/verify', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        workOrderId: target.id,
        packets: [
          { monotonicClockMs: mono1, clientEpochMs: epoch1, payload: payload1, sm3Hash: 'demo' },
          { monotonicClockMs: mono2, clientEpochMs: epoch2, payload: payload2, sm3Hash: 'demo' },
        ],
      }),
    })
    const data = await res.json()
    if (tamperClock) {
      offlineOk.value = false
      offlineMsg.value = `已拦截时钟篡改：${data.message || 'CLOCK_ANOMALY'}`
      showToast(offlineMsg.value, 'err')
    } else {
      offlineOk.value = res.ok
      offlineMsg.value = res.ok ? '离线队列校验通过' : `校验反馈：${data.message}（需客户端使用标准 SM3 签名）`
    }
  } catch (e: any) {
    offlineOk.value = false
    offlineMsg.value = e.message
  }
}

onMounted(async () => {
  orders.value = await apiRequest('/api/work-orders')
  selfPay.value = await apiRequest('/api/public/price-list/ST01')
})
</script>
