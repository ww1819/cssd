<template>
  <div class="page clinical-page">
    <div ref="panelRef" class="clinical-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="召回类型">
              <el-select v-model="query.recallType" clearable placeholder="全部" class="search-ctl search-ctl--dept">
                <el-option v-for="t in recallTypes" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="风险等级">
              <el-select v-model="query.riskLevel" clearable placeholder="全部" class="search-ctl search-ctl--src">
                <el-option label="高" value="high" />
                <el-option label="中" value="mid" />
                <el-option label="低" value="low" />
              </el-select>
            </el-form-item>
            <el-form-item label="责任科室">
              <el-select v-model="query.deptId" clearable filterable placeholder="全部科室" class="search-ctl search-ctl--dept">
                <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="关键字">
              <el-input
                v-model="query.keyword"
                clearable
                placeholder="包条码 / 批次 / 召回编号"
                class="search-ctl search-ctl--bill"
                @keyup.enter="search"
              />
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
                <el-option label="草稿" value="draft" />
                <el-option label="处置中" value="processing" />
                <el-option label="已闭环" value="closed" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="action-box">
        <el-button type="primary" @click="openCreate">发起召回</el-button>
        <el-button :icon="Refresh" @click="loadList">刷新</el-button>
      </div>

      <el-dialog
        v-model="createVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="panelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="clinical-dialog-modal"
        class="add-item-dialog"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">发起召回</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="createVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main recall-create-main">
          <section class="recall-section">
            <div class="recall-section-hd">召回基本信息</div>
            <div class="recall-grid">
              <div class="recall-item">
                <span class="recall-label">召回编号:</span>
                <el-input :model-value="form.recallNo || '系统自动生成'" disabled />
              </div>
              <div class="recall-item">
                <span class="recall-label">召回名称:</span>
                <el-input v-model="form.recallName" maxlength="64" placeholder="召回名称" />
              </div>
              <div class="recall-item">
                <span class="recall-label">召回类型:</span>
                <el-select v-model="form.recallType" placeholder="召回类型">
                  <el-option v-for="t in recallTypes" :key="t.value" :label="t.label" :value="t.value" />
                </el-select>
              </div>
              <div class="recall-item">
                <span class="recall-label">风险等级:</span>
                <el-select v-model="form.riskLevel" placeholder="风险等级">
                  <el-option label="高" value="high" />
                  <el-option label="中" value="mid" />
                  <el-option label="低" value="low" />
                </el-select>
              </div>
              <div class="recall-item">
                <span class="recall-label">发生时间:</span>
                <el-date-picker v-model="form.occurAt" type="datetime" placeholder="发生时间" value-format="YYYY-MM-DD HH:mm:ss" />
              </div>
              <div class="recall-item">
                <span class="recall-label">责任科室:</span>
                <el-select v-model="form.dutyDeptId" clearable filterable placeholder="供应中心">
                  <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
                </el-select>
              </div>
            </div>
          </section>

          <section class="recall-section">
            <div class="recall-section-hd">召回范围</div>
            <div class="recall-scope">
              <el-radio-group v-model="form.recallScope" @change="onScopeChange">
                <el-radio value="batch">按批次召回</el-radio>
                <el-radio value="barcode">按包条码召回</el-radio>
              </el-radio-group>
              <div class="recall-scope-query">
                <span class="recall-label">{{ form.recallScope === 'barcode' ? '包条码:' : '批次号:' }}</span>
                <el-input
                  v-if="form.recallScope === 'barcode'"
                  v-model="form.barcode"
                  clearable
                  placeholder="请输入包条码"
                  @keyup.enter="lookupBarcode"
                />
                <el-input
                  v-else
                  v-model="form.batchNo"
                  clearable
                  placeholder="请输入批次号"
                  @keyup.enter="lookupBatch"
                />
                <el-button type="primary" plain @click="form.recallScope === 'barcode' ? lookupBarcode() : lookupBatch()">查询</el-button>
              </div>
              <div class="recall-scope-sum">
                <span>涉及包数: {{ form.packs.length }}</span>
                <span>涉及科室: {{ involvedDeptText || '-' }}</span>
              </div>
            </div>
          </section>

          <section class="recall-section recall-section--grow">
            <div class="recall-section-hd">召回说明</div>
            <div class="recall-desc">
              <el-input v-model="form.remark" type="textarea" :rows="3" maxlength="1000" placeholder="请填写召回说明" />
              <div class="recall-attach">
                <span class="recall-label">附件:</span>
                <div class="recall-attach-list">
                  <button
                    v-for="(file, idx) in attachments"
                    :key="file.name + '-' + idx"
                    type="button"
                    class="recall-attach-chip"
                    @click="previewAttachment(file)"
                  >
                    {{ file.name }}
                    <span class="recall-attach-del" @click.stop="attachments.splice(idx, 1)">×</span>
                  </button>
                  <el-upload :auto-upload="false" :show-file-list="false" :on-change="onAttachmentChange">
                    <el-button plain>上传附件</el-button>
                  </el-upload>
                </div>
              </div>
            </div>
          </section>

          <section class="recall-section">
            <div class="recall-section-hd">通知对象</div>
            <div class="recall-notify">
              <el-checkbox-group v-model="form.notifyDeptIds">
                <el-checkbox v-for="d in depts" :key="d.id" :value="d.id">{{ d.deptName }}</el-checkbox>
              </el-checkbox-group>
              <div class="recall-notify-method">通知方式: {{ form.notifyMethod }}</div>
            </div>
          </section>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button @click="createVisible = false">取消</el-button>
            <el-button :loading="saving" @click="saveDraft">保存草稿</el-button>
            <el-button type="primary" :loading="saving" @click="submitCreate">确认发起召回</el-button>
          </div>
        </template>
      </el-dialog>

      <el-dialog
        v-model="detailVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="panelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="clinical-dialog-modal"
        class="add-item-dialog"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">{{ detailTitle }}</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="detailVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main">
          <div class="add-search-box">
            <el-form :inline="true" class="add-form-grid add-form-grid--row" @submit.prevent>
              <el-form-item label="单据状态">
                <el-tag :type="current.recallStatus === 'closed' ? 'success' : 'warning'" size="default" effect="light" class="bill-status-tag">
                  {{ statusLabel(current.recallStatus) }}
                </el-tag>
              </el-form-item>
              <el-form-item label="召回编号">
                <el-input :model-value="current.recallNo" disabled class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="召回名称">
                <el-input :model-value="current.recallName" disabled class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="召回类型">
                <el-input :model-value="typeLabel(current.recallType)" disabled class="add-field add-field--dept" />
              </el-form-item>
              <el-form-item label="风险等级">
                <el-input :model-value="riskLabel(current.riskLevel)" disabled class="add-field add-field--staff" />
              </el-form-item>
              <el-form-item label="涉及批次">
                <el-input :model-value="current.batchNo" disabled class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="责任科室">
                <el-input :model-value="current.dutyDeptName" disabled class="add-field add-field--dept" />
              </el-form-item>
              <el-form-item label="涉及包数">
                <el-input :model-value="String(current.packQty || items.length || '')" disabled class="add-field add-field--qty" />
              </el-form-item>
            </el-form>
          </div>
          <div v-if="executeMode && current.recallStatus !== 'closed'" class="add-action-box">
            <el-input v-model="retBc" clearable placeholder="在科召回扫码退回" class="add-field add-field--tpl" @keyup.enter="confirmReturn" />
            <el-button type="primary" @click="confirmReturn">确认收回</el-button>
          </div>
          <div class="add-dialog-table-wrap">
            <el-table :data="items" border height="100%" class="detail-table add-draft-table" empty-text="暂无召回明细">
              <el-table-column type="index" label="序号" width="64" align="center" />
              <el-table-column prop="barcode" label="包条码" min-width="140" show-overflow-tooltip />
              <el-table-column prop="templateName" label="包名称" min-width="140" show-overflow-tooltip />
              <el-table-column prop="locDeptName" label="所在科室" min-width="110" show-overflow-tooltip />
              <el-table-column label="已使用" width="80" align="center">
                <template #default="{ row }">{{ row.usedFlag === 1 ? '是' : '否' }}</template>
              </el-table-column>
              <el-table-column prop="patientName" label="患者" min-width="90" show-overflow-tooltip />
              <el-table-column prop="patientNo" label="住院号" min-width="110" show-overflow-tooltip />
            </el-table>
          </div>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button @click="printDetail">打印</el-button>
            <el-button v-if="executeMode && current.recallStatus !== 'closed'" type="success" :loading="saving" @click="closeRecall">闭环</el-button>
            <el-button @click="detailVisible = false">关闭</el-button>
          </div>
        </template>
      </el-dialog>

      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table
            v-loading="loading"
            :data="rows"
            border
            height="100%"
            class="detail-table"
            empty-text="暂无召回记录"
          >
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" fixed />
            <el-table-column prop="recallNo" label="召回编号" min-width="150" show-overflow-tooltip />
            <el-table-column prop="recallName" label="召回名称" min-width="160" show-overflow-tooltip />
            <el-table-column label="召回类型" min-width="120" align="center">
              <template #default="{ row }">{{ typeLabel(row.recallType) }}</template>
            </el-table-column>
            <el-table-column label="风险等级" width="100" align="center">
              <template #default="{ row }">
                <span class="risk-cell">
                  <i class="risk-dot" :class="'risk-dot--' + (row.riskLevel || 'high')"></i>
                  {{ riskLabel(row.riskLevel) }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="batchNo" label="涉及批次" min-width="140" show-overflow-tooltip />
            <el-table-column label="涉及包数" width="100" align="center">
              <template #default="{ row }">
                <span class="qty-badge" :class="'qty-badge--' + (row.riskLevel || 'high')">{{ row.packQty || 0 }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="dutyDeptName" label="责任科室" min-width="110" show-overflow-tooltip />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="statusType(row.recallStatus)" size="small" effect="light">
                  {{ statusLabel(row.recallStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="发起时间" min-width="160" align="center">
              <template #default="{ row }">{{ formatDateTime(row.recalledAt || row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="120" align="center" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.recallStatus === 'draft'" type="primary" link size="small" @click="openDraft(row)">修改</el-button>
                <el-button v-else type="primary" link size="small" @click="openDetail(row, row.recallStatus !== 'closed')">
                  {{ row.recallStatus === 'closed' ? '查看/打印' : '查看/执行' }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <div class="detail-pager">
          <el-pagination
            v-model:current-page="page"
            v-model:page-size="pageSize"
            :total="total"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            background
            @current-change="loadList"
            @size-change="onSizeChange"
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
import { ElMessage, ElMessageBox } from 'element-plus'

const recallTypes = [
  { value: 'ster_abnormal', label: '灭菌异常' },
  { value: 'expire_warn', label: '效期预警' },
  { value: 'pack_defect', label: '包装缺陷' },
  { value: 'bio_fail', label: '生物监测不合格' }
]

const panelRef = ref(null)
const loading = ref(false)
const saving = ref(false)
const rows = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const depts = ref([])
const createVisible = ref(false)
const detailVisible = ref(false)
const executeMode = ref(false)
const items = ref([])
const retBc = ref('')
const current = reactive({})

const query = reactive({
  keyword: '',
  recallType: '',
  riskLevel: '',
  deptId: '',
  status: '',
  dateFrom: '',
  dateTo: ''
})

const attachments = ref([])
const editingId = ref('')
const form = reactive({
  recallNo: '',
  recallName: '',
  recallType: 'ster_abnormal',
  riskLevel: 'high',
  recallScope: 'batch',
  occurAt: '',
  dutyDeptId: '',
  batchNo: '',
  barcode: '',
  remark: '',
  notifyDeptIds: [],
  notifyMethod: '站内消息 + 短信',
  packs: []
})
const involvedDeptText = computed(() => {
  const names = [...new Set(form.packs.map((x) => x.locDeptName).filter(Boolean))]
  return names.join('、')
})

const detailTitle = computed(() => (executeMode.value ? '召回执行' : '召回详情'))

function typeLabel(v) {
  return recallTypes.find((x) => x.value === v)?.label || v || ''
}
function riskLabel(v) {
  if (v === 'mid') return '中'
  if (v === 'low') return '低'
  return '高'
}
function statusLabel(v) {
  if (v === 'closed') return '已闭环'
  if (v === 'draft') return '草稿'
  return '处置中'
}
function statusType(v) {
  if (v === 'closed') return 'success'
  if (v === 'draft') return 'info'
  return 'warning'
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
function parseJsonList(raw) {
  if (Array.isArray(raw)) return raw
  const text = String(raw || '').trim()
  if (!text) return []
  try {
    const list = JSON.parse(text)
    return Array.isArray(list) ? list : []
  } catch {
    return []
  }
}
function rowIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}

function search() {
  page.value = 1
  loadList()
}
function resetQuery() {
  query.keyword = ''
  query.recallType = ''
  query.riskLevel = ''
  query.deptId = ''
  query.status = ''
  query.dateFrom = ''
  query.dateTo = ''
  search()
}
function onSizeChange() {
  page.value = 1
  loadList()
}

async function loadList() {
  loading.value = true
  try {
    const data = (await http.get('/recall', {
      params: {
        page: page.value,
        size: pageSize.value,
        keyword: query.keyword,
        recallType: query.recallType,
        riskLevel: query.riskLevel,
        deptId: query.deptId,
        status: query.status,
        from: query.dateFrom,
        to: query.dateTo
      }
    }))?.data || {}
    rows.value = data.records || []
    total.value = Number(data.total || 0)
  } catch (e) {
    rows.value = []
    total.value = 0
    ElMessage.error(e?.message || '召回列表加载失败')
  } finally {
    loading.value = false
  }
}

function resetForm() {
  editingId.value = ''
  form.recallNo = ''
  form.recallName = ''
  form.recallType = 'ster_abnormal'
  form.riskLevel = 'high'
  form.recallScope = 'batch'
  form.occurAt = nowText()
  form.dutyDeptId = ''
  form.batchNo = ''
  form.barcode = ''
  form.remark = ''
  form.notifyDeptIds = []
  form.notifyMethod = '站内消息 + 短信'
  form.packs = []
  attachments.value = []
}
function openCreate() {
  resetForm()
  createVisible.value = true
}
function onScopeChange() {
  form.packs = []
  form.barcode = ''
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
function previewAttachment(file) {
  if (!file?.dataUrl) return
  const a = document.createElement('a')
  a.href = file.dataUrl
  a.target = '_blank'
  a.rel = 'noopener'
  a.download = file.name || 'attachment'
  a.click()
}
function addPacks(list) {
  for (const pack of list || []) {
    if (!form.packs.some((x) => x.barcode === pack.barcode)) {
      form.packs.push(pack)
    }
    if (!form.batchNo && pack.batchNo) form.batchNo = pack.batchNo
  }
}
async function lookupBarcode() {
  const kw = String(form.barcode || '').trim()
  if (!kw) return
  try {
    const data = (await http.get('/recall/lookup', { params: { keyword: kw, scope: 'barcode' } }))?.data || {}
    addPacks(data.packs || [])
    form.barcode = ''
  } catch (e) {
    ElMessage.error(e?.message || '未找到包')
  }
}
async function lookupBatch() {
  const kw = String(form.batchNo || '').trim()
  if (!kw) return
  try {
    const data = (await http.get('/recall/lookup', { params: { keyword: kw, scope: 'batch' } }))?.data || {}
    form.packs = []
    addPacks(data.packs || [])
  } catch (e) {
    ElMessage.error(e?.message || '未找到批次')
  }
}
function payload(draft) {
  return {
    draft,
    recallName: form.recallName.trim(),
    recallType: form.recallType,
    riskLevel: form.riskLevel,
    recallScope: form.recallScope,
    occurAt: form.occurAt,
    dutyDeptId: form.dutyDeptId,
    batchNo: form.batchNo,
    remark: form.remark,
    notifyMethod: form.notifyMethod,
    notifyDeptJson: JSON.stringify(form.notifyDeptIds),
    attachJson: JSON.stringify(attachments.value.map((x) => ({ name: x.name, dataUrl: x.dataUrl }))),
    barcodes: form.packs.map((x) => x.barcode)
  }
}
async function persist(draft) {
  if (!form.recallName.trim()) {
    ElMessage.warning('请填写召回名称')
    return false
  }
  if (!draft && !form.packs.length) {
    ElMessage.warning('请先查询并确认涉及包')
    return false
  }
  saving.value = true
  try {
    if (editingId.value) await http.post('/recall/' + editingId.value, payload(draft))
    else {
      const saved = (await http.post('/recall', payload(draft)))?.data
      if (saved?.id) editingId.value = saved.id
    }
    return true
  } catch (e) {
    ElMessage.error(e?.message || (draft ? '保存草稿失败' : '发起召回失败'))
    return false
  } finally {
    saving.value = false
  }
}
async function saveDraft() {
  if (!(await persist(true))) return
  ElMessage.success('草稿已保存')
  createVisible.value = false
  await loadList()
}
async function submitCreate() {
  if (!(await persist(true))) return
  saving.value = true
  try {
    await http.post('/recall/' + editingId.value + '/submit')
    ElMessage.success('召回已发起')
    createVisible.value = false
    await loadList()
  } catch (e) {
    ElMessage.error(e?.message || '发起召回失败')
  } finally {
    saving.value = false
  }
}
async function openDraft(row) {
  resetForm()
  editingId.value = row.id
  form.recallNo = row.recallNo || ''
  form.recallName = row.recallName || ''
  form.recallType = row.recallType || 'ster_abnormal'
  form.riskLevel = row.riskLevel || 'high'
  form.recallScope = row.recallScope || 'batch'
  form.occurAt = formatDateTime(row.occurAt || row.recalledAt) || nowText()
  form.dutyDeptId = row.dutyDeptId || ''
  form.batchNo = row.batchNo || ''
  form.remark = row.remark || ''
  form.notifyDeptIds = parseJsonList(row.notifyDeptJson)
  form.notifyMethod = row.notifyMethod || '站内消息 + 短信'
  attachments.value = parseJsonList(row.attachJson)
  try {
    const list = (await http.get('/recall/' + row.id + '/items'))?.data || []
    form.packs = list.map((it) => ({
      barcode: it.barcode,
      templateName: it.templateName,
      batchNo: row.batchNo,
      locDeptName: it.locDeptName
    }))
  } catch {
    form.packs = []
  }
  createVisible.value = true
}

async function openDetail(row, execute) {
  executeMode.value = !!execute
  Object.assign(current, row)
  retBc.value = ''
  try {
    items.value = (await http.get('/recall/' + row.id + '/items'))?.data || []
  } catch {
    items.value = []
  }
  detailVisible.value = true
}
async function confirmReturn() {
  const barcode = String(retBc.value || '').trim()
  if (!barcode) return
  try {
    await http.post('/recall/return', { barcode })
    ElMessage.success('已确认收回')
    retBc.value = ''
  } catch (e) {
    ElMessage.error(e?.message || '收回失败')
  }
}
async function closeRecall() {
  try {
    await ElMessageBox.confirm('确认将该召回单闭环？', '提示', { type: 'warning' })
    saving.value = true
    const data = (await http.post('/recall/' + current.id + '/close'))?.data
    Object.assign(current, data || { recallStatus: 'closed' })
    ElMessage.success('已闭环')
    await loadList()
  } catch (e) {
    if (e !== 'cancel') ElMessage.error(e?.message || '闭环失败')
  } finally {
    saving.value = false
  }
}
function printDetail() {
  window.print()
}

onMounted(async () => {
  try {
    depts.value = (await http.get('/md/depts', { params: { size: 200 } }))?.data?.records || []
  } catch {
    depts.value = []
  }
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
.search-ctl--src,
.search-form :deep(.search-ctl--src.el-input),
.search-form :deep(.search-ctl--src.el-select) {
  width: 160px;
}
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
.detail-table :deep(.el-table__header th.el-table__cell:last-child) {
  border-right: none !important;
}
.detail-table :deep(.el-table__body td.el-table__cell) {
  border-right: 1px solid #eef1f5;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell) {
  background: #d6eaff !important;
  color: #0b5f8a !important;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell .cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell .cell) {
  color: #0b5f8a !important;
}
.detail-table :deep(.el-table__body tr:hover .el-button),
.detail-table :deep(.el-table__body tr.hover-row .el-button) {
  color: #087ea4 !important;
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
.risk-cell {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.risk-dot {
  width: 18px;
  height: 18px;
  border-radius: 4px;
  display: inline-block;
}
.risk-dot--high { background: #3b82f6; }
.risk-dot--mid { background: #f59e0b; }
.risk-dot--low { background: #94a3b8; }
.qty-badge {
  display: inline-flex;
  min-width: 28px;
  height: 22px;
  padding: 0 6px;
  border-radius: 11px;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-weight: 700;
}
.qty-badge--high { background: #14b8a6; }
.qty-badge--mid { background: #f59e0b; }
.qty-badge--low { background: #ef4444; }
.recall-create-main {
  overflow: auto;
  gap: 8px;
  padding: 2px;
}
.recall-section {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  overflow: hidden;
}
.recall-section--grow {
  flex: 1;
  min-height: 140px;
  display: flex;
  flex-direction: column;
}
.recall-section-hd {
  height: 34px;
  line-height: 34px;
  padding: 0 12px;
  background: #eef3f6;
  color: #1f2a37;
  font-size: 14px;
  font-weight: 700;
}
.recall-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px 24px;
  padding: 12px 16px 14px;
}
.recall-item,
.recall-scope-query,
.recall-attach {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}
.recall-label {
  flex: 0 0 84px;
  color: #4b5563;
  font-size: 13px;
  text-align: right;
}
.recall-item :deep(.el-input),
.recall-item :deep(.el-select),
.recall-item :deep(.el-date-editor),
.recall-scope-query :deep(.el-input) {
  flex: 1;
  width: auto;
  min-width: 0;
}
.recall-scope,
.recall-desc,
.recall-notify {
  padding: 12px 16px 14px;
}
.recall-scope-query {
  margin-top: 10px;
  max-width: 560px;
}
.recall-scope-sum {
  display: flex;
  gap: 32px;
  margin-top: 10px;
  padding: 8px 12px;
  background: #f5f7fa;
  border-radius: 4px;
  color: #334155;
}
.recall-desc {
  display: flex;
  flex-direction: column;
  gap: 10px;
  flex: 1;
}
.recall-attach-list {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}
.recall-attach-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 28px;
  padding: 0 8px;
  border: 1px solid #d7dee8;
  border-radius: 4px;
  background: #f8fafc;
  color: #334155;
  cursor: pointer;
}
.recall-attach-del {
  color: #ef4444;
  font-weight: 700;
}
.recall-notify :deep(.el-checkbox) {
  margin-right: 16px;
}
.recall-notify-method {
  margin-top: 10px;
  color: #334155;
}
</style>
