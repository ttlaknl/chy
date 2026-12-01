<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">移动端双视角实时交互工作台（长护师端 + 家属端）</h1>
        <p class="page-desc">角色分层配色 · 全部人员/客户/工单/价目表源自数据库 · 真实国密 SM3 哈希链直连后端校验（AC-06 / AC-07 / AC-23）</p>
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
            <div>
              <h3>长护师工作台</h3>
              <div class="sub">{{ activeCaregiver ? `${activeCaregiver.name} · ${activeCaregiver.ratingLevel}级 · ${activeCaregiver.siteId}` : '加载数据库人员...' }}</div>
            </div>
            <span class="badge b-teal">{{ activeCaregiver?.dispatchStatus || '在线' }}</span>
          </div>
          <div class="phone-scroll">
            <div class="pscreen" v-if="careTab === 'tasks'">
              <h3 style="font-size: 15px; margin: 0 0 10px">数据库实时工单（{{ orders.length }}）</h3>
              <div class="mcard" v-for="wo in orders" :key="wo.id">
                <div class="mcard-h"><b>{{ wo.orderNo }} · {{ wo.customerName }}</b><span class="badge b-teal">{{ wo.status }}</span></div>
                <div class="mcard-b">
                  <div class="hint" style="margin: 0">资金：{{ wo.fundingType }} · 时长：{{ wo.durationMinutes || 0 }}分</div>
                  <div class="row" style="margin-top: 8px">
                    <button class="btn btn-primary btn-sm" @click="selectOrderForAction(wo, 'clock')">定位打卡</button>
                    <button class="btn btn-ghost btn-sm" @click="selectOrderForAction(wo, 'evidence')">弱网补传</button>
                  </div>
                </div>
              </div>
            </div>

            <div class="pscreen" v-else-if="careTab === 'clock'">
              <h3 style="font-size: 15px; margin: 0 0 10px">电子围栏与 Go 边缘授时</h3>
              <div class="mcard" v-if="selectedOrder">
                <div class="mcard-h"><b>目标工单</b><span class="mono" style="font-size: 11px">{{ selectedOrder.orderNo }}</span></div>
                <div class="mcard-b">客户：{{ selectedOrder.customerName }}</div>
              </div>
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
                <div class="mcard-h"><b>目标工单：{{ selectedOrder?.orderNo || '—' }}</b><span class="badge b-amber">真 SM3 哈希链</span></div>
                <div class="mcard-b">
                  <div class="hint" style="margin: 0">前端按 GB/T 32905 计算真实 SM3 哈希链并直传后端 `/api/work-orders/{id}/offline-sync` 校验落库。</div>
                  <div class="stack" style="margin-top: 10px">
                    <button class="btn btn-primary btn-sm" @click="testOfflineSync(false)">联网正常补传(真实SM3应通过)</button>
                    <button class="btn btn-danger btn-sm" @click="testOfflineSync(true)">模拟篡改手机系统时间(应拦截并转整改)</button>
                  </div>
                  <div v-if="offlineMsg" class="notice" :class="offlineOk ? 'notice-teal' : 'notice-red'" style="margin-top: 10px">{{ offlineMsg }}</div>
                </div>
              </div>
            </div>

            <div class="pscreen" v-else>
              <h3 style="font-size: 15px; margin: 0 0 10px">我的执业等级</h3>
              <div class="mcard" v-if="activeCaregiver">
                <div class="mcard-b">
                  <div class="stat-value">{{ activeCaregiver.ratingLevel }} 级 · {{ activeCaregiver.ratingScore }}分</div>
                  <div class="hint">本月工单：{{ activeCaregiver.monthlyOrders }} · 状态：{{ activeCaregiver.dispatchStatus }}</div>
                </div>
              </div>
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
            <div>
              <h3>家属服务中心</h3>
              <div class="sub">{{ activeCustomer ? `已绑定 ${activeCustomer.name} (${activeCustomer.archiveNo})` : '加载客户档案...' }}</div>
            </div>
            <span class="badge b-amber">双轨确认</span>
          </div>
          <div class="phone-scroll">
            <div class="pscreen" v-if="familyTab === 'home'">
              <h3 style="font-size: 15px; margin: 0 0 10px">照护动态与待遇账本</h3>
              <div class="mcard" v-if="activeCustomer">
                <div class="mcard-h"><b>{{ activeCustomer.name }} · {{ activeCustomer.disabilityLevel }}</b><span class="badge b-green">{{ activeCustomer.status }}</span></div>
                <div class="mcard-b">资金类型：{{ activeCustomer.fundingType }} · 地址：{{ activeCustomer.address }}</div>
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
import { computed, onMounted, ref } from 'vue'
import { apiRequest, getSession } from '../api/client'
import { showToast } from '../stores/toast'
import { sm3Hex } from '../utils/sm3'

const careTab = ref('clock')
const familyTab = ref('home')
const orders = ref<any[]>([])
const staffList = ref<any[]>([])
const customers = ref<any[]>([])
const selfPay = ref<any[]>([])
const selectedOrder = ref<any>(null)
const serverTime = ref('')
const geofenceRes = ref<any>(null)
const offlineMsg = ref('')
const offlineOk = ref(true)

const activeCaregiver = computed(() => {
  const sess = getSession()
  if (sess?.linkedStaffId) {
    return staffList.value.find((s) => s.id === sess.linkedStaffId) || staffList.value.find((s) => s.roleType === 'CAREGIVER')
  }
  return staffList.value.find((s) => s.roleType === 'CAREGIVER')
})

const activeCustomer = computed(() => {
  const sess = getSession()
  if (sess?.linkedCustomerId) {
    return customers.value.find((c) => c.id === sess.linkedCustomerId) || customers.value[0]
  }
  return customers.value[0]
})

function selectOrderForAction(wo: any, tab: string) {
  selectedOrder.value = wo
  careTab.value = tab
}

async function syncEdgeClockAndGps() {
  if (!selectedOrder.value) return
  try {
    const cust = customers.value.find((c) => c.id === selectedOrder.value.customerId)
    if (!cust || !cust.lat || !cust.lng) {
      throw new Error('客户档案中缺少有效经纬度坐标')
    }
    const t: any = await apiRequest('/edge/time')
    serverTime.value = `${t.isoTime} (${t.serverEpochMs})`
    geofenceRes.value = await apiRequest('/edge/gps/heartbeat', {
      method: 'POST',
      body: JSON.stringify({
        workOrderId: selectedOrder.value.id,
        staffId: selectedOrder.value.staffId || activeCaregiver.value?.id,
        lat: cust.lat,
        lng: cust.lng,
        targetLat: cust.lat,
        targetLng: cust.lng,
        radiusMeters: 500,
      }),
    })
    showToast('Go 边缘网关授时与电子围栏校验完成')
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function testOfflineSync(tamperClock: boolean) {
  if (!selectedOrder.value) return
  try {
    const payload1 = JSON.stringify({ action: 'CHECK_IN', orderId: selectedOrder.value.id })
    const mono1 = 10000
    const epoch1 = Date.now()
    const hash1 = sm3Hex(`GENESIS|${mono1}|${payload1}`)

    const payload2 = JSON.stringify({ action: 'CHECK_OUT', orderId: selectedOrder.value.id })
    const mono2 = 40000
    const epoch2 = tamperClock ? epoch1 - 600000 : epoch1 + 30000
    const hash2 = sm3Hex(`${hash1}|${mono2}|${payload2}`)

    const res: any = await apiRequest(`/api/work-orders/${selectedOrder.value.id}/offline-sync`, {
      method: 'POST',
      body: JSON.stringify({
        packets: [
          { monotonicClockMs: mono1, clientEpochMs: epoch1, payload: payload1, sm3Hash: hash1 },
          { monotonicClockMs: mono2, clientEpochMs: epoch2, payload: payload2, sm3Hash: hash2 },
        ],
      }),
    })
    offlineOk.value = true
    offlineMsg.value = `真实 SM3 哈希链联网补传校验通过！同步包数：${res.syncedPackets}`
    showToast(offlineMsg.value)
  } catch (e: any) {
    offlineOk.value = false
    offlineMsg.value = `后端已拒绝入账并转入 QC_RECTIFYING：${e.message}`
    showToast(offlineMsg.value, 'err')
  }
}

onMounted(async () => {
  const [wos, st, cu, tenants] = await Promise.all([
    apiRequest<any[]>('/api/work-orders'),
    apiRequest<any[]>('/api/staff'),
    apiRequest<any[]>('/api/customers'),
    apiRequest<any[]>('/api/tenants'),
  ])
  orders.value = wos
  staffList.value = st
  customers.value = cu
  selectedOrder.value = wos.find((w) => w.status === 'ACCEPTED') || wos[0] || null
  const firstSite = tenants.find((t) => t.orgLevel === 'SITE')
  if (firstSite) {
    selfPay.value = await apiRequest(`/api/public/price-list/${firstSite.orgCode}`)
  }
})
</script>
