<template>
  <div class="page clinical-page">
    <div class="clinical-panel">
      <div class="query-tob">
        <el-radio-group v-model="viewMode" size="default">
          <el-radio-button value="summary">汇总表</el-radio-button>
          <el-radio-button value="detail">明细表</el-radio-button>
        </el-radio-group>
      </div>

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
            <el-form-item label="包名称">
              <el-input v-model="query.packName" clearable placeholder="包模板名称 / 包条码" class="search-ctl search-ctl--bill" @keyup.enter="search" />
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
                <el-option label="未提交" value="draft" />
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

      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table
            v-if="viewMode === 'summary'"
            v-loading="loading"
            :data="pagedSummary"
            border
            height="100%"
            class="detail-table"
            empty-text="暂无领用汇总"
            @selection-change="onSummarySelectionChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
            <el-table-column type="index" label="序号" width="64" align="center" :index="summaryIndex" fixed />
            <el-table-column prop="templateCode" label="包模板编码" min-width="120" show-overflow-tooltip />
            <el-table-column prop="templateName" label="包模板名称" min-width="140" show-overflow-tooltip />
            <el-table-column prop="packSpec" label="包装规格" min-width="110" show-overflow-tooltip />
            <el-table-column prop="sterMethod" label="灭菌方式" width="100" align="center" />
            <el-table-column prop="issueQty" label="领用数量" width="96" align="center" />
            <el-table-column prop="returnQty" label="退回数量" width="96" align="center" />
            <el-table-column prop="netQty" label="净领用数量" width="108" align="center" />
            <el-table-column label="领用金额(元)" width="120" align="right" header-align="center">
              <template #default="{ row }">{{ formatAmount(row.amount) }}</template>
            </el-table-column>
            <el-table-column label="占科室领用比例" width="130" align="center">
              <template #default="{ row }">{{ formatRatio(row.ratio) }}</template>
            </el-table-column>
          </el-table>

          <el-table
            v-else
            v-loading="loading"
            :data="pagedDetail"
            border
            height="100%"
            class="detail-table"
            empty-text="暂无领用明细"
            @selection-change="onDetailSelectionChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
            <el-table-column type="index" label="序号" width="64" align="center" :index="detailIndex" fixed />
            <el-table-column prop="billNo" label="申领单号" min-width="150" show-overflow-tooltip />
            <el-table-column prop="applyDate" label="申领日期" width="120" align="center" />
            <el-table-column prop="applyType" label="申领类型" width="96" align="center" />
            <el-table-column prop="barcode" label="包条码" min-width="140" show-overflow-tooltip />
            <el-table-column prop="templateName" label="包模板名称" min-width="140" show-overflow-tooltip />
            <el-table-column prop="sterBatch" label="灭菌批次" min-width="140" show-overflow-tooltip />
            <el-table-column prop="expireDate" label="失效日期" width="120" align="center" />
            <el-table-column prop="qty" label="数量" width="72" align="center" />
            <el-table-column prop="distDate" label="发放日期" width="120" align="center" />
            <el-table-column prop="receiveDate" label="签收日期" width="120" align="center" />
            <el-table-column prop="receiverName" label="签收人" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="statusLabel" label="单据状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="statusType(row.billStatus)" size="small" effect="light">{{ row.statusLabel }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div class="detail-pager">
          <el-pagination
            v-if="viewMode === 'summary'"
            v-model:current-page="summaryPage"
            v-model:page-size="summaryPageSize"
            :total="filteredSummary.length"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            background
          />
          <el-pagination
            v-else
            v-model:current-page="detailPage"
            v-model:page-size="detailPageSize"
            :total="filteredDetail.length"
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
import { computed, onActivated, onMounted, reactive, ref } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import http from '../api'
import { ElMessage } from 'element-plus'

const depts = ref([])
const loading = ref(false)
const viewMode = ref('summary')
const detailRows = ref([])
const summaryMeta = ref([])
const detailSelected = ref([])
const summarySelected = ref([])
const detailPage = ref(1)
const detailPageSize = ref(10)
const summaryPage = ref(1)
const summaryPageSize = ref(10)

const query = reactive({
  deptId: '',
  billNo: '',
  packName: '',
  status: '',
  dateFrom: '',
  dateTo: ''
})
const appliedQuery = reactive({ ...query })

function mapBillStatus(raw) {
  const s = String(raw || '')
  if (s === 'draft') return 'draft'
  if (s === 'submitted' || s === 'pending') return 'pending'
  if (s === 'partial') return 'partial'
  if (s === 'closed' || s === 'done') return 'done'
  if (s === 'voided' || s === 'cancelled') return 'voided'
  return s || 'draft'
}
function statusType(raw) {
  const s = mapBillStatus(raw)
  if (s === 'draft') return 'info'
  if (s === 'pending') return 'warning'
  if (s === 'partial') return ''
  if (s === 'done') return 'success'
  if (s === 'voided') return 'danger'
  return ''
}
function formatAmount(v) {
  const n = Number(v || 0)
  return Number.isFinite(n) ? n.toFixed(2) : '0.00'
}
function formatRatio(v) {
  const n = Number(v || 0)
  return `${Number.isFinite(n) ? n.toFixed(2) : '0.00'}%`
}

const filteredDetail = computed(() => {
  const q = appliedQuery
  return detailRows.value.filter((r) => {
    if (q.deptId && r.deptId && r.deptId !== q.deptId) return false
    if (q.billNo && !(r.billNo || '').includes(q.billNo.trim())) return false
    if (q.packName) {
      const kw = q.packName.trim()
      if (!(r.templateName || '').includes(kw) && !(r.barcode || '').includes(kw) && !(r.templateCode || '').includes(kw)) return false
    }
    if (q.status && mapBillStatus(r.billStatus) !== q.status) return false
    if (q.dateFrom && r.applyDate && r.applyDate < q.dateFrom) return false
    if (q.dateTo && r.applyDate && r.applyDate > q.dateTo) return false
    return true
  })
})
const filteredSummary = computed(() => {
  const meta = new Map((summaryMeta.value || []).map((s) => [s.templateId, s]))
  const grouped = new Map()
  for (const row of filteredDetail.value) {
    if (!row.templateId) continue
    const hit = grouped.get(row.templateId) || {
      ...(meta.get(row.templateId) || {}),
      id: row.templateId,
      templateId: row.templateId,
      templateCode: row.templateCode || meta.get(row.templateId)?.templateCode || '',
      templateName: row.templateName || meta.get(row.templateId)?.templateName || '',
      packSpec: meta.get(row.templateId)?.packSpec || '',
      sterMethod: meta.get(row.templateId)?.sterMethod || '',
      issueQty: 0,
      returnQty: Number(meta.get(row.templateId)?.returnQty || 0),
      unitPrice: Number(meta.get(row.templateId)?.unitPrice || 0)
    }
    if (row.barcode) hit.issueQty += Number(row.qty || 1)
    grouped.set(row.templateId, hit)
  }
  const q = appliedQuery
  let list = [...grouped.values()]
  if (q.packName) {
    const kw = q.packName.trim()
    list = list.filter((r) => (r.templateName || '').includes(kw) || (r.templateCode || '').includes(kw))
  }
  let totalNet = 0
  for (const row of list) {
    row.netQty = Math.max(Number(row.issueQty || 0) - Number(row.returnQty || 0), 0)
    row.amount = Number((Number(row.unitPrice || 0) * row.netQty).toFixed(2))
    totalNet += row.netQty
  }
  for (const row of list) {
    row.ratio = totalNet <= 0 ? 0 : Number(((row.netQty * 100) / totalNet).toFixed(2))
  }
  return list
})
const pagedDetail = computed(() => {
  const start = (detailPage.value - 1) * detailPageSize.value
  return filteredDetail.value.slice(start, start + detailPageSize.value)
})
const pagedSummary = computed(() => {
  const start = (summaryPage.value - 1) * summaryPageSize.value
  return filteredSummary.value.slice(start, start + summaryPageSize.value)
})
function detailIndex(i) {
  return (detailPage.value - 1) * detailPageSize.value + i + 1
}
function summaryIndex(i) {
  return (summaryPage.value - 1) * summaryPageSize.value + i + 1
}
function search() {
  Object.assign(appliedQuery, query)
  detailPage.value = 1
  summaryPage.value = 1
}
function resetQuery() {
  query.deptId = ''
  query.billNo = ''
  query.packName = ''
  query.status = ''
  query.dateFrom = ''
  query.dateTo = ''
  search()
}
function onDetailSelectionChange(list) {
  detailSelected.value = list || []
}
function onSummarySelectionChange(list) {
  summarySelected.value = list || []
}

async function loadList() {
  loading.value = true
  try {
    const data = (await http.get('/apply-query'))?.data || {}
    detailRows.value = Array.isArray(data.detail) ? data.detail : []
    summaryMeta.value = Array.isArray(data.summary) ? data.summary : []
  } catch (e) {
    detailRows.value = []
    summaryMeta.value = []
    ElMessage.error(e?.message || '领用查询加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  try {
    depts.value = (await http.get('/md/depts', { params: { size: 200 } }))?.data?.records || []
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
.clinical-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
}
.clinical-panel {
  position: relative;
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-height: 0;
  overflow: hidden;
}
.query-tob {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  padding: 0 2px;
}
.query-tob :deep(.el-radio-button__inner) {
  min-width: 88px;
  font-weight: 600;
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
.search-form :deep(.el-form-item__content) {
  line-height: 32px;
}
.search-ctl--dept { width: 220px; }
.search-ctl--bill { width: 200px; }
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
</style>
