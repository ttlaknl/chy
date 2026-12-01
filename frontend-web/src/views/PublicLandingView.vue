<template>
  <div style="min-height: 100vh; background: var(--bg); padding: 28px 16px">
    <div style="max-width: 540px; margin: 0 auto">
      <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 18px">
        <div class="row" style="gap: 10px">
          <BrandMark :size="36" />
          <div>
            <div class="brand-name">长护云枢</div>
            <div class="brand-sub">LONGCARE HUB</div>
          </div>
        </div>
        <router-link to="/" class="btn btn-ghost btn-sm">返回管理后台</router-link>
      </div>

      <section v-if="mode === 'landing'" class="card card-pad">
        <div v-if="errorMsg" class="notice notice-red">{{ errorMsg }}</div>
        <template v-else>
          <h2 style="margin: 0 0 6px">{{ visitInfo?.landingScene || '加载中...' }}</h2>
          <div class="hint" style="margin-bottom: 14px">
            推广短码：<span class="mono">{{ code }}</span> ·
            物料状态：<span class="badge" :class="visitInfo?.materialStatus === 'ACTIVE' ? 'b-green' : 'b-amber'">{{ visitInfo?.materialStatus || '—' }}</span> ·
            分润资格：<span class="badge" :class="visitInfo?.commissionEligible ? 'b-teal' : 'b-gray'">{{ visitInfo?.commissionEligible ? '有效' : '已剥离（仅保留正常服务申请）' }}</span>
          </div>

          <div class="notice notice-teal" style="margin-bottom: 14px">
            <svg class="icon"><use href="#i-shield" /></svg>
            <div>即使该推广二维码已冻结，您仍可正常提交资格评估或照护申请（AC-27 冻结不删码服务兜底）。</div>
          </div>

          <div class="stack">
            <div class="field"><label>参保人/联系人姓名</label><input v-model="leadForm.name" placeholder="请输入姓名" /></div>
            <div class="field"><label>联系电话</label><input v-model="leadForm.phone" placeholder="请输入11位手机号" /></div>
            <div class="field"><label>备注需求</label><textarea v-model="leadForm.remark" placeholder="例如：申请长护险失能评估 / 预约院前陪诊"></textarea></div>
            <button class="btn btn-primary" @click="submitLead">提交申请</button>
          </div>

          <div v-if="submittedLead" class="notice notice-teal" style="margin-top: 14px">
            已建档成功！线索编号：<b>{{ submittedLead.id }}</b> · 来源物料：{{ submittedLead.sourceMaterialId }} · 可分润：{{ submittedLead.commissionEligible }}
          </div>
        </template>
      </section>

      <section v-else class="card card-pad">
        <h2 style="margin: 0 0 6px">机构自费服务价目公示表（站点：{{ siteCode }}）</h2>
        <p class="hint" style="margin-bottom: 14px">总部 HQ- 项目全租户统一定价，分站 SITE- 项目价格公开透明，严禁混入长护险基金申报。</p>
        <div v-if="errorMsg" class="notice notice-red">{{ errorMsg }}</div>
        <div class="mcard" v-for="sp in prices" :key="sp.id">
          <div class="mcard-h"><b>{{ sp.name }}</b><span class="badge b-teal">¥{{ sp.price }}</span></div>
          <div class="mcard-b row" style="justify-content: space-between">
            <span class="mono hint" style="margin: 0">{{ sp.itemCode }}</span>
            <span class="badge b-gray">{{ sp.category }}</span>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import BrandMark from '../components/BrandMark.vue'
import { apiRequest } from '../api/client'
import { showToast } from '../stores/toast'

const route = useRoute()
const mode = route.path.startsWith('/public/prices') ? 'prices' : 'landing'
const code = (route.params.code as string) || ''
const siteCode = (route.params.siteCode as string) || ''

const visitInfo = ref<any>(null)
const prices = ref<any[]>([])
const submittedLead = ref<any>(null)
const errorMsg = ref('')
const leadForm = ref({ name: '', phone: '', remark: '' })

onMounted(async () => {
  try {
    if (mode === 'landing') {
      if (!code) {
        errorMsg.value = '缺少有效的推广短码参数'
        return
      }
      let vk = localStorage.getItem('chy_visitor_key')
      if (!vk) {
        vk = 'H5-' + Math.random().toString(36).slice(2, 10)
        localStorage.setItem('chy_visitor_key', vk)
      }
      visitInfo.value = await apiRequest('/api/public/promo/visit', {
        method: 'POST',
        body: JSON.stringify({ shortCode: code, visitorKey: vk, touchType: 'QR_SCAN' }),
      })
    } else {
      if (!siteCode) {
        errorMsg.value = '缺少有效的站点编码参数'
        return
      }
      prices.value = await apiRequest(`/api/public/price-list/${siteCode}`)
    }
  } catch (e: any) {
    errorMsg.value = e.message
    showToast(e.message, 'err')
  }
})

async function submitLead() {
  try {
    submittedLead.value = await apiRequest('/api/public/promo/lead', {
      method: 'POST',
      body: JSON.stringify({ shortCode: code, ...leadForm.value }),
    })
    showToast('申请提交成功，已进入保护期归因')
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}
</script>
