<template>
  <div class="app">
    <aside class="sidebar">
      <div class="sidebar-head">
        <BrandMark :size="34" />
        <div class="brand-lock">
          <div class="brand-name">长护云枢</div>
          <div class="brand-sub">LONGCARE HUB</div>
        </div>
      </div>

      <nav class="nav" aria-label="主导航">
        <div v-for="group in navGroups" :key="group.label" class="nav-group">
          <div class="nav-label">{{ group.label }}</div>
          <router-link
            v-for="item in group.items"
            :key="item.to"
            :to="item.to"
            custom
            v-slot="{ isActive, navigate }"
          >
            <button
              class="nav-item"
              :class="{ active: isActive }"
              @click="() => { navigate(); closeMobileNav() }"
            >
              <span class="nav-ico">
                <svg class="icon" aria-hidden="true"><use :href="'#i-' + item.icon" /></svg>
              </span>
              <span>{{ item.title }}</span>
            </button>
          </router-link>
        </div>
      </nav>

      <div class="sidebar-foot">
        <div class="avatar">{{ activePersona.short }}</div>
        <div>
          <div style="font-weight: 650; color: var(--ink)">{{ activePersona.label }}</div>
          <div style="font-size: 10.5px; color: var(--faint)">{{ activePersona.role }} · {{ activePersona.siteId }}</div>
        </div>
      </div>
    </aside>

    <div class="main-wrap">
      <header class="global-bar">
        <button class="icon-btn" aria-label="展开导航菜单" @click="toggleNav">
          <svg class="icon"><use href="#i-menu" /></svg>
        </button>

        <div class="crumb">
          长护云枢
          <svg class="icon icon-sm"><use href="#i-chevron" /></svg>
          <b>{{ currentTitle }}</b>
        </div>

        <nav class="app-tabs" aria-label="角色端切换">
          <button
            v-for="p in personas"
            :key="p.id"
            class="app-tab"
            :class="{ active: activePersona.id === p.id }"
            @click="switchPersona(p)"
          >
            {{ p.tab }}
          </button>
        </nav>

        <div class="top-search">
          <svg class="icon icon-sm"><use href="#i-search" /></svg>
          <input v-model="searchQuery" type="search" placeholder="筛选当前页面" aria-label="筛选当前页面" />
        </div>
        <div class="avatar" :title="activePersona.label">{{ activePersona.short }}</div>
      </header>

      <main class="content" tabindex="-1">
        <slot :search-query="searchQuery" />
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BrandMark from './BrandMark.vue'
import { setSession, type TenantSession } from '../api/client'
import { showToast } from '../stores/toast'

const route = useRoute()
const router = useRouter()
const searchQuery = ref('')

interface Persona extends TenantSession {
  id: string
  tab: string
  short: string
  route: string
}

const personas: Persona[] = [
  { id: 'platform', tab: '机构后台', short: '总', label: '总部管理员', tenantId: 'T001', orgId: 'O001', siteId: 'ALL', userId: 'admin', role: 'HQ_ADMIN', route: '/' },
  { id: 'franchisee', tab: '加盟商/站点', short: '站', label: '晴川站长', tenantId: 'T001', orgId: 'O002', siteId: 'SITE-01', userId: 'site1_mgr', role: 'SITE_MANAGER', route: '/dual-ledger' },
  { id: 'worker', tab: '长护师', short: '护', label: '周丽(A级)', tenantId: 'T001', orgId: 'O002', siteId: 'SITE-01', userId: 'ST001', role: 'CAREGIVER', route: '/mobile' },
  { id: 'family', tab: '家属', short: '属', label: '王女士(家属)', tenantId: 'T001', orgId: 'O002', siteId: 'SITE-01', userId: 'FAM-WANG', role: 'FAMILY', route: '/mobile' },
  { id: 'qc', tab: '质控/G端输出', short: '控', label: '内部质控专员', tenantId: 'T001', orgId: 'O001', siteId: 'ALL', userId: 'qc_auditor', role: 'QC_AUDITOR', route: '/qc' },
]

const activePersona = ref<Persona>(personas[0])

function switchPersona(p: Persona) {
  activePersona.value = p
  setSession(p)
  showToast(`已切换至「${p.tab}」上下文 (${p.role} / ${p.siteId})`)
  if (route.path !== p.route) {
    router.push(p.route)
  }
}

const navGroups = [
  {
    label: '概览',
    items: [
      { to: '/', title: '运营驾驶舱', icon: 'grid' },
      { to: '/brand', title: '品牌与设计令牌', icon: 'heart' },
    ],
  },
  {
    label: '获客与临床评估',
    items: [
      { to: '/promo', title: '推广二维码与归因', icon: 'link' },
      { to: '/crud/lead', title: '线索池', icon: 'users' },
      { to: '/crud/assessment', title: '评估协同(隔离)', icon: 'clipboard' },
      { to: '/crud/customer', title: '客户一人一档', icon: 'users' },
      { to: '/crud/plan', title: '护理服务计划', icon: 'clipboard' },
      { to: '/crud/contract', title: '合同双轨签字', icon: 'file' },
    ],
  },
  {
    label: '排班、履约与质控',
    items: [
      { to: '/work-orders', title: '智能排班与工单', icon: 'calendar' },
      { to: '/qc', title: '内部质控与G端输出', icon: 'shield' },
      { to: '/crud/staff', title: '长护师与评分等级', icon: 'user' },
      { to: '/crud/cert', title: '证照效期预警', icon: 'shield' },
    ],
  },
  {
    label: '双账套、自费与院中',
    items: [
      { to: '/dual-ledger', title: '物理双账套与清分', icon: 'credit' },
      { to: '/self-pay', title: '自费分级与价目公示', icon: 'tag' in {} ? 'credit' : 'credit' },
      { to: '/inpatient', title: '院前陪诊与院中交接', icon: 'heart' },
      { to: '/crud/dispute', title: '日终对账差异', icon: 'alert' },
    ],
  },
  {
    label: '底座目录与信创',
    items: [
      { to: '/crud/catalog', title: '国家36项标准目录', icon: 'clipboard' },
      { to: '/crud/policy', title: '一地一策规则', icon: 'settings' },
      { to: '/crud/tenant', title: '五级组织架构', icon: 'building' },
      { to: '/crud/etl', title: 'ETL与接口网关', icon: 'database' },
      { to: '/crud/audit', title: '等保审计日志', icon: 'file' },
      { to: '/crud/config', title: '平台参数与信创', icon: 'settings' },
    ],
  },
  {
    label: '移动端交互工作台',
    items: [
      { to: '/mobile', title: '长护师/家属双端模拟', icon: 'camera' },
    ],
  },
]

const currentTitle = computed(() => (route.meta.title as string) || '工作台')

function toggleNav() {
  document.body.classList.toggle('nav-open')
}
function closeMobileNav() {
  document.body.classList.remove('nav-open')
}
</script>
