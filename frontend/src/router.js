import { createRouter, createWebHashHistory } from 'vue-router'
import Login from './views/Login.vue'
import Shell from './views/Shell.vue'
import StationHome from './views/StationHome.vue'
import Recycle from './views/Recycle.vue'
import Wash from './views/Wash.vue'
import Pack from './views/Pack.vue'
import SterRegister from './views/SterRegister.vue'
import Ster from './views/Ster.vue'
import Dist from './views/Dist.vue'
import DistApply from './views/DistApply.vue'
import DeptReplenish from './views/DeptReplenish.vue'
import DeptStock from './views/DeptStock.vue'
import DeptReturn from './views/DeptReturn.vue'
import ReturnApprove from './views/ReturnApprove.vue'
import DeptReceive from './views/DeptReceive.vue'
import DeptUseTrace from './views/DeptUseTrace.vue'
import DeptUseReg from './views/DeptUseReg.vue'
import Clinical from './views/Clinical.vue'
import DeptApplyQuery from './views/DeptApplyQuery.vue'
import DeptCountQuery from './views/DeptCountQuery.vue'
import DeptStockFlowReport from './views/DeptStockFlowReport.vue'
import DeptMonthBalanceReport from './views/DeptMonthBalanceReport.vue'
import DeptUseQtyReport from './views/DeptUseQtyReport.vue'
import DeptImplantReg from './views/DeptImplantReg.vue'
import AdverseEvent from './views/AdverseEvent.vue'
import Trace from './views/Trace.vue'
import Master from './views/Master.vue'
import Alerts from './views/Alerts.vue'
import Bypass from './views/Bypass.vue'
import Placeholder from './views/Placeholder.vue'
import PackCost from './views/PackCost.vue'
import DeptCharge from './views/DeptCharge.vue'
import Workload from './views/Workload.vue'
import CostReport from './views/CostReport.vue'
import CostLedger from './views/CostLedger.vue'

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/login', component: Login },
    {
      path: '/',
      component: Shell,
      children: [
        { path: '', redirect: '/station' },
        { path: 'station', component: StationHome },
        { path: 'recycle', component: Recycle },
        { path: 'wash', component: Wash, beforeEnter: (to) => (to.query.tab === 'machine-end' ? { path: '/wash', query: { ...to.query, tab: 'register' } } : true) },
        { path: 'pack', component: Pack },
        { path: 'pack-qc', component: Pack, meta: { packQc: true, title: '包装质控' } },
        { path: 'ster-workbench', component: SterRegister, meta: { title: '灭菌登记' } },
        { path: 'ster-review', component: SterRegister, meta: { sterReview: true, title: '监测复核' } },
        { path: 'ster-store', component: SterRegister, meta: { sterStore: true, title: '复核入库' } },
        { path: 'ster-count', component: SterRegister, meta: { sterCount: true, title: '库存盘点' } },
        { path: 'ster', redirect: '/dist-apply' },
        { path: 'dist-apply', component: DistApply, meta: { title: '发放登记' } },
        { path: 'dept-replenish', component: DeptReplenish, meta: { title: '科室补货申请' } },
        { path: 'dist', component: Dist },
        { path: 'adverse', redirect: '/adverse/register' },
        { path: 'adverse/register', component: AdverseEvent, meta: { title: '不良事件登记', adverseMode: 'register' } },
        { path: 'adverse/approve', component: AdverseEvent, meta: { title: '质控审批', adverseMode: 'approve' } },
        { path: 'adverse/ledger', component: AdverseEvent, meta: { title: '不良事件台账', adverseMode: 'ledger' } },
        { path: 'cost', redirect: '/cost/pack' },
        { path: 'cost/pack', component: PackCost, meta: { title: '包成本测算' } },
        { path: 'cost/charge', component: DeptCharge, meta: { title: '科室计费明细' } },
        { path: 'cost/workload', component: Workload, meta: { title: '工作量统计' } },
        { path: 'cost/report', component: CostReport, meta: { title: '成本核算报表' } },
        { path: 'cost/ledger', component: CostLedger, meta: { title: '核算台账' } },
        { path: 'report', component: Placeholder, meta: { title: '报表统计管理' } },
        { path: 'clinical', component: Clinical, meta: { title: '物品申请' } },
        { path: 'dept/item-apply', redirect: '/clinical' },
        { path: 'dept/apply-query', component: DeptApplyQuery, meta: { title: '领用查询' } },
        { path: 'dept/patient', redirect: '/clinical' },
        { path: 'dept/instrument-track', redirect: '/clinical' },
        { path: 'dept/receive', component: DeptReceive, meta: { title: '签收确认' } },
        { path: 'dept/stock', component: DeptStock, meta: { title: '科室二级库库存查询' } },
        { path: 'dept/return', component: DeptReturn, meta: { title: '退库申请' } },
        { path: 'dept/count', component: SterRegister, meta: { sterCount: true, deptCount: true, title: '科室盘点' } },
        { path: 'dept/count-query', component: DeptCountQuery, meta: { title: '盘点查询' } },
        { path: 'dept/use-sign', component: DeptUseReg, meta: { title: '使用登记' } },
        { path: 'dept/use-trace', component: DeptUseTrace, meta: { title: '使用追溯' } },
        { path: 'dept/use-stat-report', component: DeptStockFlowReport, meta: { title: '进销存报表' } },
        { path: 'dept/recv-report', component: DeptMonthBalanceReport, meta: { title: '月结存报表' } },
        { path: 'dept/use-qty-report', component: DeptUseQtyReport, meta: { title: '使用统计' } },
        { path: 'dept/implant-reg', component: DeptImplantReg, meta: { title: '植入物登记' } },
        { path: 'trace', component: Trace },
        { path: 'md', component: Master },
        { path: 'alerts', component: Alerts },
        { path: 'bypass', component: Bypass, meta: { title: '库存查询' } },
        { path: 'return-approve', component: ReturnApprove, meta: { title: '退库审批' } }
      ]
    }
  ]
})
/** 浏览器刷新 / 冷启动时回到首个可见页；应用内点击菜单仍可正常跳转 */
let coldStart = true
function coldStartHome() {
  try {
    const raw = localStorage.getItem('cssd_menu_auth')
    const list = raw ? JSON.parse(raw) : null
    if (Array.isArray(list) && list.length) {
      if (list.includes('station')) return '/station'
      if (list.includes('md') || list.some((k) => String(k).startsWith('md-'))) return '/md'
      if (list.includes('trace')) return '/trace'
      if (list.includes('alerts')) return '/alerts'
      if (list.includes('clinical') || list.includes('dept-item-apply') || list.includes('dept-mgmt')) return '/clinical'
      if (list.includes('adverse') || list.includes('adverse-register')) return '/adverse/register'
      if (list.includes('adverse-approve')) return '/adverse/approve'
      if (list.includes('adverse-ledger')) return '/adverse/ledger'
      if (list.includes('cost') || list.includes('cost-pack')) return '/cost/pack'
      if (list.includes('cost-charge')) return '/cost/charge'
      if (list.includes('cost-workload')) return '/cost/workload'
      if (list.includes('cost-report')) return '/cost/report'
      if (list.includes('cost-ledger')) return '/cost/ledger'
      if (list.includes('report')) return '/report'
      return '/md'
    }
  } catch { /* ignore */ }
  return '/station'
}
router.beforeEach((to) => {
  const t = localStorage.getItem('cssd_token')
  if (to.path !== '/login' && !t) return '/login'
  if (coldStart) {
    coldStart = false
    const home = coldStartHome()
    if (t && to.path !== '/login' && to.path !== home) {
      return home
    }
  }
})
export default router
