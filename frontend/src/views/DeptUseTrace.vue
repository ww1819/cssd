<template>
  <div class="page dept-trace-page">
    <div ref="panelRef" class="dept-trace-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="患者姓名">
              <el-input v-model="query.patientName" clearable placeholder="患者姓名" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="住院号">
              <el-input v-model="query.patientNo" clearable placeholder="住院号" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="手术名称">
              <el-input v-model="query.surgeryName" clearable placeholder="手术名称" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="包条码">
              <el-input v-model="query.barcode" clearable placeholder="包条码" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="申领单号">
              <el-input v-model="query.applyBillNo" clearable placeholder="申领单号" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
          </div>
          <div class="search-row">
            <el-form-item label="使用科室">
              <el-select v-model="query.deptName" clearable filterable placeholder="全部" class="search-ctl">
                <el-option v-for="d in deptOptions" :key="d" :label="d" :value="d" />
              </el-select>
            </el-form-item>
            <el-form-item label="手术间">
              <el-select v-model="query.surgeryRoom" clearable filterable placeholder="全部" class="search-ctl">
                <el-option v-for="r in roomOptions" :key="r" :label="r" :value="r" />
              </el-select>
            </el-form-item>
            <el-form-item label="追溯结果">
              <el-select v-model="query.result" clearable placeholder="全部" class="search-ctl">
                <el-option label="追溯成功" value="success" />
                <el-option label="待确认使用" value="pending" />
                <el-option label="植入物待确认" value="implant" />
                <el-option label="效期接近预警" value="soon" />
                <el-option label="已失效" value="expired" />
              </el-select>
            </el-form-item>
            <el-form-item label="使用日期">
              <el-date-picker
                v-model="query.useDate"
                type="date"
                placeholder="使用日期"
                value-format="YYYY-MM-DD"
                class="search-ctl"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="search">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="kpi-row">
        <div class="kpi-card">
          <div class="kpi-icon kpi-icon--blue"><el-icon :size="18"><Document /></el-icon></div>
          <div>
            <div class="kpi-label">追溯记录</div>
            <div class="kpi-value kpi-value--blue">{{ kpi.total }}</div>
          </div>
        </div>
        <div class="kpi-card">
          <div class="kpi-icon kpi-icon--green"><el-icon :size="18"><CircleCheck /></el-icon></div>
          <div>
            <div class="kpi-label">已完成追溯</div>
            <div class="kpi-value kpi-value--green">{{ kpi.done }}</div>
          </div>
        </div>
        <div class="kpi-card">
          <div class="kpi-icon kpi-icon--orange"><el-icon :size="18"><Clock /></el-icon></div>
          <div>
            <div class="kpi-label">待确认使用</div>
            <div class="kpi-value kpi-value--orange">{{ kpi.pending }}</div>
          </div>
        </div>
        <div class="kpi-card">
          <div class="kpi-icon kpi-icon--gray"><el-icon :size="18"><Warning /></el-icon></div>
          <div>
            <div class="kpi-label">异常记录</div>
            <div class="kpi-value kpi-value--gray">{{ kpi.abnormal }}</div>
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
            empty-text="暂无使用追溯记录"
            :row-class-name="rowClassName"
            @sort-change="onSortChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" fixed />
            <el-table-column prop="useDate" label="使用日期" min-width="110" align="center" />
            <el-table-column prop="applyBillNo" label="申领单号" min-width="140" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="deptName" label="使用科室" min-width="118" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="patientName" label="患者姓名" min-width="118" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="patientNo" label="住院号" min-width="120" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="surgeryName" label="手术名称" min-width="140" show-overflow-tooltip />
            <el-table-column prop="surgeryRoom" label="手术间" min-width="130" show-overflow-tooltip />
            <el-table-column prop="barcode" label="包条码" min-width="150" show-overflow-tooltip />
            <el-table-column prop="templateName" label="包名称" min-width="140" show-overflow-tooltip />
            <el-table-column prop="sterBatch" label="灭菌批次" min-width="140" show-overflow-tooltip />
            <el-table-column prop="expireDate" label="失效日期" min-width="110" align="center" />
            <el-table-column label="追溯结果" min-width="120" align="center">
              <template #default="{ row }">
                <span :class="['trace-result', 'trace-result--' + row.result]">{{ resultLabel(row.result) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openDetail(row)">详情</el-button>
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
        width="980px"
        align-center
        class="trace-detail-dialog"
        :close-on-click-modal="false"
      >
        <template #header>
          <div class="trace-detail-title">使用追溯详情 {{ detailHead.applyBillNo || detailHead.sourceApplyNo || '' }}</div>
        </template>
        <div class="trace-detail-body">
          <div class="trace-info-grid">
            <div class="trace-info-item">患者姓名：{{ detailHead.patientName || '—' }}</div>
            <div class="trace-info-item">住院号：{{ detailHead.patientNo || '—' }}</div>
            <div class="trace-info-item">手术名称：{{ detailHead.surgeryName || '—' }}</div>
            <div class="trace-info-item">使用科室：{{ detailHead.deptName || '—' }}</div>
            <div class="trace-info-item">手术间：{{ detailHead.surgeryRoom || '—' }}</div>
            <div class="trace-info-item">手术日期：{{ detailHead.surgeryDate || detailHead.useDate || '—' }}</div>
          </div>
          <div class="trace-mid">
            <div class="trace-pack-box">
              <el-table :data="detailPacks" class="trace-pack-table" empty-text="暂无包明细" max-height="260" table-layout="fixed">
                <el-table-column prop="barcode" label="包条码" min-width="120" show-overflow-tooltip />
                <el-table-column prop="templateName" label="包名称" min-width="96" show-overflow-tooltip />
                <el-table-column prop="templateCode" label="包编码" min-width="76" show-overflow-tooltip />
                <el-table-column prop="sterBatch" label="灭菌批次" min-width="128" show-overflow-tooltip />
                <el-table-column prop="expireDate" label="失效日期" width="96" align="center" />
                <el-table-column label="是否植入物" width="84" align="center">
                  <template #default="{ row }">
                    <span :class="{ 'implant-yes': Number(row.isImplant) === 1 }">{{ Number(row.isImplant) === 1 ? '是' : '否' }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="追溯结果" width="100" align="center">
                  <template #default="{ row }">
                    <span :class="['trace-pill', 'trace-pill--' + row.result]">{{ resultLabel(row.result) }}</span>
                  </template>
                </el-table-column>
              </el-table>
            </div>
            <div class="trace-alert-box">
              <div class="trace-alert-hd">异常信息</div>
              <div v-if="detailAlerts.length" class="trace-alert-list">
                <div
                  v-for="(item, i) in detailAlerts"
                  :key="i"
                  :class="item.tone === 'pill' ? 'trace-alert-pill' : 'trace-alert-text'"
                >{{ item.text }}</div>
              </div>
              <div v-else class="trace-alert-empty">暂无异常</div>
            </div>
          </div>
          <div class="trace-steps">
            <div
              v-for="(step, i) in detailSteps"
              :key="step.title"
              class="trace-step"
              :class="['trace-step--' + i, { done: step.done, last: i === detailSteps.length - 1 }]"
            >
              <div class="trace-step-dot"></div>
              <div class="trace-step-title">{{ step.title }}</div>
              <div class="trace-step-time">{{ step.time || '—' }}</div>
              <div class="trace-step-staff">{{ step.staff || '—' }}</div>
            </div>
          </div>
        </div>
        <template #footer>
          <div class="trace-detail-ft">
            <el-button type="primary" class="trace-close-btn" @click="detailVisible = false">关闭</el-button>
          </div>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { CircleCheck, Clock, Document, Warning } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import http from '../api'

const panelRef = ref(null)
const loading = ref(false)
const rows = ref([])
const warnDays = ref(7)
const page = ref(1)
const pageSize = ref(10)
const sortProp = ref('')
const sortOrder = ref('')
const detailVisible = ref(false)
const detailRow = ref({})
const detailPacks = ref([])
const detailHead = computed(() => detailRow.value || {})
const detailAlerts = computed(() => {
  const msgs = []
  const seen = new Set()
  for (const row of detailPacks.value || []) {
    const add = (text, tone) => {
      if (!text || seen.has(text)) return
      seen.add(text)
      msgs.push({ text, tone })
    }
    if (row.result === 'implant') add((row.templateName || '植入物包') + '待手术医师确认', 'text')
    if (row.result === 'soon') add('失效日期接近预警', 'pill')
    if (row.result === 'expired') add((row.templateName || '该包') + '已失效', 'pill')
  }
  return msgs
})
const detailSteps = computed(() => {
  const raw = detailRow.value?.steps
  if (Array.isArray(raw) && raw.length) {
    return raw.map((s) => ({
      title: s.title,
      time: formatDateTime(s.time),
      staff: s.staff || '',
      done: !!s.done
    }))
  }
  const status = String(detailHead.value.status || '')
  const issued = ['distributed', 'received', 'pre_checked', 'used'].includes(status)
  const received = ['received', 'pre_checked', 'used'].includes(status)
  const used = ['pre_checked', 'used'].includes(status)
  return [
    { title: '申领提交', time: '', staff: '', done: !!detailHead.value.applyBillNo },
    { title: '备货完成', time: '', staff: '', done: issued },
    { title: '发放完成', time: '', staff: '', done: issued },
    { title: '科室签收', time: received ? (detailHead.value.useDate || '') : '', staff: '', done: received },
    { title: '使用确认', time: used ? (detailHead.value.useDate || '') : '', staff: '', done: used }
  ]
})

const query = reactive({
  patientName: '',
  patientNo: '',
  surgeryName: '',
  barcode: '',
  applyBillNo: '',
  deptName: '',
  surgeryRoom: '',
  result: '',
  useDate: ''
})
const appliedQuery = reactive({ ...query })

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
  return String(v || '').replace('T', ' ').slice(0, 10)
}
function formatDateTime(v) {
  const s = String(v || '').replace('T', ' ')
  return s ? s.slice(0, 16) : ''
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
function resultOf(row) {
  const status = String(row?.status || '')
  const used = status === 'used' || status === 'pre_checked'
  if (Number(row?.isImplant) === 1 && used) return 'implant'
  if (isExpired(row)) return 'expired'
  if (isExpireSoon(row)) return 'soon'
  if (used) return 'success'
  return 'pending'
}
function resultLabel(s) {
  if (s === 'success') return '追溯成功'
  if (s === 'pending') return '待确认使用'
  if (s === 'implant') return '植入物待确认'
  if (s === 'soon') return '效期接近预警'
  if (s === 'expired') return '已失效'
  return s || ''
}

const mappedRows = computed(() => (rows.value || []).map((row) => ({
  ...row,
  useDate: formatDate(row.useDate),
  expireDate: formatDate(row.expireDate),
  surgeryDate: formatDate(row.surgeryDate),
  result: resultOf(row)
})))

const deptOptions = computed(() => [...new Set(mappedRows.value.map((r) => r.deptName).filter(Boolean))])
const roomOptions = computed(() => [...new Set(mappedRows.value.map((r) => r.surgeryRoom).filter(Boolean))])

const filteredRows = computed(() => {
  const q = appliedQuery
  return mappedRows.value.filter((row) => {
    if (q.patientName && !(row.patientName || '').includes(q.patientName.trim())) return false
    if (q.patientNo && !(row.patientNo || '').includes(q.patientNo.trim())) return false
    if (q.surgeryName && !(row.surgeryName || '').includes(q.surgeryName.trim())) return false
    if (q.barcode && !(row.barcode || '').includes(q.barcode.trim())) return false
    if (q.applyBillNo && !(row.applyBillNo || '').includes(q.applyBillNo.trim())) return false
    if (q.deptName && row.deptName !== q.deptName) return false
    if (q.surgeryRoom && row.surgeryRoom !== q.surgeryRoom) return false
    if (q.result && row.result !== q.result) return false
    if (q.useDate && row.useDate !== q.useDate) return false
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
function rowIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}

const kpi = computed(() => {
  const list = mappedRows.value
  return {
    total: list.length,
    done: list.filter((r) => r.result === 'success').length,
    pending: list.filter((r) => r.result === 'pending').length,
    abnormal: list.filter((r) => ['implant', 'soon', 'expired'].includes(r.result)).length
  }
})

function rowClassName({ row }) {
  if (['implant', 'soon', 'expired'].includes(row.result)) return 'trace-row--warn'
  return ''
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
  query.patientName = ''
  query.patientNo = ''
  query.surgeryName = ''
  query.barcode = ''
  query.applyBillNo = ''
  query.deptName = ''
  query.surgeryRoom = ''
  query.result = ''
  query.useDate = ''
  search()
}

async function loadPagedInstances(status) {
  const size = 200
  const list = []
  let pageNo = 1
  while (pageNo <= 50) {
    const res = await http.get('/instances', { params: { status, page: pageNo, size } })
    const records = res?.data?.records || []
    list.push(...records)
    const total = Number(res?.data?.total || 0)
    if (list.length >= total || records.length < size) break
    pageNo += 1
  }
  return list
}

function mapInstance(row) {
  return {
    id: row.id,
    barcode: row.barcode || '',
    templateId: row.templateId || '',
    templateCode: row.templateCode || '',
    templateName: row.templateName || '',
    status: row.status || '',
    deptId: row.locDeptId || '',
    deptName: row.locDeptName || '',
    applyBillNo: row.applyBillNo || '',
    sourceApplyId: row.sourceApplyId || '',
    sourceApplyNo: row.sourceApplyNo || '',
    patientName: row.patientName || '',
    patientNo: row.patientNo || '',
    surgeryName: row.surgeryName || '',
    surgeryRoom: row.surgeryCode || '',
    surgeryDate: row.surgeryDate || '',
    sterBatch: row.sterLoadNo || row.deviceNo || '',
    expireDate: row.expireDate || '',
    isImplant: row.isImplant,
    isolateFlag: row.isolateFlag,
    useDate: row.updatedAt || row.createdAt || ''
  }
}

async function reload() {
  loading.value = true
  try {
    let list = []
    try {
      list = (await http.get('/dept/use-trace', { silent: true }))?.data || []
    } catch {
      const groups = await Promise.all([
        loadPagedInstances('received'),
        loadPagedInstances('distributed'),
        loadPagedInstances('pre_checked'),
        loadPagedInstances('used')
      ])
      list = groups.flat().filter((r) => r.locDeptId).map(mapInstance)
    }
    rows.value = Array.isArray(list) ? list : []
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '使用追溯加载失败')
  } finally {
    loading.value = false
  }
}

function detailGroupKey(row) {
  return row?.sourceApplyId || row?.sourceApplyNo || row?.applyBillNo || row?.id || ''
}

function openDetail(row) {
  const current = row || {}
  detailRow.value = {
    ...current,
    surgeryDate: formatDate(current.surgeryDate),
    applyBillNo: current.sourceApplyNo || current.applyBillNo || ''
  }
  const key = detailGroupKey(current)
  detailPacks.value = mappedRows.value.filter((it) => detailGroupKey(it) === key)
  if (!detailPacks.value.length) detailPacks.value = [current]
  detailVisible.value = true
}

onMounted(async () => {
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
.dept-trace-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
  background: #f5f7fa;
}
.dept-trace-panel {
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
  flex-wrap: wrap;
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
  width: 140px;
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
.kpi-icon--green { background: #22c55e; }
.kpi-icon--orange { background: #f59e0b; }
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
.kpi-value--green { color: #16a34a; }
.kpi-value--orange { color: #d97706; }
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
.detail-table :deep(.el-table__header .cell),
.detail-table :deep(.el-table__body .cell) {
  padding-left: 8px;
  padding-right: 8px;
  white-space: nowrap;
  word-break: keep-all;
  line-height: 22px;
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
.detail-table :deep(.trace-row--warn > td.el-table__cell) {
  background: #fdecee !important;
}
.trace-result--success { color: #2563eb; }
.trace-result--pending { color: #d97706; }
.trace-result--implant,
.trace-result--soon,
.trace-result--expired { color: #dc2626; }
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
.trace-detail-title {
  font-size: 18px;
  font-weight: 700;
  color: #1f2a37;
  line-height: 1.3;
}
.trace-detail-body {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.trace-info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px 14px;
}
.trace-info-item {
  display: flex;
  align-items: center;
  min-height: 38px;
  padding: 0 14px;
  background: #f3f5f8;
  border-radius: 8px;
  color: #334155;
  font-size: 14px;
}
.trace-mid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 200px;
  gap: 12px;
  align-items: stretch;
}
.trace-pack-box,
.trace-alert-box {
  border: 1px solid #e8edf3;
  border-radius: 10px;
  overflow: hidden;
  background: #fff;
}
.trace-pack-box {
  overflow-x: auto;
}
.trace-pack-table :deep(.el-table__header th.el-table__cell) {
  background: #eaf3fb !important;
  color: #3b82a0;
  font-weight: 700;
}
.trace-pack-table {
  width: 100%;
}
.trace-pack-table :deep(.el-table__cell) {
  padding: 8px 0;
}
.trace-pack-table :deep(.cell) {
  padding: 0 6px;
  font-size: 13px;
}
.implant-yes { color: #ea580c; font-weight: 700; }
.trace-pill {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  line-height: 1.5;
}
.trace-pill--success { color: #2563eb; background: #e8f1ff; }
.trace-pill--pending { color: #d97706; background: #fff4e5; }
.trace-pill--implant,
.trace-pill--soon,
.trace-pill--expired { color: #c2410c; background: #ffedd5; }
.trace-alert-hd {
  padding: 10px 12px;
  background: #eaf3fb;
  font-weight: 700;
  color: #1f2a37;
}
.trace-alert-list { padding: 12px; display: flex; flex-direction: column; gap: 10px; }
.trace-alert-text { color: #334155; font-size: 13px; line-height: 1.5; }
.trace-alert-pill {
  align-self: flex-start;
  padding: 5px 10px;
  border-radius: 999px;
  background: #fff1e6;
  color: #c2410c;
  font-size: 13px;
}
.trace-alert-empty { padding: 16px 12px; color: #94a3b8; }
.trace-steps {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 0;
  padding: 10px 4px 4px;
}
.trace-step {
  position: relative;
  text-align: center;
  padding-top: 20px;
}
.trace-step::before {
  content: '';
  position: absolute;
  top: 8px;
  left: 50%;
  right: -50%;
  height: 3px;
  background: #e2e8f0;
}
.trace-step.last::before { display: none; }
.trace-step-dot {
  position: absolute;
  top: 0;
  left: 50%;
  width: 18px;
  height: 18px;
  margin-left: -9px;
  border-radius: 50%;
  border: 3px solid #cbd5e1;
  background: #fff;
  box-sizing: border-box;
  z-index: 1;
}
.trace-step.done.trace-step--0 .trace-step-dot,
.trace-step.done.trace-step--4 .trace-step-dot {
  border-color: #f59e0b;
  background: #fff;
}
.trace-step.done.trace-step--1 .trace-step-dot {
  border-color: #f59e0b;
  background: #f59e0b;
}
.trace-step.done.trace-step--2 .trace-step-dot,
.trace-step.done.trace-step--3 .trace-step-dot {
  border-color: #3b82f6;
  background: #3b82f6;
}
.trace-step.done.trace-step--0::before,
.trace-step.done.trace-step--3::before { background: #f6c453; }
.trace-step.done.trace-step--1::before,
.trace-step.done.trace-step--2::before { background: #7eb6ff; }
.trace-step-title { font-weight: 700; color: #1f2a37; margin-top: 8px; }
.trace-step-time,
.trace-step-staff { color: #64748b; font-size: 12px; line-height: 1.55; }
.trace-detail-ft { display: flex; justify-content: center; }
.trace-close-btn { min-width: 88px; }
</style>

<style>
.trace-detail-dialog.el-dialog {
  width: min(980px, calc(100vw - 32px)) !important;
  max-width: calc(100vw - 32px);
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 12px 40px rgba(15, 23, 42, 0.16);
}
.trace-detail-dialog .el-dialog__header {
  padding: 16px 20px 8px;
  margin-right: 0;
}
.trace-detail-dialog .el-dialog__headerbtn {
  top: 16px;
  right: 16px;
  width: 28px;
  height: 28px;
}
.trace-detail-dialog .el-dialog__body {
  padding: 8px 20px 4px;
}
.trace-detail-dialog .el-dialog__footer {
  padding: 10px 20px 18px;
}
</style>
