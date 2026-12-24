<template>
  <div class="page stock-page">
    <div class="stock-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="searchList">
          <div class="search-row">
            <el-form-item label="包条码">
              <el-input v-model="query.barcode" clearable placeholder="包条码" class="search-ctl" @keyup.enter="searchList" />
            </el-form-item>
            <el-form-item label="包名称">
              <el-input v-model="query.packName" clearable placeholder="包名称" class="search-ctl" @keyup.enter="searchList" />
            </el-form-item>
            <el-form-item label="灭菌锅次">
              <el-input v-model="query.sterLoadNo" clearable placeholder="灭菌锅次" class="search-ctl" @keyup.enter="searchList" />
            </el-form-item>
            <el-form-item label="灭菌器">
              <el-select v-model="query.deviceId" clearable filterable placeholder="全部" class="search-ctl">
                <el-option
                  v-for="d in devices"
                  :key="d.id"
                  :label="d.deviceName || d.deviceCode || d.deviceNo"
                  :value="d.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="query.status" clearable placeholder="全部" class="search-ctl">
                <el-option label="正常" value="normal" />
                <el-option label="近效期" value="soon" />
                <el-option label="过期" value="expired" />
                <el-option label="隔离" value="isolated" />
              </el-select>
            </el-form-item>
            <el-form-item class="search-actions">
              <el-button type="primary" :icon="Search" @click="searchList">搜索</el-button>
              <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
          </div>
          <div class="search-date-row">
            <el-form-item label="日期">
              <el-date-picker
                v-model="query.sterDate"
                type="date"
                placeholder="灭菌日期"
                value-format="YYYY-MM-DD"
                class="search-ctl"
              />
            </el-form-item>
            <el-form-item label="止:">
              <el-date-picker
                v-model="query.expireDate"
                type="date"
                placeholder="失效日期"
                value-format="YYYY-MM-DD"
                class="search-ctl"
              />
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="kpi-row">
        <div class="kpi-card">
          <div class="kpi-label">在库总数</div>
          <div class="kpi-value">{{ formatCount(kpi.total) }}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">近效期预警</div>
          <div class="kpi-value">{{ formatCount(kpi.soon) }}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">过期锁定</div>
          <div class="kpi-value">{{ formatCount(kpi.expired) }}</div>
        </div>
        <div class="kpi-card">
          <div class="kpi-label">隔离待处置</div>
          <div class="kpi-value">{{ formatCount(kpi.isolated) }}</div>
        </div>
      </div>

      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table
            v-loading="listLoading"
            :data="pagedList"
            border
            height="100%"
            class="detail-table"
            empty-text="暂无库存记录"
            row-key="id"
          >
            <el-table-column prop="barcode" label="包条码" min-width="150" show-overflow-tooltip />
            <el-table-column prop="templateName" label="包名称" min-width="120" show-overflow-tooltip />
            <el-table-column label="包模板" min-width="100" show-overflow-tooltip>
              <template #default="{ row }">{{ formatPackCategory(row.packCategory) }}</template>
            </el-table-column>
            <el-table-column label="灭菌日期" min-width="110" show-overflow-tooltip>
              <template #default="{ row }">{{ formatDate(row.sterilizeDate) }}</template>
            </el-table-column>
            <el-table-column label="失效日期" min-width="110" show-overflow-tooltip>
              <template #default="{ row }">{{ formatDate(row.expireDate) }}</template>
            </el-table-column>
            <el-table-column label="库位" min-width="90" show-overflow-tooltip>
              <template #default="{ row }">{{ formatLocation(row) }}</template>
            </el-table-column>
            <el-table-column prop="sterLoadNo" label="灭菌锅次" min-width="130" show-overflow-tooltip />
            <el-table-column label="状态" width="88" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="dark" :class="'stock-status-tag stock-status-tag--' + stockTone(row)">
                  {{ stockStatusLabel(row) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="入库时间" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ formatStoreAt(row.storedAt || row.releasedAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="170" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="viewTrace(row)">查看追溯</el-button>
                <el-button
                  v-if="!isIsolated(row)"
                  type="primary"
                  link
                  size="small"
                  :disabled="actionId === row.id"
                  @click="toggleIsolate(row, true)"
                >库存隔离</el-button>
                <el-button
                  v-else
                  type="primary"
                  link
                  size="small"
                  :disabled="actionId === row.id"
                  @click="toggleIsolate(row, false)"
                >解除隔离</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div class="detail-pager">
          <el-pagination
            v-model:current-page="page"
            v-model:page-size="pageSize"
            :total="filteredList.length"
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
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import http from '../api'

const STOCK_STATUS = new Set(['stored', 'released'])
const packCategoryMap = {
  cssd_set: '常规包',
  or_set: '手术室包',
  loan: '寄消包',
  external: '外来器械包',
  test_bd: 'BD试验包',
  test_pcd: 'PCD试验包',
  test_bio: '生物试验包',
  once: '一次性',
  instrument: '常规包',
  dressing: '敷料包'
}

const router = useRouter()
const list = ref([])
const listLoading = ref(false)
const devices = ref([])
const warnDays = ref(7)
const actionId = ref('')
const query = ref(createQuery())
const appliedQuery = ref(createQuery())
const page = ref(1)
const pageSize = ref(10)

function createQuery() {
  return { barcode: '', packName: '', sterLoadNo: '', deviceId: '', status: '', sterDate: '', expireDate: '' }
}

function formatCount(n) {
  return Number(n || 0).toLocaleString('zh-CN')
}

function formatPackCategory(v) {
  const s = String(v || '').trim()
  return packCategoryMap[s] || s || ''
}

function formatDate(v) {
  if (!v) return ''
  return String(v).slice(0, 10)
}

function formatStoreAt(v) {
  if (!v) return ''
  const s = String(v)
  if (/^\d{4}-\d{2}-\d{2}T/.test(s)) {
    const d = new Date(s)
    if (!Number.isNaN(d.getTime())) {
      const pad = (n) => String(n).padStart(2, '0')
      return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
    }
  }
  if (/^\d{4}-\d{2}-\d{2}/.test(s)) return s.slice(0, 16).replace('T', ' ')
  return s
}

function formatLocation(row) {
  return row?.locDeptName || row?.locCampusName || row?.ownerDeptName || ''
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

function isIsolated(row) {
  return Number(row?.isolateFlag) === 1
}

function isExpired(row) {
  const exp = formatDate(row?.expireDate)
  return !!(exp && exp < todayKey())
}

function isExpireSoon(row) {
  const exp = formatDate(row?.expireDate)
  if (!exp || isExpired(row)) return false
  return exp <= addDaysKey(warnDays.value)
}

function stockTone(row) {
  if (isIsolated(row)) return 'isolated'
  if (isExpired(row)) return 'expired'
  if (isExpireSoon(row)) return 'soon'
  return 'normal'
}

function stockStatusLabel(row) {
  const tone = stockTone(row)
  if (tone === 'isolated') return '隔离'
  if (tone === 'expired') return '过期'
  if (tone === 'soon') return '近效期'
  return '正常'
}

const stockList = computed(() => (list.value || []).filter((r) => STOCK_STATUS.has(String(r?.status || ''))))

const kpi = computed(() => {
  const rows = stockList.value
  return {
    total: rows.length,
    soon: rows.filter((r) => stockTone(r) === 'soon').length,
    expired: rows.filter((r) => stockTone(r) === 'expired').length,
    isolated: rows.filter((r) => stockTone(r) === 'isolated').length
  }
})

const filteredList = computed(() => {
  let rows = stockList.value
  const q = appliedQuery.value || {}
  const barcode = String(q.barcode || '').trim().toLowerCase()
  if (barcode) rows = rows.filter((r) => String(r.barcode || '').toLowerCase().includes(barcode))
  const packName = String(q.packName || '').trim().toLowerCase()
  if (packName) rows = rows.filter((r) => String(r.templateName || '').toLowerCase().includes(packName))
  const loadNo = String(q.sterLoadNo || '').trim().toLowerCase()
  if (loadNo) rows = rows.filter((r) => String(r.sterLoadNo || '').toLowerCase().includes(loadNo))
  if (q.deviceId) rows = rows.filter((r) => r.deviceId === q.deviceId)
  if (q.status) rows = rows.filter((r) => stockTone(r) === q.status)
  if (q.sterDate) rows = rows.filter((r) => formatDate(r.sterilizeDate) === q.sterDate)
  if (q.expireDate) rows = rows.filter((r) => formatDate(r.expireDate) === q.expireDate)
  return [...rows].sort((a, b) => {
    const ta = Date.parse(a?.storedAt || a?.releasedAt || a?.createdAt || '') || 0
    const tb = Date.parse(b?.storedAt || b?.releasedAt || b?.createdAt || '') || 0
    return tb - ta
  })
})

const pagedList = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredList.value.slice(start, start + pageSize.value)
})

function searchList() {
  appliedQuery.value = { ...query.value }
  page.value = 1
}

function resetQuery() {
  query.value = createQuery()
  appliedQuery.value = createQuery()
  page.value = 1
}

function viewTrace(row) {
  if (!row?.barcode) return
  router.push({ path: '/trace', query: { code: row.barcode } })
}

async function toggleIsolate(row, isolate) {
  if (!row?.id) return
  actionId.value = row.id
  try {
    await http.post('/instances/' + row.id + (isolate ? '/isolate' : '/unisolate'))
    ElMessage.success(isolate ? '已隔离' : '已解除隔离')
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || (isolate ? '隔离失败' : '解除隔离失败'))
  } finally {
    actionId.value = ''
  }
}

async function loadStatus(status) {
  const size = 200
  const rows = []
  let pageNo = 1
  while (pageNo <= 50) {
    const res = await http.get('/instances', { params: { page: pageNo, size, status } })
    const records = res?.data?.records || []
    rows.push(...records)
    const total = Number(res?.data?.total || 0)
    if (rows.length >= total || records.length < size) break
    pageNo += 1
  }
  return rows
}

async function reload() {
  listLoading.value = true
  try {
    const [storedRows, releasedRows] = await Promise.all([
      loadStatus('stored'),
      loadStatus('released')
    ])
    const seen = new Set()
    list.value = [...storedRows, ...releasedRows].filter((row) => {
      const id = String(row?.id || '')
      if (!id || seen.has(id)) return false
      seen.add(id)
      return true
    })
  } catch (e) {
    list.value = []
    ElMessage.error(e?.message || '库存查询加载失败')
  } finally {
    listLoading.value = false
  }
}

onMounted(async () => {
  try {
    const [devRes, cfgRes] = await Promise.all([
      http.get('/md/devices', { params: { page: 1, size: 500 } }),
      http.get('/sys/configs').catch(() => ({ data: {} }))
    ])
    devices.value = (devRes?.data?.records || []).filter((d) => {
      const kind = String(d.deviceKind || d.deviceType || d.deviceName || '')
      return /灭菌|STER|ster/i.test(kind) || !d.deviceKind
    })
    const days = Number(cfgRes?.data?.['expire.warn.days'])
    if (days > 0) warnDays.value = days
  } catch {
    devices.value = []
  }
  await reload()
})
</script>

<style scoped>
.stock-page {
  height: 100%;
  padding: 8px 10px;
  box-sizing: border-box;
  overflow: hidden;
  background: #f5f7fa;
}
.stock-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 0;
  overflow: hidden;
}
.search-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 12px 14px 8px;
  box-sizing: border-box;
}
.search-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin: 0;
}
.search-row,
.search-date-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 12px;
  width: 100%;
}
.search-form :deep(.el-form-item) {
  margin: 0;
}
.search-form :deep(.el-form-item__label) {
  padding-right: 6px;
  height: 32px;
  line-height: 32px;
  color: #334155;
}
.search-ctl,
.search-form :deep(.search-ctl.el-input),
.search-form :deep(.search-ctl.el-select),
.search-form :deep(.search-ctl.el-date-editor) {
  width: 138px;
}
.search-actions {
  margin-left: auto !important;
}
.kpi-row {
  flex-shrink: 0;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
}
.kpi-card {
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 14px 18px 16px;
  min-height: 78px;
}
.kpi-label {
  color: #64748b;
  font-size: 13px;
  margin-bottom: 8px;
}
.kpi-value {
  color: #0f172a;
  font-size: 28px;
  font-weight: 700;
  line-height: 1.1;
}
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
.detail-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}
.detail-table-wrap :deep(.el-table__inner-wrapper),
.detail-table-wrap :deep(.el-table__body-wrapper),
.detail-table-wrap :deep(.el-scrollbar__wrap) {
  overflow-x: auto !important;
}
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal) {
  height: 12px !important;
  opacity: 1 !important;
  display: block !important;
}
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal .el-scrollbar__thumb) {
  background: #8b939e;
  opacity: 1 !important;
}
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal:hover .el-scrollbar__thumb),
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal .el-scrollbar__thumb:hover) {
  background: #6b7280;
  opacity: 1 !important;
}
.detail-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar,
.detail-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar {
  height: 12px;
}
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
.detail-pager {
  flex-shrink: 0;
  display: flex;
  justify-content: flex-end;
  padding: 8px 12px;
  border-top: 1px solid #eef1f5;
}
.stock-status-tag {
  border: 0 !important;
  font-weight: 600;
  min-width: 52px;
  border-radius: 999px;
  padding: 0 10px;
}
.stock-status-tag--normal {
  color: #fff !important;
  background: #22c55e !important;
}
.stock-status-tag--soon {
  color: #fff !important;
  background: #ef4444 !important;
}
.stock-status-tag--expired {
  color: #fff !important;
  background: #eab308 !important;
}
.stock-status-tag--isolated {
  color: #fff !important;
  background: #94a3b8 !important;
}
</style>
