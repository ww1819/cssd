<template>
  <div class="page report-hub">
    <header class="report-hub__head">
      <h2>报表统计管理</h2>
      <p>从这里进入已有报表。原菜单和查询口径保持不变。</p>
    </header>

    <el-empty v-if="!visibleGroups.length" description="当前账号没有可进入的报表" />

    <section v-for="group in visibleGroups" :key="group.title" class="report-hub__group">
      <h3>{{ group.title }}</h3>
      <div class="report-hub__grid">
        <button
          v-for="item in group.items"
          :key="item.path"
          type="button"
          class="report-hub__card"
          @click="openReport(item.path)"
        >
          <strong>{{ item.label }}</strong>
          <span>{{ item.desc }}</span>
        </button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'

const router = useRouter()

const groups = [
  {
    title: '科室报表',
    items: [
      { label: '领用查询', path: '/dept/apply-query', authId: 'dept-apply-query', desc: '按科室、单号、包名称查询申领与发放' },
      { label: '进销存报表', path: '/dept/use-stat-report', authId: 'dept-use-stat-report', desc: '科室二级库进销存汇总' },
      { label: '月结存报表', path: '/dept/recv-report', authId: 'dept-recv-report', desc: '科室月结存查询' },
      { label: '使用统计', path: '/dept/use-qty-report', authId: 'dept-use-qty-report', desc: '科室使用数量统计' },
      { label: '植入物登记', path: '/dept/implant-reg', authId: 'dept-implant-reg', desc: '植入物使用登记查询' },
      { label: '盘点查询', path: '/dept/count-query', authId: 'dept-count-query', desc: '科室盘点明细与差异' }
    ]
  },
  {
    title: '成本报表',
    items: [
      { label: '工作量统计', path: '/cost/workload', authId: 'cost-workload', desc: '回收、清洗、包装、灭菌工作量' },
      { label: '成本核算报表', path: '/cost/report', authId: 'cost-report', desc: '科室成本汇总、构成与差异' },
      { label: '核算台账', path: '/cost/ledger', authId: 'cost-ledger', desc: '已核算单据台账，支持导出打印' }
    ]
  }
]

function readMenuAuthSet() {
  try {
    const raw = localStorage.getItem('cssd_menu_auth')
    if (!raw) return null
    const list = JSON.parse(raw)
    if (!Array.isArray(list)) return null
    const set = new Set(list)
    if (set.has('cost') || set.has('cost-pack') || set.has('cost-charge')) {
      set.add('cost-pack')
      set.add('cost-charge')
      set.add('cost-workload')
      set.add('cost-report')
      set.add('cost-ledger')
    }
    const hasDeptMenu = set.has('dept-mgmt') || set.has('dept-recv') || set.has('clinical')
      || set.has('dept-apply-query')
      || set.has('dept-item-apply')
    if (hasDeptMenu) {
      set.add('dept-apply-query')
      set.add('dept-count-query')
      set.add('dept-use-stat-report')
      set.add('dept-recv-report')
      set.add('dept-use-qty-report')
      set.add('dept-implant-reg')
    }
    return set
  } catch {
    return null
  }
}

const visibleGroups = computed(() => {
  const set = readMenuAuthSet()
  return groups
    .map((group) => ({
      ...group,
      items: set ? group.items.filter((item) => set.has(item.authId)) : group.items
    }))
    .filter((group) => group.items.length)
})

function openReport(path) {
  router.push(path)
}
</script>

<style scoped>
.report-hub {
  height: 100%;
  box-sizing: border-box;
  overflow: auto;
  background: #fff;
}
.report-hub__head h2 {
  margin: 0 0 6px;
  font-size: 18px;
  color: #1e333a;
}
.report-hub__head p {
  margin: 0 0 16px;
  color: #5a7380;
  font-size: 13px;
}
.report-hub__group {
  margin-bottom: 20px;
}
.report-hub__group h3 {
  margin: 0 0 10px;
  font-size: 14px;
  color: #0f7a82;
}
.report-hub__grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 12px;
}
.report-hub__card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 6px;
  min-height: 88px;
  padding: 14px 16px;
  border: 1px solid #d8eef0;
  border-radius: 8px;
  background: #f7fbfb;
  color: inherit;
  text-align: left;
  cursor: pointer;
}
.report-hub__card:hover {
  border-color: #0f7a82;
  background: #e8f1f4;
}
.report-hub__card strong {
  font-size: 15px;
  color: #1e333a;
}
.report-hub__card span {
  font-size: 12px;
  color: #5a7380;
  line-height: 1.4;
}
</style>
