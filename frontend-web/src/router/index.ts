import { createRouter, createWebHistory } from 'vue-router'
import DashboardView from '../views/DashboardView.vue'
import PromotionView from '../views/PromotionView.vue'
import WorkOrderView from '../views/WorkOrderView.vue'
import DualLedgerView from '../views/DualLedgerView.vue'
import SelfPayPublicityView from '../views/SelfPayPublicityView.vue'
import InpatientView from '../views/InpatientView.vue'
import QualityControlView from '../views/QualityControlView.vue'
import MobileWorkspaceView from '../views/MobileWorkspaceView.vue'
import PublicLandingView from '../views/PublicLandingView.vue'
import BrandDesignView from '../views/BrandDesignView.vue'
import GenericCrudView from '../views/GenericCrudView.vue'

export const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', component: DashboardView, meta: { title: '运营驾驶舱' } },
    { path: '/brand', component: BrandDesignView, meta: { title: '品牌与设计令牌' } },
    { path: '/promo', component: PromotionView, meta: { title: '推广二维码与渠道归因' } },
    { path: '/work-orders', component: WorkOrderView, meta: { title: '智能排班与服务工单' } },
    { path: '/dual-ledger', component: DualLedgerView, meta: { title: '物理双账套与清分' } },
    { path: '/self-pay', component: SelfPayPublicityView, meta: { title: '自费分级与价目公示' } },
    { path: '/inpatient', component: InpatientView, meta: { title: '院前陪诊与院中交接' } },
    { path: '/qc', component: QualityControlView, meta: { title: '内部质控与G端输出' } },
    { path: '/mobile', component: MobileWorkspaceView, meta: { title: '长护师/家属移动端' } },
    { path: '/crud/:screen', component: GenericCrudView, meta: { title: '业务管理台' } },
    { path: '/landing/:code', component: PublicLandingView, meta: { public: true, title: '推广落地页' } },
    { path: '/public/prices/:siteCode', component: PublicLandingView, meta: { public: true, title: '自费价目公示' } },
  ],
})
