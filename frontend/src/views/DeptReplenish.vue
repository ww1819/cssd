<template>
  <div class="page replenish-page">
    <div ref="panelRef" class="replenish-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="科室">
              <el-select v-model="query.deptId" clearable filterable placeholder="全部科室" class="search-ctl search-ctl--dept">
                <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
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
          </div>
          <div class="search-date-row">
            <el-form-item label="日期:">
              <el-date-picker v-model="query.dateFrom" type="date" placeholder="开始日期" value-format="YYYY-MM-DD" class="search-ctl search-ctl--date" />
            </el-form-item>
            <el-form-item label="止:">
              <el-date-picker v-model="query.dateTo" type="date" placeholder="结束日期" value-format="YYYY-MM-DD" class="search-ctl search-ctl--date" />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="query.status" clearable placeholder="全部" class="search-ctl search-ctl--date">
                <el-option label="待发放" value="pending" />
                <el-option label="部分发放" value="partial" />
                <el-option label="已发放" value="done" />
                <el-option label="作废" value="voided" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="action-box">
        <el-button :icon="Refresh" @click="loadList">刷新</el-button>
      </div>

      <el-dialog
        v-model="viewVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="panelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="replenish-dialog-modal"
        class="add-item-dialog"
        @opened="layoutViewTables"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">查看科室补货申请</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="viewVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main">
          <div class="add-search-box">
            <el-form :inline="true" class="add-form-grid add-form-grid--row" @submit.prevent>
              <el-form-item label="单据状态" class="add-form-status">
                <el-tag :type="statusType(viewBill.status)" size="default" effect="light" class="bill-status-tag">
                  {{ statusLabel(viewBill.status) }}
                </el-tag>
              </el-form-item>
              <el-form-item label="单号">
                <el-input :model-value="viewBill.billNo" disabled class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="科室">
                <el-input :model-value="viewBill.deptName" disabled class="add-field add-field--dept" />
              </el-form-item>
              <el-form-item label="申领来源">
                <el-input :model-value="viewBill.applySourceLabel" disabled class="add-field add-field--src" />
              </el-form-item>
              <el-form-item label="申领类型">
                <el-input :model-value="viewBill.priorityLabel" disabled class="add-field add-field--src" />
              </el-form-item>
              <el-form-item label="手术台次">
                <el-input :model-value="viewBill.sessionNo" disabled class="add-field add-field--staff" />
              </el-form-item>
              <el-form-item label="手术日期">
                <el-input :model-value="viewBill.surgeryDate" disabled class="add-field add-field--date" />
              </el-form-item>
              <el-form-item label="联系电话">
                <el-input :model-value="viewBill.contactPhone" disabled class="add-field add-field--dept" />
              </el-form-item>
              <el-form-item label="预计使用日期">
                <el-input :model-value="viewBill.needDate" disabled class="add-field add-field--date" />
              </el-form-item>
              <el-form-item label="数量">
                <el-input :model-value="String(viewBill.qty || '')" disabled class="add-field add-field--qty" />
              </el-form-item>
              <el-form-item label="申请人">
                <el-input :model-value="viewBill.applicantName || viewBill.createdByName" disabled class="add-field add-field--staff" />
              </el-form-item>
              <el-form-item label="备注">
                <el-input :model-value="viewBill.remark" disabled class="add-field-remark" />
              </el-form-item>
            </el-form>
          </div>
          <div ref="billSplitRef" class="pack-cfg-body bill-detail-body bill-split-body">
            <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill" :style="billLeftPaneStyle">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="itemTableRef"
                  :data="viewItems"
                  border
                  height="100%"
                  class="detail-table add-draft-table"
                  empty-text="暂无申请明细"
                  highlight-current-row
                  @current-change="onItemCurrentChange"
                >
                  <el-table-column prop="templateCode" label="包编码" min-width="110" show-overflow-tooltip />
                  <el-table-column prop="templateName" label="包名称" min-width="140" show-overflow-tooltip />
                  <el-table-column prop="qty" label="申领数量" width="96" align="center" />
                  <el-table-column prop="distQty" label="已发数量" width="96" align="center" />
                </el-table>
              </div>
            </div>
            <div class="bill-split-handle" title="左右拖动调整宽度" @mousedown.prevent="onBillSplitDown"></div>
            <div class="pack-cfg-main">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="productTableRef"
                  :data="activeProducts"
                  border
                  height="100%"
                  class="detail-table add-draft-table"
                  empty-text="请选择左侧包查看明细"
                >
                  <el-table-column type="index" label="序号" width="64" align="center" />
                  <el-table-column prop="instrumentCode" label="产品编码" min-width="110" show-overflow-tooltip />
                  <el-table-column prop="instrumentName" label="产品名称" min-width="130" show-overflow-tooltip />
                  <el-table-column prop="spec" label="规格" min-width="90" show-overflow-tooltip />
                  <el-table-column prop="model" label="型号" min-width="90" show-overflow-tooltip />
                  <el-table-column prop="unitName" label="单位" width="70" align="center" show-overflow-tooltip />
                  <el-table-column prop="qty" label="数量" width="70" align="center" />
                  <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" show-overflow-tooltip />
                </el-table>
              </div>
            </div>
          </div>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button @click="viewVisible = false">关闭</el-button>
          </div>
        </template>
      </el-dialog>

      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table
            v-loading="loading"
            :data="pagedRows"
            border
            height="100%"
            class="detail-table"
            empty-text="暂无已提交的科室申领单"
            @sort-change="onSortChange"
          >
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" fixed />
            <el-table-column prop="billNo" label="单号" min-width="150" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="deptName" label="申请科室" min-width="120" show-overflow-tooltip />
            <el-table-column prop="applySourceLabel" label="申领来源" min-width="100" align="center" />
            <el-table-column prop="templateName" label="包模板" min-width="140" show-overflow-tooltip />
            <el-table-column prop="qty" label="申领数量" width="96" align="center" />
            <el-table-column prop="distQty" label="已发数量" width="96" align="center" />
            <el-table-column prop="sessionNo" label="台次" width="88" align="center" />
            <el-table-column prop="createdByName" label="制单人" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="createdAt" label="制单日期" width="120" align="center" />
            <el-table-column prop="status" label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)" size="small" effect="light">{{ statusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="surgeryCancelLabel" label="手术取消" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.surgeryCancelFlag ? 'danger' : 'info'" size="small" effect="light">{{ row.surgeryCancelLabel }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="urgentLabel" label="加急" width="88" align="center">
              <template #default="{ row }">
                <el-tag :type="row.urgentFlag ? 'warning' : 'info'" size="small" effect="light">{{ row.urgentLabel }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="submittedByName" label="提交人" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="submittedAt" label="提交日期" width="120" align="center" />
            <el-table-column prop="needDate" label="预计使用日期" width="130" align="center" />
            <el-table-column prop="surgeryDate" label="手术日期" width="120" align="center" />
            <el-table-column prop="priorityLabel" label="优先级" width="88" align="center">
              <template #default="{ row }">
                <span :class="['prio', row.priority]">{{ row.priorityLabel }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="viewRow(row)">查看</el-button>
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
import { computed, nextTick, onActivated, onMounted, reactive, ref } from 'vue'
import { Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import http from '../api'

const panelRef = ref(null)
const depts = ref([])
const rows = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const sortProp = ref('billNo')
const sortOrder = ref('')
const viewVisible = ref(false)
const viewBill = ref({})
const viewItems = ref([])
const activeItem = ref(null)
const itemTableRef = ref(null)
const productTableRef = ref(null)
const billSplitRef = ref(null)
const billLeftWidth = ref(620)

function defaultDateRange() {
  const to = new Date()
  const from = new Date()
  from.setDate(from.getDate() - 5)
  const fmt = (d) => {
    const m = String(d.getMonth() + 1).padStart(2, '0')
    const day = String(d.getDate()).padStart(2, '0')
    return `${d.getFullYear()}-${m}-${day}`
  }
  return { dateFrom: fmt(from), dateTo: fmt(to) }
}

const dates = defaultDateRange()
const query = reactive({
  deptId: '',
  billNo: '',
  applySource: '',
  status: '',
  dateFrom: dates.dateFrom,
  dateTo: dates.dateTo
})
const appliedQuery = reactive({ ...query })

const sourceMap = { dept: '科室申领', surgery: '手术申领', his: 'HIS同步' }
const statusMap = { pending: '待发放', partial: '部分发放', done: '已发放', voided: '作废' }
const priorityMap = { high: '加急', normal: '普通', low: '低' }

function statusLabel(s) {
  return statusMap[s] || s
}
function statusType(s) {
  if (s === 'pending') return 'warning'
  if (s === 'partial') return 'primary'
  if (s === 'done') return 'success'
  if (s === 'voided') return 'danger'
  return ''
}
function mapBillStatus(raw) {
  const s = String(raw || '')
  if (s === 'submitted' || s === 'pending') return 'pending'
  if (s === 'partial') return 'partial'
  if (s === 'closed' || s === 'done') return 'done'
  if (s === 'voided' || s === 'cancelled') return 'voided'
  return s
}

const filteredRows = computed(() => {
  const q = appliedQuery
  return rows.value.filter((r) => {
    if (q.deptId && r.deptId !== q.deptId) return false
    if (q.billNo && !(r.billNo || '').includes(q.billNo.trim())) return false
    if (q.applySource && r.applySource !== q.applySource) return false
    if (q.status && r.status !== q.status) return false
    const d = r.submittedAt || r.createdAt || ''
    if (q.dateFrom && d && d < q.dateFrom) return false
    if (q.dateTo && d && d > q.dateTo) return false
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

const activeProducts = computed(() => activeItem.value?.products || [])
const billLeftPaneStyle = computed(() => ({
  width: billLeftWidth.value + 'px',
  flex: '0 0 ' + billLeftWidth.value + 'px'
}))

function rowIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}

function onSortChange({ prop, order }) {
  sortProp.value = prop || 'billNo'
  sortOrder.value = order || ''
  page.value = 1
}

function search() {
  Object.assign(appliedQuery, query)
  page.value = 1
}

function resetQuery() {
  const next = defaultDateRange()
  query.deptId = ''
  query.billNo = ''
  query.applySource = ''
  query.status = ''
  query.dateFrom = next.dateFrom
  query.dateTo = next.dateTo
  search()
}

async function loadTemplateDetail(templateId) {
  if (!templateId) return []
  try {
    const data = (await http.get('/md/templates/' + templateId))?.data || {}
    return (data.items || []).map((it) => ({
      instrumentCode: it.instrumentCode || '',
      instrumentName: it.instrumentName || '',
      spec: it.spec || '',
      model: it.model || '',
      unitName: it.unitName || '',
      qty: Number(it.qty || 1),
      manufacturerName: it.manufacturerName || ''
    }))
  } catch {
    return []
  }
}

async function loadList() {
  loading.value = true
  try {
    const records = (await http.get('/apply', { params: { page: 1, size: 200 } }))?.data?.records || []
    const mapped = []
    for (const r of records) {
      if (r.warehouseId) continue
      const status = mapBillStatus(r.billStatus || r.status)
      if (!status || status === 'draft') continue
      let items = []
      try {
        items = (await http.get('/apply/' + r.id + '/items'))?.data || []
      } catch {
        items = []
      }
      const qty = items.reduce((sum, it) => sum + Number(it.qty || 0), 0)
      const distQty = items.reduce((sum, it) => sum + Number(it.distQty || 0), 0)
      mapped.push({
        id: r.id,
        billNo: r.billNo || '',
        deptId: r.deptId || '',
        deptName: r.deptName || '',
        applySource: r.applyType || 'dept',
        applySourceLabel: sourceMap[r.applyType] || '科室申领',
        templateName: items.map((it) => it.templateName).filter(Boolean).join('、'),
        qty,
        distQty,
        sessionNo: r.surgeryCode || '-',
        status,
        createdByName: r.createdByName || r.applicantName || '',
        createdAt: (r.createdAt || '').toString().slice(0, 10),
        submittedByName: r.applicantName || r.submittedByName || r.createdByName || '',
        submittedAt: (r.submittedAt || '').toString().slice(0, 10),
        needDate: (r.needAt || '').toString().slice(0, 10),
        surgeryDate: (r.surgeryDate || '').toString().slice(0, 10),
        contactPhone: r.contactPhone || '',
        remark: r.remark || '',
        applicantName: r.applicantName || '',
        priority: r.urgentFlag ? 'high' : 'normal',
        priorityLabel: r.urgentFlag ? '加急' : (priorityMap[r.priority] || '普通'),
        urgentFlag: r.urgentFlag ? 1 : 0,
        urgentLabel: r.urgentFlag ? '加急' : '正常',
        surgeryCancelFlag: Number(r.surgeryCancelFlag) === 1 ? 1 : 0,
        surgeryCancelLabel: Number(r.surgeryCancelFlag) === 1 ? '手术取消' : '正常',
        items
      })
    }
    rows.value = mapped
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '科室补货申请加载失败')
  } finally {
    loading.value = false
  }
}

async function viewRow(row) {
  viewBill.value = row || {}
  const next = []
  for (const it of row.items || []) {
    next.push({
      ...it,
      products: await loadTemplateDetail(it.templateId)
    })
  }
  viewItems.value = next
  activeItem.value = next[0] || null
  viewVisible.value = true
  await nextTick()
  itemTableRef.value?.setCurrentRow?.(activeItem.value)
}

function onItemCurrentChange(row) {
  activeItem.value = row || null
}

function layoutViewTables() {
  nextTick(() => {
    itemTableRef.value?.doLayout?.()
    productTableRef.value?.doLayout?.()
  })
}

function onBillSplitDown(ev) {
  const startX = ev.clientX
  const startW = billLeftWidth.value
  const wrap = billSplitRef.value
  const maxW = Math.max(360, (wrap?.clientWidth || 900) - 280)
  const onMove = (e) => {
    billLeftWidth.value = Math.min(maxW, Math.max(320, startW + e.clientX - startX))
  }
  const onUp = () => {
    window.removeEventListener('mousemove', onMove)
    window.removeEventListener('mouseup', onUp)
    layoutViewTables()
  }
  window.addEventListener('mousemove', onMove)
  window.addEventListener('mouseup', onUp)
}

onMounted(async () => {
  try {
    depts.value = (await http.get('/md/depts', { params: { size: 200 } })).data.records || []
  } catch {
    depts.value = []
  }
  search()
  await loadList()
})

onActivated(() => {
  loadList()
})
</script>

<style scoped>
.replenish-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
}
.replenish-panel {
  position: relative;
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-height: 0;
  overflow: hidden;
}
.search-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 10px 12px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
  box-sizing: border-box;
}
.search-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin: 0;
  padding: 0;
}
.search-row,
.search-date-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 10px;
  width: 100%;
}
.search-form :deep(.el-form-item) {
  margin: 0;
  padding: 0;
}
.search-form :deep(.el-form-item__label) {
  padding-right: 6px;
  height: 32px;
  line-height: 32px;
}
.search-ctl--dept { width: 220px; }
.search-ctl--bill { width: 200px; }
.search-ctl--src { width: 160px; }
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
.detail-table-wrap { flex: 1; min-height: 0; overflow: hidden; }
.detail-table-wrap :deep(.el-table__inner-wrapper),
.detail-table-wrap :deep(.el-table__body-wrapper),
.detail-table-wrap :deep(.el-scrollbar__wrap) { overflow-x: auto !important; }
.detail-table :deep(.el-table__header th.el-table__cell) {
  background: #d6e4ff !important;
  color: #1f2a37;
  font-weight: 700;
  border-right: 1px solid #adc6ff !important;
  border-bottom: 1px solid #91caff !important;
}
.detail-table :deep(.el-table__body td.el-table__cell) {
  border-right: 1px solid #eef1f5;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell) {
  background: #d6eaff !important;
  color: #0b5f8a !important;
}
.detail-pager {
  flex-shrink: 0;
  padding: 8px 12px;
  border-top: 1px solid #eef1f5;
  display: flex;
  justify-content: flex-end;
}
.prio.high { color: #e11d48; font-weight: 600; }
.prio.normal { color: #595959; }
.replenish-panel :deep(.replenish-dialog-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 20 !important;
}
.replenish-panel :deep(.replenish-dialog-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: stretch !important;
  justify-content: stretch !important;
  padding: 3px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.replenish-panel :deep(.add-item-dialog.el-dialog) {
  position: relative !important;
  width: 100% !important;
  max-width: none !important;
  height: 100% !important;
  margin: 0 !important;
  padding: 0 !important;
  display: flex !important;
  flex-direction: column !important;
  overflow: hidden;
  border-radius: 6px;
}
.replenish-panel :deep(.add-item-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  flex-shrink: 0;
}
.replenish-panel :deep(.add-item-dialog .el-dialog__body) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  padding: 3px !important;
  display: flex;
  flex-direction: column;
}
.replenish-panel :deep(.add-item-dialog .el-dialog__footer) {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 8px 16px !important;
  border-top: 1px solid #e6eaf0;
}
.add-dialog-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 42px;
  padding: 0 12px 0 16px;
  background: #d9e8fb;
  border-bottom: 1px solid #c5d8f5;
}
.add-dialog-title {
  font-size: 16px;
  font-weight: 700;
  color: #1f2a37;
  line-height: 42px;
}
.add-dialog-close {
  min-width: 56px;
  height: 28px;
  border: 1px solid #ff4d4f;
  border-radius: 4px;
  background: #fff;
  color: #ff4d4f;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}
.add-dialog-main {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.add-search-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 3px;
}
.add-form-grid--row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
}
.add-form-grid--row :deep(.el-form-item) {
  margin: 2px 8px 2px 0;
}
.add-field--bill { width: 180px; }
.add-field--dept { width: 160px; }
.add-field--staff { width: 120px; }
.add-field--src { width: 140px; }
.add-field--date { width: 150px; }
.add-field--qty { width: 72px; }
.add-field-remark { width: 180px; }
.bill-status-tag {
  min-width: 64px;
  justify-content: center;
  height: 32px;
}
.add-dialog-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  border: 1px solid #e6eaf0;
  border-radius: 4px;
}
.add-dialog-ft {
  display: flex;
  justify-content: center;
  width: 100%;
}
.pack-cfg-body {
  flex: 1;
  min-height: 0;
  display: flex;
  overflow: hidden;
}
.bill-split-body { gap: 0; align-items: stretch; }
.bill-detail-body { flex: 1; min-height: 0; align-items: stretch; }
.pack-cfg-tree-pane {
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  overflow: hidden;
  box-sizing: border-box;
}
.pack-cfg-tree-pane--bill {
  width: 620px;
  flex: 0 0 620px;
  max-width: none;
  align-self: stretch;
  min-height: 0;
}
.pack-cfg-main {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  overflow: hidden;
  align-self: stretch;
}
.bill-split-handle {
  flex: 0 0 6px;
  width: 6px;
  align-self: stretch;
  cursor: col-resize;
  position: relative;
  background: transparent;
}
.bill-split-handle::after {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 2px;
  width: 2px;
  background: #d7dee8;
  border-radius: 1px;
}
.bill-split-handle:hover::after,
.bill-split-handle:active::after {
  background: #409eff;
}
</style>
