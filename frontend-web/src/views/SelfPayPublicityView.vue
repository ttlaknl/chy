<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">非长护险自费项目分级治理与价格公示</h1>
        <p class="page-desc">总部 HQ- 全租户统一不可改价 · 分站 SITE- 本站可见受价格上下限校验 · 自动生成 H5 价目表二维码（AC-20）</p>
      </div>
      <div class="page-actions">
        <select v-model="selectedSiteCode" style="border:1px solid var(--line);border-radius:8px;padding:6px 10px;background:#fff">
          <option v-for="s in siteOrgs" :key="s.orgCode" :value="s.orgCode">{{ s.name }} ({{ s.orgCode }})</option>
        </select>
        <button class="btn btn-primary" @click="openCreate">新增自费项目</button>
        <router-link v-if="selectedSiteCode" :to="'/public/prices/' + selectedSiteCode" class="btn btn-soft">打开公开H5价目表 →</router-link>
      </div>
    </div>

    <div class="grid g-2-1">
      <section class="card card-pad">
        <div class="tbl-wrap">
          <table>
            <thead>
              <tr><th>项目编码</th><th>层级/站点</th><th>项目名称</th><th>价格</th><th>区间上下限</th><th>操作</th></tr>
            </thead>
            <tbody>
              <tr v-for="sp in items" :key="sp.id">
                <td class="mono td-strong">{{ sp.itemCode }}</td>
                <td><span class="badge" :class="sp.scope === 'HQ' ? 'b-teal' : 'b-amber'">{{ sp.scope }} · {{ sp.siteCode }}</span></td>
                <td>{{ sp.name }}</td>
                <td class="num td-strong">¥{{ sp.price }}</td>
                <td class="num hint">¥{{ sp.minPrice }} ~ ¥{{ sp.maxPrice }}</td>
                <td>
                  <button class="btn btn-ghost btn-sm" @click="tryUpdatePrice(sp)">调价+10元</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section class="card" v-if="selectedSiteCode">
        <div class="card-head"><div class="card-title"><svg class="icon"><use href="#i-print" /></svg>线下张贴价格公示二维码</div></div>
        <div class="card-body" style="text-align: center">
          <QrCodeSvg :value="'/public/prices/' + selectedSiteCode" :size="150" />
          <div class="hint" style="margin-top: 10px">站点 {{ selectedSiteCode }} 公开价目表（含总部 HQ- 与本站项目）</div>
          <router-link :to="'/public/prices/' + selectedSiteCode" class="btn btn-primary btn-sm" style="margin-top: 10px">预览线上H5价目表</router-link>
        </div>
      </section>
    </div>

    <div v-if="showCreate" class="modal-mask" @click.self="showCreate = false">
      <div class="modal">
        <h3 class="modal-title">新增自费增值服务项目</h3>
        <div class="form-grid">
          <div class="field"><label>项目名称</label><input v-model="form.name" /></div>
          <div class="field">
            <label>管理层级</label>
            <select v-model="form.scope">
              <option value="SITE">SITE（分站自建）</option>
              <option value="HQ">HQ（总部统一）</option>
            </select>
          </div>
          <div class="field">
            <label>所属站点</label>
            <select v-model="form.siteCode">
              <option v-for="s in siteOrgs" :key="s.orgCode" :value="s.orgCode">{{ s.name }} ({{ s.orgCode }})</option>
            </select>
          </div>
          <div class="field"><label>价格（元）</label><input v-model.number="form.price" type="number" /></div>
          <div class="field"><label>允许下限</label><input v-model.number="form.minPrice" type="number" /></div>
          <div class="field"><label>允许上限</label><input v-model.number="form.maxPrice" type="number" /></div>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="showCreate = false">取消</button>
          <button class="btn btn-primary" @click="createItem">保存项目</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { apiRequest } from '../api/client'
import QrCodeSvg from '../components/QrCodeSvg.vue'
import { showToast } from '../stores/toast'

const items = ref<any[]>([])
const tenants = ref<any[]>([])
const selectedSiteCode = ref('')
const showCreate = ref(false)
const form = ref({ name: '', scope: 'SITE', siteCode: '', price: 150, minPrice: 100, maxPrice: 300, category: '生活增值' })

const siteOrgs = computed(() => tenants.value.filter((t) => t.orgLevel === 'SITE'))

async function loadItems() {
  const [sp, ts] = await Promise.all([
    apiRequest<any[]>('/api/self-pay/items'),
    apiRequest<any[]>('/api/tenants'),
  ])
  items.value = sp
  tenants.value = ts
  const sites = ts.filter((t) => t.orgLevel === 'SITE')
  if (sites.length && !selectedSiteCode.value) {
    selectedSiteCode.value = sites[0].orgCode
  }
}

function openCreate() {
  form.value.siteCode = selectedSiteCode.value
  showCreate.value = true
}

async function createItem() {
  try {
    await apiRequest('/api/self-pay/items', { method: 'POST', body: JSON.stringify(form.value) })
    showToast('自费项目创建成功')
    showCreate.value = false
    await loadItems()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function tryUpdatePrice(sp: any) {
  try {
    await apiRequest(`/api/self-pay/items/${sp.id}/price`, {
      method: 'PATCH',
      body: JSON.stringify({ price: Number(sp.price) + 10 }),
    })
    showToast('价格已更新')
    await loadItems()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

onMounted(loadItems)
</script>
