<template>
  <div class="page ledger-page">
    <div class="ledger-search">
      <el-form :inline="true" class="ledger-form" @submit.prevent="search">
        <div class="ledger-row">
          <el-form-item label="核算单号">
            <el-input v-model="query.billNo" clearable placeholder="核算单号/台账编号" class="ledger-ctl" @keyup.enter="search" />
          </el-form-item>
          <el-form-item label="申领科室">
            <el-select v-model="query.deptId" clearable filterable placeholder="全部" class="ledger-ctl">
              <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="器械包名称">
            <el-input v-model="query.packName" clearable placeholder="器械包名称" class="ledger-ctl" @keyup.enter="search" />
          </el-form-item>
          <el-form-item label="规则版本">
            <el-select v-model="query.versionNo" clearable filterable placeholder="全部" class="ledger-ctl">
              <el-option v-for="v in versions" :key="v" :label="v" :value="v" />
            </el-select>
          </el-form-item>
        </div>
        <div class="ledger-row">
          <el-form-item label="核算时间:">
            <el-date-picker v-model="query.dateFrom" type="date" value-format="YYYY-MM-DD" placeholder="开始日期" class="ledger-ctl ledger-ctl--date" />
          </el-form-item>
          <el-form-item>
            <el-date-picker v-model="query.dateTo" type="date" value-format="YYYY-MM-DD" placeholder="结束日期" class="ledger-ctl ledger-ctl--date" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="search">查询</el-button>
            <el-button @click="exportList">导出</el-button>
            <el-button type="primary" plain @click="printLedger">打印台账</el-button>
          </el-form-item>
        </div>
      </el-form>
    </div>

    <div class="ledger-main">
      <div class="ledger-table-wrap">
        <el-table
          v-loading="loading"
          :data="rows"
          border
          height="100%"
          highlight-current-row
          class="ledger-table"
          empty-text="暂无核算台账"
          @row-click="selectRow"
        >
          <el-table-column prop="ledgerNo" label="台账编号" min-width="150" show-overflow-tooltip />
          <el-table-column prop="chargeBillNo" label="核算单号" min-width="150" show-overflow-tooltip />
          <el-table-column label="核算时间" min-width="150" align="center">
            <template #default="{ row }">{{ formatDateTime(row.billedAt) }}</template>
          </el-table-column>
          <el-table-column prop="deptName" label="申领科室" min-width="100" show-overflow-tooltip />
          <el-table-column prop="templateName" label="器械包名称" min-width="130" show-overflow-tooltip />
          <el-table-column prop="qty" label="数量" width="70" align="center" />
          <el-table-column label="标准单价" width="100" align="right">
            <template #default="{ row }">{{ money(row.unitPrice) }}</template>
          </el-table-column>
          <el-table-column label="核算金额" width="100" align="right">
            <template #default="{ row }">{{ money(row.amount) }}</template>
          </el-table-column>
          <el-table-column label="人工单价快照" width="120" align="right">
            <template #default="{ row }">{{ money(row.laborCost) }}/包</template>
          </el-table-column>
          <el-table-column label="耗材成本快照" width="120" align="right">
            <template #default="{ row }">{{ money(row.materialCost) }}/包</template>
          </el-table-column>
          <el-table-column label="核算状态" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="row.billStatus === 'reversed' ? 'warning' : 'success'" size="small" effect="light">{{ row.statusLabel }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80" align="center" fixed="right">
            <template #default="{ row }">
              <el-button type="primary" link size="small" @click.stop="selectRow(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <aside class="ledger-side">
        <div class="ledger-side-hd">台账快照详情</div>
        <div v-if="!current.id" class="ledger-empty">请选择左侧台账查看成本快照</div>
        <template v-else>
          <div class="ledger-ver">
            <span>规则版本</span>
            <b>{{ current.versionNo || '-' }}</b>
          </div>
          <el-table :data="snapRows" border size="small" class="ledger-snap">
            <el-table-column prop="name" label="成本项" min-width="90" />
            <el-table-column prop="value" label="快照值" min-width="90" align="right" />
          </el-table>
          <div class="ledger-stamp">
            <span>核算时间戳</span>
            <b>{{ formatDateTime(current.billedAt, true) }}</b>
          </div>
        </template>
      </aside>
    </div>

    <div class="ledger-pager">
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
  </div>
</template>

<script setup>
import { computed, onActivated, onMounted, reactive, ref } from 'vue'
import * as XLSX from 'xlsx'
import http from '../api'
import { ElMessage } from 'element-plus'
import { orgOptions, selectedOrgId, effectiveOrgId } from '../orgContext'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const depts = ref([])
const versions = ref([])
const current = reactive({})
const query = reactive({
  billNo: '',
  deptId: '',
  packName: '',
  versionNo: '',
  dateFrom: '',
  dateTo: ''
})

const snapRows = computed(() => [
  { name: '耗材成本', value: money(current.materialCost) },
  { name: '人工分摊', value: money(current.laborCost) },
  { name: '设备分摊', value: money(current.equipCost) },
  { name: '器械折旧', value: money(current.instrumentCost) }
])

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
function formatDateTime(v, withSec = false) {
  const s = String(v || '').trim()
  if (!s) return ''
  return s.replace('T', ' ').slice(0, withSec ? 19 : 16)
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
function queryParams(extra = {}) {
  return {
    page: page.value,
    size: pageSize.value,
    deptId: query.deptId,
    from: query.dateFrom,
    to: query.dateTo,
    billNo: query.billNo,
    packName: query.packName,
    versionNo: query.versionNo,
    ...extra
  }
}

function search() {
  page.value = 1
  loadList()
}
function onSizeChange() {
  page.value = 1
  loadList()
}
function selectRow(row) {
  Object.keys(current).forEach((k) => delete current[k])
  Object.assign(current, row || {})
}

async function loadList() {
  loading.value = true
  try {
    const data = (await http.get('/cost/ledger', { params: queryParams() }))?.data || {}
    rows.value = data.records || []
    total.value = Number(data.total || 0)
    versions.value = data.versions || []
    if (rows.value.length) {
      const keep = rows.value.find((x) => x.id === current.id)
      selectRow(keep || rows.value[0])
    } else {
      selectRow(null)
    }
  } catch (e) {
    rows.value = []
    total.value = 0
    selectRow(null)
    ElMessage.error(e?.message || '核算台账加载失败')
  } finally {
    loading.value = false
  }
}

async function fetchExportRows() {
  return (await http.get('/cost/ledger/export', { params: queryParams({ page: 1, size: 5000 }) }))?.data || []
}

async function exportList() {
  try {
    const list = await fetchExportRows()
    const aoa = [['台账编号', '核算单号', '核算时间', '申领科室', '器械包名称', '数量', '标准单价', '核算金额', '人工单价快照', '耗材成本快照', '核算状态', '规则版本']]
    for (const row of list) {
      aoa.push([
        row.ledgerNo, row.chargeBillNo, formatDateTime(row.billedAt, true), row.deptName, row.templateName, row.qty,
        Number(row.unitPrice || 0), Number(row.amount || 0), Number(row.laborCost || 0), Number(row.materialCost || 0),
        row.statusLabel, row.versionNo || ''
      ])
    }
    const ws = XLSX.utils.aoa_to_sheet(aoa)
    const wb = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(wb, ws, '核算台账')
    XLSX.writeFile(wb, `核算台账_${query.dateFrom}_${query.dateTo}.xlsx`)
  } catch (e) {
    ElMessage.error(e?.message || '导出失败')
  }
}

async function printLedger() {
  try {
    const list = await fetchExportRows()
    const body = list.map((row) => `<tr>
      <td>${escHtml(row.ledgerNo)}</td>
      <td>${escHtml(row.chargeBillNo)}</td>
      <td>${escHtml(formatDateTime(row.billedAt, true))}</td>
      <td>${escHtml(row.deptName)}</td>
      <td>${escHtml(row.templateName)}</td>
      <td>${escHtml(row.qty)}</td>
      <td>${escHtml(money(row.unitPrice))}</td>
      <td>${escHtml(money(row.amount))}</td>
      <td>${escHtml(row.statusLabel)}</td>
    </tr>`).join('')
    const html = `<!DOCTYPE html><html><head><meta charset="utf-8" /><title>核算台账</title>
    <style>
      @page { size: A4 landscape; margin: 12mm; }
      body { font-family: "SimSun", "Microsoft YaHei", serif; font-size: 12px; }
      h1,h2 { text-align: center; margin: 0; }
      table { width: 100%; border-collapse: collapse; margin-top: 12px; }
      td,th { border: 1px solid #000; padding: 5px; }
    </style></head><body>
      <h1>${escHtml(hospitalName())}</h1>
      <h2>成本核算台账</h2>
      <p>核算时间：${escHtml(query.dateFrom)} 至 ${escHtml(query.dateTo)}</p>
      <table>
        <tr><th>台账编号</th><th>核算单号</th><th>核算时间</th><th>申领科室</th><th>器械包名称</th><th>数量</th><th>标准单价</th><th>核算金额</th><th>核算状态</th></tr>
        ${body || '<tr><td colspan="9">暂无数据</td></tr>'}
      </table>
      <script>window.onload=function(){window.focus();window.print();};<\/script>
    </body></html>`
    const win = window.open('', '_blank', 'width=1080,height=720')
    if (!win) {
      ElMessage.warning('浏览器拦截了打印窗口，请允许弹窗后重试')
      return
    }
    win.document.write(html)
    win.document.close()
  } catch (e) {
    ElMessage.error(e?.message || '打印台账失败')
  }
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
.ledger-page {
  height: 100%;
  padding: 8px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: 8px;
  background: #f4f7fb;
  overflow: hidden;
}
.ledger-search,
.ledger-table-wrap,
.ledger-side,
.ledger-pager {
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
}
.ledger-search { padding: 10px 12px 2px; }
.ledger-form :deep(.el-form-item) { margin-bottom: 8px; }
.ledger-row { display: flex; flex-wrap: wrap; }
.ledger-ctl { width: 160px; }
.ledger-ctl--date { width: 150px; }
.ledger-main {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 280px;
  gap: 8px;
}
.ledger-table-wrap { min-width: 0; overflow: hidden; }
.ledger-table :deep(.el-table__header th.el-table__cell) {
  background: #eef6f4 !important;
  color: #1f6f68;
  font-weight: 700;
}
.ledger-side {
  padding: 12px;
  overflow: auto;
}
.ledger-side-hd {
  color: #1f6f68;
  font-weight: 700;
  margin-bottom: 12px;
}
.ledger-ver,
.ledger-stamp {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  color: #475569;
  margin-bottom: 10px;
}
.ledger-ver b,
.ledger-stamp b { color: #1f2a37; }
.ledger-stamp { margin-top: 14px; margin-bottom: 0; }
.ledger-empty {
  color: #94a3b8;
  font-size: 13px;
  padding: 24px 0;
  text-align: center;
}
.ledger-pager {
  padding: 8px 12px;
  display: flex;
  justify-content: flex-end;
}
@media (max-width: 1200px) {
  .ledger-main { grid-template-columns: 1fr; }
  .ledger-side { min-height: 220px; }
}
</style>
