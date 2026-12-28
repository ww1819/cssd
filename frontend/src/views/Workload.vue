<template>
  <div class="page wl-page">
    <div class="wl-toolbar">
      <div class="wl-fields">
        <span class="wl-label">统计周期:</span>
        <el-date-picker v-model="query.dateFrom" type="date" value-format="YYYY-MM-DD" class="wl-date" />
        <span class="wl-label">至</span>
        <el-date-picker v-model="query.dateTo" type="date" value-format="YYYY-MM-DD" class="wl-date" />
        <div class="wl-tabs">
          <button
            v-for="tab in dims"
            :key="tab.id"
            type="button"
            class="wl-tab"
            :class="{ active: query.dim === tab.id }"
            @click="switchDim(tab.id)"
          >{{ tab.label }}</button>
        </div>
      </div>
      <div class="wl-actions">
        <el-button type="primary" :loading="loading" @click="loadReport">查询</el-button>
        <el-button type="primary" plain @click="exportReport">导出</el-button>
        <el-button type="primary" :loading="saving" @click="generate">生成绩效工作量单</el-button>
      </div>
    </div>

    <div class="wl-cards">
      <div class="wl-card">
        <i class="wl-ico">回</i>
        <div><span>回收总量</span><b>{{ qtyText(summary.recycleQty) }}包</b></div>
      </div>
      <div class="wl-card">
        <i class="wl-ico">洗</i>
        <div><span>清洗总量</span><b>{{ qtyText(summary.washQty) }}包</b></div>
      </div>
      <div class="wl-card">
        <i class="wl-ico">包</i>
        <div><span>包装总量</span><b>{{ qtyText(summary.packQty) }}包</b></div>
      </div>
      <div class="wl-card">
        <i class="wl-ico">菌</i>
        <div><span>灭菌锅次</span><b>{{ qtyText(summary.sterLoadQty) }}锅次</b></div>
      </div>
    </div>

    <div class="wl-tables">
      <section class="wl-box">
        <div class="wl-box-hd">回收工作量</div>
        <el-table :data="recycleRows" size="small" empty-text="本期无回收记录">
          <el-table-column prop="name" :label="recycleNameCol" min-width="88" show-overflow-tooltip />
          <el-table-column prop="roleName" label="岗位" min-width="72" show-overflow-tooltip />
          <el-table-column label="包数" width="72" align="center">
            <template #default="{ row }">{{ qtyText(row.packQty) }}</template>
          </el-table-column>
          <el-table-column label="工时" width="72" align="center">
            <template #default="{ row }">{{ hoursText(row.hours) }}</template>
          </el-table-column>
        </el-table>
      </section>
      <section class="wl-box">
        <div class="wl-box-hd">清洗工作量</div>
        <el-table :data="washRows" size="small" empty-text="本期无清洗记录">
          <el-table-column prop="name" :label="washNameCol" min-width="88" show-overflow-tooltip />
          <el-table-column label="批次" width="64" align="center">
            <template #default="{ row }">{{ qtyText(row.batchQty) }}批</template>
          </el-table-column>
          <el-table-column label="数量" width="76" align="center">
            <template #default="{ row }">{{ qtyText(row.packQty) }}包</template>
          </el-table-column>
          <el-table-column label="工时" width="68" align="center">
            <template #default="{ row }">{{ hoursText(row.hours) }}</template>
          </el-table-column>
        </el-table>
      </section>
      <section class="wl-box">
        <div class="wl-box-hd">包装工作量</div>
        <el-table :data="packRows" size="small" empty-text="本期无包装记录">
          <el-table-column prop="name" :label="packNameCol" min-width="88" show-overflow-tooltip />
          <el-table-column label="包数" width="72" align="center">
            <template #default="{ row }">{{ qtyText(row.packQty) }}</template>
          </el-table-column>
          <el-table-column label="标准工时" width="84" align="center">
            <template #default="{ row }">{{ hoursText(row.hours) }}</template>
          </el-table-column>
        </el-table>
      </section>
      <section class="wl-box">
        <div class="wl-box-hd">灭菌工作量</div>
        <el-table :data="sterRows" size="small" empty-text="本期无灭菌记录">
          <el-table-column prop="name" :label="sterNameCol" min-width="88" show-overflow-tooltip />
          <el-table-column label="锅次" width="64" align="center">
            <template #default="{ row }">{{ qtyText(row.batchQty) }}锅次</template>
          </el-table-column>
          <el-table-column label="数量" width="76" align="center">
            <template #default="{ row }">{{ qtyText(row.packQty) }}包</template>
          </el-table-column>
          <el-table-column label="工时" width="68" align="center">
            <template #default="{ row }">{{ hoursText(row.hours) }}</template>
          </el-table-column>
        </el-table>
      </section>
    </div>

    <section class="wl-chart-box">
      <div class="wl-box-hd">人员工作量对比</div>
      <div class="wl-chart">
        <div class="wl-y">
          <span v-for="tick in yTicks" :key="tick">{{ tick }}</span>
        </div>
        <div class="wl-plot">
          <div v-if="!staffBars.length" class="wl-empty">本期暂无人员工作量</div>
          <div v-for="bar in staffBars" :key="bar.name" class="wl-bar-col">
            <em>{{ qtyText(bar.qty) }}</em>
            <div class="wl-bar" :style="{ height: barHeight(bar.qty) }"></div>
            <span :title="bar.name">{{ bar.name }}</span>
          </div>
        </div>
      </div>
      <div class="wl-note">工作量作为人工成本分摊依据，按人员工时占比计入对应核算单。统计口径：已提交/已审核回收明细数量、已完成清洗批次对应包数、已包装实例、已完成灭菌锅次；工时按实际作业时长，缺时长时回收 2 分钟/包、包装 3 分钟/包、清洗 45 分钟/批、灭菌 60 分钟/锅。</div>
    </section>
  </div>
</template>

<script setup>
import { computed, onActivated, onMounted, reactive, ref } from 'vue'
import * as XLSX from 'xlsx'
import http from '../api'
import { ElMessage } from 'element-plus'

const dims = [
  { id: 'staff', label: '人员' },
  { id: 'role', label: '岗位' },
  { id: 'device', label: '设备' },
  { id: 'dept', label: '科室' }
]
const loading = ref(false)
const saving = ref(false)
const recycleRows = ref([])
const washRows = ref([])
const packRows = ref([])
const sterRows = ref([])
const staffBars = ref([])
const summary = reactive({
  recycleQty: 0,
  washQty: 0,
  packQty: 0,
  sterLoadQty: 0
})
const query = reactive({
  dateFrom: '',
  dateTo: '',
  dim: 'staff'
})

const recycleNameCol = computed(() => (query.dim === 'dept' ? '科室' : query.dim === 'role' ? '岗位' : query.dim === 'device' ? '作业' : '人员'))
const packNameCol = computed(() => recycleNameCol.value)
const washNameCol = computed(() => (query.dim === 'dept' ? '科室' : query.dim === 'role' ? '岗位' : '设备'))
const sterNameCol = computed(() => washNameCol.value)
const barMax = computed(() => {
  const max = Math.max(1, ...staffBars.value.map((x) => Number(x.qty || 0)))
  if (max <= 10) return 10
  const step = max <= 50 ? 10 : max <= 200 ? 20 : 50
  return Math.ceil(max / step) * step
})
const yTicks = computed(() => {
  const max = barMax.value
  return [max, Math.round(max * 0.75), Math.round(max * 0.5), Math.round(max * 0.25), 0]
})

function monthRange() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  const from = `${d.getFullYear()}-${p(d.getMonth() + 1)}-01`
  const last = new Date(d.getFullYear(), d.getMonth() + 1, 0).getDate()
  return { from, to: `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(last)}` }
}
function qtyText(v) {
  return Number(v || 0).toLocaleString('zh-CN')
}
function hoursText(v) {
  const n = Number(v || 0)
  const text = Number.isInteger(n) ? String(n) : n.toFixed(1)
  return `${text}小时`
}
function barHeight(v) {
  return `${Math.max(6, Math.round((Number(v || 0) / barMax.value) * 100))}%`
}
function switchDim(id) {
  query.dim = id
  loadReport()
}

async function loadReport() {
  loading.value = true
  try {
    const data = (await http.get('/cost/workload', {
      params: { from: query.dateFrom, to: query.dateTo, dim: query.dim }
    }))?.data || {}
    Object.assign(summary, data.summary || {})
    recycleRows.value = data.recycleRows || []
    washRows.value = data.washRows || []
    packRows.value = data.packRows || []
    sterRows.value = data.sterRows || []
    staffBars.value = data.staffBars || []
  } catch (e) {
    ElMessage.error(e?.message || '工作量统计加载失败')
  } finally {
    loading.value = false
  }
}

async function generate() {
  saving.value = true
  try {
    const bill = (await http.post('/cost/workload/generate', {
      from: query.dateFrom,
      to: query.dateTo,
      dim: query.dim
    }))?.data
    ElMessage.success(`绩效工作量单已生成：${bill?.billNo || ''}`)
  } catch (e) {
    ElMessage.error(e?.message || '生成失败')
  } finally {
    saving.value = false
  }
}

function exportReport() {
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet([
    ['统计周期', `${query.dateFrom} 至 ${query.dateTo}`],
    ['统计维度', dims.find((x) => x.id === query.dim)?.label || '人员'],
    ['回收总量', summary.recycleQty || 0],
    ['清洗总量', summary.washQty || 0],
    ['包装总量', summary.packQty || 0],
    ['灭菌锅次', summary.sterLoadQty || 0]
  ]), '汇总')
  const sheetOf = (rows, cols) => XLSX.utils.aoa_to_sheet([cols.map((c) => c.label), ...rows.map((r) => cols.map((c) => r[c.key]))])
  XLSX.utils.book_append_sheet(wb, sheetOf(recycleRows.value, [
    { key: 'name', label: recycleNameCol.value }, { key: 'roleName', label: '岗位' }, { key: 'packQty', label: '包数' }, { key: 'hours', label: '工时' }
  ]), '回收工作量')
  XLSX.utils.book_append_sheet(wb, sheetOf(washRows.value, [
    { key: 'name', label: washNameCol.value }, { key: 'batchQty', label: '批次' }, { key: 'packQty', label: '数量' }, { key: 'hours', label: '工时' }
  ]), '清洗工作量')
  XLSX.utils.book_append_sheet(wb, sheetOf(packRows.value, [
    { key: 'name', label: packNameCol.value }, { key: 'packQty', label: '包数' }, { key: 'hours', label: '标准工时' }
  ]), '包装工作量')
  XLSX.utils.book_append_sheet(wb, sheetOf(sterRows.value, [
    { key: 'name', label: sterNameCol.value }, { key: 'batchQty', label: '锅次' }, { key: 'packQty', label: '包数' }, { key: 'hours', label: '工时' }
  ]), '灭菌工作量')
  XLSX.utils.book_append_sheet(wb, sheetOf(staffBars.value, [
    { key: 'name', label: '人员' }, { key: 'qty', label: '工作量' }
  ]), '人员工作量对比')
  XLSX.writeFile(wb, `工作量统计_${query.dateFrom}_${query.dateTo}.xlsx`)
}

onMounted(() => {
  const range = monthRange()
  query.dateFrom = range.from
  query.dateTo = range.to
  loadReport()
})
onActivated(() => {
  if (query.dateFrom) loadReport()
})
</script>

<style scoped>
.wl-page {
  height: 100%;
  padding: 10px 12px 12px;
  box-sizing: border-box;
  overflow: auto;
  background: #fff;
}
.wl-toolbar {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  align-items: center;
}
.wl-fields,
.wl-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.wl-label { color: #334155; font-size: 13px; }
.wl-date { width: 140px; }
.wl-tabs { display: flex; gap: 14px; margin-left: 8px; }
.wl-tab {
  border: 0;
  background: transparent;
  color: #334155;
  font-size: 14px;
  cursor: pointer;
  padding: 4px 0;
}
.wl-tab.active {
  color: #0f766e;
  font-weight: 700;
  box-shadow: inset 0 -2px 0 #0f766e;
}
.wl-cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-top: 14px;
}
.wl-card {
  display: flex;
  align-items: center;
  gap: 12px;
  min-height: 72px;
}
.wl-ico {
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
.wl-card span { display: block; color: #64748b; font-size: 13px; }
.wl-card b { display: block; margin-top: 4px; color: #0f766e; font-size: 22px; }
.wl-tables {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin-top: 8px;
}
.wl-box-hd { font-weight: 700; margin-bottom: 8px; color: #1f2a37; }
.wl-box :deep(.el-table) { --el-table-header-bg-color: #f8fafc; }
.wl-chart-box { margin-top: 16px; }
.wl-chart {
  min-height: 240px;
  display: grid;
  grid-template-columns: 42px 1fr;
  gap: 8px;
}
.wl-y {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  color: #94a3b8;
  font-size: 12px;
  padding: 8px 0 28px;
  text-align: right;
}
.wl-plot {
  min-height: 220px;
  display: flex;
  align-items: flex-end;
  justify-content: space-around;
  gap: 12px;
  padding: 18px 8px 8px;
  border-bottom: 1px solid #e5e7eb;
  background-image: linear-gradient(#f1f5f9 1px, transparent 1px);
  background-size: 100% 25%;
}
.wl-bar-col {
  width: 88px;
  height: 190px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
}
.wl-bar {
  width: 42px;
  background: #34d399;
  border-radius: 2px 2px 0 0;
}
.wl-bar-col em { font-style: normal; font-size: 12px; color: #0f766e; margin-bottom: 4px; }
.wl-bar-col span {
  margin-top: 6px;
  font-size: 12px;
  color: #475569;
  max-width: 88px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.wl-empty, .wl-note { color: #94a3b8; font-size: 12px; }
.wl-note { margin-top: 10px; }
@media (max-width: 1280px) {
  .wl-cards, .wl-tables { grid-template-columns: 1fr 1fr; }
}
</style>
