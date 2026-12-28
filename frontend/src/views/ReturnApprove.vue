<template>
  <div class="page clinical-page">
    <div ref="panelRef" class="clinical-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="科室">
              <el-select v-model="query.deptId" clearable filterable placeholder="全部科室" class="search-ctl search-ctl--dept">
                <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="仓库">
              <el-select v-model="query.warehouseId" clearable filterable placeholder="全部仓库" class="search-ctl search-ctl--dept">
                <el-option v-for="w in warehouses" :key="w.id" :label="w.warehouseName || w.warehouseCode" :value="w.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="单号">
              <el-input v-model="query.billNo" clearable placeholder="退库单号" class="search-ctl search-ctl--bill" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="包名称">
              <el-input v-model="query.packName" clearable placeholder="包名称 / 包条码" class="search-ctl search-ctl--bill" @keyup.enter="search" />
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
                <el-option label="待退库" value="pending" />
                <el-option label="已退库" value="done" />
                <el-option label="作废" value="voided" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="action-box">
        <el-button type="success" @click="approveSelected">审批退库</el-button>
      </div>

      <el-dialog
        v-model="addVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="panelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="clinical-dialog-modal"
        class="add-item-dialog"
        @opened="layoutBillTables"
        @closed="resetViewForm"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">查看退库审批</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="addVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main">
          <div class="add-search-box">
            <el-form :inline="true" class="add-form-grid add-form-grid--row" @submit.prevent>
              <el-form-item label="单据状态" class="add-form-status">
                <el-tag :type="statusType(form.status)" size="default" effect="light" class="bill-status-tag">{{ statusLabel(form.status) }}</el-tag>
              </el-form-item>
              <el-form-item label="单号">
                <el-input :model-value="form.billNo" disabled class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="退库科室">
                <el-input :model-value="form.deptName" disabled class="add-field add-field--dept add-field--emph" />
              </el-form-item>
              <el-form-item label="仓库">
                <el-input :model-value="form.warehouseName" disabled class="add-field add-field--dept add-field--emph" />
              </el-form-item>
              <el-form-item label="数量">
                <el-input :model-value="String(totalQty || '')" disabled class="add-field add-field--qty" />
              </el-form-item>
              <el-form-item label="申请人">
                <el-input :model-value="form.applicantName" disabled class="add-field add-field--staff" />
              </el-form-item>
              <el-form-item label="退库原因">
                <el-input :model-value="form.returnReason" disabled class="add-field add-field--dept" />
              </el-form-item>
              <el-form-item label="备注" class="add-form-remark">
                <el-input :model-value="form.remark" disabled class="add-field-remark" />
              </el-form-item>
            </el-form>
            <el-form :inline="true" class="add-form-grid add-form-grid--row add-verify-row" @submit.prevent>
              <el-form-item label="核验">
                <el-select v-model="form.verifyDest" class="add-field add-field--dept" :disabled="form.status !== 'pending'">
                  <el-option label="无菌库房" value="sterile" />
                  <el-option label="清洗回收" value="wash" />
                  <el-option label="报废台账" value="scrap" />
                  <el-option label="隔离区" value="isolate" />
                </el-select>
              </el-form-item>
              <el-form-item label="接收时间">
                <el-date-picker
                  v-model="form.receivedAt"
                  type="datetime"
                  placeholder="接收时间"
                  value-format="YYYY-MM-DD HH:mm:ss"
                  class="add-field add-field--time"
                  :disabled="form.status !== 'pending'"
                />
              </el-form-item>
              <el-form-item label="核验人">
                <el-input v-model="form.verifyStaffName" clearable placeholder="核验人" class="add-field add-field--staff" :disabled="form.status !== 'pending'" />
              </el-form-item>
              <el-form-item label="核验时间">
                <el-date-picker
                  v-model="form.verifiedAt"
                  type="datetime"
                  placeholder="核验时间"
                  value-format="YYYY-MM-DD HH:mm:ss"
                  class="add-field add-field--time"
                  :disabled="form.status !== 'pending'"
                />
              </el-form-item>
              <el-form-item label="核验结论">
                <el-select v-model="form.verifyResult" class="add-field add-field--result" :disabled="form.status !== 'pending'">
                  <el-option label="合格可回库" value="pass" />
                  <el-option label="需重新处理" value="reprocess" />
                  <el-option label="报废" value="scrap" />
                  <el-option label="隔离待评估" value="isolate_eval" />
                </el-select>
              </el-form-item>
              <el-form-item label="备注">
                <el-input v-model="form.verifyRemark" clearable placeholder="备注" class="add-field-remark" :disabled="form.status !== 'pending'" />
              </el-form-item>
            </el-form>
          </div>
          <div ref="billSplitRef" class="pack-cfg-body bill-detail-body bill-split-body">
            <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill" :style="billLeftPaneStyle">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="linkedTableRef"
                  :data="lines"
                  border
                  height="100%"
                  class="detail-table add-draft-table"
                  empty-text="暂无退库明细"
                  highlight-current-row
                  @current-change="onLinkedCurrentChange"
                >
                  <el-table-column prop="barcode" label="包条码" min-width="140" show-overflow-tooltip />
                  <el-table-column prop="templateCode" label="包编码" min-width="110" show-overflow-tooltip />
                  <el-table-column prop="templateName" label="包名称" min-width="140" show-overflow-tooltip />
                  <el-table-column label="包类别" min-width="100" show-overflow-tooltip>
                    <template #default="{ row }">{{ formatPackCategory(row.packCategory) }}</template>
                  </el-table-column>
                  <el-table-column prop="expireDate" label="失效日期" width="120" align="center" />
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
            <el-button v-if="form.status === 'pending'" type="success" :loading="approving" @click="approveCurrent">审批退库</el-button>
            <el-button @click="addVisible = false">关闭</el-button>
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
            empty-text="暂无退库审批"
            @selection-change="onSelectionChange"
            @sort-change="onSortChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" fixed />
            <el-table-column prop="billNo" label="单号" min-width="150" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="deptName" label="退库科室" min-width="120" show-overflow-tooltip />
            <el-table-column prop="warehouseName" label="仓库" min-width="120" show-overflow-tooltip />
            <el-table-column prop="templateName" label="包名称" min-width="160" show-overflow-tooltip />
            <el-table-column prop="qty" label="退库数量" width="96" align="center" />
            <el-table-column prop="returnedQty" label="已退数量" width="96" align="center" />
            <el-table-column prop="createdByName" label="制单人" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="createdAt" label="制单日期" width="120" align="center" />
            <el-table-column prop="status" label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)" size="small" effect="light">{{ statusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="submittedByName" label="提交人" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="submittedAt" label="提交日期" width="120" align="center" />
            <el-table-column prop="returnReason" label="退库原因" min-width="140" show-overflow-tooltip />
            <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
            <el-table-column label="操作" width="140" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="viewRow(row)">查看</el-button>
                <el-button v-if="row.status === 'pending'" type="success" link size="small" @click="approveRow(row)">审批</el-button>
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
import { computed, nextTick, onActivated, onMounted, onUnmounted, reactive, ref } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import http from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const depts = ref([])
const warehouses = ref([])
const rows = ref([])
const selected = ref([])
const loading = ref(false)
const approving = ref(false)
const page = ref(1)
const pageSize = ref(10)
const sortProp = ref('billNo')
const sortOrder = ref('')
const panelRef = ref(null)
const addVisible = ref(false)
const viewingId = ref('')
const linkedTableRef = ref(null)
const productTableRef = ref(null)
const billSplitRef = ref(null)
const lines = ref([])
const activeLine = ref(null)
const billLeftWidth = ref(620)
const form = reactive(emptyForm())
const templateDetailCache = new Map()

const packCategoryMap = {
  cssd_set: '器械包',
  or_set: '手术包',
  clinic_set: '科室包',
  loan: '寄消包',
  external: '外来器械'
}

const query = reactive({
  deptId: '',
  warehouseId: '',
  billNo: '',
  packName: '',
  status: '',
  dateFrom: '',
  dateTo: ''
})
const appliedQuery = reactive({ ...query })
const statusMap = { pending: '待退库', done: '已退库', voided: '作废' }

function statusLabel(s) {
  return statusMap[s] || s
}
function statusType(s) {
  if (s === 'pending') return 'warning'
  if (s === 'done') return 'success'
  if (s === 'voided') return 'danger'
  return ''
}
function mapBillStatus(raw) {
  const s = String(raw || '')
  if (s === 'submitted' || s === 'pending') return 'pending'
  if (s === 'closed' || s === 'done') return 'done'
  if (s === 'voided' || s === 'cancelled') return 'voided'
  return s || 'pending'
}
function mapVerifyDest(raw) {
  const s = String(raw || '').trim()
  if (s === 'wash' || s === '清洗回收') return 'wash'
  if (s === 'scrap' || s === '报废台账') return 'scrap'
  if (s === 'isolate' || s === '隔离区') return 'isolate'
  return 'sterile'
}
function mapVerifyResult(raw) {
  const s = String(raw || '').trim()
  if (s === 'reprocess' || s === '需重新处理') return 'reprocess'
  if (s === 'scrap' || s === '报废') return 'scrap'
  if (s === 'isolate_eval' || s === '隔离待评估') return 'isolate_eval'
  return 'pass'
}
function currentStaff() {
  try {
    return JSON.parse(localStorage.getItem('cssd_staff') || '{}') || {}
  } catch {
    return {}
  }
}
function nowText() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}
function formatDateTime(v) {
  const s = String(v || '').trim()
  if (!s) return ''
  return s.replace('T', ' ').slice(0, 19)
}
function formatPackCategory(v) {
  const s = String(v || '').trim()
  return packCategoryMap[s] || s || ''
}
function emptyForm() {
  const staff = currentStaff()
  const now = nowText()
  return {
    billNo: '',
    status: 'pending',
    deptId: '',
    deptName: '',
    warehouseId: '',
    warehouseName: '',
    returnReason: '',
    verifyDest: 'sterile',
    receivedAt: now,
    verifyStaffName: staff.staffName || '',
    verifiedAt: now,
    verifyResult: 'pass',
    verifyRemark: '',
    remark: '',
    applicantName: ''
  }
}

const totalQty = computed(() => lines.value.length)
const activeProducts = computed(() => activeLine.value?.products || [])
const billLeftPaneStyle = computed(() => ({
  width: billLeftWidth.value + 'px',
  flex: '0 0 ' + billLeftWidth.value + 'px'
}))
const filteredRows = computed(() => {
  const q = appliedQuery
  return rows.value.filter((r) => {
    if (q.deptId && r.deptId && r.deptId !== q.deptId) return false
    if (q.warehouseId && r.warehouseId && r.warehouseId !== q.warehouseId) return false
    if (q.billNo && !(r.billNo || '').includes(q.billNo.trim())) return false
    if (q.packName) {
      const kw = q.packName.trim()
      if (!(r.templateName || '').includes(kw) && !(r.barcodes || '').includes(kw)) return false
    }
    if (q.status && r.status !== q.status) return false
    if (q.dateFrom && r.createdAt && r.createdAt < q.dateFrom) return false
    if (q.dateTo && r.createdAt && r.createdAt > q.dateTo) return false
    return true
  })
})
const sortedRows = computed(() => {
  const list = [...filteredRows.value]
  if (!sortOrder.value || !sortProp.value) return list
  const dir = sortOrder.value === 'ascending' ? 1 : -1
  return list.sort((a, b) => String(a?.[sortProp.value] ?? '').localeCompare(String(b?.[sortProp.value] ?? ''), 'zh-CN', { numeric: true }) * dir)
})
const pagedRows = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return sortedRows.value.slice(start, start + pageSize.value)
})
function rowIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}
function search() {
  Object.assign(appliedQuery, query)
  page.value = 1
}
function resetQuery() {
  query.deptId = ''
  query.warehouseId = ''
  query.billNo = ''
  query.packName = ''
  query.status = ''
  query.dateFrom = ''
  query.dateTo = ''
  search()
}
function onSelectionChange(list) {
  selected.value = list || []
}
function onSortChange({ prop, order }) {
  sortProp.value = prop || 'billNo'
  sortOrder.value = order || ''
}

function resetViewForm() {
  Object.assign(form, emptyForm())
  viewingId.value = ''
  lines.value = []
  activeLine.value = null
}

async function loadTemplateDetail(templateId) {
  if (!templateId) return { packCategory: '', products: [] }
  if (templateDetailCache.has(templateId)) return templateDetailCache.get(templateId)
  try {
    const data = (await http.get('/md/templates/' + templateId))?.data || {}
    const tpl = data.template || {}
    const products = (data.items || []).map((it) => ({
      instrumentCode: it.instrumentCode || '',
      instrumentName: it.instrumentName || '',
      spec: it.spec || '',
      model: it.model || '',
      unitName: it.unitName || '',
      qty: Number(it.qty || 1),
      manufacturerName: it.manufacturerName || ''
    }))
    const detail = { packCategory: tpl.packCategory || '', products }
    templateDetailCache.set(templateId, detail)
    return detail
  } catch {
    return { packCategory: '', products: [] }
  }
}

async function toLine(inst) {
  const detail = await loadTemplateDetail(inst.templateId)
  return {
    instanceId: inst.instanceId || inst.id,
    barcode: inst.barcode || '',
    templateId: inst.templateId || '',
    templateCode: inst.templateCode || '',
    templateName: inst.templateName || '',
    packCategory: inst.packCategory || detail.packCategory || '',
    expireDate: String(inst.expireDate || '').slice(0, 10),
    products: detail.products
  }
}

function onLinkedCurrentChange(row) {
  activeLine.value = row || null
}

async function viewRow(row) {
  viewingId.value = row.id || ''
  addVisible.value = true
  Object.assign(form, emptyForm(), {
    billNo: row.billNo || '',
    status: row.status || 'pending',
    deptId: row.deptId || '',
    deptName: row.deptName || '',
    warehouseId: row.warehouseId || '',
    warehouseName: row.warehouseName || '',
    returnReason: row.returnReason || '',
    verifyDest: mapVerifyDest(row.verifyDest),
    receivedAt: formatDateTime(row.receivedAt) || (row.status === 'pending' ? nowText() : ''),
    verifyStaffName: row.verifyStaffName || (row.status === 'pending' ? (currentStaff().staffName || '') : ''),
    verifiedAt: formatDateTime(row.verifiedAt) || (row.status === 'pending' ? nowText() : ''),
    verifyResult: mapVerifyResult(row.verifyResult),
    verifyRemark: row.verifyRemark || '',
    remark: row.remark || '',
    applicantName: row.applicantName || row.createdByName || ''
  })
  try {
    const items = (await http.get('/return-apply/' + row.id + '/items'))?.data || []
    const next = []
    for (const it of items) {
      next.push(await toLine(it))
    }
    lines.value = next
    activeLine.value = next[0] || null
    await nextTick()
    linkedTableRef.value?.setCurrentRow?.(activeLine.value)
  } catch (e) {
    ElMessage.error(e?.message || '退库明细加载失败')
  }
}

async function doApprove(ids, bills, payload) {
  const pending = (bills || []).filter((r) => r.status === 'pending')
  if (!pending.length) {
    ElMessage.warning('请选择待退库的退库申请')
    return false
  }
  const staff = currentStaff()
  const now = nowText()
  const body = {
    verifyDest: mapVerifyDest(payload?.verifyDest),
    receivedAt: payload?.receivedAt || now,
    verifyStaffName: payload?.verifyStaffName || staff.staffName || '',
    verifiedAt: payload?.verifiedAt || now,
    verifyResult: mapVerifyResult(payload?.verifyResult),
    verifyRemark: payload?.verifyRemark || ''
  }
  try {
    await ElMessageBox.confirm(`确认审批选中的 ${pending.length} 张退库申请？`, '审批退库', { type: 'warning' })
  } catch {
    return false
  }
  approving.value = true
  let ok = 0
  for (const row of pending) {
    try {
      await http.post('/return-approve/' + row.id + '/approve', body, { silent: true })
      ok += 1
    } catch (e) {
      ElMessage.error(e?.message || `审批失败：${row.billNo || ''}`)
    }
  }
  approving.value = false
  if (ok) ElMessage.success(`已审批 ${ok} 张退库申请`)
  await loadList()
  return ok > 0
}

async function approveSelected() {
  await doApprove(null, selected.value, { verifyDest: 'sterile', verifyResult: 'pass' })
}
async function approveRow(row) {
  await doApprove(null, [row], { verifyDest: row.verifyDest || 'sterile', verifyResult: row.verifyResult || 'pass' })
}
async function approveCurrent() {
  if (!String(form.verifyStaffName || '').trim()) {
    ElMessage.warning('请填写核验人')
    return
  }
  if (!form.receivedAt) {
    ElMessage.warning('请填写接收时间')
    return
  }
  if (!form.verifiedAt) {
    ElMessage.warning('请填写核验时间')
    return
  }
  const ok = await doApprove(null, [{ id: viewingId.value, billNo: form.billNo, status: form.status }], form)
  if (ok) addVisible.value = false
}

async function loadList() {
  loading.value = true
  try {
    const records = (await http.get('/return-approve', { params: { page: 1, size: 200 } }))?.data?.records || []
    const mapped = []
    for (const r of records) {
      let items = []
      try {
        items = (await http.get('/return-apply/' + r.id + '/items'))?.data || []
      } catch {
        items = []
      }
      mapped.push({
        id: r.id,
        billNo: r.billNo || '',
        deptId: r.deptId || '',
        deptName: r.deptName || '',
        warehouseId: r.warehouseId || '',
        warehouseName: r.warehouseName || '',
        templateName: items.map((it) => it.templateName).filter(Boolean).join('、'),
        barcodes: items.map((it) => it.barcode).filter(Boolean).join('、'),
        qty: items.length || r.qty || 0,
        returnedQty: r.returnedQty || 0,
        status: mapBillStatus(r.billStatus),
        createdByName: r.createdByName || r.applicantName || '',
        createdAt: String(r.createdAt || '').slice(0, 10),
        submittedByName: r.applicantName || r.createdByName || '',
        submittedAt: String(r.submittedAt || '').slice(0, 10),
        returnReason: r.returnReason || '',
        verifyDest: mapVerifyDest(r.verifyDest),
        receivedAt: formatDateTime(r.receivedAt),
        verifyStaffName: r.verifyStaffName || '',
        verifiedAt: formatDateTime(r.verifiedAt),
        verifyResult: r.verifyResult || '',
        verifyRemark: r.verifyRemark || '',
        remark: r.remark || '',
        applicantName: r.applicantName || ''
      })
    }
    rows.value = mapped.filter((r) => r.status !== 'draft')
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '退库审批加载失败')
  } finally {
    loading.value = false
  }
}

function layoutBillTables() {
  nextTick(() => {
    linkedTableRef.value?.doLayout?.()
    productTableRef.value?.doLayout?.()
  })
}

let splitStartX = 0
let splitStartW = 620
function onBillSplitMove(e) {
  const wrap = billSplitRef.value
  if (!wrap) return
  const total = wrap.clientWidth
  const minL = 280
  const minR = 360
  const maxL = Math.max(minL, total - minR - 6)
  billLeftWidth.value = Math.min(maxL, Math.max(minL, splitStartW + (e.clientX - splitStartX)))
  layoutBillTables()
}
function stopBillSplitDrag() {
  document.removeEventListener('mousemove', onBillSplitMove)
  document.removeEventListener('mouseup', stopBillSplitDrag)
  document.body.style.cursor = ''
  document.body.style.userSelect = ''
}
function onBillSplitDown(e) {
  splitStartX = e.clientX
  splitStartW = billLeftWidth.value
  document.addEventListener('mousemove', onBillSplitMove)
  document.addEventListener('mouseup', stopBillSplitDrag)
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
}

onMounted(async () => {
  try {
    depts.value = (await http.get('/md/depts', { params: { size: 200 } }))?.data?.records || []
  } catch {
    depts.value = []
  }
  try {
    warehouses.value = (await http.get('/md/warehouses', { params: { size: 200 } }))?.data?.records || []
  } catch {
    warehouses.value = []
  }
  search()
  await loadList()
})
onActivated(() => {
  loadList()
})
onUnmounted(() => {
  stopBillSplitDrag()
  addVisible.value = false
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
.search-ctl--dept,
.search-ctl--tpl { width: 220px; }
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
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal) {
  height: 14px !important;
  opacity: 1 !important;
}
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal .el-scrollbar__thumb) {
  border-radius: 7px;
  background: #333;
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
.clinical-panel :deep(.clinical-dialog-modal.el-overlay),
.clinical-panel :deep(.clinical-tpl-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 20 !important;
}
.clinical-panel :deep(.clinical-dialog-modal .el-overlay-dialog),
.clinical-panel :deep(.clinical-tpl-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: stretch !important;
  justify-content: stretch !important;
  padding: 3px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.clinical-panel :deep(.add-item-dialog.el-dialog) {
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
.clinical-panel :deep(.add-item-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  flex-shrink: 0;
}
.clinical-panel :deep(.add-item-dialog .el-dialog__body) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  padding: 3px !important;
  display: flex;
  flex-direction: column;
}
.clinical-panel :deep(.add-item-dialog .el-dialog__footer) {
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
  color: #1f2a37;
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
.add-dialog-close:hover {
  background: #ff4d4f;
  color: #fff;
}
.add-dialog-main {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.add-search-box,
.add-action-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 3px 8px;
}
.add-form-grid--row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
}
.add-verify-row {
  margin-top: 2px;
}
.add-form-grid--row :deep(.el-form-item) {
  margin: 2px 8px 2px 0;
}
.add-form-grid--row :deep(.add-field--emph .el-select__selected-item:not(.is-transparent)),
.add-form-grid--row :deep(.add-field--emph .el-input__inner),
.add-form-grid--row :deep(.add-field--emph.is-disabled .el-input__inner) {
  color: #f56c6c;
  -webkit-text-fill-color: #f56c6c;
}
.add-field--bill, .add-field--tpl { width: 220px; }
.add-field--dept { width: 160px; }
.add-field--staff { width: 120px; }
.add-field--qty { width: 72px; }
.add-field--time,
.add-verify-row :deep(.add-field--time.el-date-editor) { width: 186px; }
.add-field--result { width: 140px; }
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
  align-items: center;
  justify-content: center;
  gap: 12px;
  width: 100%;
}
.pack-cfg-body {
  flex: 1;
  min-height: 0;
  display: flex;
  overflow: hidden;
}
.pack-cfg-tree-pane--bill {
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  overflow: hidden;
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
}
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
.bill-detail-body { flex: 1; min-height: 0; }
</style>
