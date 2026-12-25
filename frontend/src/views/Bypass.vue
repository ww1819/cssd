<template>
  <div ref="stockPageRef" class="page stock-page">
    <div class="stock-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="searchList">
          <div class="search-row">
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
            @selection-change="onSelectionChange"
            @sort-change="onListSortChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
            <el-table-column type="index" label="序号" width="64" align="center" :index="itemIndex" fixed />
            <el-table-column prop="barcode" label="包条码" min-width="150" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="templateCode" label="包编码" min-width="110" show-overflow-tooltip />
            <el-table-column prop="templateName" label="包名称" min-width="120" sortable="custom" show-overflow-tooltip />
            <el-table-column label="包类型" min-width="100" show-overflow-tooltip>
              <template #default="{ row }">{{ formatPackCategory(row.packCategory) }}</template>
            </el-table-column>
            <el-table-column label="包数量" width="80" align="center">
              <template #default="{ row }">{{ packQty(row) }}</template>
            </el-table-column>
            <el-table-column label="灭菌日期" min-width="110" show-overflow-tooltip>
              <template #default="{ row }">{{ formatDate(row.sterilizeDate) }}</template>
            </el-table-column>
            <el-table-column label="失效日期" min-width="110" show-overflow-tooltip>
              <template #default="{ row }">{{ formatDate(row.expireDate) }}</template>
            </el-table-column>
            <el-table-column prop="warehouseName" label="仓库" min-width="120" show-overflow-tooltip />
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
            <el-table-column label="明细" width="80" align="center">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openDetail(row)">查看</el-button>
              </template>
            </el-table-column>
            <el-table-column label="入库时间" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ formatStoreAt(row.storedAt || row.releasedAt || row.sterilizedAt) }}</template>
            </el-table-column>
            <el-table-column label="入库人" min-width="100" show-overflow-tooltip>
              <template #default="{ row }">{{ row.storeStaffName || '' }}</template>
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

    <el-drawer
      v-model="traceVisible"
      title="查看追溯"
      direction="rtl"
      size="420px"
      class="trace-drawer"
      :append-to-body="false"
      :append-to="stockPageRef || 'body'"
      :lock-scroll="false"
      modal-class="trace-drawer-modal"
      destroy-on-close
    >
      <div v-loading="traceLoading" class="trace-body">
        <div class="trace-summary">
          <div>包条码：{{ traceRow?.barcode || traceData?.instance?.barcode || '—' }}</div>
          <div>包名称：{{ traceRow?.templateName || traceData?.instance?.templateName || '—' }}</div>
          <div>包类型：{{ formatPackCategory(traceRow?.packCategory || traceData?.instance?.packCategory) || '—' }}</div>
          <div>当前状态：{{ traceRow ? stockStatusLabel(traceRow) : '—' }}</div>
        </div>
        <div class="trace-timeline">
          <div v-for="step in traceSteps" :key="step.title" class="trace-step">
            <div class="trace-step-title">{{ step.title }}</div>
            <div v-for="line in step.lines" :key="line.label" class="trace-step-line">
              {{ line.label }}：{{ line.value }}
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <el-button @click="printTrace">打印追溯单</el-button>
        <el-button type="primary" @click="traceVisible = false">关闭</el-button>
      </template>
    </el-drawer>

    <el-dialog
      v-model="detailVisible"
      destroy-on-close
      :show-close="false"
      :append-to-body="false"
      :append-to="stockPageRef || 'body'"
      :close-on-click-modal="false"
      modal-class="stock-detail-modal"
      class="add-item-dialog stock-detail-dialog"
    >
      <template #header>
        <div class="add-dialog-hd">
          <span class="add-dialog-title">查看装载</span>
          <button type="button" class="add-dialog-close" title="关闭" @click="detailVisible = false">关闭</button>
        </div>
      </template>
      <div class="add-dialog-main" v-loading="detailLoading">
        <div class="add-search-box">
          <el-form :inline="true" class="add-form-grid add-form-grid--compact" @submit.prevent>
            <el-form-item label="炉次号">
              <el-input :model-value="detailForm.loadNo" disabled class="add-field add-field--bill" />
            </el-form-item>
            <el-form-item label="装载开始日期">
              <el-date-picker :model-value="detailForm.startDate" type="date" value-format="YYYY-MM-DD" class="add-field add-field--date" disabled />
            </el-form-item>
            <el-form-item label="装载结束日期">
              <el-date-picker :model-value="detailForm.endDate" type="date" value-format="YYYY-MM-DD" class="add-field add-field--date" disabled />
            </el-form-item>
            <el-form-item label="操作人员">
              <el-input :model-value="detailForm.operatorName" disabled class="add-field add-field--staff" />
            </el-form-item>
            <el-form-item label="灭菌器">
              <el-input :model-value="detailForm.deviceLabel" disabled class="add-field add-field--device" />
            </el-form-item>
            <el-form-item label="灭菌程序">
              <el-input :model-value="detailForm.programName" disabled class="add-field add-field--device" />
            </el-form-item>
            <el-form-item label="灭菌方式">
              <el-input :model-value="detailForm.sterMethod" disabled class="add-field add-field--mode" />
            </el-form-item>
            <el-form-item label="主要装载">
              <el-input :model-value="detailForm.mainLoadDesc" disabled class="add-field add-field--tpl" />
            </el-form-item>
            <el-form-item label="包数量">
              <el-input :model-value="String(linkedPacks.length || '')" disabled class="add-field add-field--qty" />
            </el-form-item>
            <el-form-item label="PCD">
              <el-input :model-value="detailForm.pcdResult ? resultLabel(detailForm.pcdResult) : ''" disabled class="add-field add-field--mode" />
            </el-form-item>
            <el-form-item label="化学">
              <el-input :model-value="detailForm.chemResult ? resultLabel(detailForm.chemResult) : ''" disabled class="add-field add-field--mode" />
            </el-form-item>
            <el-form-item label="生物">
              <el-input :model-value="detailForm.bioResult ? resultLabel(detailForm.bioResult) : ''" disabled class="add-field add-field--mode" />
            </el-form-item>
            <el-form-item label="生物失败召回">
              <el-input :model-value="detailForm.bioRecall ? resultLabel(detailForm.bioRecall) : ''" disabled class="add-field add-field--mode" />
            </el-form-item>
            <el-form-item label="备注" class="add-form-remark">
              <el-input :model-value="detailForm.remark" disabled class="add-field-remark" />
            </el-form-item>
          </el-form>
        </div>
        <div class="pack-cfg-body bill-detail-body">
          <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill">
            <div class="add-dialog-table-wrap">
              <el-table
                ref="linkedTableRef"
                :data="linkedPacks"
                border
                height="100%"
                class="detail-table add-draft-table"
                empty-text="暂无装载明细"
                highlight-current-row
                @row-click="onLinkedPackClick"
                @current-change="onLinkedCurrentChange"
              >
                <el-table-column label="加急" width="58" align="center" header-align="center">
                  <template #default="{ row }">
                    <el-checkbox :model-value="!!row.urgent" disabled @click.stop />
                  </template>
                </el-table-column>
                <el-table-column label="感染" width="58" align="center" header-align="center">
                  <template #default="{ row }">
                    <el-checkbox :model-value="!!row.infect" disabled @click.stop />
                  </template>
                </el-table-column>
                <el-table-column prop="barcode" label="单号" min-width="140" show-overflow-tooltip />
                <el-table-column prop="code" label="包编码" min-width="100" show-overflow-tooltip />
                <el-table-column prop="name" label="包名称" min-width="120" show-overflow-tooltip />
                <el-table-column prop="dept" label="科室" min-width="100" show-overflow-tooltip />
              </el-table>
            </div>
          </div>
          <div class="pack-cfg-main">
            <div class="add-dialog-table-wrap">
              <el-table
                :data="linkedActiveProducts"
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
                <el-table-column prop="qty" label="数量" width="70" align="center" />
                <el-table-column prop="actualQty" label="实点数量" width="90" align="center" />
                <el-table-column prop="barcode" label="器械条码" min-width="120" show-overflow-tooltip />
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
</template>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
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

const stockPageRef = ref(null)
const list = ref([])
const selectedRows = ref([])
const traceVisible = ref(false)
const traceLoading = ref(false)
const traceRow = ref(null)
const traceData = ref(null)
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailForm = ref(createDetailForm())
const linkedPacks = ref([])
const linkedActiveId = ref('')
const linkedTableRef = ref(null)
const programs = ref([])
const listLoading = ref(false)
const devices = ref([])
const warnDays = ref(7)
const actionId = ref('')
const query = ref(createQuery())
const appliedQuery = ref(createQuery())
const page = ref(1)
const pageSize = ref(10)
const listSortProp = ref('')
const listSortOrder = ref('')

function createQuery() {
  return { barcode: '', packName: '', sterLoadNo: '', deviceId: '', status: '', sterDate: '', expireDate: '' }
}

function createDetailForm() {
  return {
    loadNo: '',
    startDate: '',
    endDate: '',
    operatorName: '',
    deviceLabel: '',
    programName: '',
    sterMethod: '',
    mainLoadDesc: '',
    pcdResult: '',
    chemResult: '',
    bioResult: '',
    bioRecall: '',
    remark: ''
  }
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

function formatCreatedAt(v) {
  if (!v) return ''
  const s = String(v)
  if (/^\d{4}-\d{2}-\d{2}T/.test(s)) {
    const d = new Date(s)
    if (!Number.isNaN(d.getTime())) {
      const pad = (n) => String(n).padStart(2, '0')
      return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
    }
  }
  if (/^\d{4}-\d{2}-\d{2}/.test(s)) return s.slice(0, 19).replace('T', ' ')
  return s
}

function toDateKey(v) {
  const text = formatCreatedAt(v)
  return text ? text.slice(0, 10) : ''
}

function formatDeviceLabel(d) {
  return [d?.deviceCode, d?.deviceName].filter(Boolean).join(' ') || d?.deviceNo || d?.id || ''
}

function formatSterMethod(row) {
  const program = String(row?.programName || '')
  if (program.includes('环氧')) return '环氧乙烷灭菌'
  if (program.includes('低温')) return '低温蒸汽灭菌'
  const cls = String(row?.sterTempClass || '').trim().toLowerCase()
  if (cls === 'low' || cls === '低温') return '低温蒸汽灭菌'
  if (cls === 'high' || cls === '高温') return '压力蒸汽灭菌'
  return program || ''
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
  return row?.locDeptName || row?.locCampusName || ''
}

function packQty(row) {
  const qty = Number(row?.packQty ?? row?.qty)
  return Number.isFinite(qty) && qty > 0 ? qty : 1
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

function isStockRow(row) {
  return STOCK_STATUS.has(String(row?.status || ''))
}

const stockList = computed(() => (list.value || []).filter((r) => isStockRow(r)))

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
  const prop = listSortProp.value
  const order = listSortOrder.value
  return [...rows].sort((a, b) => {
    if (prop && order) {
      const av = String(a?.[prop] || '')
      const bv = String(b?.[prop] || '')
      const cmp = av.localeCompare(bv, 'zh-CN', { numeric: true, sensitivity: 'base' })
      return order === 'ascending' ? cmp : -cmp
    }
    const ta = Date.parse(a?.storedAt || a?.releasedAt || a?.sterilizedAt || a?.createdAt || '') || 0
    const tb = Date.parse(b?.storedAt || b?.releasedAt || b?.sterilizedAt || b?.createdAt || '') || 0
    return tb - ta
  })
})

const pagedList = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredList.value.slice(start, start + pageSize.value)
})

const linkedActiveProducts = computed(() => {
  const hit = (linkedPacks.value || []).find((x) => x.id === linkedActiveId.value)
  return hit?.products || []
})

function itemIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}

function onSelectionChange(rows) {
  selectedRows.value = rows || []
}

function onListSortChange({ prop, order }) {
  listSortProp.value = prop || ''
  listSortOrder.value = order || ''
  page.value = 1
}

function dash(v) {
  const s = String(v ?? '').trim()
  return s || '—'
}

function resultLabel(v) {
  const s = String(v || '').trim().toLowerCase()
  if (!s) return '待结果'
  if (s === 'pass' || s === '合格') return '合格'
  if (s === 'fail' || s === '不合格') return '不合格'
  return String(v)
}

function instrumentSummary(items) {
  const rows = items || []
  if (!rows.length) return '—'
  return rows.map((it) => `${it.instrumentName || it.instrumentCode || '器械'}${it.qty || 0}件`).join('、')
}

const traceSteps = computed(() => {
  const data = traceData.value || {}
  const inst = data.instance || {}
  const recycle = data.recycle || {}
  const wash = data.wash || {}
  const load = data.sterLoad || {}
  const dist = data.dist || {}
  const row = traceRow.value || {}
  const distText = dist.id
    ? (dist.billNo ? `已发放 ${dist.billNo}` : '已发放')
    : '在库未发放'
  return [
    {
      title: '回收',
      lines: [
        { label: '回收时间', value: dash(formatStoreAt(recycle.recycAt || recycle.createdAt)) },
        { label: '回收人', value: dash(recycle.recycStaffName || recycle.receiverName) },
        { label: '来源科室', value: dash(recycle.deptName || inst.ownerDeptName) }
      ]
    },
    {
      title: '清洗',
      lines: [
        { label: '清洗设备', value: dash(wash.deviceName || wash.deviceNo || wash.batchNo) },
        { label: '清洗程序', value: dash(wash.programName || wash.washMode) },
        { label: '清洗结果', value: wash.id ? resultLabel(wash.checkResult) : '—' }
      ]
    },
    {
      title: '包装',
      lines: [
        { label: '包装人', value: dash(inst.packerName) },
        { label: '包装时间', value: dash(formatStoreAt(inst.packedAt)) },
        { label: '器械清单', value: instrumentSummary(data.items) }
      ]
    },
    {
      title: '灭菌',
      lines: [
        { label: '灭菌器', value: dash(load.deviceName || inst.deviceName || load.deviceNo || inst.deviceNo) },
        { label: '锅次', value: dash(row.sterLoadNo || load.loadNo || inst.sterLoadNo) },
        { label: '灭菌程序', value: dash(load.programName || inst.programName) },
        { label: 'PCD', value: resultLabel(load.pcdResult) },
        { label: '化学监测', value: resultLabel(load.chemResult) },
        { label: '生物监测', value: resultLabel(load.bioResult) }
      ]
    },
    {
      title: '入库',
      lines: [
        { label: '入库时间', value: dash(formatStoreAt(inst.storedAt || inst.releasedAt || inst.sterilizedAt || row.storedAt || row.sterilizedAt)) },
        { label: '库位', value: dash(formatLocation(row) || formatLocation(inst)) },
        { label: '失效日期', value: dash(formatDate(inst.expireDate || row.expireDate)) }
      ]
    },
    {
      title: '发放',
      lines: [
        { label: '当前状态', value: distText }
      ]
    }
  ]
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

async function viewTrace(row) {
  if (!row?.barcode) return
  traceRow.value = row
  traceData.value = null
  traceVisible.value = true
  traceLoading.value = true
  try {
    const res = await http.get('/trace', { params: { code: row.barcode, loadId: row.sterLoadId || undefined } })
    traceData.value = res?.data || null
  } catch (e) {
    ElMessage.error(e?.message || '追溯查询失败')
  } finally {
    traceLoading.value = false
  }
}

async function loadPackProducts(packId) {
  try {
    const res = await http.get('/pack/' + packId + '/items')
    return Array.isArray(res?.data) ? res.data : []
  } catch {
    return []
  }
}

async function buildLinkedFromItems(items) {
  let instMap = new Map()
  try {
    const records = await loadPaged('/instances')
    for (const inst of records) {
      if (inst?.id) instMap.set(inst.id, inst)
      if (inst?.barcode) instMap.set(inst.barcode, inst)
    }
  } catch {
    instMap = new Map()
  }
  const packs = []
  for (const item of items || []) {
    const inst = instMap.get(item?.instanceId) || instMap.get(item?.barcode) || {}
    const packId = item?.instanceId || inst.id || item?.id
    packs.push({
      id: packId,
      barcode: item?.barcode || inst.barcode || '',
      code: item?.templateCode || inst.templateCode || '',
      name: item?.templateName || inst.templateName || '',
      dept: inst.ownerDeptName || inst.locDeptName || '',
      urgent: Number(inst.urgentFlag) === 1,
      infect: Number(inst.contaminationFlag) === 1,
      products: packId ? await loadPackProducts(packId) : []
    })
  }
  return packs
}

async function loadPrograms(deviceId) {
  if (!deviceId) {
    programs.value = []
    return
  }
  try {
    programs.value = ((await http.get('/md/programs', { params: { size: 50, deviceId } })).data.records || [])
      .filter((p) => p && p.isActive !== 0)
  } catch {
    programs.value = []
  }
}

function onLinkedPackClick(row) {
  if (!row?.id) return
  linkedActiveId.value = row.id
}

function onLinkedCurrentChange(row) {
  if (row?.id) linkedActiveId.value = row.id
}

async function openDetail(row) {
  const loadId = row?.sterLoadId
  if (!loadId) {
    ElMessage.warning('该包没有可查看的灭菌装载')
    return
  }
  detailVisible.value = true
  detailLoading.value = true
  detailForm.value = createDetailForm()
  linkedPacks.value = []
  linkedActiveId.value = ''
  try {
    const loads = await loadPaged('/ster')
    const load = (loads || []).find((x) => String(x.id) === String(loadId))
    if (!load) throw new Error('灭菌锅次不存在')
    let device = (devices.value || []).find((d) => d.id === load.deviceId)
    if (!device && load.deviceId) {
      try {
        const records = (await http.get('/md/devices', { params: { page: 1, size: 500 } }))?.data?.records || []
        device = records.find((d) => d.id === load.deviceId)
      } catch {
        device = null
      }
    }
    await loadPrograms(load.deviceId)
    const program = (programs.value || []).find((p) => p.id === load.programId)
    const programName = program?.programName || load.programName || ''
    detailForm.value = {
      loadNo: load.loadNo || row.sterLoadNo || '',
      startDate: toDateKey(load.startedAt) || toDateKey(load.createdAt),
      endDate: toDateKey(load.loadedAt),
      operatorName: load.operatorName || '',
      deviceLabel: formatDeviceLabel(device) || load.deviceName || '',
      programName,
      sterMethod: formatSterMethod({
        programName,
        sterTempClass: device?.sterTempClass || load.sterTempClass
      }),
      mainLoadDesc: load.mainLoadDesc || '',
      pcdResult: load.pcdResult || 'pass',
      chemResult: load.chemResult || 'pass',
      bioResult: load.bioResult || 'pass',
      bioRecall: load.bioResult === 'fail' ? 'fail' : 'pass',
      remark: load.remark || ''
    }
    const res = await http.get('/ster/' + load.id + '/items')
    const items = Array.isArray(res?.data) ? res.data : []
    linkedPacks.value = await buildLinkedFromItems(items)
    const preferId = String(row?.id || '')
    const preferBarcode = String(row?.barcode || '')
    const hit = linkedPacks.value.find((x) => String(x.id) === preferId || String(x.barcode) === preferBarcode)
      || linkedPacks.value[0]
    linkedActiveId.value = hit?.id || ''
    await nextTick()
    linkedTableRef.value?.setCurrentRow?.(hit || null)
  } catch (e) {
    linkedPacks.value = []
    ElMessage.error(e?.message || '装载明细加载失败')
  } finally {
    detailLoading.value = false
  }
}

async function printTrace() {
  const barcode = traceRow.value?.barcode || traceData.value?.instance?.barcode
  if (!barcode) return
  try {
    await http.post('/print', { barcode, phase: 'legal' })
    ElMessage.success('已发送打印')
  } catch (e) {
    ElMessage.error(e?.message || '打印追溯单失败')
  }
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

async function loadPaged(url, params = {}) {
  const size = 200
  const rows = []
  let pageNo = 1
  while (pageNo <= 50) {
    const res = await http.get(url, { params: { ...params, page: pageNo, size } })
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
      loadPaged('/instances', { status: 'stored' }),
      loadPaged('/instances', { status: 'released' })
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
  position: relative;
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
  background: #f5f7fa;
}
.stock-page :deep(.trace-drawer-modal.el-overlay),
.stock-page :deep(.el-overlay.is-drawer),
.stock-page :deep(.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
}
.stock-page :deep(.stock-detail-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 30 !important;
}
.stock-page :deep(.stock-detail-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: stretch !important;
  justify-content: stretch !important;
  padding: 3px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.stock-page :deep(.add-item-dialog.stock-detail-dialog.el-dialog) {
  position: relative !important;
  width: 100% !important;
  max-width: none !important;
  height: 100% !important;
  max-height: none !important;
  margin: 0 !important;
  padding: 0 !important;
  top: auto !important;
  left: auto !important;
  transform: none !important;
  display: flex !important;
  flex-direction: column !important;
  overflow: hidden;
  border-radius: 6px;
}
.stock-page :deep(.stock-detail-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  flex-shrink: 0;
}
.stock-page :deep(.stock-detail-dialog .el-dialog__body) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  padding: 3px !important;
}
.stock-page :deep(.stock-detail-dialog .el-dialog__footer) {
  flex-shrink: 0;
  padding: 10px 16px !important;
  border-top: 1px solid #e6eaf0;
}
.add-dialog-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 42px;
  padding: 0 12px 0 16px;
  margin: 0;
  background: #d9e8fb;
  color: #1f2a37;
  box-sizing: border-box;
  border-bottom: 1px solid #c5d8f5;
}
.add-dialog-title {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.5px;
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
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0 10px;
}
.add-dialog-close:hover {
  background: #ff4d4f;
  color: #fff;
}
.add-dialog-ft {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  width: 100%;
}
.add-dialog-main {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
  overflow: hidden;
}
.add-search-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 6px 8px;
  box-sizing: border-box;
}
.add-form-grid--compact {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px 10px;
}
.add-form-grid--compact :deep(.el-form-item) {
  margin: 2px 0;
}
.add-form-grid--compact :deep(.el-form-item__label) {
  width: auto !important;
  padding-right: 6px;
}
.add-form-grid :deep(.add-field--bill.el-input) { width: 156px; }
.add-form-grid :deep(.add-field--tpl.el-input) { width: 200px; }
.add-form-grid :deep(.add-field--date.el-date-editor) { width: 156px; }
.add-form-grid :deep(.add-field--staff.el-input) { width: 168px; }
.add-form-grid :deep(.add-field--device.el-input) { width: 168px; }
.add-form-grid :deep(.add-field--mode.el-input) { width: 140px; }
.add-form-grid :deep(.add-field--qty.el-input) { width: 88px; }
.add-form-grid :deep(.add-field-remark.el-input) { width: 180px; }
.pack-cfg-body {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 3px;
  overflow: hidden;
}
.pack-cfg-tree-pane {
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  overflow: hidden;
}
.pack-cfg-tree-pane--bill {
  width: 520px;
  flex: 0 0 520px;
  max-width: 52%;
}
.pack-cfg-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  overflow: hidden;
}
.add-dialog-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}
.add-dialog-table-wrap .detail-table :deep(.el-table__header th.el-table__cell) {
  background: #d6e4ff !important;
  color: #1f2a37;
  font-weight: 700;
  border-right: 1px solid #adc6ff !important;
  border-bottom: 1px solid #91caff !important;
}
.stock-page :deep(.el-drawer.rtl),
.stock-page :deep(.el-drawer) {
  right: 0 !important;
}
.stock-panel {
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
  padding: 12px 14px 8px;
  box-sizing: border-box;
}
.search-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin: 0;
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
  color: #334155;
}
.search-ctl,
.search-form :deep(.search-ctl.el-input),
.search-form :deep(.search-ctl.el-select),
.search-form :deep(.search-ctl.el-date-editor) {
  width: 128px;
}
.search-actions {
  margin-left: 0 !important;
  flex-shrink: 0;
}
.kpi-row {
  flex-shrink: 0;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 3px;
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
:deep(.trace-drawer .el-drawer__body) {
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
  padding: 12px 16px 8px;
}
:deep(.trace-drawer .el-drawer__footer) {
  padding: 10px 16px 14px;
  border-top: 1px solid #eef1f5;
}
.trace-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.trace-summary {
  flex-shrink: 0;
  background: #f5f7fa;
  border-radius: 6px;
  padding: 12px 14px;
  color: #334155;
  line-height: 1.8;
  margin-bottom: 14px;
}
.trace-timeline {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 0 6px 8px 6px;
}
.trace-step {
  position: relative;
  padding: 0 0 14px 18px;
  border-left: 2px solid #dbeafe;
}
.trace-step:last-child {
  border-left-color: transparent;
  padding-bottom: 0;
}
.trace-step::before {
  content: '';
  position: absolute;
  left: -6px;
  top: 4px;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  background: #2563eb;
}
.trace-step-title {
  color: #2563eb;
  font-weight: 700;
  margin-bottom: 4px;
}
.trace-step-line {
  color: #475569;
  line-height: 1.7;
  font-size: 13px;
}
</style>
