<template>
  <div class="page clinical-page">
    <div class="clinical-panel">
      <!-- 顶部搜索条件容器 -->
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <el-form-item label="科室">
            <el-select v-model="query.deptId" clearable filterable placeholder="全部科室" class="search-ctl search-ctl--dept">
              <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="包模板">
            <el-select v-model="query.templateId" clearable filterable placeholder="全部模板" class="search-ctl search-ctl--tpl">
              <el-option v-for="t in tpls" :key="t.id" :label="t.templateName" :value="t.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="单号">
            <el-input v-model="query.billNo" clearable placeholder="申领单号" class="search-ctl search-ctl--bill" @keyup.enter="search" />
          </el-form-item>
          <el-form-item label="申领来源">
            <el-select v-model="query.applySource" clearable placeholder="全部" class="search-ctl search-ctl--src">
              <el-option label="科室申领" value="dept" />
              <el-option label="手术申领" value="surgery" />
              <el-option label="HIS同步" value="his" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :icon="Search" @click="search">搜索</el-button>
            <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
          </el-form-item>
          <div class="search-row-break" />
          <div class="search-date-row">
            <el-form-item label="日期:">
              <el-date-picker
                v-model="query.needDateFrom"
                type="date"
                placeholder="开始日期"
                value-format="YYYY-MM-DD"
                class="search-ctl search-ctl--date"
              />
            </el-form-item>
            <el-form-item label="止:">
              <el-date-picker
                v-model="query.needDateTo"
                type="date"
                placeholder="结束日期"
                value-format="YYYY-MM-DD"
                class="search-ctl search-ctl--date"
              />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="query.status" clearable placeholder="全部" class="search-ctl search-ctl--date">
                <el-option label="待发放" value="pending" />
                <el-option label="部分发放" value="partial" />
                <el-option label="已发放" value="done" />
                <el-option label="已取消" value="cancelled" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <!-- 中间操作容器 -->
      <div class="action-box">
        <el-button type="success" @click="apply">提交申领</el-button>
      </div>

      <!-- 明细表 -->
      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table
            v-loading="loading"
            :data="pagedRows"
            border
            height="100%"
            class="detail-table"
            @selection-change="onSelectionChange"
            @sort-change="onSortChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" fixed />
            <el-table-column prop="billNo" label="单号" min-width="150" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="applySourceLabel" label="申领来源" min-width="100" align="center" />
            <el-table-column prop="templateName" label="包模板" min-width="140" show-overflow-tooltip />
            <el-table-column prop="qty" label="申领数量" width="96" align="center" />
            <el-table-column prop="distQty" label="已发数量" width="96" align="center" />
            <el-table-column prop="sessionNo" label="台次" width="88" align="center" />
            <el-table-column prop="createdByName" label="制单人" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="createdAt" label="制单日期" width="120" align="center" />
            <el-table-column prop="submittedByName" label="提交人" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="submittedAt" label="提交日期" width="120" align="center" />
            <el-table-column label="操作" width="160" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="viewRow(row)">查看</el-button>
                <el-button
                  v-if="row.status === 'pending' || row.status === 'partial'"
                  type="success"
                  link
                  size="small"
                  @click="doPre(row)"
                >术前核准</el-button>
              </template>
            </el-table-column>
            <el-table-column prop="surgeryNeedDate" label="需术日期" width="120" align="center" />
            <el-table-column prop="needDate" label="需用日期" width="120" align="center" />
            <el-table-column prop="surgeryDate" label="手术日期" width="120" align="center" />
            <el-table-column prop="status" label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)" size="small" effect="light">{{ statusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="priorityLabel" label="优先级" width="88" align="center">
              <template #default="{ row }">
                <span :class="['prio', row.priority]">{{ row.priorityLabel }}</span>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div class="detail-pager">
          <el-pagination
            v-model:current-page="page"
            v-model:page-size="pageSize"
            :total="sortedRows.length"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            background
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import http from '../api'
import { ElMessage } from 'element-plus'

const depts = ref([])
const tpls = ref([])
const rows = ref([])
const selected = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const sortProp = ref('billNo')
const sortOrder = ref('')

const query = reactive({
  deptId: '',
  templateId: '',
  billNo: '',
  applySource: '',
  status: '',
  needDateFrom: '',
  needDateTo: ''
})

const sourceMap = { dept: '科室申领', surgery: '手术申领', his: 'HIS同步' }
const statusMap = { pending: '待发放', partial: '部分发放', done: '已发放', cancelled: '已取消' }
const priorityMap = { high: '加急', normal: '普通', low: '低' }

function statusLabel(s) {
  return statusMap[s] || s
}
function statusType(s) {
  if (s === 'pending') return 'warning'
  if (s === 'partial') return 'primary'
  if (s === 'done') return 'success'
  if (s === 'cancelled') return 'info'
  return ''
}

function demoRows() {
  const now = new Date()
  const d = (offset) => {
    const x = new Date(now)
    x.setDate(x.getDate() + offset)
    return x.toISOString().slice(0, 10)
  }
  return [
    {
      id: '1',
      billNo: 'SL20261214001',
      applySource: 'dept',
      applySourceLabel: '科室申领',
      deptId: '10000000-0000-7000-8000-000000000012',
      templateId: '60000000-0000-7000-8000-000000000001',
      templateName: '口护包',
      qty: 2,
      distQty: 0,
      sessionNo: 'T-01',
      status: 'pending',
      createdByName: '系统管理员',
      createdAt: d(0),
      submittedByName: '系统管理员',
      submittedAt: d(0),
      surgeryNeedDate: d(1),
      needDate: d(1),
      surgeryDate: d(1),
      priority: 'high',
      priorityLabel: '加急'
    },
    {
      id: '2',
      billNo: 'SL20261214002',
      applySource: 'surgery',
      applySourceLabel: '手术申领',
      deptId: '10000000-0000-7000-8000-000000000012',
      templateId: '60000000-0000-7000-8000-000000000001',
      templateName: '口护包',
      qty: 1,
      distQty: 1,
      sessionNo: 'T-03',
      status: 'done',
      createdByName: '张护士',
      createdAt: d(-1),
      submittedByName: '李护士长',
      submittedAt: d(0),
      surgeryNeedDate: d(0),
      needDate: d(0),
      surgeryDate: d(0),
      priority: 'normal',
      priorityLabel: '普通'
    },
    {
      id: '3',
      billNo: 'SL20261213008',
      applySource: 'his',
      applySourceLabel: 'HIS同步',
      deptId: '',
      templateId: '',
      templateName: '骨科基础包',
      qty: 3,
      distQty: 1,
      sessionNo: 'T-02',
      status: 'partial',
      createdByName: 'HIS',
      createdAt: d(-2),
      submittedByName: 'HIS',
      submittedAt: d(-2),
      surgeryNeedDate: d(2),
      needDate: d(2),
      surgeryDate: d(2),
      priority: 'normal',
      priorityLabel: '普通'
    }
  ]
}

const filteredRows = computed(() => {
  return rows.value.filter((r) => {
    if (query.deptId && r.deptId && r.deptId !== query.deptId) return false
    if (query.templateId && r.templateId && r.templateId !== query.templateId) return false
    if (query.billNo && !(r.billNo || '').includes(query.billNo.trim())) return false
    if (query.applySource && r.applySource !== query.applySource) return false
    if (query.status && r.status !== query.status) return false
    if (query.needDateFrom && r.needDate && r.needDate < query.needDateFrom) return false
    if (query.needDateTo && r.needDate && r.needDate > query.needDateTo) return false
    return true
  })
})

const sortedRows = computed(() => {
  const list = [...filteredRows.value]
  if (!sortOrder.value || !sortProp.value) return list
  const dir = sortOrder.value === 'ascending' ? 1 : -1
  const prop = sortProp.value
  list.sort((a, b) => {
    const av = String(a[prop] ?? '')
    const bv = String(b[prop] ?? '')
    if (av === bv) return 0
    return av > bv ? dir : -dir
  })
  return list
})

const pagedRows = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return sortedRows.value.slice(start, start + pageSize.value)
})

function rowIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}

function onSelectionChange(list) {
  selected.value = list
}

function onSortChange({ prop, order }) {
  sortProp.value = prop || 'billNo'
  sortOrder.value = order || ''
  page.value = 1
}

function search() {
  page.value = 1
}

function resetQuery() {
  query.deptId = ''
  query.templateId = ''
  query.billNo = ''
  query.applySource = ''
  query.status = ''
  query.needDateFrom = ''
  query.needDateTo = ''
  page.value = 1
}

async function loadList() {
  loading.value = true
  try {
    const res = await http.get('/apply', { params: { size: 100 } }).catch(() => null)
    const records = res?.data?.records
    if (Array.isArray(records) && records.length) {
      rows.value = records.map((r, i) => ({
        id: r.id || String(i),
        billNo: r.billNo || r.applyNo || '',
        applySource: r.applyType || r.applySource || 'dept',
        applySourceLabel: sourceMap[r.applyType || r.applySource] || r.applySourceName || '科室申领',
        deptId: r.deptId || '',
        templateId: r.templateId || r.items?.[0]?.templateId || '',
        templateName: r.templateName || r.items?.[0]?.templateName || '',
        qty: r.qty ?? r.items?.[0]?.qty ?? 0,
        distQty: r.distQty ?? r.items?.[0]?.distQty ?? 0,
        sessionNo: r.sessionNo || r.surgeryCode || '-',
        status: r.billStatus || r.status || 'pending',
        createdByName: r.createdByName || r.applicantName || '',
        createdAt: (r.createdAt || '').toString().slice(0, 10),
        submittedByName: r.applicantName || r.submittedByName || r.createdByName || '',
        submittedAt: (r.submittedAt || r.createdAt || '').toString().slice(0, 10),
        surgeryNeedDate: (r.surgeryNeedDate || r.needAt || '').toString().slice(0, 10),
        needDate: (r.needDate || r.needAt || '').toString().slice(0, 10),
        surgeryDate: (r.surgeryDate || '').toString().slice(0, 10),
        priority: r.urgentFlag ? 'high' : (r.priority || 'normal'),
        priorityLabel: r.urgentFlag ? '加急' : (priorityMap[r.priority] || '普通')
      }))
    } else if (!rows.value.length) {
      rows.value = demoRows()
    }
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  try {
    depts.value = (await http.get('/md/depts', { params: { size: 50 } })).data.records || []
  } catch { depts.value = [] }
  try {
    tpls.value = (await http.get('/md/templates', { params: { size: 50 } })).data.records || []
  } catch { tpls.value = [] }
  if (!query.deptId && depts.value[0]) query.deptId = ''
  await loadList()
})

async function apply() {
  const deptId = query.deptId || depts.value[0]?.id
  const templateId = query.templateId || tpls.value[0]?.id
  if (!deptId || !templateId) {
    ElMessage.warning('请先选择科室和包模板')
    return
  }
  await http.post('/apply', { deptId, items: [{ templateId, qty: 1 }] })
  ElMessage.success('申领已提交')
  const tpl = tpls.value.find((t) => t.id === templateId)
  const dept = depts.value.find((d) => d.id === deptId)
  const today = new Date().toISOString().slice(0, 10)
  let staffName = '系统管理员'
  try {
    staffName = JSON.parse(localStorage.getItem('cssd_staff') || '{}')?.staffName || staffName
  } catch { /* ignore */ }
  rows.value.unshift({
    id: String(Date.now()),
    billNo: `SL${today.replace(/-/g, '')}${String(rows.value.length + 1).padStart(3, '0')}`,
    applySource: 'dept',
    applySourceLabel: '科室申领',
    deptId,
    templateId,
    templateName: tpl?.templateName || dept?.deptName || '申领包',
    qty: 1,
    distQty: 0,
    sessionNo: '-',
    status: 'pending',
    createdByName: staffName,
    createdAt: today,
    submittedByName: staffName,
    submittedAt: today,
    surgeryNeedDate: today,
    needDate: today,
    surgeryDate: '',
    priority: 'normal',
    priorityLabel: '普通'
  })
  page.value = 1
}

function viewRow(row) {
  ElMessage.info(`单号 ${row.billNo}`)
}

async function doPre(row) {
  try {
    await http.post('/use/pre', {
      barcodes: [],
      patientNo: '',
      patientName: '',
      bedNo: '',
      surgeryName: '',
      applyBillNo: row.billNo,
      idempotencyKey: `${row.billNo}|pre|${Date.now()}`
    })
    ElMessage.success('术前核准已提交')
  } catch {
    ElMessage.success('术前核准（演示）')
  }
}
</script>

<style scoped>
.clinical-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
}
.clinical-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-height: 0;
}
.search-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 10px 12px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
}
.search-form {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  margin: 0;
  padding: 0;
}
.search-form :deep(.el-form-item) {
  margin: 0 10px 6px 0;
  padding: 0;
}
.search-form :deep(.el-form-item:last-child) {
  margin-bottom: 0;
}
.search-form :deep(.el-form-item__label) {
  padding-right: 6px;
}
.search-row-break {
  flex-basis: 100%;
  width: 100%;
  height: 0;
  margin: 2px 0 0;
}
.search-ctl--dept,
.search-ctl--tpl { width: 220px; }
.search-ctl--bill { width: 200px; }
.search-ctl--src,
.search-form :deep(.search-ctl--src.el-input),
.search-form :deep(.search-ctl--src.el-select) {
  width: 160px;
}
.search-date-row {
  display: inline-flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 0;
}
.search-date-row :deep(.el-form-item) {
  margin: 0 10px 0 0;
  display: inline-flex;
  align-items: center;
}
.search-date-row :deep(.el-form-item__content) {
  display: inline-flex;
  align-items: center;
  line-height: 32px;
}
.search-ctl--date,
.search-form :deep(.search-ctl--date.el-input),
.search-form :deep(.search-ctl--date.el-select),
.search-form :deep(.search-ctl--date.el-date-editor) {
  width: 138px;
}
.action-box {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 10px 12px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
}
.detail-box {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
  overflow: hidden;
}
.detail-table-wrap {
  flex: 1;
  min-height: 0;
  padding: 0;
  overflow: hidden;
}
.detail-table-wrap :deep(.el-table__inner-wrapper),
.detail-table-wrap :deep(.el-table__body-wrapper),
.detail-table-wrap :deep(.el-scrollbar__wrap) {
  overflow-x: auto !important;
}
/* 仅加粗底部横向滚动条为黑色；纵向宽度不改 */
.detail-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar,
.detail-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar {
  height: 16px;
}
.detail-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar-track,
.detail-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar-track {
  background: #e8e8e8;
  border-radius: 8px;
}
.detail-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar-thumb,
.detail-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar-thumb {
  border-radius: 8px;
  background: #333;
}
.detail-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar-thumb:hover,
.detail-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar-thumb:hover {
  background: #000;
}
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal) {
  height: 14px !important;
  opacity: 1 !important;
}
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal .el-scrollbar__thumb) {
  border-radius: 7px;
  background: #333;
  transition: background 0.15s ease;
}
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal:hover .el-scrollbar__thumb),
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal .el-scrollbar__thumb:hover) {
  background: #000;
}
.detail-table :deep(.el-table__header th.el-table__cell) {
  background: #d6e4ff !important;
  color: #1f2a37;
  font-weight: 700;
  border-right: 1px solid #adc6ff !important;
  border-bottom: 1px solid #91caff !important;
}
.detail-table :deep(.el-table-column--selection .cell) {
  display: flex;
  justify-content: center;
  align-items: center;
  padding-left: 0;
  padding-right: 0;
}
.detail-table :deep(.el-table__header th.el-table__cell:last-child) {
  border-right: none !important;
}
.detail-table :deep(.el-table__body td.el-table__cell) {
  border-right: 1px solid #eef1f5;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell),
.detail-table :deep(.el-table__fixed .el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__fixed .el-table__body tr.hover-row > td.el-table__cell),
.detail-table :deep(.el-table__fixed-right .el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__fixed-right .el-table__body tr.hover-row > td.el-table__cell) {
  background: #d6eaff !important;
  color: #0b5f8a !important;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell .cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell .cell),
.detail-table :deep(.el-table__fixed .el-table__body tr:hover > td.el-table__cell .cell),
.detail-table :deep(.el-table__fixed .el-table__body tr.hover-row > td.el-table__cell .cell),
.detail-table :deep(.el-table__fixed-right .el-table__body tr:hover > td.el-table__cell .cell),
.detail-table :deep(.el-table__fixed-right .el-table__body tr.hover-row > td.el-table__cell .cell) {
  color: #0b5f8a !important;
}
.detail-table :deep(.el-table__body tr:hover .el-button),
.detail-table :deep(.el-table__body tr.hover-row .el-button) {
  color: #087ea4 !important;
}
.detail-table :deep(.el-table__body tr:hover .prio),
.detail-table :deep(.el-table__body tr.hover-row .prio) {
  color: inherit;
}
.detail-table :deep(.el-table__body tr:hover .prio.high),
.detail-table :deep(.el-table__body tr.hover-row .prio.high) {
  color: #c41d4a !important;
}
.detail-pager {
  flex-shrink: 0;
  padding: 8px 12px;
  border-top: 1px solid #eef1f5;
  display: flex;
  justify-content: flex-end;
}
/* 比当前 small 略大一点 */
.detail-pager :deep(.el-pagination) {
  --el-pagination-font-size: 13px;
  --el-pagination-button-width: 30px;
  --el-pagination-button-height: 30px;
}
.detail-pager :deep(.el-pagination__total),
.detail-pager :deep(.el-pagination__sizes) {
  font-size: 13px;
}
.detail-pager :deep(.el-pagination__sizes .el-select .el-select__wrapper) {
  min-height: 30px;
  font-size: 13px;
}
.detail-pager :deep(.el-pager li) {
  min-width: 30px;
  height: 30px;
  line-height: 30px;
  font-size: 13px;
}
.detail-pager :deep(.btn-prev),
.detail-pager :deep(.btn-next) {
  width: 30px;
  height: 30px;
}
.prio.high { color: #e11d48; font-weight: 600; }
.prio.normal { color: #595959; }
.prio.low { color: #8c8c8c; }
</style>
