<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">内部质控工作台与 G 端单向数据输出（IF-08）</h1>
        <p class="page-desc">A/B/C 三类 60% 合格线与一票否决拦截 · 五层证据调阅 · IF-08 单向脱敏数据输出（不含政府侧操作界面）</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="runGovExport">触发 IF-08 单向脱敏输出</button>
        <button class="btn btn-soft" @click="evalOpen = true">录入质量评价表</button>
      </div>
    </div>

    <div class="notice notice-teal" style="margin-bottom: 14px">
      <svg class="icon"><use href="#i-shield" /></svg>
      <div><b>监管边界（CON-13 / AC-16）：</b>本工作台服务机构内部质控；<code>IF-08</code> 仅向政府平台单向输出经 ETL 字段级授权过滤和脱敏的数据包，系统不接收监管操作指令。</div>
    </div>

    <div class="grid g2">
      <section class="card">
        <div class="card-head"><div class="card-title"><svg class="icon"><use href="#i-check" /></svg>国家质量评价表（A/B/C ≥60% & 硬否决项）</div></div>
        <div class="card-body">
          <div class="tbl-wrap">
            <table>
              <thead><tr><th>工单</th><th>长护师</th><th>A / B / C 得分率</th><th>否决项</th><th>结论</th></tr></thead>
              <tbody>
                <tr v-for="e in evals" :key="e.id">
                  <td class="mono">{{ e.workOrderId }}</td>
                  <td class="mono">{{ e.staffId }}</td>
                  <td class="num">{{ e.catAScore }}% / {{ e.catBScore }}% / {{ e.catCScore }}%</td>
                  <td><span class="badge" :class="e.vetoHit === 'NONE' ? 'b-gray' : 'b-red'">{{ e.vetoHit }}</span></td>
                  <td><span class="badge" :class="e.result === 'PASSED' ? 'b-green' : 'b-red'">{{ e.result }}</span></td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </section>

      <section class="card">
        <div class="card-head"><div class="card-title"><svg class="icon"><use href="#i-plug" /></svg>IF-08 G 端单向数据输出流水</div></div>
        <div class="card-body stack">
          <div v-for="b in govBatches" :key="b.id" class="mcard">
            <div class="mcard-h">
              <b class="mono">{{ b.batchNo }}</b>
              <span class="badge b-blue">{{ b.receiver }} · {{ b.recordCount }} 条</span>
            </div>
            <div class="mcard-b">
              <div class="hint" style="margin: 0">授权字段：{{ b.authorizedFieldsJson }}</div>
              <pre class="mono" style="font-size: 11px; background: var(--surface-2); padding: 8px; border-radius: 8px; overflow: auto; margin-top: 6px">{{ b.payloadSnapshotJson }}</pre>
            </div>
          </div>
        </div>
      </section>
    </div>

    <div v-if="evalOpen" class="modal-mask" @click.self="evalOpen = false">
      <div class="modal">
        <h3 class="modal-title">质量评价表评估（AC-08）</h3>
        <div class="form-grid">
          <div class="field"><label>工单ID</label><input v-model="evalForm.workOrderId" /></div>
          <div class="field"><label>长护师ID</label><input v-model="evalForm.staffId" /></div>
          <div class="field"><label>A类得分率(%)</label><input v-model.number="evalForm.catAScore" type="number" /></div>
          <div class="field"><label>B类得分率(%)</label><input v-model.number="evalForm.catBScore" type="number" /></div>
          <div class="field"><label>C类得分率(%)</label><input v-model.number="evalForm.catCScore" type="number" /></div>
          <div class="field">
            <label>硬否决项</label>
            <select v-model="evalForm.vetoHit">
              <option value="NONE">无否决项</option>
              <option value="ABUSE_ELDERLY">打骂虐待参保人</option>
              <option value="UNCERTIFIED_MEDICAL_CARE">非持证人员提供医疗护理</option>
            </select>
          </div>
        </div>
        <div class="row" style="justify-content: flex-end; margin-top: 16px">
          <button class="btn btn-ghost" @click="evalOpen = false">取消</button>
          <button class="btn btn-primary" @click="submitEval">提交评价</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { apiRequest } from '../api/client'
import { showToast } from '../stores/toast'

const evals = ref<any[]>([])
const govBatches = ref<any[]>([])
const evalOpen = ref(false)
const evalForm = ref({ workOrderId: 'W001', staffId: 'ST001', catAScore: 92, catBScore: 88, catCScore: 90, vetoHit: 'NONE' })

async function loadAll() {
  evals.value = await apiRequest('/api/qc/evaluations')
  govBatches.value = await apiRequest('/api/gov-export/batches')
}

async function submitEval() {
  const res: any = await apiRequest('/api/qc/evaluations', { method: 'POST', body: JSON.stringify(evalForm.value) })
  showToast(`评价结果：${res.result}（并已同步更新长护师综合评分与等级）`)
  evalOpen.value = false
  await loadAll()
}

async function runGovExport() {
  await apiRequest('/api/gov-export/batches', {
    method: 'POST',
    body: JSON.stringify({
      receiver: '湖北省医保监管平台(单向ETL)',
      authorizedFields: ['orderNo', 'fundingType', 'status', 'durationMinutes', 'maskedCustomer', 'sm3Digest'],
    }),
  })
  showToast('已按 ETL 授权过滤并单向输出至 IF-08')
  await loadAll()
}

onMounted(loadAll)
</script>
