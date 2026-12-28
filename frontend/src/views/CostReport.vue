<template>
  <div class="page rpt-page">
    <div class="rpt-tabs">
      <button
        v-for="tab in tabs"
        :key="tab.id"
        type="button"
        class="rpt-tab"
        :class="{ active: activeTab === tab.id }"
        @click="activeTab = tab.id"
      >{{ tab.label }}</button>
    </div>

    <div class="rpt-toolbar">
      <div class="rpt-fields">
        <span>统计周期:</span>
        <el-date-picker v-model="query.dateFrom" type="date" value-format="YYYY-MM-DD" class="rpt-date" />
        <span>至</span>
        <el-date-picker v-model="query.dateTo" type="date" value-format="YYYY-MM-DD" class="rpt-date" />
        <span>科室:</span>
        <el-select v-model="query.deptId" clearable filterable placeholder="全部" class="rpt-ctl">
          <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
        </el-select>
        <span>器械包类型:</span>
        <el-select v-model="query.packType" class="rpt-ctl">
          <el-option label="全部" value="all" />
          <el-option label="常规器械包" value="normal" />
          <el-option label="外来器械" value="external" />
        </el-select>
      </div>
      <div class="rpt-actions">
        <el-button type="primary" :loading="loading" @click="loadReport">查询</el-button>
        <el-button @click="exportPdf">导出PDF</el-button>
        <el-button type="primary" plain @click="exportExcel">导出Excel</el-button>
      </div>
    </div>

    <div class="rpt-cards">
      <div v-for="card in cards" :key="card.label" class="rpt-card">
        <i class="rpt-ico">{{ card.icon }}</i>
        <div>
          <span>{{ card.label }}</span>
          <b>{{ card.value }}</b>
        </div>
      </div>
    </div>

    <div v-if="activeTab === 'dept' || activeTab === 'compose'" class="rpt-charts">
      <section class="rpt-panel">
        <div class="rpt-hd">成本构成占比</div>
        <div class="rpt-pie-wrap">
          <div class="rpt-pie" :style="{ background: pieBg }"></div>
          <ul class="rpt-legend">
            <li v-for="item in compose" :key="item.name">
              <i :style="{ background: pieColor(item.name) }"></i>
              <span>{{ item.name }}</span>
              <em>{{ item.ratio }}%</em>
            </li>
          </ul>
        </div>
      </section>
      <section class="rpt-panel">
        <div class="rpt-hd">{{ activeTab === 'compose' ? '器械包成本对比' : '各科室成本对比' }}</div>
        <div class="rpt-bars">
          <div v-if="!chartBars.length" class="rpt-empty">本期暂无成本数据</div>
          <div v-for="bar in chartBars" :key="bar.name" class="rpt-bar-col">
            <em>{{ moneyShort(bar.amount) }}</em>
            <div class="rpt-bar" :style="{ height: barHeight(bar.amount) }"></div>
            <span :title="bar.name">{{ bar.name }}</span>
          </div>
        </div>
      </section>
    </div>

    <section v-if="activeTab === 'diff'" class="rpt-panel rpt-panel--solo">
      <div class="rpt-hd">标准成本与实际成本对比</div>
      <div class="rpt-diff-cards">
        <div><span>标准成本</span><b>{{ money(diffSummary.standardCost) }}</b></div>
        <div><span>实际成本</span><b>{{ money(diffSummary.actualCost) }}</b></div>
        <div><span>差异金额</span><b>{{ signedMoney(diffSummary.diffAmount) }}</b></div>
        <div><span>差异率</span><b>{{ num(diffSummary.diffRate) }}%</b></div>
      </div>
    </section>

    <section class="rpt-table-box">
      <el-table :data="tableRows" border size="small" :empty-text="emptyText">
        <el-table-column
          v-for="col in tableCols"
          :key="col.prop"
          :prop="col.prop"
          :label="col.label"
          :min-width="col.minWidth || 100"
          :align="col.align || 'left'"
          show-overflow-tooltip
        >
          <template #default="{ row }">{{ formatCell(row, col) }}</template>
        </el-table-column>
      </el-table>
    </section>

    <div class="rpt-note">本报表按核算单快照汇总，调价不影响历史周期数据。成本取使用登记与退库冲减对应的耗材、人工、设备分摊和器械折旧。</div>
  </div>
</template>

<script setup>
import { computed, onActivated, onMounted, reactive, ref } from 'vue'
import * as XLSX from 'xlsx'
import http from '../api'
import { ElMessage } from 'element-plus'
import { orgOptions, selectedOrgId, effectiveOrgId } from '../orgContext'

const tabs = [
  { id: 'dept', label: '科室成本汇总' },
  { id: 'compose', label: '成本构成分析' },
  { id: 'diff', label: '成本差异分析' },
  { id: 'external', label: '外来器械专项' },
  { id: 'urgent', label: '加急业务统计' }
]
const pieColors = {
  耗材: '#22c55e',
  人工: '#f59e0b',
  设备能耗: '#84cc16',
  器械折旧: '#3b82f6'
}
const loading = ref(false)
const activeTab = ref('dept')
const depts = ref([])
const compose = ref([])
const deptRows = ref([])
const deptBars = ref([])
const templateRows = ref([])
const diffRows = ref([])
const externalRows = ref([])
const urgentRows = ref([])
const summary = reactive({
  totalCost: 0,
  materialCost: 0,
  laborCost: 0,
  equipCost: 0,
  instrumentCost: 0,
  packQty: 0,
  urgentQty: 0,
  urgentAmount: 0,
  externalQty: 0,
  externalCost: 0,
  actualCost: 0
})
const diffSummary = reactive({
  standardCost: 0,
  actualCost: 0,
  diffAmount: 0,
  diffRate: 0
})
const query = reactive({
  dateFrom: '',
  dateTo: '',
  deptId: '',
  packType: 'all'
})

const cards = computed(() => {
  if (activeTab.value === 'diff') {
    return [
      { icon: '标', label: '标准成本', value: money(diffSummary.standardCost) },
      { icon: '实', label: '实际成本', value: money(diffSummary.actualCost) },
      { icon: '差', label: '差异金额', value: signedMoney(diffSummary.diffAmount) },
      { icon: '率', label: '差异率', value: `${num(diffSummary.diffRate)}%` }
    ]
  }
  if (activeTab.value === 'external') {
    return [
      { icon: '外', label: '外来包数量', value: `${qtyText(summary.externalQty)}包` },
      { icon: '成', label: '外来器械成本', value: money(summary.externalCost) },
      { icon: '科', label: '涉及科室', value: `${externalRows.value.length}个` },
      { icon: '占', label: '成本占比', value: `${ratio(summary.externalCost, summary.totalCost)}%` }
    ]
  }
  if (activeTab.value === 'urgent') {
    return [
      { icon: '急', label: '加急包数量', value: `${qtyText(summary.urgentQty)}包` },
      { icon: '附', label: '加急附加金额', value: money(summary.urgentAmount) },
      { icon: '成', label: '加急业务成本', value: money(urgentCost.value) },
      { icon: '占', label: '包数占比', value: `${ratio(summary.urgentQty, summary.packQty)}%` }
    ]
  }
  return [
    { icon: '总', label: '周期总成本', value: money(summary.totalCost) },
    { icon: '耗', label: '耗材总成本', value: money(summary.materialCost) },
    { icon: '人', label: '人工总成本', value: money(summary.laborCost) },
    { icon: '设', label: '设备能耗折旧', value: money(summary.equipCost) }
  ]
})
const urgentCost = computed(() => urgentRows.value.reduce((s, r) => s + Number(r.totalCost || 0), 0))
const chartBars = computed(() => {
  if (activeTab.value === 'compose') {
    return templateRows.value.slice(0, 8).map((r) => ({ name: r.templateName || r.name, amount: r.totalCost }))
  }
  return deptBars.value
})
const barMax = computed(() => Math.max(1, ...chartBars.value.map((x) => Math.abs(Number(x.amount || 0)))))
const pieBg = computed(() => {
  const total = compose.value.reduce((s, x) => s + Math.abs(Number(x.amount || 0)), 0)
  if (!total) return '#e5e7eb'
  let acc = 0
  const parts = compose.value.map((item) => {
    const start = acc
    acc += (Math.abs(Number(item.amount || 0)) / total) * 100
    return `${pieColor(item.name)} ${start}% ${acc}%`
  })
  return `conic-gradient(${parts.join(',')})`
})
const tableRows = computed(() => {
  if (activeTab.value === 'compose') return compose.value
  if (activeTab.value === 'diff') return diffRows.value
  if (activeTab.value === 'external') return externalRows.value
  if (activeTab.value === 'urgent') return urgentRows.value
  return deptRows.value
})
const tableCols = computed(() => {
  if (activeTab.value === 'compose') {
    return [
      { prop: 'name', label: '成本项', minWidth: 120 },
      { prop: 'amount', label: '金额', money: true, align: 'right' },
      { prop: 'ratio', label: '占比', pct: true, align: 'right' },
      { prop: 'basis', label: '计算口径', minWidth: 240 }
    ]
  }
  if (activeTab.value === 'diff') {
    return [
      { prop: 'templateName', label: '器械包名称', minWidth: 160 },
      { prop: 'packQty', label: '数量', align: 'center' },
      { prop: 'standardCost', label: '标准成本', money: true, align: 'right' },
      { prop: 'actualCost', label: '实际成本', money: true, align: 'right' },
      { prop: 'diffAmount', label: '差异金额', money: true, signed: true, align: 'right' },
      { prop: 'diffRate', label: '差异率', pct: true, align: 'right' }
    ]
  }
  if (activeTab.value === 'urgent') {
    return [
      { prop: 'deptName', label: '科室', minWidth: 120 },
      { prop: 'packQty', label: '加急包数', align: 'center' },
      { prop: 'materialCost', label: '耗材成本', money: true, align: 'right' },
      { prop: 'laborCost', label: '人工成本', money: true, align: 'right' },
      { prop: 'equipCost', label: '设备分摊', money: true, align: 'right' },
      { prop: 'instrumentCost', label: '器械折旧', money: true, align: 'right' },
      { prop: 'totalCost', label: '合计成本', money: true, align: 'right' },
      { prop: 'urgentAmount', label: '加急附加', money: true, align: 'right' }
    ]
  }
  return [
    { prop: 'deptName', label: activeTab.value === 'external' ? '科室' : '科室', minWidth: 120 },
    { prop: 'materialCost', label: '耗材成本', money: true, align: 'right' },
    { prop: 'laborCost', label: '人工成本', money: true, align: 'right' },
    { prop: 'equipCost', label: '设备分摊', money: true, align: 'right' },
    { prop: 'instrumentCost', label: '器械折旧', money: true, align: 'right' },
    { prop: 'totalCost', label: '合计成本', money: true, align: 'right' },
    { prop: 'ratio', label: '占比', pct: true, align: 'right' }
  ]
})
const emptyText = computed(() => {
  if (activeTab.value === 'external') return '本期无外来器械核算记录'
  if (activeTab.value === 'urgent') return '本期无加急业务核算记录'
  return '本期无成本核算数据'
})

function monthRange() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  const from = `${d.getFullYear()}-${p(d.getMonth() + 1)}-01`
  const last = new Date(d.getFullYear(), d.getMonth() + 1, 0).getDate()
  return { from, to: `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(last)}` }
}
function money(v) {
  return `${Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}元`
}
function moneyShort(v) {
  return `${Number(v || 0).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}元`
}
function signedMoney(v) {
  const n = Number(v || 0)
  return `${n > 0 ? '+' : ''}${n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}元`
}
function num(v) {
  return Number(v || 0).toFixed(1)
}
function qtyText(v) {
  return Number(v || 0).toLocaleString('zh-CN')
}
function ratio(part, total) {
  const t = Number(total || 0)
  if (!t) return '0.0'
  return ((Number(part || 0) * 100) / t).toFixed(1)
}
function pieColor(name) {
  return pieColors[name] || '#94a3b8'
}
function barHeight(v) {
  return `${Math.max(8, Math.round((Math.abs(Number(v || 0)) / barMax.value) * 100))}%`
}
function formatCell(row, col) {
  const v = row[col.prop]
  if (col.signed) return signedMoney(v)
  if (col.money) return money(v)
  if (col.pct) return `${num(v)}%`
  return v ?? ''
}
function hospitalName() {
  const id = effectiveOrgId() || selectedOrgId.value
  const hit = orgOptions.value.find((o) => o.id === id) || orgOptions.value[0]
  return hit?.campusName || '消毒供应中心'
}
function escHtml(v) {
  return String(v ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

async function loadReport() {
  loading.value = true
  try {
    const data = (await http.get('/cost/report', {
      params: {
        from: query.dateFrom,
        to: query.dateTo,
        deptId: query.deptId,
        packType: query.packType
      }
    }))?.data || {}
    Object.assign(summary, data.summary || {})
    Object.assign(diffSummary, data.diffSummary || {})
    compose.value = data.compose || []
    deptRows.value = data.deptRows || []
    deptBars.value = data.deptBars || []
    templateRows.value = data.templateRows || []
    diffRows.value = data.diffRows || []
    externalRows.value = data.externalRows || []
    urgentRows.value = data.urgentRows || []
  } catch (e) {
    ElMessage.error(e?.message || '成本核算报表加载失败')
  } finally {
    loading.value = false
  }
}

function exportExcel() {
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet([
    ['统计周期', `${query.dateFrom} 至 ${query.dateTo}`],
    ['周期总成本', Number(summary.totalCost || 0)],
    ['耗材总成本', Number(summary.materialCost || 0)],
    ['人工总成本', Number(summary.laborCost || 0)],
    ['设备能耗折旧', Number(summary.equipCost || 0)],
    ['器械折旧', Number(summary.instrumentCost || 0)]
  ]), '汇总')
  const sheetOf = (rows, cols) => XLSX.utils.aoa_to_sheet([
    cols.map((c) => c.label),
    ...rows.map((r) => cols.map((c) => r[c.prop]))
  ])
  XLSX.utils.book_append_sheet(wb, sheetOf(deptRows.value, [
    { prop: 'deptName', label: '科室' }, { prop: 'materialCost', label: '耗材成本' }, { prop: 'laborCost', label: '人工成本' },
    { prop: 'equipCost', label: '设备分摊' }, { prop: 'instrumentCost', label: '器械折旧' }, { prop: 'totalCost', label: '合计成本' }, { prop: 'ratio', label: '占比' }
  ]), '科室成本汇总')
  XLSX.utils.book_append_sheet(wb, sheetOf(compose.value, [
    { prop: 'name', label: '成本项' }, { prop: 'amount', label: '金额' }, { prop: 'ratio', label: '占比' }, { prop: 'basis', label: '计算口径' }
  ]), '成本构成分析')
  XLSX.utils.book_append_sheet(wb, sheetOf(diffRows.value, [
    { prop: 'templateName', label: '器械包名称' }, { prop: 'packQty', label: '数量' }, { prop: 'standardCost', label: '标准成本' },
    { prop: 'actualCost', label: '实际成本' }, { prop: 'diffAmount', label: '差异金额' }, { prop: 'diffRate', label: '差异率' }
  ]), '成本差异分析')
  XLSX.utils.book_append_sheet(wb, sheetOf(externalRows.value, [
    { prop: 'deptName', label: '科室' }, { prop: 'packQty', label: '包数' }, { prop: 'totalCost', label: '合计成本' }, { prop: 'ratio', label: '占比' }
  ]), '外来器械专项')
  XLSX.utils.book_append_sheet(wb, sheetOf(urgentRows.value, [
    { prop: 'deptName', label: '科室' }, { prop: 'packQty', label: '加急包数' }, { prop: 'totalCost', label: '合计成本' }, { prop: 'urgentAmount', label: '加急附加' }
  ]), '加急业务统计')
  XLSX.writeFile(wb, `成本核算报表_${query.dateFrom}_${query.dateTo}.xlsx`)
}

function exportPdf() {
  const tab = tabs.find((x) => x.id === activeTab.value)
  const cols = tableCols.value
  const body = tableRows.value.map((row) => `<tr>${cols.map((c) => `<td>${escHtml(formatCell(row, c))}</td>`).join('')}</tr>`).join('')
  const html = `<!DOCTYPE html><html><head><meta charset="utf-8" /><title>成本核算报表</title>
  <style>
    @page { size: A4 landscape; margin: 12mm; }
    body { font-family: "SimSun", "Microsoft YaHei", serif; font-size: 13px; }
    h1,h2 { text-align: center; margin: 0; }
    .meta { margin: 10px 0; }
    table { width: 100%; border-collapse: collapse; }
    td,th { border: 1px solid #000; padding: 6px; }
  </style></head><body>
    <h1>${escHtml(hospitalName())}</h1>
    <h2>成本核算报表 · ${escHtml(tab?.label || '')}</h2>
    <div class="meta">统计周期：${escHtml(query.dateFrom)} 至 ${escHtml(query.dateTo)}</div>
    <div class="meta">周期总成本：${escHtml(money(summary.totalCost))}　耗材：${escHtml(money(summary.materialCost))}　人工：${escHtml(money(summary.laborCost))}　设备：${escHtml(money(summary.equipCost))}</div>
    <table><thead><tr>${cols.map((c) => `<th>${escHtml(c.label)}</th>`).join('')}</tr></thead><tbody>${body || '<tr><td colspan="8">本期无数据</td></tr>'}</tbody></table>
    <p>本报表按核算单快照汇总，调价不影响历史周期数据。</p>
    <script>window.onload=function(){window.focus();window.print();};<\/script>
  </body></html>`
  const win = window.open('', '_blank', 'width=980,height=720')
  if (!win) {
    ElMessage.warning('浏览器拦截了打印窗口，请允许弹窗后重试')
    return
  }
  win.document.write(html)
  win.document.close()
}

onMounted(async () => {
  const range = monthRange()
  query.dateFrom = range.from
  query.dateTo = range.to
  try {
    depts.value = (await http.get('/md/depts', { params: { size: 200 } }))?.data?.records || []
  } catch {
    depts.value = []
  }
  await loadReport()
})
onActivated(() => {
  if (query.dateFrom) loadReport()
})
</script>

<style scoped>
.rpt-page {
  height: 100%;
  padding: 10px 14px 12px;
  box-sizing: border-box;
  overflow: auto;
  background: #fff;
}
.rpt-tabs {
  display: flex;
  gap: 22px;
  border-bottom: 1px solid #e5e7eb;
  margin-bottom: 12px;
}
.rpt-tab {
  border: 0;
  background: transparent;
  padding: 8px 0 10px;
  color: #64748b;
  cursor: pointer;
  font-size: 14px;
}
.rpt-tab.active {
  color: #0f766e;
  font-weight: 700;
  box-shadow: inset 0 -2px 0 #0f766e;
}
.rpt-toolbar {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
}
.rpt-fields, .rpt-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  color: #334155;
  font-size: 13px;
}
.rpt-date { width: 140px; }
.rpt-ctl { width: 150px; }
.rpt-cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-top: 14px;
}
.rpt-card {
  display: flex;
  align-items: center;
  gap: 12px;
}
.rpt-ico {
  width: 42px;
  height: 42px;
  border-radius: 50%;
  background: #e6f7f4;
  color: #0f766e;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-style: normal;
  font-weight: 700;
}
.rpt-card span { display: block; color: #64748b; font-size: 13px; }
.rpt-card b { display: block; margin-top: 4px; color: #0f766e; font-size: 22px; }
.rpt-charts {
  display: grid;
  grid-template-columns: 0.9fr 1.1fr;
  gap: 16px;
  margin-top: 16px;
}
.rpt-panel, .rpt-table-box {
  border: 1px solid #eef2f7;
  border-radius: 8px;
  padding: 12px;
}
.rpt-panel--solo { margin-top: 16px; }
.rpt-hd { font-weight: 700; margin-bottom: 10px; color: #1f2a37; }
.rpt-pie-wrap {
  display: flex;
  align-items: center;
  gap: 18px;
  min-height: 220px;
}
.rpt-pie {
  width: 168px;
  height: 168px;
  border-radius: 50%;
  flex: none;
}
.rpt-legend { list-style: none; margin: 0; padding: 0; }
.rpt-legend li {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 8px 0;
  color: #475569;
  font-size: 13px;
}
.rpt-legend i { width: 10px; height: 10px; border-radius: 50%; }
.rpt-legend em { font-style: normal; margin-left: auto; }
.rpt-bars {
  min-height: 220px;
  display: flex;
  align-items: flex-end;
  justify-content: space-around;
  gap: 10px;
  padding: 18px 4px 0;
  border-bottom: 1px solid #e5e7eb;
}
.rpt-bar-col {
  width: 78px;
  height: 190px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
}
.rpt-bar {
  width: 36px;
  background: #3b82f6;
  border-radius: 2px 2px 0 0;
}
.rpt-bar-col em { font-style: normal; font-size: 12px; color: #2563eb; margin-bottom: 4px; }
.rpt-bar-col span {
  margin-top: 6px;
  font-size: 12px;
  color: #475569;
  max-width: 78px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.rpt-diff-cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}
.rpt-diff-cards span { display: block; color: #64748b; font-size: 13px; }
.rpt-diff-cards b { display: block; margin-top: 6px; color: #0f766e; font-size: 20px; }
.rpt-table-box { margin-top: 14px; }
.rpt-table-box :deep(.el-table__header th.el-table__cell) {
  background: #f8fafc !important;
  color: #334155;
}
.rpt-empty, .rpt-note { color: #94a3b8; font-size: 12px; }
.rpt-note { margin-top: 10px; }
@media (max-width: 1200px) {
  .rpt-cards, .rpt-charts, .rpt-diff-cards { grid-template-columns: 1fr 1fr; }
}
</style>
