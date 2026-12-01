<template>
  <div v-if="def">
    <div class="stage-heading">
      <div>
        <h1 class="page-title">{{ def.title }}</h1>
        <p class="page-desc">{{ def.group }} · {{ def.desc }}</p>
      </div>
      <div class="page-actions">
        <button v-if="def.fields.length" class="btn btn-primary" @click="openCreate">
          <svg class="icon"><use href="#i-plus" /></svg><span>新增</span>
        </button>
        <button class="btn btn-ghost" @click="loadRows">
          <svg class="icon"><use href="#i-refresh" /></svg><span>刷新</span>
        </button>
      </div>
    </div>

    <section class="card card-pad">
      <div class="filters">
        <input v-model="localSearch" :placeholder="'搜索 ' + def.title" />
        <span class="hint" style="margin: 0">共 {{ filteredRows.length }} 条实时记录</span>
      </div>

      <div class="tbl-wrap">
        <table>
          <thead>
            <tr>
              <th v-for="col in def.columns" :key="col.key">{{ col.title }}</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in filteredRows" :key="row.id || row.code">
              <td v-for="col in def.columns" :key="col.key" :class="{ mono: col.mono }">
                {{ formatVal(row[col.key]) }}
              </td>
              <td>
                <div class="row-actions">
                  <button class="btn btn-ghost btn-sm" @click="drawerRow = row">详情</button>
                  <button v-if="def.id === 'assessment' && row.status !== 'DELIVERED'" class="btn btn-primary btn-sm" @click="extraAction(`/api/assessments/${row.id}/deliver`, '评估结论已正式送达')">送达结论</button>
                  <button v-if="def.id === 'plan' && row.signStatus !== 'THREE_PARTY_SIGNED'" class="btn btn-primary btn-sm" @click="extraAction(`/api/plans/${row.id}/sign-three-party`, '三方签字已完成')">三方签字</button>
                  <button v-if="def.id === 'customer' && row.status === 'ACTIVE'" class="btn btn-danger btn-sm" @click="extraAction(`/api/customers/${row.id}/hospitalization`, '已触发住院熔断暂停')">住院熔断</button>
                  <button v-if="def.id === 'customer' && row.status === 'HOSPITALIZED_PAUSED'" class="btn btn-soft btn-sm" @click="extraAction(`/api/customers/${row.id}/discharge`, '已出院恢复待遇')">出院恢复</button>
                  <button v-if="def.id === 'staff'" class="btn btn-soft btn-sm" @click="extraAction(`/api/staff/${row.id}/recalc`, '已完成6维评分重算')">重算评分</button>
                  <button v-if="def.id === 'etl'" class="btn btn-primary btn-sm" @click="extraAction(`/api/etl/jobs/${row.id}/run`, 'ETL任务执行成功')">立即执行</button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <div v-if="showCreate" class="modal-mask" @click.self="showCreate = false">
      <div class="modal">
        <h3 class="modal-title">新增 {{ def.title }}</h3>
        <div class="form-grid">
          <div v-for="fld in def.fields" :key="fld.key" class="field" :class="{ full: fld.type === 'textarea' }">
            <label>{{ fld.label }}</label>
            <select v-if="fld.type === 'select'" v-model="formData[fld.key]">
              <option v-for="opt in fld.options" :key="opt" :value="opt">{{ opt === '' ? '（无）' : opt }}</option>
            </select>
            <textarea v-else-if="fld.type === 'textarea'" v-model="formData[fld.key]"></textarea>
            <input v-else v-model="formData[fld.key]" :type="fld.type || 'text'" />
          </div>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="showCreate = false">取消</button>
          <button class="btn btn-primary" @click="submitCreate">保存</button>
        </div>
      </div>
    </div>

    <div v-if="drawerRow" class="drawer-overlay" @click.self="drawerRow = null">
      <aside class="drawer">
        <div class="row" style="justify-content: space-between">
          <h3 class="modal-title">{{ def.title }} 详情</h3>
          <button class="icon-btn" @click="drawerRow = null"><svg class="icon"><use href="#i-close" /></svg></button>
        </div>
        <dl>
          <div v-for="(val, key) in drawerRow" :key="String(key)" class="kv">
            <dt>{{ key }}</dt>
            <dd>{{ formatVal(val) }}</dd>
          </div>
        </dl>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { apiRequest } from '../api/client'
import { crudScreens } from '../data/crudScreens'
import { showToast } from '../stores/toast'

const props = defineProps<{ searchQuery?: string }>()
const route = useRoute()
const rows = ref<any[]>([])
const localSearch = ref('')
const showCreate = ref(false)
const drawerRow = ref<any>(null)
const formData = reactive<Record<string, any>>({})

const def = computed(() => crudScreens[route.params.screen as string])

const filteredRows = computed(() => {
  const q = (localSearch.value || props.searchQuery || '').trim().toLowerCase()
  if (!q) return rows.value
  return rows.value.filter((r) => JSON.stringify(r).toLowerCase().includes(q))
})

function formatVal(v: any) {
  if (v === null || v === undefined || v === '') return '—'
  if (typeof v === 'boolean') return v ? '是' : '否'
  return String(v)
}

async function loadRows() {
  if (!def.value) return
  try {
    rows.value = await apiRequest(def.value.endpoint)
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

function openCreate() {
  if (!def.value) return
  Object.keys(formData).forEach((k) => delete formData[k])
  for (const f of def.value.fields) {
    formData[f.key] = f.defaultValue ?? ''
  }
  showCreate.value = true
}

async function submitCreate() {
  if (!def.value) return
  try {
    await apiRequest(def.value.createEndpoint || def.value.endpoint, {
      method: 'POST',
      body: JSON.stringify(formData),
    })
    showToast(`${def.value.title} 创建成功`)
    showCreate.value = false
    await loadRows()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function extraAction(url: string, msg: string) {
  try {
    await apiRequest(url, { method: 'POST', body: '{}' })
    showToast(msg)
    await loadRows()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

watch(() => route.params.screen, loadRows, { immediate: true })
</script>
