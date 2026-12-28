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
            <el-form-item label="单号">
              <el-input v-model="query.billNo" clearable placeholder="不良事件单号" class="search-ctl search-ctl--bill" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="包名称">
              <el-input v-model="query.packName" clearable placeholder="包名称 / 包条码" class="search-ctl search-ctl--bill" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="事件类型">
              <el-select v-model="query.eventType" clearable placeholder="全部" class="search-ctl search-ctl--dept">
                <el-option v-for="t in eventTypes" :key="t.value" :label="t.label" :value="t.value" />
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
            <el-form-item v-if="mode !== 'ledger'" label="状态">
              <el-select v-model="query.status" clearable placeholder="全部" class="search-ctl search-ctl--date">
                <el-option v-if="mode === 'register'" label="未提交" value="draft" />
                <el-option label="待审批" value="submitted" />
                <el-option label="已通过" value="approved" />
                <el-option label="已驳回" value="rejected" />
                <el-option label="作废" value="voided" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="action-box">
        <el-button v-if="mode === 'register'" type="primary" @click="openAddDialog">新增</el-button>
        <el-button v-if="mode === 'register'" type="success" @click="submitSelected">提交</el-button>
        <el-button v-if="mode === 'approve'" type="success" @click="openApproveSelected">质控审批</el-button>
        <el-button :icon="Refresh" @click="loadList">刷新</el-button>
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
        @closed="resetAddForm"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">{{ addDialogTitle }}</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="addVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main ae-dialog-main">
          <section class="ae-section">
            <div class="ae-section-hd">基础信息</div>
            <div class="ae-grid">
              <div class="ae-item">
                <span class="ae-label">事件编号:</span>
                <el-input :model-value="form.billNo" disabled placeholder="保存后自动生成" />
              </div>
              <div class="ae-item">
                <span class="ae-label">上报人:</span>
                <el-input :model-value="form.reporterName" disabled />
              </div>
              <div class="ae-item">
                <span class="ae-label">上报科室:</span>
                <el-select v-model="form.deptId" filterable clearable placeholder="请选择科室" :disabled="viewOnly">
                  <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
                </el-select>
              </div>
              <div class="ae-item">
                <span class="ae-label">上报时间:</span>
                <el-date-picker v-model="form.reportedAt" type="datetime" placeholder="上报时间" value-format="YYYY-MM-DD HH:mm:ss" :disabled="viewOnly" />
              </div>
              <div class="ae-item">
                <span class="ae-label">事件发生时间:</span>
                <el-date-picker v-model="form.occurredAt" type="datetime" placeholder="事件发生时间" value-format="YYYY-MM-DD HH:mm:ss" :disabled="viewOnly" />
              </div>
              <div class="ae-item">
                <span class="ae-label">发生地点:</span>
                <el-input v-model="form.occurPlace" clearable placeholder="发生地点" :disabled="viewOnly" />
              </div>
            </div>
          </section>

          <section class="ae-section">
            <div class="ae-section-hd">事件信息</div>
            <div class="ae-grid">
              <div class="ae-item">
                <span class="ae-label">事件类型:</span>
                <el-select v-model="form.eventType" placeholder="事件类型" :disabled="viewOnly">
                  <el-option v-for="t in eventTypes" :key="t.value" :label="t.label" :value="t.value" />
                </el-select>
              </div>
              <div class="ae-item">
                <span class="ae-label">不良事件等级:</span>
                <el-select v-model="form.severity" placeholder="不良事件等级" :disabled="viewOnly">
                  <el-option v-for="t in severityOptions" :key="t.value" :label="t.label" :value="t.value" />
                </el-select>
              </div>
              <div class="ae-item">
                <span class="ae-label">患者姓名:</span>
                <el-input v-model="form.patientName" clearable placeholder="患者姓名" :disabled="viewOnly" />
              </div>
              <div class="ae-item">
                <span class="ae-label">住院号:</span>
                <el-input v-model="form.patientNo" clearable placeholder="住院号" :disabled="viewOnly" />
              </div>
              <div class="ae-item">
                <span class="ae-label">手术名称:</span>
                <el-input v-model="form.surgeryName" clearable placeholder="手术名称" :disabled="viewOnly" />
              </div>
              <div class="ae-item ae-item--split">
                <span class="ae-label">手术间:</span>
                <el-input v-model="form.surgeryRoom" clearable placeholder="手术间" :disabled="viewOnly" />
                <span class="ae-label ae-label--inline">台次:</span>
                <el-input v-model="form.surgerySeq" clearable placeholder="台次" :disabled="viewOnly" />
              </div>
            </div>
          </section>

          <section class="ae-section ae-section--packs">
            <div class="ae-section-hd">关联器械包</div>
            <div class="ae-pack-scan">
              <el-input
                ref="packCodeInputRef"
                v-model="pickPackCode"
                clearable
                placeholder="请扫描包条码"
                :disabled="viewOnly"
                @keyup.enter="addDetailLine"
              />
            </div>
            <div class="add-dialog-table-wrap ae-pack-table">
              <el-table
                ref="linkedTableRef"
                :data="lines"
                border
                height="100%"
                class="detail-table add-draft-table"
                empty-text="请扫描包条码添加关联器械包"
              >
                <el-table-column prop="barcode" label="包条码" min-width="160" show-overflow-tooltip />
                <el-table-column prop="templateName" label="包名称" min-width="160" show-overflow-tooltip />
                <el-table-column prop="sterBatch" label="灭菌批次" min-width="140" show-overflow-tooltip />
                <el-table-column prop="expireDate" label="失效日期" width="140" align="center" />
                <el-table-column v-if="!viewOnly" label="操作" width="80" align="center">
                  <template #default="{ $index }">
                    <el-button type="danger" link size="small" @click.stop="removeLine($index)">移除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </section>

          <section class="ae-section">
            <div class="ae-section-hd">事件描述与附件</div>
            <div class="ae-desc-box">
              <el-input
                v-model="form.eventDesc"
                type="textarea"
                :rows="3"
                maxlength="1000"
                placeholder="请填写事件描述"
                :disabled="viewOnly"
              />
              <div class="ae-attach-list">
                <div v-for="(file, idx) in attachments" :key="file.name + '-' + idx" class="ae-attach-item">
                  <button type="button" class="ae-attach-thumb" :title="file.name" @click="previewAttachment(file)">
                    <img v-if="isImageAttachment(file)" :src="file.dataUrl" :alt="file.name" />
                    <span v-else class="ae-attach-file">附件</span>
                  </button>
                  <span class="ae-attach-name" :title="file.name">{{ file.name }}</span>
                  <el-button v-if="!viewOnly" link type="danger" @click="removeAttachment(idx)">删除</el-button>
                </div>
                <el-upload
                  v-if="!viewOnly"
                  :auto-upload="false"
                  :show-file-list="false"
                  accept=".jpg,.jpeg,.png,.webp,.gif,.pdf,.doc,.docx"
                  :on-change="onAttachmentChange"
                >
                  <button type="button" class="ae-attach-add" title="上传附件">+</button>
                </el-upload>
              </div>
            </div>
          </section>

          <section v-if="mode !== 'register' || form.status === 'approved' || form.status === 'rejected' || form.status === 'submitted'" class="ae-section">
            <div class="ae-section-hd">质控审批</div>
            <div class="ae-grid">
              <div class="ae-item">
                <span class="ae-label">审批结论:</span>
                <el-select v-model="form.approveResult" :disabled="mode !== 'approve' || form.status !== 'submitted'">
                  <el-option label="通过" value="pass" />
                  <el-option label="驳回" value="reject" />
                </el-select>
              </div>
              <div class="ae-item">
                <span class="ae-label">审批人:</span>
                <el-input v-model="form.approveStaffName" clearable placeholder="审批人" :disabled="mode !== 'approve' || form.status !== 'submitted'" />
              </div>
              <div class="ae-item">
                <span class="ae-label">审批时间:</span>
                <el-date-picker v-model="form.approvedAt" type="datetime" placeholder="审批时间" value-format="YYYY-MM-DD HH:mm:ss" :disabled="mode !== 'approve' || form.status !== 'submitted'" />
              </div>
              <div class="ae-item">
                <span class="ae-label">原因分析:</span>
                <el-input v-model="form.causeAnalysis" clearable placeholder="原因分析" :disabled="mode !== 'approve' || form.status !== 'submitted'" />
              </div>
              <div class="ae-item">
                <span class="ae-label">整改措施:</span>
                <el-input v-model="form.capaAction" clearable placeholder="整改措施" :disabled="mode !== 'approve' || form.status !== 'submitted'" />
              </div>
              <div class="ae-item">
                <span class="ae-label">审批意见:</span>
                <el-input v-model="form.approveRemark" clearable placeholder="审批意见" :disabled="mode !== 'approve' || form.status !== 'submitted'" />
              </div>
            </div>
          </section>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button v-if="!viewOnly" type="primary" plain :loading="saving" @click="submitAdd">保存草稿</el-button>
            <el-button v-if="!viewOnly" type="primary" :loading="saving" @click="submitReport">提交上报</el-button>
            <el-button v-if="!viewOnly" @click="resetDialogForm">重置</el-button>
            <el-button v-if="viewOnly && mode !== 'approve'" @click="addVisible = false">关闭</el-button>
            <el-button v-if="mode === 'approve' && form.status === 'submitted'" type="success" :loading="saving" @click="confirmApprove">确认审批</el-button>
            <el-button v-if="mode === 'approve'" @click="addVisible = false">取消</el-button>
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
            :empty-text="emptyText"
            @selection-change="onSelectionChange"
            @sort-change="onSortChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" fixed />
            <el-table-column prop="billNo" label="单号" min-width="150" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="deptName" label="上报科室" min-width="120" show-overflow-tooltip />
            <el-table-column label="事件类型" min-width="120" align="center">
              <template #default="{ row }">{{ typeLabel(row.eventType) }}</template>
            </el-table-column>
            <el-table-column label="不良事件等级" width="120" align="center">
              <template #default="{ row }">{{ severityLabel(row.severity) }}</template>
            </el-table-column>
            <el-table-column prop="templateName" label="包名称" min-width="140" show-overflow-tooltip />
            <el-table-column prop="qty" label="涉及数量" width="90" align="center" />
            <el-table-column prop="reporterName" label="上报人" min-width="90" align="center" show-overflow-tooltip />
            <el-table-column prop="occurredDate" label="发生日期" width="120" align="center" />
            <el-table-column prop="status" label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)" size="small" effect="light">{{ statusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column v-if="mode !== 'register'" prop="approveStaffName" label="审批人" min-width="90" align="center" show-overflow-tooltip />
            <el-table-column v-if="mode !== 'register'" prop="approvedDate" label="审批日期" width="120" align="center" />
            <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
            <el-table-column label="操作" width="150" align="center" fixed="right">
              <template #default="{ row }">
                <template v-if="mode === 'register' && (row.status === 'draft' || row.status === 'rejected')">
                  <el-button type="primary" link size="small" @click="editRow(row)">修改</el-button>
                  <el-button v-if="row.status === 'draft'" type="danger" link size="small" @click="removeRow(row)">删除</el-button>
                  <el-button v-else type="danger" link size="small" @click="voidRow(row)">作废</el-button>
                </template>
                <template v-else-if="mode === 'approve'">
                  <el-button v-if="row.status === 'submitted'" type="primary" link size="small" @click="openApprove(row)">审批</el-button>
                  <el-button v-else type="primary" link size="small" @click="viewRow(row)">查看</el-button>
                </template>
                <template v-else>
                  <el-button type="primary" link size="small" @click="viewRow(row)">查看</el-button>
                  <el-button v-if="mode === 'register' && row.status === 'submitted'" type="danger" link size="small" @click="voidRow(row)">作废</el-button>
                </template>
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
import { useRoute } from 'vue-router'
import { Search, Refresh } from '@element-plus/icons-vue'
import http from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const mode = computed(() => route.meta?.adverseMode || 'register')
const emptyText = computed(() => {
  if (mode.value === 'approve') return '暂无不良事件审批记录'
  if (mode.value === 'ledger') return '暂无不良事件台账'
  return '暂无不良事件'
})

const eventTypes = [
  { value: 'wet', label: '湿包' },
  { value: 'pack_break', label: '包装破损' },
  { value: 'label', label: '标识错误' },
  { value: 'missing', label: '器械缺失损坏' },
  { value: 'ster_fail', label: '灭菌不合格' },
  { value: 'bio_fail', label: '生物监测不合格' },
  { value: 'expired', label: '过期包' },
  { value: 'dist_error', label: '发放错误' },
  { value: 'wash_fail', label: '清洗不合格' },
  { value: 'other', label: '其他' }
]
const severityOptions = [
  { value: 'I', label: 'I级' },
  { value: 'II', label: 'II级' },
  { value: 'III', label: 'III级' },
  { value: 'IV', label: 'IV级' }
]

const panelRef = ref(null)
const packCodeInputRef = ref(null)
const linkedTableRef = ref(null)
const depts = ref([])
const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const selected = ref([])
const page = ref(1)
const pageSize = ref(10)
const sortProp = ref('billNo')
const sortOrder = ref('')
const addVisible = ref(false)
const viewOnly = ref(false)
const editingId = ref('')
const lines = ref([])
const attachments = ref([])
const pickPackCode = ref('')
const formSnapshot = ref(null)

const query = reactive({
  deptId: '',
  billNo: '',
  packName: '',
  eventType: '',
  status: '',
  dateFrom: '',
  dateTo: ''
})
const appliedQuery = reactive({ ...query })

function nowText() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}:${p(d.getSeconds())}`
}
function currentStaff() {
  try {
    return JSON.parse(localStorage.getItem('cssd_staff') || 'null') || {}
  } catch {
    return {}
  }
}
function currentStaffName() {
  const staff = currentStaff()
  return staff?.staffName || staff?.name || ''
}
function currentStaffDeptId() {
  return currentStaff()?.deptId || ''
}
function emptyForm() {
  return {
    status: 'draft',
    billNo: '',
    deptId: currentStaffDeptId(),
    eventType: 'pack_break',
    eventStage: '',
    severity: 'III',
    occurredAt: nowText(),
    foundAt: nowText(),
    reportedAt: nowText(),
    occurPlace: '',
    reporterName: currentStaffName(),
    patientName: '',
    patientNo: '',
    surgeryName: '',
    surgeryRoom: '',
    surgerySeq: '',
    eventDesc: '',
    immediateAction: '',
    remark: '',
    approveResult: 'pass',
    approveStaffName: '',
    approvedAt: nowText(),
    causeAnalysis: '',
    capaAction: '',
    approveRemark: ''
  }
}
const form = reactive(emptyForm())

function statusLabel(s) {
  if (s === 'draft') return '未提交'
  if (s === 'submitted') return '待审批'
  if (s === 'approved') return '已通过'
  if (s === 'rejected') return '已驳回'
  if (s === 'voided') return '作废'
  return s || ''
}
function statusType(s) {
  if (s === 'draft') return 'info'
  if (s === 'submitted') return 'warning'
  if (s === 'approved') return 'success'
  if (s === 'rejected') return 'danger'
  if (s === 'voided') return 'info'
  return ''
}
function typeLabel(v) {
  return eventTypes.find((x) => x.value === v)?.label || v || ''
}
function severityLabel(v) {
  if (v === 'I' || v === 'major') return 'I级'
  if (v === 'II' || v === 'serious') return 'II级'
  if (v === 'IV') return 'IV级'
  return 'III级'
}
function normalizeSeverity(v) {
  if (v === 'I' || v === 'major') return 'I'
  if (v === 'II' || v === 'serious') return 'II'
  if (v === 'IV') return 'IV'
  return 'III'
}
function dateOnly(v) {
  const s = String(v || '')
  return s.length >= 10 ? s.slice(0, 10) : s
}
function formatDateTime(v) {
  const s = String(v || '').trim()
  if (!s) return ''
  return s.replace('T', ' ').slice(0, 19)
}

const addDialogTitle = computed(() => {
  if (mode.value === 'approve') return '质控审批'
  if (mode.value === 'ledger' || viewOnly.value) return '查看不良事件'
  if (editingId.value) return '修改不良事件'
  return '新增不良事件上报'
})
const filteredRows = computed(() => {
  const q = appliedQuery
  return rows.value.filter((r) => {
    if (q.deptId && r.deptId && r.deptId !== q.deptId) return false
    if (q.billNo && !(r.billNo || '').includes(q.billNo.trim())) return false
    if (q.packName) {
      const kw = q.packName.trim()
      if (!(r.templateName || '').includes(kw) && !(r.barcodes || '').includes(kw)) return false
    }
    if (q.eventType && r.eventType !== q.eventType) return false
    if (q.status && r.status !== q.status) return false
    if (q.dateFrom && r.occurredDate && r.occurredDate < q.dateFrom) return false
    if (q.dateTo && r.occurredDate && r.occurredDate > q.dateTo) return false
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
  query.billNo = ''
  query.packName = ''
  query.eventType = ''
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
function parseAttachments(raw) {
  if (Array.isArray(raw)) return raw.filter((x) => x && x.name)
  const text = String(raw || '').trim()
  if (!text) return []
  try {
    const list = JSON.parse(text)
    return Array.isArray(list) ? list.filter((x) => x && x.name) : []
  } catch {
    return []
  }
}
function snapshotDialog() {
  formSnapshot.value = {
    form: { ...form },
    lines: lines.value.map((x) => ({ ...x })),
    attachments: attachments.value.map((x) => ({ ...x })),
    editingId: editingId.value,
    viewOnly: viewOnly.value
  }
}
function resetAddForm() {
  Object.assign(form, emptyForm())
  viewOnly.value = mode.value !== 'register'
  editingId.value = ''
  lines.value = []
  attachments.value = []
  pickPackCode.value = ''
}
function resetDialogForm() {
  const snap = formSnapshot.value
  if (snap) {
    Object.assign(form, emptyForm(), snap.form)
    lines.value = (snap.lines || []).map((x) => ({ ...x }))
    attachments.value = (snap.attachments || []).map((x) => ({ ...x }))
    editingId.value = snap.editingId || ''
    viewOnly.value = !!snap.viewOnly
  } else {
    resetAddForm()
    viewOnly.value = false
  }
  pickPackCode.value = ''
  nextTick(() => packCodeInputRef.value?.focus?.())
}
function openAddDialog() {
  resetAddForm()
  viewOnly.value = false
  snapshotDialog()
  addVisible.value = true
  nextTick(() => packCodeInputRef.value?.focus?.())
}
function removeLine(index) {
  lines.value.splice(index, 1)
}
function isImageAttachment(file) {
  const name = String(file?.name || '').toLowerCase()
  const url = String(file?.dataUrl || '')
  return url.startsWith('data:image/') || /\.(jpg|jpeg|png|webp|gif)$/.test(name)
}
function onAttachmentChange(file) {
  const raw = file?.raw
  if (!raw) return
  if (raw.size > 3 * 1024 * 1024) {
    ElMessage.warning('附件请控制在 3MB 以内')
    return
  }
  if (attachments.value.length >= 6) {
    ElMessage.warning('最多上传 6 个附件')
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    attachments.value.push({ name: raw.name, dataUrl: String(reader.result || '') })
  }
  reader.readAsDataURL(raw)
}
function removeAttachment(index) {
  attachments.value.splice(index, 1)
}
function previewAttachment(file) {
  if (!file?.dataUrl) return
  const a = document.createElement('a')
  a.href = file.dataUrl
  a.target = '_blank'
  a.rel = 'noopener'
  a.download = file.name || 'attachment'
  a.click()
}

async function toLine(inst) {
  return {
    instanceId: inst.instanceId || inst.id,
    barcode: inst.barcode || '',
    templateId: inst.templateId || '',
    templateCode: inst.templateCode || '',
    templateName: inst.templateName || '',
    packCategory: inst.packCategory || '',
    sterBatch: inst.sterBatch || '',
    expireDate: inst.expireDate ? String(inst.expireDate).slice(0, 10) : ''
  }
}
async function addDetailLine() {
  const code = String(pickPackCode.value || '').trim()
  if (!code) return
  if (lines.value.some((x) => x.barcode === code)) {
    ElMessage.warning('该包已在明细中')
    return
  }
  try {
    const inst = (await http.get('/adverse-event/lookup', { params: { barcode: code } }))?.data
    const line = await toLine(inst || {})
    lines.value.push(line)
    pickPackCode.value = ''
  } catch (e) {
    ElMessage.error(e?.message || '未找到包')
  }
}

async function fillForm(row, readonly) {
  resetAddForm()
  viewOnly.value = readonly
  editingId.value = row.id
  form.status = row.status
  form.billNo = row.billNo || ''
  form.deptId = row.deptId || ''
  form.eventType = row.eventType || 'other'
  form.eventStage = row.eventStage || ''
  form.severity = normalizeSeverity(row.severity)
  form.occurredAt = formatDateTime(row.occurredAt)
  form.foundAt = formatDateTime(row.foundAt)
  form.reportedAt = formatDateTime(row.reportedAt) || formatDateTime(row.foundAt) || formatDateTime(row.createdAt)
  form.occurPlace = row.occurPlace || ''
  form.reporterName = row.reporterName || ''
  form.patientName = row.patientName || ''
  form.patientNo = row.patientNo || ''
  form.surgeryName = row.surgeryName || ''
  form.surgeryRoom = row.surgeryRoom || ''
  form.surgerySeq = row.surgerySeq || ''
  form.eventDesc = row.eventDesc || ''
  form.immediateAction = row.immediateAction || ''
  form.remark = row.remark || ''
  attachments.value = parseAttachments(row.attachJson)
  form.approveResult = row.approveResult || 'pass'
  form.approveStaffName = row.approveStaffName || ''
  form.approvedAt = formatDateTime(row.approvedAt) || nowText()
  form.causeAnalysis = row.causeAnalysis || ''
  form.capaAction = row.capaAction || ''
  form.approveRemark = row.approveRemark || ''
  const items = row.items || []
  const mapped = []
  for (const it of items) {
    mapped.push(await toLine(it))
  }
  lines.value = mapped
  snapshotDialog()
  addVisible.value = true
}
async function editRow(row) {
  await fillForm(row, false)
}
async function viewRow(row) {
  await fillForm(row, true)
}
async function openApprove(row) {
  await fillForm(row, true)
  form.approveResult = form.approveResult || 'pass'
  form.approveStaffName = form.approveStaffName || currentStaffName()
  form.approvedAt = form.approvedAt || nowText()
}
function openApproveSelected() {
  const row = selected.value.find((r) => r.status === 'submitted')
  if (!row) {
    ElMessage.warning('请勾选待审批不良事件')
    return
  }
  openApprove(row)
}

function payload() {
  return {
    deptId: form.deptId,
    eventType: form.eventType,
    eventStage: form.eventStage,
    severity: form.severity,
    occurredAt: form.occurredAt,
    foundAt: form.reportedAt || form.foundAt,
    reportedAt: form.reportedAt,
    occurPlace: form.occurPlace,
    patientName: form.patientName,
    patientNo: form.patientNo,
    surgeryName: form.surgeryName,
    surgeryRoom: form.surgeryRoom,
    surgerySeq: form.surgerySeq,
    eventDesc: form.eventDesc,
    immediateAction: form.immediateAction,
    remark: form.remark,
    attachJson: JSON.stringify(attachments.value.map((x) => ({ name: x.name, dataUrl: x.dataUrl }))),
    items: lines.value.map((x) => ({ instanceId: x.instanceId, barcode: x.barcode }))
  }
}
function validateForm() {
  if (!form.deptId) {
    ElMessage.warning('请选择上报科室')
    return false
  }
  if (!form.eventType) {
    ElMessage.warning('请选择事件类型')
    return false
  }
  if (!String(form.eventDesc || '').trim()) {
    ElMessage.warning('请填写事件描述')
    return false
  }
  return true
}
async function persistDraft() {
  const res = editingId.value
    ? await http.post('/adverse-event/' + editingId.value, payload())
    : await http.post('/adverse-event', payload())
  const bill = res?.data || {}
  if (bill.id) editingId.value = bill.id
  if (bill.billNo) form.billNo = bill.billNo
  return bill
}
async function submitAdd() {
  if (!validateForm()) return
  saving.value = true
  try {
    await persistDraft()
    ElMessage.success('草稿已保存')
    addVisible.value = false
    await loadList()
  } catch (e) {
    ElMessage.error(e?.message || '保存失败')
  } finally {
    saving.value = false
  }
}
async function submitReport() {
  if (!validateForm()) return
  saving.value = true
  try {
    const bill = await persistDraft()
    const id = bill?.id || editingId.value
    if (!id) throw new Error('保存失败')
    await http.post('/adverse-event/' + id + '/submit')
    ElMessage.success('提交上报成功')
    addVisible.value = false
    await loadList()
  } catch (e) {
    ElMessage.error(e?.message || '提交失败')
  } finally {
    saving.value = false
  }
}
async function submitSelected() {
  const list = selected.value.filter((r) => r.status === 'draft' || r.status === 'rejected')
  if (!list.length) {
    ElMessage.warning('请勾选未提交或已驳回不良事件')
    return
  }
  try {
    for (const row of list) {
      await http.post('/adverse-event/' + row.id + '/submit')
    }
    ElMessage.success('提交成功')
    await loadList()
  } catch (e) {
    ElMessage.error(e?.message || '提交失败')
  }
}
async function confirmApprove() {
  if (!editingId.value) return
  saving.value = true
  try {
    await http.post('/adverse-event/' + editingId.value + '/approve', {
      approveResult: form.approveResult,
      approveStaffName: form.approveStaffName,
      approvedAt: form.approvedAt,
      causeAnalysis: form.causeAnalysis,
      capaAction: form.capaAction,
      approveRemark: form.approveRemark
    })
    ElMessage.success('审批完成')
    addVisible.value = false
    await loadList()
  } catch (e) {
    ElMessage.error(e?.message || '审批失败')
  } finally {
    saving.value = false
  }
}
async function removeRow(row) {
  try {
    await ElMessageBox.confirm('确认删除该不良事件？', '提示', { type: 'warning' })
    await http.post('/adverse-event/' + row.id + '/delete')
    ElMessage.success('已删除')
    await loadList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
  }
}
async function voidRow(row) {
  try {
    await ElMessageBox.confirm('确认作废该不良事件？', '提示', { type: 'warning' })
    await http.post('/adverse-event/' + row.id + '/void')
    ElMessage.success('已作废')
    await loadList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || '作废失败')
  }
}

function mapBill(r, items) {
  const first = items[0] || {}
  return {
    ...r,
    status: r.billStatus || 'draft',
    items,
    templateName: first.templateName || '',
    barcodes: items.map((x) => x.barcode).filter(Boolean).join(','),
    occurredDate: dateOnly(r.occurredAt),
    approvedDate: dateOnly(r.approvedAt),
    createdAt: r.createdAt
  }
}

async function loadList() {
  loading.value = true
  try {
    const kind = mode.value === 'approve' ? 'approve' : (mode.value === 'ledger' ? 'ledger' : '')
    const records = (await http.get('/adverse-event', { params: { page: 1, size: 200, kind } }))?.data?.records || []
    const mapped = []
    for (const r of records) {
      let items = []
      try {
        items = (await http.get('/adverse-event/' + r.id + '/items'))?.data || []
      } catch {
        items = []
      }
      mapped.push(mapBill(r, items))
    }
    rows.value = mapped
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '不良事件加载失败')
  } finally {
    loading.value = false
  }
}

function layoutBillTables() {
  nextTick(() => {
    linkedTableRef.value?.doLayout?.()
  })
}

onMounted(async () => {
  try {
    depts.value = (await http.get('/md/depts', { params: { size: 200 } }))?.data?.records || []
  } catch {
    depts.value = []
  }
  form.reporterName = currentStaffName()
  search()
  await loadList()
})
onActivated(() => {
  loadList()
})
onUnmounted(() => {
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
.clinical-panel :deep(.clinical-dialog-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 20 !important;
}
.clinical-panel :deep(.clinical-dialog-modal .el-overlay-dialog) {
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
.ae-dialog-main {
  overflow: auto;
  gap: 8px;
  padding: 2px;
}
.ae-section {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #d7e8e4;
  border-radius: 4px;
  overflow: hidden;
}
.ae-section--packs {
  flex: 1;
  min-height: 180px;
  display: flex;
  flex-direction: column;
}
.ae-section-hd {
  height: 34px;
  line-height: 34px;
  padding: 0 12px;
  background: #e7f5f2;
  color: #1f6f68;
  font-size: 14px;
  font-weight: 700;
}
.ae-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px 24px;
  padding: 12px 16px 14px;
}
.ae-item {
  display: flex;
  align-items: center;
  min-width: 0;
  gap: 8px;
}
.ae-item--split {
  gap: 8px;
}
.ae-label {
  flex: 0 0 108px;
  color: #4b5563;
  font-size: 13px;
  text-align: right;
}
.ae-label--inline {
  flex: 0 0 48px;
}
.ae-item :deep(.el-input),
.ae-item :deep(.el-select),
.ae-item :deep(.el-date-editor) {
  flex: 1;
  width: auto;
  min-width: 0;
}
.ae-pack-scan {
  padding: 10px 16px 8px;
}
.ae-pack-scan :deep(.el-input) {
  width: 280px;
}
.ae-pack-table {
  margin: 0 16px 12px;
  min-height: 140px;
}
.ae-desc-box {
  padding: 12px 16px 14px;
}
.ae-attach-list {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 10px;
}
.ae-attach-item {
  width: 88px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}
.ae-attach-thumb,
.ae-attach-add {
  width: 72px;
  height: 72px;
  border: 1px dashed #c5d0d8;
  border-radius: 4px;
  background: #f8fafb;
  padding: 0;
  cursor: pointer;
  overflow: hidden;
}
.ae-attach-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.ae-attach-file {
  display: flex;
  width: 100%;
  height: 100%;
  align-items: center;
  justify-content: center;
  color: #6b7280;
  font-size: 12px;
}
.ae-attach-add {
  font-size: 28px;
  color: #8aa0ad;
  line-height: 70px;
}
.ae-attach-name {
  max-width: 88px;
  font-size: 12px;
  color: #4b5563;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.add-search-box,
.add-action-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 3px 8px;
}
.add-action-box {
  display: flex;
  align-items: center;
  gap: 8px;
}
.add-form-grid--row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
}
.add-form-grid--row :deep(.el-form-item) {
  margin: 2px 8px 2px 0;
}
.add-form-grid--row :deep(.add-field--emph .el-select__selected-item:not(.is-transparent)),
.add-form-grid--row :deep(.add-field--emph .el-input__inner) {
  color: #f56c6c;
  -webkit-text-fill-color: #f56c6c;
}
.add-field--bill, .add-field--tpl { width: 220px; }
.add-field--dept { width: 160px; }
.add-field--staff { width: 120px; }
.add-field--qty { width: 72px; }
.add-field--time { width: 190px; }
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
