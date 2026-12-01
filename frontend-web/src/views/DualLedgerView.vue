<template>
  <div>
    <div class="stage-heading">
      <div>
        <h1 class="page-title">物理双账套结算、合规分润与 3.8 过渡期清分台账</h1>
        <p class="page-desc">medicare_settlement 严禁写入自费项目 · 严禁以医保基金为基数分润 · 银行回单与财务双人复核（AC-09 / AC-10 / AC-24）</p>
      </div>
      <div class="page-actions">
        <button class="btn btn-primary" @click="testMedicareSubmit('W001')">医保申报(W001)</button>
        <button class="btn btn-danger" @click="testMedicareSubmit('W003')">测试越权混账(W003自费进医保)</button>
      </div>
    </div>

    <div class="grid g2">
      <section class="card">
        <div class="card-head">
          <div class="card-title"><svg class="icon"><use href="#i-shield" /></svg>医保基金主账（medicare_settlement）</div>
          <span class="badge b-blue">物理独立表</span>
        </div>
        <div class="card-body">
          <div class="tbl-wrap">
            <table>
              <thead><tr><th>批次号</th><th>所属期</th><th>金额</th><th>规则版本</th><th>状态</th></tr></thead>
              <tbody>
                <tr v-for="m in medicare" :key="m.id">
                  <td class="mono td-strong">{{ m.batchNo }}</td>
                  <td>{{ m.billingMonth }}</td>
                  <td class="num">¥{{ Number(m.totalAmount).toLocaleString() }}</td>
                  <td class="mono">{{ m.policyVersion }}</td>
                  <td><span class="badge b-green">{{ m.status }}</span></td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </section>

      <section class="card">
        <div class="card-head">
          <div class="card-title"><svg class="icon"><use href="#i-credit" /></svg>商业自费与陪护账（commercial_settlement）</div>
          <span class="badge b-amber">物理独立表</span>
        </div>
        <div class="card-body">
          <div class="tbl-wrap">
            <table>
              <thead><tr><th>批次号</th><th>所属期</th><th>总金额</th><th>可分配毛利</th><th>状态</th></tr></thead>
              <tbody>
                <tr v-for="c in commercial" :key="c.id">
                  <td class="mono td-strong">{{ c.batchNo }}</td>
                  <td>{{ c.billingMonth }}</td>
                  <td class="num">¥{{ Number(c.totalAmount).toLocaleString() }}</td>
                  <td class="num">¥{{ Number(c.distributableMargin).toLocaleString() }}</td>
                  <td><span class="badge b-green">{{ c.status }}</span></td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </section>
    </div>

    <section class="card" style="margin-top: 14px">
      <div class="card-head">
        <div class="card-title"><svg class="icon"><use href="#i-file" /></svg>3.8 清分指令与过渡期线下打款台账（SaaS 不碰资金池 · 预留 IF-12/IF-13）</div>
        <button class="btn btn-soft btn-sm" @click="addClearing">生成清分指令</button>
      </div>
      <div class="card-body">
        <div class="tbl-wrap">
          <table>
            <thead>
              <tr><th>指令号</th><th>收款方</th><th>金额</th><th>通道类型</th><th>银行回单号</th><th>经办 / 复核人</th><th>状态</th><th>操作</th></tr>
            </thead>
            <tbody>
              <tr v-for="cl in clearings" :key="cl.id">
                <td class="mono td-strong">{{ cl.instructionNo }}</td>
                <td>{{ cl.payeeName }}</td>
                <td class="num">¥{{ Number(cl.amount).toLocaleString() }}</td>
                <td><span class="badge b-gray">{{ cl.channelType }}</span></td>
                <td class="mono">{{ cl.bankReceiptNo || '待补录' }}</td>
                <td class="mono">{{ cl.operatorId || '—' }} / {{ cl.reviewerId || '—' }}</td>
                <td><span class="badge" :class="cl.status === 'FINANCE_CONFIRMED' || cl.status === 'RECONCILED' ? 'b-green' : 'b-amber'">{{ cl.status }}</span></td>
                <td>
                  <div class="row-actions">
                    <button v-if="cl.status === 'GENERATED'" class="btn btn-soft btn-sm" @click="recordPay(cl.id)">补录银行回单</button>
                    <button v-if="cl.status === 'OFFLINE_EXECUTED'" class="btn btn-primary btn-sm" @click="dualReview(cl.id, 'finance_reviewer2')">双人复核</button>
                    <button v-if="cl.status === 'OFFLINE_EXECUTED'" class="btn btn-danger btn-sm" @click="dualReview(cl.id, cl.operatorId)">测试同人拦截</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </section>

    <section class="card" style="margin-top: 14px">
      <div class="card-head">
        <div class="card-title"><svg class="icon"><use href="#i-link" /></svg>非基金分润规则（AC-10 硬拦截基金基数）</div>
        <button class="btn btn-danger btn-sm" @click="testForbiddenCommission">测试创建基金基数分润(拦截)</button>
      </div>
      <div class="card-body">
        <div class="row" v-for="r in rules" :key="r.id" style="justify-content: space-between; padding: 6px 0; border-bottom: 1px solid var(--line-2)">
          <span><b>{{ r.name }}</b> · 基数：<code>{{ r.baseType }}</code></span>
          <span class="badge b-teal">{{ (Number(r.rate) * 100).toFixed(0) }}%</span>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { apiRequest } from '../api/client'
import { showToast } from '../stores/toast'

const medicare = ref<any[]>([])
const commercial = ref<any[]>([])
const clearings = ref<any[]>([])
const rules = ref<any[]>([])

async function loadAll() {
  medicare.value = await apiRequest('/api/settlements/medicare')
  commercial.value = await apiRequest('/api/settlements/commercial')
  clearings.value = await apiRequest('/api/clearing/instructions')
  rules.value = await apiRequest('/api/commissions/rules')
}

async function testMedicareSubmit(woId: string) {
  try {
    await apiRequest('/api/settlements/medicare', {
      method: 'POST',
      body: JSON.stringify({ billingMonth: '2026-12', workOrderIds: [woId], policyVersion: 'v2026.12' }),
    })
    showToast(`工单 ${woId} 已写入医保基金结算主账`)
    await loadAll()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function addClearing() {
  await apiRequest('/api/clearing/instructions', {
    method: 'POST',
    body: JSON.stringify({ payeeName: '五里站点', amount: 3600 }),
  })
  showToast('已生成清分指令（不沉淀资金池）')
  await loadAll()
}

async function recordPay(id: string) {
  await apiRequest(`/api/clearing/instructions/${id}/offline-pay`, {
    method: 'POST',
    body: JSON.stringify({ bankReceiptNo: 'ICBC-' + (Date.now() % 100000), operatorId: 'finance_op1' }),
  })
  showToast('已录入线下银行回单')
  await loadAll()
}

async function dualReview(id: string, reviewerId: string) {
  try {
    await apiRequest(`/api/clearing/instructions/${id}/finance-confirm`, {
      method: 'POST',
      body: JSON.stringify({ reviewerId }),
    })
    showToast('财务双人复核确认成功')
    await loadAll()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

async function testForbiddenCommission() {
  try {
    await apiRequest('/api/commissions/rules', {
      method: 'POST',
      body: JSON.stringify({ name: '违规基金返佣', baseType: 'MEDICARE_FUND', rate: 0.1 }),
    })
  } catch (e: any) {
    showToast(e.message, 'err')
  }
}

onMounted(loadAll)
</script>
