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
<<<<<<< HEAD
=======
import ReportHub from './views/ReportHub.vue'
>>>>>>> affa53542c9f0a3ddad9e3420ca0a89106c482e1
import PackCost from './views/PackCost.vue'
import DeptCharge from './views/DeptCharge.vue'
import Workload from './views/Workload.vue'
import CostReport from './views/CostReport.vue'
import CostLedger from './views/CostLedger.vue'
import QualityMonitorReport from './views/QualityMonitorReport.vue'
import AdverseSummaryReport from './views/AdverseSummaryReport.vue'
import ImplantTraceReport from './views/ImplantTraceReport.vue'
import SterileSampleReport from './views/SterileSampleReport.vue'
import StaffWorkloadReport from './views/StaffWorkloadReport.vue'
import DeptConsumeReport from './views/DeptConsumeReport.vue'
import SterLoadReport from './views/SterLoadReport.vue'
import DeptChargeSummaryReport from './views/DeptChargeSummaryReport.vue'
import CostComposeReport from './views/CostComposeReport.vue'
import CostDiffReport from './views/CostDiffReport.vue'
import ReuseFlowReport from './views/ReuseFlowReport.vue'
import SterileStockWarnReport from './views/SterileStockWarnReport.vue'
import ExternalSummaryReport from './views/ExternalSummaryReport.vue'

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
<<<<<<< HEAD
        { path: 'report', redirect: '/report/quality-monitor' },
        { path: 'report/quality-monitor', component: QualityMonitorReport, meta: { title: '质量监测汇总报表' } },
        { path: 'report/adverse-summary', component: AdverseSummaryReport, meta: { title: '不良事件汇总报表' } },
        { path: 'report/implant-trace', component: ImplantTraceReport, meta: { title: '植入物汇总追溯报表' } },
        { path: 'report/sterile-sample', component: SterileSampleReport, meta: { title: '无菌物品质量抽查汇总表' } },
        { path: 'report/staff-workload', component: StaffWorkloadReport, meta: { title: '人员工作量汇总报表' } },
        { path: 'report/dept-consume', component: DeptConsumeReport, meta: { title: '科室领用消耗汇总报表' } },
        { path: 'report/ster-load', component: SterLoadReport, meta: { title: '灭菌负荷汇总报表' } },
        { path: 'report/dept-charge-summary', component: DeptChargeSummaryReport, meta: { title: '科室计费汇总报表' } },
        { path: 'report/cost-compose', component: CostComposeReport, meta: { title: '成本构成汇总分析报表' } },
        { path: 'report/cost-diff', component: CostDiffReport, meta: { title: '成本差异分析报表' } },
        { path: 'report/reuse-flow', component: ReuseFlowReport, meta: { title: '全院复用器械流转汇总报表' } },
        { path: 'report/sterile-stock-warn', component: SterileStockWarnReport, meta: { title: '无菌库存预警汇总报表' } },
        { path: 'report/external-summary', component: ExternalSummaryReport, meta: { title: '外来器械汇总报表' } },
=======
        { path: 'report', component: ReportHub, meta: { title: '报表统计管理' } },
>>>>>>> affa53542c9f0a3ddad9e3420ca0a89106c482e1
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
/** 浏览器刷新 / 冷启动时回到首页；应用内点击菜单仍可正常跳转 */
let coldStart = true
function coldStartHome() {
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
