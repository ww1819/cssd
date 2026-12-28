<template>
  <div class="page charge-page">
    <div class="charge-cards">
      <div class="charge-card">
        <span>本期总金额</span>
        <b>{{ money(summary.totalAmount) }}</b>
      </div>
      <div class="charge-card">
        <span>发放包数量</span>
        <b>{{ summary.packQty || 0 }}包</b>
      </div>
      <div class="charge-card">
        <span>退回冲减金额</span>
        <b>{{ money(summary.reverseAmount) }}</b>
      </div>
      <div class="charge-card">
        <span>加急附加金额</span>
        <b>{{ money(summary.urgentAmount) }}</b>
      </div>
    </div>

    <div class="charge-search">
      <el-form :inline="true" class="charge-form" @submit.prevent="search">
        <el-form-item label="核算日期:">
          <el-date-picker v-model="query.dateFrom" type="date" value-format="YYYY-MM-DD" placeholder="开始日期" class="charge-ctl charge-ctl--date" />
        </el-form-item>
        <el-form-item label="至">
          <el-date-picker v-model="query.dateTo" type="date" value-format="YYYY-MM-DD" placeholder="结束日期" class="charge-ctl charge-ctl--date" />
        </el-form-item>
        <el-form-item label="申领科室:">
          <el-select v-model="query.deptId" clearable filterable placeholder="全部" class="charge-ctl">
            <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="器械包名称">
          <el-input v-model="query.packName" clearable placeholder="器械包名称" class="charge-ctl" @keyup.enter="search" />
        </el-form-item>
        <el-form-item label="核算状态:">
          <el-select v-model="query.status" clearable placeholder="全部" class="charge-ctl charge-ctl--sm">
            <el-option label="待核算" value="pending" />
            <el-option label="已核算" value="billed" />
            <el-option label="已冲减" value="reversed" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否外来器械">
          <el-select v-model="query.externalFlag" clearable placeholder="全部" class="charge-ctl charge-ctl--sm">
            <el-option label="是" value="1" />
            <el-option label="否" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="是否加急">
          <el-select v-model="query.urgentFlag" clearable placeholder="全部" class="charge-ctl charge-ctl--sm">
            <el-option label="是" value="1" />
            <el-option label="否" value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
          <el-button @click="exportList">导出</el-button>
          <el-button type="primary" :loading="saving" @click="settle">批量核算</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="charge-table-wrap">
      <el-table
        v-loading="loading"
        :data="rows"
        border
        height="100%"
        class="charge-table"
        empty-text="暂无科室计费明细"
        @selection-change="onSelect"
      >
        <el-table-column type="selection" width="46" align="center" />
        <el-table-column prop="billNo" label="核算单号" min-width="150" show-overflow-tooltip />
        <el-table-column prop="deptName" label="申领科室" min-width="100" show-overflow-tooltip />
        <el-table-column prop="surgeryDate" label="手术日期" width="110" align="center" />
        <el-table-column prop="sessionNo" label="手术台次" width="90" align="center" />
        <el-table-column prop="templateName" label="器械包名称" min-width="130" show-overflow-tooltip />
        <el-table-column prop="qty" label="数量" width="70" align="center" />
        <el-table-column label="标准单价" width="100" align="right">
          <template #default="{ row }">{{ num(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column label="金额" width="100" align="right">
          <template #default="{ row }">{{ num(row.amount) }}</template>
        </el-table-column>
        <el-table-column label="加急" width="70" align="center">
          <template #default="{ row }">{{ row.urgentFlag === 1 ? '是' : '否' }}</template>
        </el-table-column>
        <el-table-column label="外来器械" width="90" align="center">
          <template #default="{ row }">{{ row.externalFlag === 1 ? '是' : '否' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusType(row.billStatus)" size="small" effect="light">{{ row.statusLabel }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="核算时间" min-width="150" align="center">
          <template #default="{ row }">{{ formatDateTime(row.billedAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="110" align="center" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="openDetail(row)">详情/打印</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <div class="charge-pager">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="pageSize"
        :total="total"
        :page-sizes="[10, 20, 50]"
        layout="total, sizes, prev, pager, next"
        background
        @current-change="loadList"
        @size-change="onSizeChange"
      />
    </div>

    <el-dialog v-model="detailVisible" title="核算快照" width="420px" destroy-on-close>
      <div class="snap-box">
        <div><span>核算单号</span><b>{{ current.billNo }}</b></div>
        <div><span>器械包名称</span><b>{{ current.templateName }}</b></div>
        <div><span>耗材成本</span><b>{{ money(current.materialCost) }}</b></div>
        <div><span>人工分摊</span><b>{{ money(current.laborCost) }}</b></div>
        <div><span>设备分摊</span><b>{{ money(current.equipCost) }}</b></div>
        <div><span>器械折旧</span><b>{{ money(current.instrumentCost) }}</b></div>
        <div><span>规则版本</span><b>{{ current.versionNo || '-' }}</b></div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button type="primary" @click="printDetail">打印</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onActivated, onMounted, reactive, ref } from 'vue'
import * as XLSX from 'xlsx'
import http from '../api'
import { ElMessage } from 'element-plus'
import { orgOptions, selectedOrgId, effectiveOrgId } from '../orgContext'

const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const selected = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const depts = ref([])
const detailVisible = ref(false)
const current = reactive({})
const summary = reactive({
  totalAmount: 0,
  packQty: 0,
  reverseAmount: 0,
  urgentAmount: 0
})
const query = reactive({
  dateFrom: '',
  dateTo: '',
  deptId: '',
  packName: '',
  status: '',
  externalFlag: '',
  urgentFlag: ''
})

function monthRange() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  const from = `${d.getFullYear()}-${p(d.getMonth() + 1)}-01`
  const last = new Date(d.getFullYear(), d.getMonth() + 1, 0).getDate()
  const to = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(last)}`
  return { from, to }
}
function money(v) {
  const n = Number(v || 0)
  return `${n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}元`
}
function num(v) {
  return Number(v || 0).toFixed(2)
}
function formatDateTime(v) {
  const s = String(v || '').trim()
  if (!s) return ''
  return s.replace('T', ' ').slice(0, 16)
}
function statusType(v) {
  if (v === 'billed') return 'success'
  if (v === 'reversed') return 'warning'
  return 'info'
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

function search() {
  page.value = 1
  loadList()
}
function resetQuery() {
  const range = monthRange()
  query.dateFrom = range.from
  query.dateTo = range.to
  query.deptId = ''
  query.packName = ''
  query.status = ''
  query.externalFlag = ''
  query.urgentFlag = ''
  search()
}
function onSizeChange() {
  page.value = 1
  loadList()
}
function onSelect(list) {
  selected.value = list || []
}

async function loadList() {
  loading.value = true
  try {
    const data = (await http.get('/cost/charge', {
      params: {
        page: page.value,
        size: pageSize.value,
        deptId: query.deptId,
        status: query.status,
        from: query.dateFrom,
        to: query.dateTo,
        packName: query.packName,
        externalFlag: query.externalFlag,
        urgentFlag: query.urgentFlag
      }
    }))?.data || {}
    rows.value = data.records || []
    total.value = Number(data.total || 0)
    Object.assign(summary, data.summary || {})
  } catch (e) {
    rows.value = []
    total.value = 0
    ElMessage.error(e?.message || '科室计费明细加载失败')
  } finally {
    loading.value = false
  }
}

async function settle() {
  const ids = selected.value.filter((x) => x.billStatus === 'pending').map((x) => x.id)
  saving.value = true
  try {
    const n = (await http.post('/cost/charge/settle', { ids }))?.data
    ElMessage.success(`已核算 ${n || 0} 条`)
    await loadList()
  } catch (e) {
    ElMessage.error(e?.message || '批量核算失败')
  } finally {
    saving.value = false
  }
}

function openDetail(row) {
  Object.keys(current).forEach((k) => delete current[k])
  Object.assign(current, row)
  detailVisible.value = true
}

function exportList() {
  const aoa = [['核算单号', '申领科室', '手术日期', '手术台次', '器械包名称', '数量', '标准单价', '金额', '加急', '外来器械', '状态', '核算时间']]
  for (const row of rows.value) {
    aoa.push([
      row.billNo, row.deptName, row.surgeryDate, row.sessionNo, row.templateName, row.qty,
      Number(row.unitPrice || 0), Number(row.amount || 0),
      row.urgentFlag === 1 ? '是' : '否', row.externalFlag === 1 ? '是' : '否',
      row.statusLabel, formatDateTime(row.billedAt)
    ])
  }
  const ws = XLSX.utils.aoa_to_sheet(aoa)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, '科室计费明细')
  XLSX.writeFile(wb, '科室计费明细.xlsx')
}

function printDetail() {
  const html = `<!DOCTYPE html><html><head><meta charset="utf-8" /><title>科室计费明细</title>
  <style>
    @page { size: A4; margin: 14mm; }
    body { font-family: "SimSun", "Microsoft YaHei", serif; font-size: 13px; }
    h1,h2 { text-align: center; margin: 0; }
    table { width: 100%; border-collapse: collapse; margin-top: 12px; }
    td,th { border: 1px solid #000; padding: 6px; }
  </style></head><body>
    <h1>${escHtml(hospitalName())}</h1>
    <h2>科室计费明细</h2>
    <table>
      <tr><td>核算单号</td><td>${escHtml(current.billNo)}</td><td>申领科室</td><td>${escHtml(current.deptName)}</td></tr>
      <tr><td>手术日期</td><td>${escHtml(current.surgeryDate)}</td><td>手术台次</td><td>${escHtml(current.sessionNo)}</td></tr>
      <tr><td>器械包名称</td><td>${escHtml(current.templateName)}</td><td>数量</td><td>${escHtml(current.qty)}</td></tr>
      <tr><td>标准单价</td><td>${escHtml(num(current.unitPrice))}</td><td>金额</td><td>${escHtml(num(current.amount))}</td></tr>
      <tr><td>耗材成本</td><td>${escHtml(num(current.materialCost))}</td><td>人工分摊</td><td>${escHtml(num(current.laborCost))}</td></tr>
      <tr><td>设备分摊</td><td>${escHtml(num(current.equipCost))}</td><td>器械折旧</td><td>${escHtml(num(current.instrumentCost))}</td></tr>
      <tr><td>规则版本</td><td>${escHtml(current.versionNo)}</td><td>状态</td><td>${escHtml(current.statusLabel)}</td></tr>
    </table>
    <script>window.onload=function(){window.focus();window.print();};<\/script>
  </body></html>`
  const win = window.open('', '_blank', 'width=860,height=680')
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
  await loadList()
})
onActivated(() => {
  loadList()
})
</script>

<style scoped>
.charge-page {
  height: 100%;
  padding: 8px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: 8px;
  background: #f4f7fb;
  overflow: hidden;
}
.charge-cards {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px;
}
.charge-card {
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
  padding: 12px 14px;
}
.charge-card span {
  display: block;
  color: #64748b;
  font-size: 13px;
}
.charge-card b {
  display: block;
  margin-top: 6px;
  color: #0f766e;
  font-size: 22px;
}
.charge-search,
.charge-table-wrap,
.charge-pager {
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
}
.charge-search { padding: 10px 12px 2px; }
.charge-form :deep(.el-form-item) { margin-bottom: 8px; }
.charge-ctl { width: 150px; }
.charge-ctl--date { width: 140px; }
.charge-ctl--sm { width: 110px; }
.charge-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}
.charge-table :deep(.el-table__header th.el-table__cell) {
  background: #eef6f4 !important;
  color: #1f6f68;
  font-weight: 700;
}
.charge-pager {
  padding: 8px 12px;
  display: flex;
  justify-content: flex-end;
}
.snap-box {
  display: grid;
  gap: 8px;
}
.snap-box div {
  display: flex;
  justify-content: space-between;
  color: #475569;
}
.snap-box b { color: #1f2a37; }
@media (max-width: 1100px) {
  .charge-cards { grid-template-columns: 1fr 1fr; }
}
</style>
