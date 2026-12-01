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

      <div class="sidebar-foot" v-if="activeAccount">
        <div class="avatar">{{ activeAccount.shortLabel }}</div>
        <div>
          <div style="font-weight: 650; color: var(--ink)">{{ activeAccount.displayName }}</div>
          <div style="font-size: 10.5px; color: var(--faint)">{{ activeAccount.role }} · {{ activeAccount.siteId }}</div>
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
            v-for="acc in sessionState.accounts"
            :key="acc.userId"
            class="app-tab"
            :class="{ active: activeAccount?.userId === acc.userId }"
            @click="switchAccount(acc)"
          >
            {{ acc.tabLabel }}
          </button>
        </nav>

        <div class="top-search">
          <svg class="icon icon-sm"><use href="#i-search" /></svg>
          <input v-model="searchQuery" type="search" placeholder="筛选当前页面" aria-label="筛选当前页面" />
        </div>
        <button class="icon-btn" style="position: relative" aria-label="实时消息中心" @click="openNotifications">
          <svg class="icon"><use href="#i-bell" /></svg>
          <span v-if="(notifSummary?.total || 0) > 0" class="badge b-red" style="position: absolute; top: -4px; right: -4px; padding: 1px 5px; font-size: 10px">
            {{ notifSummary.total }}
          </span>
        </button>
        <div v-if="activeAccount" class="avatar" :title="activeAccount.displayName">{{ activeAccount.shortLabel }}</div>
      </header>

      <main class="content" tabindex="-1">
        <slot :search-query="searchQuery" />
      </main>

      <div v-if="notifOpen" class="drawer-overlay" @click.self="notifOpen = false">
        <aside class="drawer">
          <div class="row" style="justify-content: space-between">
            <h3 class="modal-title">实时待办与合规预警中心</h3>
            <button class="icon-btn" @click="notifOpen = false"><svg class="icon"><use href="#i-close" /></svg></button>
          </div>
          <p class="hint">全部指标由后台实时汇总数据库未闭环待办（零静态占位）</p>
          <dl v-if="notifSummary">
            <div class="kv" style="cursor: pointer" @click="goNotif('/')">
              <dt>质控/行为待处置预警</dt>
              <dd><span class="badge b-amber">{{ notifSummary.openAlerts }}</span></dd>
            </div>
            <div class="kv" style="cursor: pointer" @click="goNotif('/crud/cert')">
              <dt>30日内到期/过期证照</dt>
              <dd><span class="badge b-red">{{ notifSummary.certAlerts }}</span></dd>
            </div>
            <div class="kv" style="cursor: pointer" @click="goNotif('/crud/dispute')">
              <dt>待闭环日终对账差异</dt>
              <dd><span class="badge b-amber">{{ notifSummary.openDisputes }}</span></dd>
            </div>
            <div class="kv" style="cursor: pointer" @click="goNotif('/crud/complaint')">
              <dt>48小时未结案投诉</dt>
              <dd><span class="badge b-red">{{ notifSummary.openComplaints }}</span></dd>
            </div>
            <div class="kv" style="cursor: pointer" @click="goNotif('/crud/followup')">
              <dt>待执行复评/续约跟进</dt>
              <dd><span class="badge b-blue">{{ notifSummary.openFollowUps }}</span></dd>
            </div>
            <div class="kv" style="cursor: pointer" @click="goNotif('/crud/exception')">
              <dt>待处理服务异常台账</dt>
              <dd><span class="badge b-amber">{{ notifSummary.openExceptions }}</span></dd>
            </div>
          </dl>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BrandMark from './BrandMark.vue'
import { apiRequest, loadDbAccounts, sessionState, setSession, type TenantSession } from '../api/client'
import { showToast } from '../stores/toast'

const route = useRoute()
const router = useRouter()
const searchQuery = ref('')
const notifOpen = ref(false)
const notifSummary = ref<any>(null)

const activeAccount = computed(() => sessionState.current)

async function loadNotifications() {
  try {
    notifSummary.value = await apiRequest('/api/notifications/summary')
  } catch {
    // Wait until session initialized
  }
}

async function openNotifications() {
  await loadNotifications()
  notifOpen.value = true
}

function goNotif(path: string) {
  notifOpen.value = false
  router.push(path)
}

async function switchAccount(acc: TenantSession) {
  setSession(acc)
  showToast(`已切换至「${acc.tabLabel}」数据库账号 (${acc.role} / ${acc.siteId})`)
  await loadNotifications()
  if (acc.defaultRoute && route.path !== acc.defaultRoute) {
    router.push(acc.defaultRoute)
  }
}

onMounted(async () => {
  try {
    await loadDbAccounts()
    await loadNotifications()
  } catch (e: any) {
    showToast(e.message, 'err')
  }
})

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
      { to: '/crud/channel', title: '合作渠道档案', icon: 'target' },
      { to: '/crud/lead', title: '线索池', icon: 'users' },
      { to: '/crud/assessment', title: '评估协同(隔离)', icon: 'clipboard' },
      { to: '/crud/customer', title: '客户一人一档', icon: 'users' },
      { to: '/crud/plan', title: '护理服务计划', icon: 'clipboard' },
      { to: '/crud/contract', title: '合同双轨签字', icon: 'file' },
      { to: '/crud/followup', title: '复评与续约跟进', icon: 'clock' },
    ],
  },
  {
    label: '排班、履约与质控',
    items: [
      { to: '/work-orders', title: '智能排班与工单', icon: 'calendar' },
      { to: '/crud/exception', title: '服务异常台账', icon: 'alert' },
      { to: '/qc', title: '内部质控与G端输出', icon: 'shield' },
      { to: '/crud/complaint', title: '投诉与48h闭环', icon: 'flag' },
      { to: '/crud/staff', title: '长护师与评分等级', icon: 'user' },
      { to: '/crud/scoreHistory', title: '评分变更历史', icon: 'chart' },
      { to: '/crud/levelRule', title: '定级权重规则', icon: 'star' },
      { to: '/crud/cert', title: '证照效期预警', icon: 'shield' },
      { to: '/crud/training', title: '培训考核记录', icon: 'clipboard' },
    ],
  },
  {
    label: '双账套、自费与院中',
    items: [
      { to: '/dual-ledger', title: '物理双账套与清分', icon: 'credit' },
      { to: '/self-pay', title: '自费分级与价目公示', icon: 'credit' },
      { to: '/inpatient', title: '院前陪诊与院中交接', icon: 'heart' },
      { to: '/crud/dispute', title: '日终对账差异', icon: 'alert' },
    ],
  },
  {
    label: '底座目录与信创',
    items: [
      { to: '/crud/catalog', title: '国家36项标准目录', icon: 'clipboard' },
      { to: '/crud/mapping', title: '地方目录映射', icon: 'layers' },
      { to: '/crud/policy', title: '一地一策规则', icon: 'settings' },
      { to: '/crud/tenant', title: '五级组织架构', icon: 'building' },
      { to: '/crud/role', title: '角色权限矩阵', icon: 'lock' },
      { to: '/crud/etl', title: 'ETL任务调度', icon: 'database' },
      { to: '/crud/apigw', title: '接口网关配置', icon: 'plug' },
      { to: '/crud/audit', title: '等保审计日志', icon: 'file' },
      { to: '/crud/message', title: '消息模板配置', icon: 'bell' },
      { to: '/crud/dict', title: '系统字典表', icon: 'settings' },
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
