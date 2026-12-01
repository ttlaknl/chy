<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">推广二维码、短链接与渠道全漏斗归因（v1.2）</h1>
        <p class="page-desc">带参物料生成 · 合规拦截评估员/参保人分润 · 冻结不删码兜底 · 30天保护期首触/末触归因（AC-27）</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="showCreate = true">
          <svg class="icon"><use href="#i-plus" /></svg><span>生成推广物料</span>
        </button>
        <button class="btn btn-ghost" @click="loadAll">
          <svg class="icon"><use href="#i-refresh" /></svg><span>刷新漏斗</span>
        </button>
      </div>
    </div>

    <div class="grid g4" v-if="funnel" style="margin-bottom: 14px">
      <div class="stat"><div class="stat-top"><span class="stat-label">累计触达 PV</span></div><div class="stat-value">{{ funnel.totalPv }}</div></div>
      <div class="stat"><div class="stat-top"><span class="stat-label">独立访客 UV</span></div><div class="stat-value">{{ funnel.totalUv }}</div></div>
      <div class="stat"><div class="stat-top"><span class="stat-label">归因线索数</span></div><div class="stat-value">{{ funnel.totalLeads }}</div></div>
      <div class="stat"><div class="stat-top"><span class="stat-label">非基金可分配毛利</span></div><div class="stat-value">¥{{ Number(funnel.distributableMargin || 0).toLocaleString() }}</div></div>
    </div>

    <div class="notice notice-amber" style="margin-bottom: 14px">
      <svg class="icon"><use href="#i-shield" /></svg>
      <div><b>合规红线：</b>评估员（ASSESSOR）、医保经办人员、参保人本人严禁生成可分润物料；已印发线下二维码冻结后禁止物理删除，扫码仍可提交申请但剥离佣金。</div>
    </div>

    <section class="card card-pad">
      <div class="tbl-wrap">
        <table>
          <thead>
            <tr>
              <th>物料ID</th>
              <th>短码 / 二维码</th>
              <th>推广人(角色)</th>
              <th>落地场景</th>
              <th>可分润</th>
              <th>PV / UV</th>
              <th>状态</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="m in materials" :key="m.materialId">
              <td class="mono td-strong">{{ m.materialId }}</td>
              <td>
                <div class="row" style="gap: 8px">
                  <QrCodeSvg :value="m.shortCode" :size="44" />
                  <div>
                    <div class="mono" style="font-weight: 700">/s/{{ m.shortCode }}</div>
                    <router-link :to="'/landing/' + m.shortCode" style="font-size: 11px; color: var(--primary)">打开落地页测试 →</router-link>
                  </div>
                </div>
              </td>
              <td>{{ m.promoterName }} <span class="badge b-gray">{{ m.promoterRole }}</span></td>
              <td>{{ m.landingScene }}</td>
              <td><span class="badge" :class="m.commissionEligible ? 'b-green' : 'b-red'">{{ m.commissionEligible ? '允许分润' : '无佣金' }}</span></td>
              <td class="num">{{ m.pvCount }} / {{ m.uvCount }}</td>
              <td><span class="badge" :class="m.status === 'ACTIVE' ? 'b-green' : 'b-amber'">{{ m.status === 'ACTIVE' ? '启用' : '已冻结' }}</span></td>
              <td>
                <div class="row-actions">
                  <button class="btn btn-soft btn-sm" @click="previewPoster = m">海报/二维码</button>
                  <button v-if="m.status === 'ACTIVE'" class="btn btn-danger btn-sm" @click="freeze(m.materialId)">冻结(保留入口)</button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <div v-if="showCreate" class="modal-mask" @click.self="showCreate = false">
      <div class="modal">
        <h3 class="modal-title">生成带参推广二维码与短链接</h3>
        <div class="form-grid">
          <div class="field"><label>推广人姓名</label><input v-model="form.promoterName" /></div>
          <div class="field">
            <label>推广人角色（选 ASSESSOR/INSURED_SELF 将触发拦截）</label>
            <select v-model="form.promoterRole">
              <option value="CAREGIVER">CAREGIVER（长护师）</option>
              <option value="SITE_STAFF">SITE_STAFF（站点员工）</option>
              <option value="CHANNEL_PARTNER">CHANNEL_PARTNER（合作机构）</option>
              <option value="ASSESSOR">ASSESSOR（评估员 - 合规拦截测试）</option>
              <option value="INSURED_SELF">INSURED_SELF（参保人本人 - 合规拦截测试）</option>
            </select>
          </div>
          <div class="field">
            <label>物料类型</label>
            <select v-model="form.materialType">
              <option value="H5_QR">H5 二维码</option>
              <option value="MINIAPP_QR">微信小程序码</option>
              <option value="SHORT_LINK">短链接</option>
            </select>
          </div>
          <div class="field">
            <label>落地场景</label>
            <select v-model="form.landingScene">
              <option value="长护险资格评估申请">长护险资格评估申请</option>
              <option value="院前陪诊预约">院前陪诊预约</option>
              <option value="居家自费护理体验">居家自费护理体验</option>
            </select>
          </div>
          <div class="field">
            <label>是否参与非基金分润</label>
            <select v-model="form.commissionEligible">
              <option :value="true">是（仅非基金毛利）</option>
              <option :value="false">否（纯公益科普码）</option>
            </select>
          </div>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="showCreate = false">取消</button>
          <button class="btn btn-primary" @click="createMaterial">生成物料</button>
        </div>
      </div>
    </div>

    <div v-if="previewPoster" class="modal-mask" @click.self="previewPoster = null">
      <div class="modal" style="text-align: center; max-width: 420px">
        <h3 class="modal-title">品牌推广物料海报预览</h3>
        <div style="padding: 20px; border-radius: 14px; background: linear-gradient(135deg, var(--primary-50), #fff); border: 1px solid var(--primary-100)">
          <div style="font-weight: 780; font-size: 17px; color: var(--primary-700)">长护云枢 · {{ previewPoster.landingScene }}</div>
          <div class="hint" style="margin-bottom: 14px">专属推荐人：{{ previewPoster.promoterName }} · 短链 /s/{{ previewPoster.shortCode }}</div>
          <div style="display: inline-block"><QrCodeSvg :value="previewPoster.shortCode" :size="160" /></div>
          <div class="hint" style="margin-top: 10px">状态：{{ previewPoster.status }} · 分润资格：{{ previewPoster.commissionEligible ? '有效' : '已剥离' }}</div>
        </div>
        <div class="row" style="justify-content: center; margin-top: 14px">
          <router-link :to="'/landing/' + previewPoster.shortCode" class="btn btn-primary" @click="previewPoster = null">模拟客户扫码进入落地页</router-link>
          <button class="btn btn-ghost" @click="previewPoster = null">关闭</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { apiRequest } from '../api/client'
import QrCodeSvg from '../components/QrCodeSvg.vue'
import { showToast } from '../stores/toast'

const materials = ref<any[]>([])
const funnel = ref<any>(null)
const showCreate = ref(false)
const previewPoster = ref<any>(null)

const form = ref({
  promoterId: 'ST001',
  promoterName: '周丽',
  promoterRole: 'CAREGIVER',
  materialType: 'H5_QR',
  landingScene: '长护险资格评估申请',
  commissionEligible: true,
})

async function loadAll() {
  try {
    materials.value = await apiRequest('/api/promo/materials')
    funnel.value = await apiRequest('/api/promo/funnel')
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function createMaterial() {
  try {
    await apiRequest('/api/promo/materials', { method: 'POST', body: JSON.stringify(form.value) })
    showToast('推广物料生成成功')
    showCreate.value = false
    await loadAll()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function freeze(id: string) {
  try {
    await apiRequest(`/api/promo/materials/${id}/freeze`, { method: 'POST' })
    showToast('已冻结物料并剥离分润资格，历史二维码仍保留正常申请入口')
    await loadAll()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

onMounted(loadAll)
</script>
