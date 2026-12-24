<template>
  <div class="page apply-page">
    <div ref="applyPanelRef" class="apply-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="searchList">
          <div class="search-row">
            <el-form-item label="单号">
              <el-input
                v-model="query.billNo"
                clearable
                placeholder="单号"
                class="search-ctl search-ctl--bill"
                @keyup.enter="searchList"
              />
            </el-form-item>
            <el-form-item label="科室">
              <el-select v-model="query.deptId" clearable filterable placeholder="全部科室" class="search-ctl search-ctl--dept">
                <el-option v-for="d in depts" :key="d.id" :label="d.deptCode + ' ' + d.deptName" :value="d.id" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchList">搜索</el-button>
              <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
          </div>
          <div class="search-date-row">
            <el-form-item label="日期:">
              <el-date-picker
                v-model="query.dateFrom"
                type="date"
                placeholder="开始日期"
                value-format="YYYY-MM-DD"
                class="search-ctl search-ctl--date"
              />
            </el-form-item>
            <el-form-item label="止:">
              <el-date-picker
                v-model="query.dateTo"
                type="date"
                placeholder="结束日期"
                value-format="YYYY-MM-DD"
                class="search-ctl search-ctl--date"
              />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="query.status" clearable placeholder="全部" class="search-ctl search-ctl--date">
                <el-option label="已提交" value="submitted" />
                <el-option label="部分发放" value="partial" />
                <el-option label="已完成" value="closed" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="action-box">
        <el-button type="primary" @click="openAddDialog">新增单据</el-button>
        <el-button :icon="Refresh" @click="reload">刷新</el-button>
      </div>

      <el-dialog
        v-model="addVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="applyPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="apply-dialog-modal"
        class="add-item-dialog"
        @closed="resetAddForm"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">{{ viewOnly ? '查看发放申请' : '新增发放申请' }}</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="addVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main" v-loading="dialogLoading">
          <div class="add-search-box">
            <el-form :inline="true" class="add-form-grid add-form-grid--row" @submit.prevent>
              <el-form-item label="单据状态" class="add-form-status">
                <el-tag :type="statusTagType(form.billStatus)" size="default" effect="light" class="bill-status-tag">
                  {{ formatStatus(form.billStatus) }}
                </el-tag>
              </el-form-item>
              <el-form-item label="单号">
                <el-input :model-value="form.billNo" disabled placeholder="保存后自动生成" class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="申请科室">
                <el-select v-model="form.deptId" filterable clearable placeholder="请选择科室" class="add-field add-field--dept" :disabled="viewOnly">
                  <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="申请数量">
                <el-input :model-value="String(totalQty || '')" disabled class="add-field add-field--qty" />
              </el-form-item>
              <el-form-item label="申请人">
                <el-input :model-value="form.applicantName" disabled class="add-field add-field--staff" />
              </el-form-item>
              <el-form-item label="备注" class="add-form-remark">
                <el-input v-model="form.remark" clearable placeholder="备注" class="add-field-remark" :disabled="viewOnly" />
              </el-form-item>
            </el-form>
          </div>
          <div v-if="!viewOnly" class="add-action-box">
            <el-select v-model="pickTemplateId" filterable clearable placeholder="选择包模板" class="add-field add-field--tpl">
              <el-option
                v-for="t in templates"
                :key="t.id"
                :label="(t.templateCode || '') + ' ' + (t.templateName || '')"
                :value="t.id"
              />
            </el-select>
            <el-input-number v-model="pickQty" :min="1" :controls="false" class="add-field add-field--qty" />
            <el-button type="primary" @click="addDetailLine">添加明细</el-button>
          </div>
          <div class="add-dialog-table-wrap">
            <el-table :data="lines" border height="100%" class="detail-table" empty-text="请添加申请明细">
              <el-table-column type="index" label="序号" width="64" align="center" />
              <el-table-column prop="templateCode" label="包编码" min-width="120" show-overflow-tooltip />
              <el-table-column prop="templateName" label="包名称" min-width="160" show-overflow-tooltip />
              <el-table-column label="数量" width="120" align="center">
                <template #default="{ row }">
                  <el-input-number v-if="!viewOnly" v-model="row.qty" :min="1" :controls="false" class="line-qty" />
                  <span v-else>{{ row.qty }}</span>
                </template>
              </el-table-column>
              <el-table-column v-if="!viewOnly" label="操作" width="80" align="center">
                <template #default="{ $index }">
                  <el-button type="danger" link size="small" @click="lines.splice($index, 1)">移除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button @click="addVisible = false">取消</el-button>
            <el-button v-if="!viewOnly" type="primary" :loading="saving" @click="saveBill">保存</el-button>
          </div>
        </template>
      </el-dialog>

      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table
            v-loading="listLoading"
            :data="pagedList"
            border
            height="100%"
            class="detail-table"
            empty-text="暂无发放申请"
          >
            <el-table-column type="index" label="序号" width="64" align="center" :index="itemIndex" fixed />
            <el-table-column prop="billNo" label="单号" min-width="160" show-overflow-tooltip />
            <el-table-column prop="deptName" label="申请科室" min-width="120" show-overflow-tooltip />
            <el-table-column prop="applicantName" label="申请人" min-width="100" show-overflow-tooltip />
            <el-table-column label="制单日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.submittedAt || row.createdAt) }}</template>
            </el-table-column>
            <el-table-column prop="qty" label="数量" width="80" align="center" />
            <el-table-column label="状态" width="110" align="center">
              <template #default="{ row }">
                <el-tag :type="statusTagType(row.billStatus)" size="small" effect="light">
                  {{ formatStatus(row.billStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="viewBill(row)">查看</el-button>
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
import { Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import http from '../api'

const applyPanelRef = ref(null)
const listLoading = ref(false)
const dialogLoading = ref(false)
const saving = ref(false)
const addVisible = ref(false)
const viewOnly = ref(false)
const depts = ref([])
const templates = ref([])
const list = ref([])
const lines = ref([])
const pickTemplateId = ref('')
const pickQty = ref(1)
const page = ref(1)
const pageSize = ref(10)

function createQuery() {
  return { billNo: '', deptId: '', dateFrom: '', dateTo: '', status: '' }
}
const query = ref(createQuery())
const appliedQuery = ref(createQuery())

function currentStaffName() {
  try {
    return JSON.parse(localStorage.getItem('cssd_staff') || '{}')?.staffName || ''
  } catch {
    return ''
  }
}

function createForm() {
  return {
    billNo: '',
    billStatus: 'draft',
    deptId: '',
    applicantName: currentStaffName(),
    remark: ''
  }
}
const form = ref(createForm())

const totalQty = computed(() => (lines.value || []).reduce((sum, row) => sum + Number(row.qty || 0), 0))

const filteredList = computed(() => {
  let rows = list.value || []
  const q = appliedQuery.value || {}
  const billNo = String(q.billNo || '').trim().toLowerCase()
  if (billNo) rows = rows.filter((r) => String(r.billNo || '').toLowerCase().includes(billNo))
  if (q.deptId) rows = rows.filter((r) => r.deptId === q.deptId)
  if (q.status) rows = rows.filter((r) => r.billStatus === q.status)
  const from = q.dateFrom || ''
  const to = q.dateTo || ''
  if (from || to) {
    rows = rows.filter((r) => {
      const d = formatCreatedAt(r.submittedAt || r.createdAt).slice(0, 10)
      if (!d) return false
      if (from && d < from) return false
      if (to && d > to) return false
      return true
    })
  }
  return rows
})

const pagedList = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredList.value.slice(start, start + pageSize.value)
})

function itemIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}

function formatStatus(v) {
  if (v === 'submitted') return '已提交'
  if (v === 'partial') return '部分发放'
  if (v === 'closed') return '已完成'
  if (v === 'cancelled') return '已取消'
  return '未提交'
}

function statusTagType(v) {
  if (v === 'closed') return 'success'
  if (v === 'partial') return 'warning'
  if (v === 'cancelled') return 'info'
  return ''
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

function searchList() {
  appliedQuery.value = { ...query.value }
  page.value = 1
}

function resetQuery() {
  query.value = createQuery()
  appliedQuery.value = createQuery()
  page.value = 1
}

async function loadMasters() {
  depts.value = (await http.get('/md/depts', { params: { size: 200 } })).data.records || []
  templates.value = (await http.get('/md/templates', { params: { size: 200 } })).data.records || []
}

async function reload() {
  listLoading.value = true
  try {
    const records = (await http.get('/apply', { params: { page: 1, size: 200 } }))?.data?.records || []
    const rows = []
    for (const bill of records) {
      let qty = 0
      try {
        const items = (await http.get('/apply/' + bill.id + '/items'))?.data || []
        qty = items.reduce((sum, it) => sum + Number(it.qty || 0), 0)
      } catch {
        qty = 0
      }
      rows.push({ ...bill, qty })
    }
    list.value = rows
  } catch (e) {
    list.value = []
    ElMessage.error(e?.message || '发放申请加载失败')
  } finally {
    listLoading.value = false
  }
}

function openAddDialog() {
  viewOnly.value = false
  form.value = createForm()
  lines.value = []
  pickTemplateId.value = ''
  pickQty.value = 1
  addVisible.value = true
}

async function viewBill(row) {
  viewOnly.value = true
  addVisible.value = true
  dialogLoading.value = true
  try {
    form.value = {
      billNo: row.billNo || '',
      billStatus: row.billStatus || '',
      deptId: row.deptId || '',
      applicantName: row.applicantName || '',
      remark: row.remark || ''
    }
    lines.value = ((await http.get('/apply/' + row.id + '/items'))?.data || []).map((it) => ({
      templateId: it.templateId,
      templateCode: it.templateCode,
      templateName: it.templateName,
      qty: Number(it.qty || 1)
    }))
  } catch (e) {
    ElMessage.error(e?.message || '申请明细加载失败')
  } finally {
    dialogLoading.value = false
  }
}

function addDetailLine() {
  const tpl = templates.value.find((t) => t.id === pickTemplateId.value)
  if (!tpl) {
    ElMessage.warning('请选择包模板')
    return
  }
  const hit = lines.value.find((x) => x.templateId === tpl.id)
  if (hit) hit.qty = Number(hit.qty || 0) + Number(pickQty.value || 1)
  else {
    lines.value.push({
      templateId: tpl.id,
      templateCode: tpl.templateCode,
      templateName: tpl.templateName,
      qty: Number(pickQty.value || 1)
    })
  }
  pickTemplateId.value = ''
  pickQty.value = 1
}

async function saveBill() {
  if (!form.value.deptId) {
    ElMessage.warning('请选择申请科室')
    return
  }
  if (!lines.value.length) {
    ElMessage.warning('请添加申请明细')
    return
  }
  saving.value = true
  try {
    const res = await http.post('/apply', {
      deptId: form.value.deptId,
      applyType: 'dept',
      remark: form.value.remark || '',
      items: lines.value.map((x) => ({ templateId: x.templateId, qty: Number(x.qty || 1) }))
    })
    ElMessage.success(res?.data?.billNo ? `已保存 ${res.data.billNo}` : '已保存')
    addVisible.value = false
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

function resetAddForm() {
  form.value = createForm()
  lines.value = []
  viewOnly.value = false
  saving.value = false
}

onMounted(async () => {
  await loadMasters()
  await reload()
})
</script>

<style scoped>
.apply-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
}
.apply-panel {
  position: relative;
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-height: 0;
  overflow: hidden;
}
.apply-panel :deep(.apply-dialog-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: rgba(15, 23, 42, 0.28) !important;
  z-index: 20 !important;
}
.apply-panel :deep(.apply-dialog-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: stretch !important;
  justify-content: stretch !important;
  padding: 3px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.apply-panel :deep(.add-item-dialog.el-dialog) {
  width: 100% !important;
  height: 100% !important;
  margin: 0 !important;
  display: flex !important;
  flex-direction: column !important;
}
.apply-panel :deep(.add-item-dialog .el-dialog__header),
.apply-panel :deep(.add-item-dialog .el-dialog__body),
.apply-panel :deep(.add-item-dialog .el-dialog__footer) {
  padding: 0 !important;
  margin: 0 !important;
}
.apply-panel :deep(.add-item-dialog .el-dialog__body) {
  flex: 1;
  min-height: 0;
  padding: 3px !important;
}
.apply-panel :deep(.add-item-dialog .el-dialog__footer) {
  padding: 10px 16px !important;
  border-top: 1px solid #e6eaf0;
}
.search-box,
.action-box,
.detail-box,
.add-search-box,
.add-action-box {
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
}
.search-box { padding: 10px 12px; }
.search-form { display: flex; flex-direction: column; gap: 8px; margin: 0; }
.search-row, .search-date-row { display: flex; flex-wrap: wrap; align-items: center; gap: 8px 10px; }
.search-form :deep(.el-form-item) { margin: 0; }
.search-ctl--bill { width: 180px; }
.search-ctl--dept { width: 180px; }
.search-ctl--date { width: 138px; }
.action-box, .add-action-box {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
}
.detail-box {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.detail-table-wrap, .add-dialog-table-wrap { flex: 1; min-height: 0; overflow: hidden; }
.detail-table :deep(.el-table__header th.el-table__cell) {
  background: #d6e4ff !important;
  color: #1f2a37;
  font-weight: 700;
}
.detail-pager { display: flex; justify-content: flex-end; padding: 8px 12px; border-top: 1px solid #eef1f5; }
.add-dialog-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 40px;
  padding: 0 12px;
  background: #d9e8fb;
}
.add-dialog-title { font-weight: 700; }
.add-dialog-close {
  width: 56px;
  height: 28px;
  border: 1px solid #c5d4ea;
  background: #fff;
  cursor: pointer;
}
.add-dialog-main {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-height: 0;
}
.add-search-box { padding: 8px 10px; }
.add-form-grid { display: flex; flex-wrap: wrap; gap: 8px 10px; }
.add-form-grid :deep(.el-form-item) { margin: 0; }
.add-field--bill, .add-field--dept, .add-field--staff, .add-field--tpl { width: 180px; }
.add-field--qty, .line-qty { width: 88px; }
.add-field-remark { width: 240px; }
.bill-status-tag { min-width: 64px; justify-content: center; }
.add-dialog-ft { display: flex; justify-content: center; gap: 12px; }
</style>
