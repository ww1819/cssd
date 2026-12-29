<template>
  <div class="page return-reg-page">
    <div class="return-reg-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <el-form-item label="单号">
            <el-input v-model="query.keyword" clearable placeholder="退包单号" class="search-ctl" @keyup.enter="search" />
          </el-form-item>
          <el-form-item label="科室">
            <el-select v-model="query.deptId" clearable filterable placeholder="全部科室" class="search-ctl search-ctl--dept">
              <el-option v-for="d in depts" :key="d.id" :label="(d.deptCode || '') + ' ' + (d.deptName || '')" :value="d.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="query.status" clearable placeholder="全部" class="search-ctl">
              <el-option label="未提交" value="draft" />
              <el-option label="已提交" value="closed" />
              <el-option label="作废" value="voided" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :icon="Search" @click="search">搜索</el-button>
            <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div class="action-box">
        <el-button type="primary" @click="openCreate">新增</el-button>
        <el-button type="success" @click="submitSelected">提交退包</el-button>
      </div>

      <div class="detail-box">
        <el-table
          v-loading="loading"
          :data="rows"
          border
          height="100%"
          class="detail-table"
          empty-text="暂无退包单"
          @selection-change="onSelectionChange"
        >
          <el-table-column type="selection" width="48" align="center" />
          <el-table-column type="index" label="序号" width="64" align="center" />
          <el-table-column prop="billNo" label="单号" min-width="150" show-overflow-tooltip />
          <el-table-column label="退回科室" min-width="160" show-overflow-tooltip>
            <template #default="{ row }">{{ deptLabel(row) }}</template>
          </el-table-column>
          <el-table-column label="仓库" min-width="140" show-overflow-tooltip>
            <template #default="{ row }">{{ warehouseLabel(row) }}</template>
          </el-table-column>
          <el-table-column prop="qty" label="数量" width="70" align="center" />
          <el-table-column prop="sterileQty" label="回无菌侧" width="90" align="center" />
          <el-table-column prop="recycleQty" label="转回收" width="80" align="center" />
          <el-table-column label="状态" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="statusType(row.billStatus)" size="small">{{ statusLabel(row.billStatus) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createdByName" label="登记人" min-width="90" show-overflow-tooltip />
          <el-table-column prop="recycleBillNo" label="回收单号" min-width="150" show-overflow-tooltip />
          <el-table-column label="操作" width="180" align="center" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openView(row)">查看</el-button>
              <el-button v-if="row.billStatus === 'draft'" link type="primary" @click="openEdit(row)">修改</el-button>
              <el-button v-if="row.billStatus === 'draft'" link type="danger" @click="removeRow(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="920px" destroy-on-close :close-on-click-modal="false">
      <el-form label-width="88px">
        <el-form-item label="单据状态">
          <el-tag :type="statusType(form.billStatus)" size="small">{{ statusLabel(form.billStatus) }}</el-tag>
        </el-form-item>
        <el-form-item label="单号">
          <el-input :model-value="form.billNo || '保存后自动生成'" disabled />
        </el-form-item>
        <el-form-item label="退回科室" required>
          <el-select v-model="form.deptId" filterable clearable placeholder="请选择科室" :disabled="viewOnly" style="width: 100%">
            <el-option v-for="d in depts" :key="d.id" :label="(d.deptCode || '') + ' ' + (d.deptName || '')" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="仓库">
          <el-select v-model="form.warehouseId" filterable clearable placeholder="有回无菌侧明细时必选" :disabled="viewOnly" style="width: 100%">
            <el-option
              v-for="w in warehouses"
              :key="w.id"
              :label="(w.warehouseCode || '') + ' ' + (w.warehouseName || '')"
              :value="w.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="!viewOnly" label="包条码">
          <div class="scan-row">
            <el-input v-model="scanBarcode" placeholder="扫码或输入后回车" @keyup.enter="addBarcode" />
            <el-button type="primary" @click="addBarcode">加入</el-button>
          </div>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" :disabled="viewOnly" maxlength="200" />
        </el-form-item>
      </el-form>
      <el-table :data="form.items" border empty-text="请扫码加入退回包">
        <el-table-column type="index" label="序号" width="64" align="center" />
        <el-table-column prop="barcode" label="包条码" min-width="140" show-overflow-tooltip />
        <el-table-column label="包名称" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ (row.templateCode || '') + ' ' + (row.templateName || '') }}</template>
        </el-table-column>
        <el-table-column prop="expireDate" label="失效日期" width="120" align="center" />
        <el-table-column label="建议去向" width="120" align="center">
          <template #default="{ row }">{{ destLabel(row.destKind) }}</template>
        </el-table-column>
        <el-table-column prop="destReason" label="判定说明" min-width="200" show-overflow-tooltip />
        <el-table-column v-if="!viewOnly" label="操作" width="80" align="center">
          <template #default="{ $index }">
            <el-button link type="danger" @click="form.items.splice($index, 1)">移除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="dialogVisible = false">关闭</el-button>
        <el-button v-if="!viewOnly" type="primary" :loading="saving" @click="saveBill">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api'

const depts = ref([])
const warehouses = ref([])
const rows = ref([])
const selected = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const viewOnly = ref(false)
const editingId = ref('')
const scanBarcode = ref('')
const query = reactive({ keyword: '', deptId: '', status: '' })
const form = reactive({
  billNo: '',
  billStatus: 'draft',
  deptId: '',
  warehouseId: '',
  remark: '',
  items: []
})

const dialogTitle = computed(() => {
  if (viewOnly.value) return '查看退包单'
  return editingId.value ? '修改退包单' : '新增退包单'
})

function statusLabel(v) {
  if (v === 'closed') return '已提交'
  if (v === 'voided') return '作废'
  return '未提交'
}
function statusType(v) {
  if (v === 'closed') return 'success'
  if (v === 'voided') return 'info'
  return 'warning'
}
function destLabel(v) {
  return v === 'recycle' ? '转回收' : '退回无菌侧'
}
function deptLabel(row) {
  return [row.deptCode, row.deptName].filter(Boolean).join(' ')
}
function warehouseLabel(row) {
  return [row.warehouseCode, row.warehouseName].filter(Boolean).join(' ')
}

async function loadMasters() {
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
}

async function search() {
  loading.value = true
  try {
    const res = await http.get('/pack-return', {
      params: {
        page: 1,
        size: 200,
        keyword: query.keyword || undefined,
        deptId: query.deptId || undefined,
        status: query.status || undefined
      }
    })
    rows.value = res?.data?.records || []
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  query.keyword = ''
  query.deptId = ''
  query.status = ''
  search()
}

function onSelectionChange(list) {
  selected.value = list || []
}

function resetForm() {
  form.billNo = ''
  form.billStatus = 'draft'
  form.deptId = ''
  form.warehouseId = ''
  form.remark = ''
  form.items = []
  scanBarcode.value = ''
}

function openCreate() {
  editingId.value = ''
  viewOnly.value = false
  resetForm()
  dialogVisible.value = true
}

async function fillForm(row, readonly) {
  editingId.value = row.id
  viewOnly.value = readonly
  form.billNo = row.billNo || ''
  form.billStatus = row.billStatus || 'draft'
  form.deptId = row.deptId || ''
  form.warehouseId = row.warehouseId || ''
  form.remark = row.remark || ''
  const items = (await http.get('/pack-return/' + row.id + '/items'))?.data || []
  form.items = items.map((it) => ({
    barcode: it.barcode,
    templateCode: it.templateCode,
    templateName: it.templateName,
    expireDate: it.expireDate,
    destKind: it.destKind,
    destReason: it.destReason
  }))
  scanBarcode.value = ''
  dialogVisible.value = true
}

function openView(row) {
  fillForm(row, true)
}
function openEdit(row) {
  fillForm(row, false)
}

async function addBarcode() {
  const barcode = (scanBarcode.value || '').trim()
  if (!barcode) {
    ElMessage.warning('请扫描包条码')
    return
  }
  if (!form.deptId) {
    ElMessage.warning('请先选择退回科室')
    return
  }
  if (form.items.some((it) => it.barcode === barcode)) {
    ElMessage.warning('同一包不能重复加入')
    return
  }
  const preview = (await http.get('/pack-return/preview', { params: { barcode, deptId: form.deptId } }))?.data
  form.items.push({
    barcode: preview.barcode,
    templateCode: preview.templateCode,
    templateName: preview.templateName,
    expireDate: preview.expireDate,
    destKind: preview.destKind,
    destReason: preview.destReason
  })
  scanBarcode.value = ''
}

async function saveBill() {
  if (!form.deptId) {
    ElMessage.warning('请选择退回科室')
    return
  }
  if (!form.items.length) {
    ElMessage.warning('请添加退包明细')
    return
  }
  if (form.items.some((it) => it.destKind === 'sterile') && !form.warehouseId) {
    ElMessage.warning('退回无菌侧须选择仓库')
    return
  }
  saving.value = true
  try {
    const payload = {
      deptId: form.deptId,
      warehouseId: form.warehouseId || '',
      remark: form.remark || '',
      items: form.items.map((it) => ({ barcode: it.barcode }))
    }
    if (editingId.value) {
      await http.post('/pack-return/' + editingId.value, payload)
    } else {
      await http.post('/pack-return', payload)
    }
    ElMessage.success('已保存')
    dialogVisible.value = false
    await search()
  } finally {
    saving.value = false
  }
}

async function submitSelected() {
  const drafts = selected.value.filter((r) => r.billStatus === 'draft')
  if (!drafts.length) {
    ElMessage.warning('请勾选未提交退包单')
    return
  }
  for (const row of drafts) {
    await http.post('/pack-return/' + row.id + '/submit')
  }
  ElMessage.success('已提交')
  await search()
}

async function removeRow(row) {
  await ElMessageBox.confirm('确认删除该未提交退包单？', '删除', { type: 'warning' })
  await http.post('/pack-return/' + row.id + '/delete')
  ElMessage.success('已删除')
  await search()
}

onMounted(async () => {
  await loadMasters()
  await search()
})
</script>

<style scoped>
.return-reg-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
}
.return-reg-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-height: 0;
}
.search-box,
.action-box,
.detail-box {
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 10px 12px;
}
.detail-box {
  flex: 1;
  min-height: 0;
  padding: 0;
}
.search-ctl { width: 180px; }
.search-ctl--dept { width: 220px; }
.scan-row {
  display: flex;
  gap: 8px;
  width: 100%;
}
</style>
