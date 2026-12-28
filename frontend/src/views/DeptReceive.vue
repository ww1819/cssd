<template>
  <div class="page dept-recv-page">
    <div class="dept-recv-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="包条码">
              <el-input v-model="query.barcode" clearable placeholder="包条码" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="包名称">
              <el-input v-model="query.packName" clearable placeholder="包名称" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="申领单号">
              <el-input v-model="query.applyBillNo" clearable placeholder="申领单号" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="发放单号">
              <el-input v-model="query.distBillNo" clearable placeholder="发放单号" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="使用科室">
              <el-select v-model="query.deptName" clearable filterable placeholder="全部" class="search-ctl">
                <el-option v-for="d in deptOptions" :key="d" :label="d" :value="d" />
              </el-select>
            </el-form-item>
            <el-form-item label="发放日期">
              <el-date-picker
                v-model="query.distDate"
                type="date"
                placeholder="发放日期"
                value-format="YYYY-MM-DD"
                class="search-ctl"
              />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="query.status" clearable placeholder="全部" class="search-ctl">
                <el-option label="待签收" value="pending" />
                <el-option label="已签收" value="received" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="search">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="action-box">
        <el-button type="success" @click="receiveSelected">签收确认</el-button>
        <el-button @click="reload">刷新</el-button>
      </div>

      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table
            v-loading="loading"
            :data="pagedRows"
            border
            height="100%"
            class="detail-table"
            empty-text="暂无签收记录"
            row-key="id"
            @selection-change="onSelectionChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed :selectable="canSelect" />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" />
            <el-table-column prop="distDate" label="发放日期" min-width="110" align="center" />
            <el-table-column prop="distBillNo" label="发放单号" min-width="140" show-overflow-tooltip />
            <el-table-column prop="applyBillNo" label="申领单号" min-width="140" show-overflow-tooltip />
            <el-table-column prop="deptName" label="使用科室" min-width="100" show-overflow-tooltip />
            <el-table-column prop="barcode" label="包条码" min-width="140" show-overflow-tooltip />
            <el-table-column prop="templateName" label="包名称" min-width="120" show-overflow-tooltip />
            <el-table-column prop="templateCode" label="包编码" min-width="100" show-overflow-tooltip />
            <el-table-column prop="sterBatch" label="灭菌批次" min-width="140" show-overflow-tooltip />
            <el-table-column prop="expireDate" label="失效日期" min-width="110" align="center" />
            <el-table-column prop="distStaffName" label="发放人" min-width="90" show-overflow-tooltip />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag size="small" :type="isPending(row) ? 'warning' : 'success'" effect="light">
                  {{ isPending(row) ? '待签收' : '已签收' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="confirmDate" label="确认日期" min-width="110" align="center" />
            <el-table-column prop="confirmName" label="确认人" min-width="90" show-overflow-tooltip />
            <el-table-column label="操作" width="140" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openView(row)">查看</el-button>
                <el-button v-if="isPending(row)" type="primary" link size="small" @click="receiveRows([row])">签收确认</el-button>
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
        v-model="viewVisible"
        destroy-on-close
        width="720px"
        align-center
        title="签收确认详情"
        :close-on-click-modal="false"
      >
        <div class="view-grid">
          <div>发放日期：{{ viewRow.distDate || '—' }}</div>
          <div>发放单号：{{ viewRow.distBillNo || '—' }}</div>
          <div>申领单号：{{ viewRow.applyBillNo || '—' }}</div>
          <div>使用科室：{{ viewRow.deptName || '—' }}</div>
          <div>包条码：{{ viewRow.barcode || '—' }}</div>
          <div>包名称：{{ viewRow.templateName || '—' }}</div>
          <div>包编码：{{ viewRow.templateCode || '—' }}</div>
          <div>灭菌批次：{{ viewRow.sterBatch || '—' }}</div>
          <div>失效日期：{{ viewRow.expireDate || '—' }}</div>
          <div>发放人：{{ viewRow.distStaffName || '—' }}</div>
          <div>状态：{{ isPending(viewRow) ? '待签收' : '已签收' }}</div>
          <div>确认日期：{{ viewRow.confirmDate || '—' }}</div>
          <div>确认人：{{ viewRow.confirmName || '—' }}</div>
        </div>
        <template #footer>
          <el-button type="primary" @click="viewVisible = false">关闭</el-button>
        </template>
      </el-dialog>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api'

const loading = ref(false)
const receiving = ref(false)
const rows = ref([])
const selectedRows = ref([])
const page = ref(1)
const pageSize = ref(10)
const viewVisible = ref(false)
const viewRow = ref({})

const query = reactive({
  barcode: '',
  packName: '',
  applyBillNo: '',
  distBillNo: '',
  deptName: '',
  distDate: '',
  status: ''
})
const appliedQuery = reactive({ ...query })

function formatDate(v) {
  return String(v || '').replace('T', ' ').slice(0, 10)
}
function isPending(row) {
  return String(row?.status || '') === 'distributed'
}
function canSelect(row) {
  return isPending(row)
}

const mappedRows = computed(() => (rows.value || []).map((row) => ({
  ...row,
  distDate: formatDate(row.distAt || row.distDate),
  expireDate: formatDate(row.expireDate),
  confirmDate: isPending(row) ? '' : formatDate(row.confirmAt || row.receivedAt),
  confirmName: isPending(row) ? '' : (row.confirmName || row.receiverName || '')
})))

const deptOptions = computed(() => [...new Set(mappedRows.value.map((r) => r.deptName).filter(Boolean))])

const filteredRows = computed(() => {
  const q = appliedQuery
  return mappedRows.value.filter((row) => {
    if (q.barcode && !(row.barcode || '').includes(q.barcode.trim())) return false
    if (q.packName && !(row.templateName || '').includes(q.packName.trim())) return false
    if (q.applyBillNo && !(row.applyBillNo || '').includes(q.applyBillNo.trim())) return false
    if (q.distBillNo && !(row.distBillNo || '').includes(q.distBillNo.trim())) return false
    if (q.deptName && row.deptName !== q.deptName) return false
    if (q.distDate && row.distDate !== q.distDate) return false
    if (q.status === 'pending' && !isPending(row)) return false
    if (q.status === 'received' && isPending(row)) return false
    return true
  })
})

const pagedRows = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredRows.value.slice(start, start + pageSize.value)
})

function rowIndex(index) {
  return (page.value - 1) * pageSize.value + index + 1
}

function onSelectionChange(list) {
  selectedRows.value = list || []
}

function search() {
  Object.assign(appliedQuery, query)
  page.value = 1
}

function resetQuery() {
  query.barcode = ''
  query.packName = ''
  query.applyBillNo = ''
  query.distBillNo = ''
  query.deptName = ''
  query.distDate = ''
  query.status = ''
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
    templateCode: row.templateCode || '',
    templateName: row.templateName || '',
    status: row.status || '',
    deptId: row.locDeptId || '',
    deptName: row.locDeptName || '',
    applyBillNo: row.applyBillNo || '',
    distBillId: row.distBillId || '',
    distBillNo: row.distBillNo || '',
    distAt: row.updatedAt || row.createdAt || '',
    distStaffName: row.updatedByName || '',
    sterBatch: row.sterLoadNo || row.deviceNo || '',
    expireDate: row.expireDate || '',
    isImplant: row.isImplant,
    receivedAt: row.status === 'distributed' ? '' : (row.updatedAt || ''),
    receiverName: row.status === 'distributed' ? '' : (row.updatedByName || ''),
    confirmAt: row.status === 'distributed' ? '' : (row.updatedAt || ''),
    confirmName: row.status === 'distributed' ? '' : (row.updatedByName || '')
  }
}

function openView(row) {
  viewRow.value = row || {}
  viewVisible.value = true
}

async function reload() {
  loading.value = true
  try {
    let list = []
    try {
      list = (await http.get('/dept/receive', { silent: true }))?.data || []
    } catch {
      const groups = await Promise.all([
        loadPagedInstances('distributed'),
        loadPagedInstances('received'),
        loadPagedInstances('pre_checked'),
        loadPagedInstances('used')
      ])
      list = groups.flat().filter((r) => r.locDeptId).map(mapInstance)
    }
    rows.value = Array.isArray(list) ? list : []
    selectedRows.value = []
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '待签收列表加载失败')
  } finally {
    loading.value = false
  }
}

async function receiveRows(list) {
  const targets = (list || []).filter((r) => r?.id && isPending(r))
  if (!targets.length) {
    ElMessage.warning('请选择待签收的包')
    return
  }
  try {
    await ElMessageBox.confirm(`确认签收选中的 ${targets.length} 个包？签收后进入科室二级库。`, '签收确认', { type: 'warning' })
  } catch {
    return
  }
  if (receiving.value) return
  receiving.value = true
  try {
    await http.post('/dept/receive', { instanceIds: targets.map((r) => r.id) })
    ElMessage.success(`已签收 ${targets.length} 个包`)
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '签收确认失败')
  } finally {
    receiving.value = false
  }
}

function receiveSelected() {
  receiveRows(selectedRows.value.length ? selectedRows.value : [])
}

onMounted(async () => {
  search()
  await reload()
})
</script>

<style scoped>
.dept-recv-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
  background: #f5f7fa;
}
.dept-recv-panel {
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
.action-box {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 10px 12px;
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
.detail-table-wrap { flex: 1; min-height: 0; overflow: hidden; }
.detail-table-wrap :deep(.el-table__inner-wrapper),
.detail-table-wrap :deep(.el-table__body-wrapper),
.detail-table-wrap :deep(.el-scrollbar__wrap) { overflow-x: auto !important; }
.detail-table :deep(.el-table__header th.el-table__cell) {
  background: #eef3f8 !important;
  color: #1f2a37;
  font-weight: 700;
}
.detail-pager {
  flex-shrink: 0;
  padding: 3px;
  border-top: 1px solid #eef1f5;
  display: flex;
  justify-content: flex-end;
}
.view-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px 16px;
  font-size: 14px;
  color: #1f2a37;
}
</style>
