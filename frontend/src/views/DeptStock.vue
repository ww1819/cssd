<template>
  <div class="page dept-stock-page">
    <div ref="panelRef" class="dept-stock-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="包名称">
              <el-input v-model="query.packName" clearable placeholder="包名称" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="所在库位">
              <el-select v-model="query.location" clearable filterable placeholder="全部" class="search-ctl">
                <el-option v-for="loc in locationOptions" :key="loc" :label="loc" :value="loc" />
              </el-select>
            </el-form-item>
            <el-form-item label="是否植入物">
              <el-select v-model="query.implant" clearable placeholder="全部" class="search-ctl search-ctl--sm">
                <el-option label="是" value="1" />
                <el-option label="否" value="0" />
              </el-select>
            </el-form-item>
            <el-form-item label="库存状态">
              <el-select v-model="query.status" clearable placeholder="全部" class="search-ctl">
                <el-option label="正常" value="normal" />
                <el-option label="低于安全库存" value="low" />
                <el-option label="近效期预警" value="soon" />
                <el-option label="已隔离" value="isolated" />
                <el-option label="失效" value="expired" />
              </el-select>
            </el-form-item>
            <el-form-item label="失效日期">
              <el-date-picker
                v-model="query.expireDate"
                type="date"
                placeholder="失效日期"
                value-format="YYYY-MM-DD"
                class="search-ctl"
              />
            </el-form-item>
            <el-form-item label="失效">
              <el-select v-model="query.expired" clearable placeholder="全部" class="search-ctl search-ctl--sm">
                <el-option label="未失效" value="0" />
                <el-option label="已失效" value="1" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="search">搜索</el-button>
              <el-button @click="resetQuery">重置</el-button>
              <el-button type="primary" @click="reload">刷新库存</el-button>
              <el-button @click="exportRows">导出</el-button>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="kpi-row">
        <div class="kpi-card">
          <div class="kpi-icon kpi-icon--blue"><el-icon :size="18"><Box /></el-icon></div>
          <div>
            <div class="kpi-label">当前在库</div>
            <div class="kpi-value kpi-value--blue">{{ kpi.total }}</div>
          </div>
        </div>
        <div class="kpi-card">
          <div class="kpi-icon kpi-icon--orange"><el-icon :size="18"><WarningFilled /></el-icon></div>
          <div>
            <div class="kpi-label">低于安全库存</div>
            <div class="kpi-value kpi-value--orange">{{ kpi.low }}</div>
          </div>
        </div>
        <div class="kpi-card">
          <div class="kpi-icon kpi-icon--red"><el-icon :size="18"><Warning /></el-icon></div>
          <div>
            <div class="kpi-label">近效期预警</div>
            <div class="kpi-value kpi-value--red">{{ kpi.soon }}</div>
          </div>
        </div>
        <div class="kpi-card">
          <div class="kpi-icon kpi-icon--gray"><el-icon :size="18"><Lock /></el-icon></div>
          <div>
            <div class="kpi-label">已隔离</div>
            <div class="kpi-value kpi-value--gray">{{ kpi.isolated }}</div>
          </div>
        </div>
      </div>

      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table
            v-loading="loading"
            :data="pagedRows"
            border
            height="100%"
            class="detail-table"
            empty-text="暂无科室二级库库存"
            row-key="key"
            :row-class-name="rowClassName"
            @selection-change="onSelectionChange"
            @sort-change="onSortChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" fixed />
            <el-table-column prop="templateName" label="包名称" min-width="130" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="templateCode" label="包编码" min-width="110" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="spec" label="规格" min-width="90" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="location" label="所在库位" min-width="110" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="batchNo" label="批次号" min-width="150" show-overflow-tooltip />
            <el-table-column prop="expireDate" label="失效日期" min-width="110" align="center" />
            <el-table-column prop="stockQty" label="当前库存" width="90" align="center" />
            <el-table-column prop="safetyQty" label="安全库存" width="90" align="center" />
            <el-table-column prop="applyQty" label="可申领数量" width="100" align="center" />
            <el-table-column label="是否植入物" width="100" align="center">
              <template #default="{ row }">
                <el-tag v-if="row.implant" type="danger" size="small" effect="light">是</el-tag>
                <span v-else>否</span>
              </template>
            </el-table-column>
            <el-table-column label="库存状态" min-width="120" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="light" :type="statusTagType(row.status)">{{ statusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openDetail(row)">查看明细</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div class="detail-pager">
          <el-pagination
            v-model:current-page="page"
            v-model:page-size="pageSize"
            :total="filteredRows.length"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            background
          />
        </div>
      </div>

      <el-dialog
        v-model="detailVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="panelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="dept-stock-dialog-modal"
        class="add-item-dialog"
        @opened="layoutDetailTables"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">库存明细 — {{ detailRow?.templateName || '' }}</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="detailVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main">
          <div ref="detailSplitRef" class="pack-cfg-body bill-detail-body bill-split-body">
            <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill" :style="detailLeftPaneStyle">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="packTableRef"
                  :data="detailRow?.packs || []"
                  border
                  height="100%"
                  class="detail-table"
                  empty-text="暂无包明细"
                  highlight-current-row
                >
                  <el-table-column type="index" label="序号" width="64" align="center" />
                  <el-table-column prop="barcode" label="包条码" min-width="150" show-overflow-tooltip />
                  <el-table-column prop="locDeptName" label="科室" min-width="110" show-overflow-tooltip />
                  <el-table-column prop="expireDate" label="失效日期" width="110" align="center" />
                  <el-table-column label="状态" width="90" align="center">
                    <template #default="{ row }">{{ packStatusLabel(row) }}</template>
                  </el-table-column>
                </el-table>
              </div>
            </div>
            <div class="bill-split-handle" title="左右拖动调整宽度" @mousedown.prevent="onDetailSplitDown"></div>
            <div class="pack-cfg-main">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="productTableRef"
                  v-loading="detailLoading"
                  :data="detailProducts"
                  border
                  height="100%"
                  class="detail-table"
                  empty-text="暂无包内明细"
                >
                  <el-table-column type="index" label="序号" width="64" align="center" />
                  <el-table-column prop="instrumentCode" label="产品编码" min-width="110" show-overflow-tooltip />
                  <el-table-column prop="instrumentName" label="产品名称" min-width="130" show-overflow-tooltip />
                  <el-table-column prop="spec" label="规格" min-width="90" show-overflow-tooltip />
                  <el-table-column prop="model" label="型号" min-width="90" show-overflow-tooltip />
                  <el-table-column prop="qty" label="数量" width="70" align="center" />
                </el-table>
              </div>
            </div>
          </div>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button @click="detailVisible = false">关闭</el-button>
          </div>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { Box, Lock, Warning, WarningFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as XLSX from 'xlsx'
import http from '../api'

const panelRef = ref(null)
const loading = ref(false)
const packs = ref([])
const templates = ref([])
const warnDays = ref(7)
const page = ref(1)
const pageSize = ref(10)
const sortProp = ref('')
const sortOrder = ref('')
const selectedRows = ref([])
const detailVisible = ref(false)
const detailRow = ref(null)
const detailProducts = ref([])
const detailLoading = ref(false)
const packTableRef = ref(null)
const productTableRef = ref(null)
const detailSplitRef = ref(null)
const detailLeftWidth = ref(620)
const detailLeftPaneStyle = computed(() => ({
  width: detailLeftWidth.value + 'px',
  flex: '0 0 ' + detailLeftWidth.value + 'px'
}))

const query = reactive({
  packName: '',
  location: '',
  implant: '',
  status: '',
  expireDate: '',
  expired: ''
})
const appliedQuery = reactive({ ...query })

const packCategoryMap = {
  cssd_set: '标准包',
  or_set: '手术室包',
  loan: '寄消包',
  external: '外来器械包',
  once: '一次性',
  instrument: '标准包',
  dressing: '敷料包'
}

function todayKey() {
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}
function addDaysKey(days) {
  const d = new Date()
  d.setDate(d.getDate() + days)
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}
function formatDate(v) {
  return String(v || '').slice(0, 10)
}
function formatSpec(row) {
  const cat = String(row?.packCategory || '').trim()
  return packCategoryMap[cat] || cat || '标准包'
}
function isIsolated(row) {
  return Number(row?.isolateFlag) === 1
}
function isExpired(row) {
  const exp = formatDate(row?.expireDate)
  return !!(exp && exp < todayKey())
}
function isExpireSoon(row) {
  const exp = formatDate(row?.expireDate)
  if (!exp || isExpired(row) || isIsolated(row)) return false
  return exp <= addDaysKey(warnDays.value)
}
function packStatusLabel(row) {
  if (isIsolated(row)) return '已隔离'
  if (isExpired(row)) return '失效'
  if (isExpireSoon(row)) return '近效期预警'
  return '正常'
}
function statusLabel(s) {
  if (s === 'low') return '低于安全库存'
  if (s === 'soon') return '近效期预警'
  if (s === 'isolated') return '已隔离'
  if (s === 'expired') return '失效'
  return '正常'
}
function statusTagType(s) {
  if (s === 'low') return 'danger'
  if (s === 'soon') return 'warning'
  if (s === 'isolated') return 'info'
  if (s === 'expired') return 'danger'
  return 'success'
}

const templateMap = computed(() => {
  const map = new Map()
  for (const t of templates.value || []) map.set(t.id, t)
  return map
})

const groupedRows = computed(() => {
  const groups = new Map()
  for (const pack of packs.value || []) {
    const tpl = templateMap.value.get(pack.templateId) || {}
    const location = pack.locDeptName || pack.warehouseName || ''
    const expireDate = formatDate(pack.expireDate)
    const batchNo = pack.sterLoadNo || pack.distBillNo || ''
    const key = [pack.templateId || pack.templateCode || '', location, batchNo, expireDate].join('|')
    let row = groups.get(key)
    if (!row) {
      row = {
        key,
        templateId: pack.templateId || '',
        templateCode: pack.templateCode || tpl.templateCode || '',
        templateName: pack.templateName || tpl.templateName || '',
        spec: formatSpec({ packCategory: pack.packCategory || tpl.packCategory }),
        location,
        batchNo,
        expireDate,
        stockQty: 0,
        safetyQty: Number(tpl.safetyStockQty || 0),
        applyQty: 0,
        implant: Number(pack.isImplant ?? tpl.isImplant) === 1,
        isolatedQty: 0,
        expiredQty: 0,
        soonQty: 0,
        packs: []
      }
      groups.set(key, row)
    }
    row.stockQty += 1
    row.packs.push({
      ...pack,
      expireDate
    })
    if (isIsolated(pack)) row.isolatedQty += 1
    else if (isExpired(pack)) row.expiredQty += 1
    else if (isExpireSoon(pack)) row.soonQty += 1
    else row.applyQty += 1
  }
  return [...groups.values()].map((row) => {
    let status = 'normal'
    if (row.isolatedQty > 0 && row.isolatedQty === row.stockQty) status = 'isolated'
    else if (row.expiredQty > 0 && row.expiredQty === row.stockQty) status = 'expired'
    else if (row.safetyQty > 0 && row.stockQty < row.safetyQty) status = 'low'
    else if (row.soonQty > 0) status = 'soon'
    else if (row.isolatedQty > 0) status = 'isolated'
    else if (row.expiredQty > 0) status = 'expired'
    return { ...row, status }
  }).sort((a, b) => String(a.templateName).localeCompare(String(b.templateName), 'zh-CN'))
})

const locationOptions = computed(() => {
  const set = new Set()
  for (const row of groupedRows.value) {
    if (row.location) set.add(row.location)
  }
  return [...set]
})

const filteredRows = computed(() => {
  const q = appliedQuery
  return groupedRows.value.filter((row) => {
    if (q.packName && !(row.templateName || '').includes(q.packName.trim()) && !(row.templateCode || '').includes(q.packName.trim())) return false
    if (q.location && row.location !== q.location) return false
    if (q.implant === '1' && !row.implant) return false
    if (q.implant === '0' && row.implant) return false
    if (q.status && row.status !== q.status) return false
    if (q.expireDate && row.expireDate && row.expireDate > q.expireDate) return false
    if (q.expired === '1' && row.status !== 'expired' && row.expiredQty <= 0) return false
    if (q.expired === '0' && (row.status === 'expired' || row.expiredQty > 0)) return false
    return true
  })
})

const sortedRows = computed(() => {
  const list = [...filteredRows.value]
  if (!sortOrder.value || !sortProp.value) return list
  const dir = sortOrder.value === 'ascending' ? 1 : -1
  const prop = sortProp.value
  list.sort((a, b) => String(a[prop] ?? '').localeCompare(String(b[prop] ?? ''), 'zh-CN', { numeric: true }) * dir)
  return list
})

const pagedRows = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return sortedRows.value.slice(start, start + pageSize.value)
})

const kpi = computed(() => {
  const rows = groupedRows.value
  return {
    total: (packs.value || []).length,
    low: rows.filter((r) => r.safetyQty > 0 && r.stockQty < r.safetyQty).length,
    soon: (packs.value || []).filter((p) => isExpireSoon(p)).length,
    isolated: (packs.value || []).filter((p) => isIsolated(p)).length
  }
})

function rowClassName({ row }) {
  if (row.status === 'low' || row.status === 'expired') return 'stock-row--low'
  if (row.status === 'soon') return 'stock-row--soon'
  return ''
}

function rowIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}

function onSelectionChange(rows) {
  selectedRows.value = rows || []
}

function onSortChange({ prop, order }) {
  sortProp.value = prop || ''
  sortOrder.value = order || ''
  page.value = 1
}

function search() {
  Object.assign(appliedQuery, query)
  page.value = 1
}

function resetQuery() {
  query.packName = ''
  query.location = ''
  query.implant = ''
  query.status = ''
  query.expireDate = ''
  query.expired = ''
  search()
}

async function loadPagedInstances(status) {
  const size = 200
  const rows = []
  let pageNo = 1
  while (pageNo <= 50) {
    const res = await http.get('/instances', { params: { status, page: pageNo, size } })
    const records = res?.data?.records || []
    rows.push(...records)
    const total = Number(res?.data?.total || 0)
    if (rows.length >= total || records.length < size) break
    pageNo += 1
  }
  return rows
}

function isDeptStockPack(row) {
  return String(row?.status || '') === 'received' && !!(row?.locDeptId)
}

async function reload() {
  loading.value = true
  try {
    let rows = []
    try {
      rows = (await http.get('/dept/stock', { silent: true }))?.data || []
    } catch {
      rows = await loadPagedInstances('received')
    }
    packs.value = (Array.isArray(rows) ? rows : []).filter(isDeptStockPack)
  } catch (e) {
    packs.value = []
    ElMessage.error(e?.message || '科室二级库库存加载失败')
  } finally {
    loading.value = false
  }
}

async function openDetail(row) {
  detailRow.value = row
  detailProducts.value = []
  detailVisible.value = true
  if (!row?.templateId) return
  detailLoading.value = true
  try {
    const data = (await http.get('/md/templates/' + row.templateId))?.data || {}
    detailProducts.value = (data.items || []).map((it) => ({
      instrumentCode: it.instrumentCode || '',
      instrumentName: it.instrumentName || '',
      spec: it.spec || '',
      model: it.model || '',
      qty: Number(it.qty || 1)
    }))
  } catch {
    detailProducts.value = []
  } finally {
    detailLoading.value = false
  }
}

function layoutDetailTables() {
  nextTick(() => {
    packTableRef.value?.doLayout?.()
    productTableRef.value?.doLayout?.()
  })
}

function onDetailSplitDown(ev) {
  const startX = ev.clientX
  const startW = detailLeftWidth.value
  const wrap = detailSplitRef.value
  const maxW = Math.max(360, (wrap?.clientWidth || 900) - 280)
  const onMove = (e) => {
    detailLeftWidth.value = Math.min(maxW, Math.max(320, startW + e.clientX - startX))
  }
  const onUp = () => {
    window.removeEventListener('mousemove', onMove)
    window.removeEventListener('mouseup', onUp)
    layoutDetailTables()
  }
  window.addEventListener('mousemove', onMove)
  window.addEventListener('mouseup', onUp)
}

function exportRows() {
  const rows = filteredRows.value.map((row) => ({
    包名称: row.templateName,
    包编码: row.templateCode,
    规格: row.spec,
    所在库位: row.location,
    批次号: row.batchNo,
    失效日期: row.expireDate,
    当前库存: row.stockQty,
    安全库存: row.safetyQty,
    可申领数量: row.applyQty,
    是否植入物: row.implant ? '是' : '否',
    库存状态: statusLabel(row.status)
  }))
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, XLSX.utils.json_to_sheet(rows), '科室二级库库存')
  XLSX.writeFile(wb, '科室二级库库存查询.xlsx')
  ElMessage.success('已导出')
}

onMounted(async () => {
  try {
    templates.value = (await http.get('/md/templates', { params: { size: 500 } }))?.data?.records || []
  } catch {
    templates.value = []
  }
  try {
    const cfg = (await http.get('/sys/configs').catch(() => ({ data: {} })))?.data || {}
    const days = Number(cfg['expire.warn.days'])
    if (days > 0) warnDays.value = days
  } catch {
    warnDays.value = 7
  }
  search()
  await reload()
})
</script>

<style scoped>
.dept-stock-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
  background: #f5f7fa;
}
.dept-stock-panel {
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
}
.search-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.search-row {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
  gap: 8px 10px;
  width: 100%;
}
.search-form :deep(.el-form-item) {
  margin: 0;
}
.search-form :deep(.el-form-item__label) {
  padding-right: 6px;
  height: 32px;
  line-height: 32px;
}
.search-ctl,
.search-form :deep(.search-ctl.el-input),
.search-form :deep(.search-ctl.el-select),
.search-form :deep(.search-ctl.el-date-editor) {
  width: 118px;
}
.search-ctl--sm,
.search-form :deep(.search-ctl--sm.el-select) {
  width: 88px;
}
.kpi-row {
  flex-shrink: 0;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 3px;
}
.kpi-card {
  display: flex;
  align-items: center;
  gap: 12px;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
  padding: 14px 16px;
  min-height: 78px;
  box-sizing: border-box;
}
.kpi-icon {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex-shrink: 0;
}
.kpi-icon--blue { background: #3b82f6; }
.kpi-icon--orange { background: #f59e0b; }
.kpi-icon--red { background: #ef4444; }
.kpi-icon--gray { background: #94a3b8; }
.kpi-label {
  color: #64748b;
  font-size: 13px;
  line-height: 1.2;
  margin-bottom: 4px;
}
.kpi-value {
  font-size: 28px;
  font-weight: 700;
  line-height: 1.1;
}
.kpi-value--blue { color: #2563eb; }
.kpi-value--orange { color: #d97706; }
.kpi-value--red { color: #dc2626; }
.kpi-value--gray { color: #64748b; }
.detail-box {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
  overflow: hidden;
}
.detail-table-wrap { flex: 1; min-height: 0; overflow: hidden; }
.detail-table-wrap :deep(.el-table__inner-wrapper),
.detail-table-wrap :deep(.el-table__body-wrapper),
.detail-table-wrap :deep(.el-scrollbar__wrap) {
  overflow-x: auto !important;
}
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
.detail-table :deep(.el-table__body td.el-table__cell) {
  border-right: 1px solid #eef1f5;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell),
.detail-table :deep(.el-table__fixed-right .el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__fixed-right .el-table__body tr.hover-row > td.el-table__cell) {
  background: #d6eaff !important;
  color: #0b5f8a !important;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell .cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell .cell) {
  color: #0b5f8a !important;
}
.detail-table :deep(.stock-row--low > td.el-table__cell) {
  background: #fdecee !important;
}
.detail-table :deep(.stock-row--soon > td.el-table__cell) {
  background: #fff4e5 !important;
}
.detail-pager {
  flex-shrink: 0;
  padding: 8px 12px;
  border-top: 1px solid #eef1f5;
  display: flex;
  justify-content: flex-end;
}
.detail-pager :deep(.el-pagination) {
  --el-pagination-font-size: 13px;
  --el-pagination-button-width: 30px;
  --el-pagination-button-height: 30px;
}
.dept-stock-panel :deep(.dept-stock-dialog-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 20 !important;
}
.dept-stock-panel :deep(.dept-stock-dialog-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: stretch !important;
  justify-content: stretch !important;
  padding: 3px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.dept-stock-panel :deep(.add-item-dialog.el-dialog) {
  width: 100% !important;
  max-width: none !important;
  height: 100% !important;
  margin: 0 !important;
  padding: 0 !important;
  display: flex !important;
  flex-direction: column !important;
  overflow: hidden;
}
.dept-stock-panel :deep(.add-item-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
}
.dept-stock-panel :deep(.add-item-dialog .el-dialog__body) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  padding: 3px !important;
  display: flex;
  flex-direction: column;
}
.dept-stock-panel :deep(.add-item-dialog .el-dialog__footer) {
  padding: 3px !important;
  border-top: 1px solid #e6eaf0;
}
.add-dialog-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 42px;
  padding: 3px;
  background: #d9e8fb;
}
.add-dialog-title { font-size: 16px; font-weight: 700; }
.add-dialog-close {
  min-width: 56px;
  height: 28px;
  border: 1px solid #ff4d4f;
  border-radius: 4px;
  background: #fff;
  color: #ff4d4f;
  cursor: pointer;
}
.add-dialog-main {
  flex: 1;
  min-height: 0;
  display: flex;
}
.add-dialog-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  border: 1px solid #e6eaf0;
}
.add-dialog-ft { display: flex; justify-content: center; width: 100%; }
.pack-cfg-body {
  flex: 1;
  min-height: 0;
  display: flex;
  overflow: hidden;
}
.bill-split-body { gap: 0; align-items: stretch; }
.pack-cfg-tree-pane,
.pack-cfg-main {
  display: flex;
  flex-direction: column;
  min-height: 0;
  border: 1px solid #e6eaf0;
  overflow: hidden;
}
.pack-cfg-main { flex: 1; min-width: 0; }
.bill-split-handle {
  flex: 0 0 6px;
  width: 6px;
  cursor: col-resize;
  position: relative;
}
.bill-split-handle::after {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 2px;
  width: 2px;
  background: #d7dee8;
}
.bill-split-handle:hover::after,
.bill-split-handle:active::after { background: #409eff; }
</style>
