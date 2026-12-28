<template>
  <div class="page clinical-page">
    <div ref="clinicalPanelRef" class="clinical-panel">
      <!-- 顶部搜索条件容器 -->
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="科室">
              <el-select v-model="query.deptId" clearable filterable placeholder="全部科室" class="search-ctl search-ctl--dept">
                <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="包模板">
              <el-select v-model="query.templateId" clearable filterable placeholder="全部模板" class="search-ctl search-ctl--tpl">
                <el-option v-for="t in tpls" :key="t.id" :label="t.templateName" :value="t.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="单号">
              <el-input v-model="query.billNo" clearable placeholder="申领单号" class="search-ctl search-ctl--bill" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="申领来源">
              <el-select v-model="query.applySource" clearable placeholder="全部" class="search-ctl search-ctl--src">
                <el-option label="科室申领" value="dept" />
                <el-option label="手术申领" value="surgery" />
                <el-option label="HIS同步" value="his" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="search">搜索</el-button>
              <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
          </div>
          <div class="search-date-row">
            <el-form-item label="日期:">
              <el-date-picker
                v-model="query.needDateFrom"
                type="date"
                placeholder="开始日期"
                value-format="YYYY-MM-DD"
                class="search-ctl search-ctl--date"
              />
            </el-form-item>
            <el-form-item label="止:">
              <el-date-picker
                v-model="query.needDateTo"
                type="date"
                placeholder="结束日期"
                value-format="YYYY-MM-DD"
                class="search-ctl search-ctl--date"
              />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="query.status" clearable placeholder="全部" class="search-ctl search-ctl--date">
                <el-option label="未提交" value="draft" />
                <el-option label="待发放" value="pending" />
                <el-option label="部分发放" value="partial" />
                <el-option label="已发放" value="done" />
                <el-option label="作废" value="voided" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <!-- 中间操作容器 -->
      <div class="action-box">
        <el-button type="primary" @click="openAddDialog">新增</el-button>
        <el-button type="success" @click="apply">提交申领</el-button>
        <el-button type="danger" @click="markSurgeryCancel">手术取消</el-button>
        <el-button type="warning" @click="markUrgent">加急</el-button>
      </div>

      <el-dialog
        v-model="addVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="clinicalPanelRef || 'body'"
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
        <div class="add-dialog-main">
          <div class="add-search-box">
            <el-form :inline="true" class="add-form-grid add-form-grid--row" @submit.prevent>
              <el-form-item label="单据状态" class="add-form-status">
                <el-tag :type="statusType(form.status)" size="default" effect="light" class="bill-status-tag">{{ statusLabel(form.status) }}</el-tag>
              </el-form-item>
              <el-form-item label="单号">
                <el-input :model-value="form.billNo" disabled placeholder="保存后自动生成" class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="科室">
                <el-select v-model="form.deptId" filterable clearable placeholder="请选择科室" class="add-field add-field--dept add-field--emph" :disabled="viewOnly">
                  <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="申领来源">
                <el-select v-model="form.applyType" placeholder="申领来源" class="add-field add-field--src add-field--emph" :disabled="viewOnly">
                  <el-option label="科室申领" value="dept" />
                  <el-option label="手术申领" value="surgery" />
                </el-select>
              </el-form-item>
              <el-form-item v-if="form.applyType === 'surgery'" label="手术名称">
                <el-input v-model="form.surgeryName" clearable placeholder="手术名称" class="add-field add-field--dept" :disabled="viewOnly" />
              </el-form-item>
              <el-form-item v-if="form.applyType === 'surgery'" label="患者">
                <el-input v-model="form.patientName" clearable placeholder="患者姓名" class="add-field add-field--staff" :disabled="viewOnly" />
              </el-form-item>
              <el-form-item label="数量">
                <el-input :model-value="String(totalQty || '')" disabled class="add-field add-field--qty" />
              </el-form-item>
              <el-form-item label="申请人">
                <el-input :model-value="form.applicantName" disabled class="add-field add-field--staff" />
              </el-form-item>
              <el-form-item label="备注" class="add-form-remark">
                <el-input v-model="form.remark" clearable placeholder="备注" class="add-field-remark" :disabled="viewOnly" />
              </el-form-item>
            </el-form>
            <el-form :inline="true" class="add-form-grid add-form-grid--row" @submit.prevent>
              <el-form-item label="申领类型">
                <el-select v-model="form.priority" placeholder="申领类型" class="add-field add-field--src add-field--emph" :disabled="viewOnly">
                  <el-option label="普通" value="normal" />
                  <el-option label="加急" value="high" />
                </el-select>
              </el-form-item>
              <el-form-item label="手术台次">
                <el-input v-model="form.surgeryCode" clearable placeholder="手术台次" class="add-field add-field--staff" :disabled="viewOnly" />
              </el-form-item>
              <el-form-item label="手术日期">
                <el-date-picker
                  v-model="form.surgeryDate"
                  type="date"
                  placeholder="手术日期"
                  value-format="YYYY-MM-DD"
                  class="add-field add-field--date"
                  :disabled="viewOnly"
                />
              </el-form-item>
              <el-form-item label="联系电话">
                <el-input v-model="form.contactPhone" clearable placeholder="联系电话" class="add-field add-field--dept" :disabled="viewOnly" />
              </el-form-item>
              <el-form-item label="预计使用日期">
                <el-date-picker
                  v-model="form.needDate"
                  type="date"
                  placeholder="预计使用日期"
                  value-format="YYYY-MM-DD"
                  class="add-field add-field--date"
                  :disabled="viewOnly"
                />
              </el-form-item>
            </el-form>
          </div>
          <div v-if="!viewOnly" class="add-action-box">
            <el-input
              ref="packCodeInputRef"
              v-model="pickPackCode"
              clearable
              placeholder="包编码 / 拼音"
              class="add-field add-field--tpl"
              @keyup.enter="addDetailLine"
            />
            <el-input-number v-model="pickQty" :min="1" :controls="false" class="add-field add-field--qty" />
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
                  empty-text="请添加申请明细"
                  highlight-current-row
                  @current-change="onLinkedCurrentChange"
                >
                  <el-table-column prop="templateCode" label="包编码" min-width="110" show-overflow-tooltip />
                  <el-table-column prop="templateName" label="包名称" min-width="140" show-overflow-tooltip />
                  <el-table-column label="包类别" min-width="100" show-overflow-tooltip>
                    <template #default="{ row }">{{ formatPackCategory(row.packCategory) }}</template>
                  </el-table-column>
                  <el-table-column label="数量" width="100" align="center">
                    <template #default="{ row }">
                      <el-input-number v-if="!viewOnly" v-model="row.qty" :min="1" :controls="false" class="line-qty" @click.stop />
                      <span v-else>{{ row.qty }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column v-if="!viewOnly" label="操作" width="70" align="center" fixed="right">
                    <template #default="{ $index }">
                      <el-button type="danger" link size="small" @click.stop="removeLine($index)">移除</el-button>
                    </template>
                  </el-table-column>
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
            <el-button v-if="!viewOnly" type="primary" @click="openTplDialog">添加明细</el-button>
            <el-button @click="addVisible = false">{{ viewOnly ? '关闭' : '取消' }}</el-button>
            <el-button v-if="!viewOnly" type="primary" :loading="saving" @click="submitAdd">保存</el-button>
          </div>
        </template>
      </el-dialog>

      <el-dialog
        v-model="tplVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="clinicalPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="clinical-tpl-modal"
        class="add-item-dialog"
        @opened="layoutTplTable"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">选择包模板</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="tplVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main">
          <div class="add-search-box">
            <el-form :inline="true" class="add-form-grid add-form-grid--row" @submit.prevent="confirmTplSearch">
              <el-form-item label="关键字">
                <el-input
                  v-model="tplKeyword"
                  clearable
                  placeholder="包编码 / 包名称 / 拼音"
                  class="add-field add-field--tpl"
                  @keyup.enter="confirmTplSearch"
                  @clear="confirmTplSearch"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="confirmTplSearch">确认</el-button>
              </el-form-item>
            </el-form>
          </div>
          <div ref="tplSplitRef" class="pack-cfg-body bill-detail-body bill-split-body">
            <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill" :style="tplLeftPaneStyle">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="tplTableRef"
                  v-loading="tplStockLoading"
                  :data="filteredTemplates"
                  border
                  height="100%"
                  class="detail-table add-draft-table"
                  empty-text="暂无包模板"
                  highlight-current-row
                  row-key="id"
                  @selection-change="onTplSelectionChange"
                  @row-click="onTplPackClick"
                  @current-change="onTplCurrentChange"
                  @row-dblclick="addTemplateLine"
                >
                  <el-table-column type="selection" width="48" align="center" header-align="center" />
                  <el-table-column prop="templateCode" label="包编码" min-width="110" show-overflow-tooltip />
                  <el-table-column prop="templateName" label="包名称" min-width="140" show-overflow-tooltip />
                  <el-table-column prop="shortCode" label="简码" min-width="90" show-overflow-tooltip />
                  <el-table-column label="包类别" min-width="100" show-overflow-tooltip>
                    <template #default="{ row }">{{ formatPackCategory(row.packCategory) }}</template>
                  </el-table-column>
                  <el-table-column prop="ownerDeptName" label="所属科室" min-width="120" show-overflow-tooltip />
                  <el-table-column label="备货" width="96" align="center">
                    <template #default="{ row }">
                      <el-tag :type="stockQtyOf(row.id) > 0 ? 'success' : 'info'" size="small" effect="light">
                        {{ stockQtyOf(row.id) > 0 ? '已备货' : '未备货' }}
                      </el-tag>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>
            <div class="bill-split-handle" title="左右拖动调整宽度" @mousedown.prevent="onTplSplitDown"></div>
            <div class="pack-cfg-main">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="tplProductTableRef"
                  v-loading="tplDetailLoading"
                  :data="tplProducts"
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
            <el-button @click="tplVisible = false">关闭</el-button>
            <el-button type="primary" @click="confirmTplPacks">确定</el-button>
          </div>
        </template>
      </el-dialog>

      <!-- 明细表 -->
      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table
            v-loading="loading"
            :data="pagedRows"
            border
            height="100%"
            class="detail-table"
            @selection-change="onSelectionChange"
            @sort-change="onSortChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" fixed />
            <el-table-column prop="billNo" label="单号" min-width="150" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="applySourceLabel" label="申领来源" min-width="100" align="center" />
            <el-table-column prop="templateName" label="包模板" min-width="140" show-overflow-tooltip />
            <el-table-column prop="qty" label="申领数量" width="96" align="center" />
            <el-table-column prop="distQty" label="已发数量" width="96" align="center" />
            <el-table-column prop="sessionNo" label="台次" width="88" align="center" />
            <el-table-column prop="createdByName" label="制单人" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="createdAt" label="制单日期" width="120" align="center" />
            <el-table-column prop="status" label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)" size="small" effect="light">{{ statusLabel(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="surgeryCancelLabel" label="手术取消" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.surgeryCancelFlag ? 'danger' : 'info'" size="small" effect="light">{{ row.surgeryCancelLabel }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="urgentLabel" label="加急" width="88" align="center">
              <template #default="{ row }">
                <el-tag :type="row.urgentFlag ? 'warning' : 'info'" size="small" effect="light">{{ row.urgentLabel }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="submittedByName" label="提交人" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="submittedAt" label="提交日期" width="120" align="center" />
            <el-table-column prop="surgeryNeedDate" label="需术日期" width="120" align="center" />
            <el-table-column prop="needDate" label="预计使用日期" width="130" align="center" />
            <el-table-column prop="surgeryDate" label="手术日期" width="120" align="center" />
            <el-table-column prop="priorityLabel" label="优先级" width="88" align="center">
              <template #default="{ row }">
                <span :class="['prio', row.priority]">{{ row.priorityLabel }}</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="140" align="center" fixed="right">
              <template #default="{ row }">
                <template v-if="row.status === 'draft'">
                  <el-button type="primary" link size="small" @click="editRow(row)">修改</el-button>
                  <el-button type="danger" link size="small" @click="removeRow(row)">删除</el-button>
                </template>
                <template v-else>
                  <el-button type="primary" link size="small" @click="viewRow(row)">查看</el-button>
                  <el-button
                    v-if="row.status === 'pending'"
                    type="danger"
                    link
                    size="small"
                    @click="voidRow(row)"
                  >作废</el-button>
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
import { computed, nextTick, onMounted, onUnmounted, reactive, ref } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import http from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const depts = ref([])
const tpls = ref([])
const rows = ref([])
const selected = ref([])
const loading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const sortProp = ref('billNo')
const sortOrder = ref('')
const clinicalPanelRef = ref(null)
const addVisible = ref(false)
const tplVisible = ref(false)
const saving = ref(false)
const viewOnly = ref(false)
const editingId = ref('')
const pickPackCode = ref('')
const pickQty = ref(1)
const packCodeInputRef = ref(null)
const linkedTableRef = ref(null)
const productTableRef = ref(null)
const tplTableRef = ref(null)
const tplProductTableRef = ref(null)
const billSplitRef = ref(null)
const tplSplitRef = ref(null)
const lines = ref([])
const activeLine = ref(null)
const tplKeyword = ref('')
const tplAppliedKeyword = ref('')
const tplSelected = ref([])
const tplProducts = ref([])
const tplActiveId = ref('')
const tplDetailLoading = ref(false)
const tplStockLoading = ref(false)
const tplStockMap = ref({})
const tplDetailCache = new Map()
const billLeftWidth = ref(620)
const tplLeftWidth = ref(620)
const form = reactive(emptyForm())

const packCategoryMap = {
  cssd_set: '器械包',
  or_set: '手术包',
  clinic_set: '科室包',
  loan: '寄消包',
  external: '外来器械'
}

const query = reactive({
  deptId: '',
  templateId: '',
  billNo: '',
  applySource: '',
  status: '',
  needDateFrom: '',
  needDateTo: ''
})

const sourceMap = { dept: '科室申领', surgery: '手术申领', his: 'HIS同步' }
const statusMap = { draft: '未提交', pending: '待发放', partial: '部分发放', done: '已发放', voided: '作废', cancelled: '作废' }
const priorityMap = { high: '加急', normal: '普通', low: '低' }

function statusLabel(s) {
  return statusMap[s] || s
}
function statusType(s) {
  if (s === 'draft') return 'info'
  if (s === 'pending') return 'warning'
  if (s === 'partial') return 'primary'
  if (s === 'done') return 'success'
  if (s === 'voided' || s === 'cancelled') return 'danger'
  return ''
}

function demoRows() {
  const now = new Date()
  const d = (offset) => {
    const x = new Date(now)
    x.setDate(x.getDate() + offset)
    return x.toISOString().slice(0, 10)
  }
  return [
    {
      id: '1',
      billNo: 'SL20261214001',
      applySource: 'dept',
      applySourceLabel: '科室申领',
      deptId: '10000000-0000-7000-8000-000000000012',
      templateId: '60000000-0000-7000-8000-000000000001',
      templateName: '口护包',
      qty: 2,
      distQty: 0,
      sessionNo: 'T-01',
      status: 'pending',
      createdByName: '系统管理员',
      createdAt: d(0),
      submittedByName: '系统管理员',
      submittedAt: d(0),
      surgeryNeedDate: d(1),
      needDate: d(1),
      surgeryDate: d(1),
      priority: 'high',
      priorityLabel: '加急',
      urgentFlag: 1,
      urgentLabel: '加急',
      surgeryCancelFlag: 0,
      surgeryCancelLabel: '正常'
    },
    {
      id: '2',
      billNo: 'SL20261214002',
      applySource: 'surgery',
      applySourceLabel: '手术申领',
      deptId: '10000000-0000-7000-8000-000000000012',
      templateId: '60000000-0000-7000-8000-000000000001',
      templateName: '口护包',
      qty: 1,
      distQty: 1,
      sessionNo: 'T-03',
      status: 'done',
      createdByName: '张护士',
      createdAt: d(-1),
      submittedByName: '李护士长',
      submittedAt: d(0),
      surgeryNeedDate: d(0),
      needDate: d(0),
      surgeryDate: d(0),
      priority: 'normal',
      priorityLabel: '普通',
      urgentFlag: 0,
      urgentLabel: '正常',
      surgeryCancelFlag: 0,
      surgeryCancelLabel: '正常'
    },
    {
      id: '3',
      billNo: 'SL20261213008',
      applySource: 'his',
      applySourceLabel: 'HIS同步',
      deptId: '',
      templateId: '',
      templateName: '骨科基础包',
      qty: 3,
      distQty: 1,
      sessionNo: 'T-02',
      status: 'partial',
      createdByName: 'HIS',
      createdAt: d(-2),
      submittedByName: 'HIS',
      submittedAt: d(-2),
      surgeryNeedDate: d(2),
      needDate: d(2),
      surgeryDate: d(2),
      priority: 'normal',
      priorityLabel: '普通',
      urgentFlag: 0,
      urgentLabel: '正常',
      surgeryCancelFlag: 0,
      surgeryCancelLabel: '正常'
    }
  ]
}

const filteredRows = computed(() => {
  return rows.value.filter((r) => {
    if (query.deptId && r.deptId && r.deptId !== query.deptId) return false
    if (query.templateId && r.templateId && r.templateId !== query.templateId) return false
    if (query.billNo && !(r.billNo || '').includes(query.billNo.trim())) return false
    if (query.applySource && r.applySource !== query.applySource) return false
    if (query.status && r.status !== query.status) return false
    if (query.needDateFrom && r.needDate && r.needDate < query.needDateFrom) return false
    if (query.needDateTo && r.needDate && r.needDate > query.needDateTo) return false
    return true
  })
})

const sortedRows = computed(() => {
  const list = [...filteredRows.value]
  if (!sortOrder.value || !sortProp.value) return list
  const dir = sortOrder.value === 'ascending' ? 1 : -1
  const prop = sortProp.value
  list.sort((a, b) => {
    const av = String(a[prop] ?? '')
    const bv = String(b[prop] ?? '')
    if (av === bv) return 0
    return av > bv ? dir : -dir
  })
  return list
})

const pagedRows = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return sortedRows.value.slice(start, start + pageSize.value)
})

function rowIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}

function onSelectionChange(list) {
  selected.value = list
}

function onSortChange({ prop, order }) {
  sortProp.value = prop || 'billNo'
  sortOrder.value = order || ''
  page.value = 1
}

function search() {
  page.value = 1
}

function resetQuery() {
  query.deptId = ''
  query.templateId = ''
  query.billNo = ''
  query.applySource = ''
  query.status = ''
  query.needDateFrom = ''
  query.needDateTo = ''
  page.value = 1
}

function currentStaff() {
  try {
    return JSON.parse(localStorage.getItem('cssd_staff') || '{}') || {}
  } catch {
    return {}
  }
}

function todayText() {
  const d = new Date()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${d.getFullYear()}-${m}-${day}`
}

function emptyForm() {
  const staff = currentStaff()
  return {
    billNo: '',
    status: 'draft',
    deptId: staff.deptId || '',
    applyType: 'dept',
    priority: 'normal',
    needDate: todayText(),
    surgeryCode: '',
    surgeryDate: '',
    contactPhone: staff.contactPhone || staff.phone || '',
    surgeryName: '',
    patientName: '',
    remark: '',
    applicantName: staff.staffName || ''
  }
}

function formatPackCategory(v) {
  const s = String(v || '').trim()
  return packCategoryMap[s] || s || ''
}

function mapBillStatus(raw) {
  const s = String(raw || '')
  if (s === 'draft') return 'draft'
  if (s === 'submitted' || s === 'pending') return 'pending'
  if (s === 'partial') return 'partial'
  if (s === 'closed' || s === 'done') return 'done'
  if (s === 'voided' || s === 'cancelled') return 'voided'
  return s || 'draft'
}

const addDialogTitle = computed(() => {
  if (viewOnly.value) return '查看物品申请'
  if (editingId.value) return '修改物品申请'
  return '新增物品申请'
})

const totalQty = computed(() => lines.value.reduce((sum, row) => sum + Number(row.qty || 0), 0))
const activeProducts = computed(() => activeLine.value?.products || [])
const billLeftPaneStyle = computed(() => ({
  width: billLeftWidth.value + 'px',
  flex: '0 0 ' + billLeftWidth.value + 'px'
}))
const tplLeftPaneStyle = computed(() => ({
  width: tplLeftWidth.value + 'px',
  flex: '0 0 ' + tplLeftWidth.value + 'px'
}))
const filteredTemplates = computed(() => {
  const kw = String(tplAppliedKeyword.value || '').trim().toLowerCase()
  return (tpls.value || []).filter((t) => {
    if (t.isActive === 0) return false
    if (!kw) return true
    return [t.templateCode, t.templateName, t.shortCode, t.namePinyin]
      .some((x) => String(x || '').toLowerCase().includes(kw))
  })
})

function resetAddForm() {
  Object.assign(form, emptyForm())
  viewOnly.value = false
  editingId.value = ''
  lines.value = []
  activeLine.value = null
  pickPackCode.value = ''
  pickQty.value = 1
  tplKeyword.value = ''
  tplAppliedKeyword.value = ''
  tplSelected.value = []
  tplProducts.value = []
  tplActiveId.value = ''
  tplVisible.value = false
}

function openAddDialog() {
  resetAddForm()
  addVisible.value = true
  nextTick(() => packCodeInputRef.value?.focus?.())
}

function applyPayload() {
  return {
    deptId: form.deptId,
    applyType: form.applyType || 'dept',
    urgentFlag: form.priority === 'high' ? 1 : 0,
    priority: form.priority || 'normal',
    surgeryCode: form.surgeryCode || '',
    surgeryDate: form.surgeryDate || '',
    contactPhone: form.contactPhone || '',
    surgeryName: form.applyType === 'surgery' ? (form.surgeryName || '') : '',
    patientName: form.applyType === 'surgery' ? (form.patientName || '') : '',
    needDate: form.needDate || '',
    remark: form.remark || '',
    draft: true,
    items: lines.value.map((x) => ({ templateId: x.templateId, qty: Number(x.qty || 1) }))
  }
}

async function loadBillIntoDialog(row, readonly) {
  viewOnly.value = readonly
  editingId.value = readonly ? '' : (row.id || '')
  addVisible.value = true
  Object.assign(form, emptyForm(), {
    billNo: row.billNo || '',
    status: row.status || 'draft',
    deptId: row.deptId || '',
    applyType: row.applySource || 'dept',
    priority: row.priority || 'normal',
    needDate: row.needDate || '',
    surgeryCode: row.surgeryCode || (row.sessionNo === '-' ? '' : row.sessionNo) || '',
    surgeryDate: row.surgeryDate || '',
    contactPhone: row.contactPhone || '',
    surgeryName: row.surgeryName || '',
    patientName: row.patientName || '',
    remark: row.remark || '',
    applicantName: row.createdByName || row.applicantName || form.applicantName
  })
  try {
    const items = (await http.get('/apply/' + row.id + '/items'))?.data || []
    const next = []
    for (const it of items) {
      const detail = await loadTemplateDetail(it.templateId)
      next.push({
        templateId: it.templateId,
        templateCode: it.templateCode || '',
        templateName: it.templateName || '',
        packCategory: detail.packCategory || '',
        qty: Number(it.qty || 1),
        products: detail.products
      })
    }
    lines.value = next
    activeLine.value = next[0] || null
    await nextTick()
    linkedTableRef.value?.setCurrentRow?.(activeLine.value)
  } catch (e) {
    ElMessage.error(e?.message || '申请明细加载失败')
  }
}

function editRow(row) {
  if (row?.status !== 'draft') {
    ElMessage.warning('仅未提交单据可修改')
    return
  }
  return loadBillIntoDialog(row, false)
}

function viewRow(row) {
  return loadBillIntoDialog(row, true)
}

async function removeRow(row) {
  if (row?.status !== 'draft') {
    ElMessage.warning('仅未提交单据可删除')
    return
  }
  try {
    await ElMessageBox.confirm(`确认删除物品申请「${row.billNo || ''}」？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await http.post('/apply/' + row.id + '/delete')
    ElMessage.success('已删除')
    await loadList()
  } catch (e) {
    ElMessage.error(e?.message || '删除失败')
  }
}

async function voidRow(row) {
  if (row?.status !== 'pending') {
    ElMessage.warning(Number(row?.distQty || 0) > 0 ? '已经出库的申领单不能作废' : '仅待发放且未出库的申领单可作废')
    return
  }
  try {
    await ElMessageBox.confirm(`确认作废物品申请「${row.billNo || ''}」？`, '作废确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await http.post('/apply/' + row.id + '/void')
    ElMessage.success('已作废')
    await loadList()
  } catch (e) {
    ElMessage.error(e?.message || '作废失败')
  }
}

function formatLocalDate() {
  return todayText()
}

function isStockAvailable(row) {
  if (!row) return false
  if (Number(row.isolateFlag) === 1) return false
  const exp = String(row.expireDate || '').slice(0, 10)
  if (exp && exp < formatLocalDate()) return false
  return true
}

function stockQtyOf(templateId) {
  if (!templateId) return 0
  return Number(tplStockMap.value[templateId] || 0)
}

async function loadPagedInstances(params = {}) {
  const size = 200
  const list = []
  let pageNo = 1
  while (pageNo <= 50) {
    const res = await http.get('/instances', { params: { ...params, page: pageNo, size } })
    const records = res?.data?.records || []
    list.push(...records)
    const total = Number(res?.data?.total || 0)
    if (list.length >= total || records.length < size) break
    pageNo += 1
  }
  return list
}

async function loadTplStock() {
  tplStockLoading.value = true
  try {
    const rows = (await loadPagedInstances({ status: 'stored' })).filter((row) => isStockAvailable(row))
    const map = {}
    for (const row of rows) {
      const templateId = row.templateId
      if (!templateId) continue
      map[templateId] = Number(map[templateId] || 0) + 1
    }
    tplStockMap.value = map
  } catch {
    tplStockMap.value = {}
  } finally {
    tplStockLoading.value = false
  }
}

async function openTplDialog() {
  tplKeyword.value = ''
  tplAppliedKeyword.value = ''
  tplSelected.value = []
  tplProducts.value = []
  tplActiveId.value = ''
  tplVisible.value = true
  await loadTplStock()
  await nextTick()
  await selectTplPack(filteredTemplates.value[0] || null)
}

async function confirmTplSearch() {
  tplAppliedKeyword.value = tplKeyword.value
  await nextTick()
  await selectTplPack(filteredTemplates.value[0] || null)
}

function onTplSelectionChange(rows) {
  tplSelected.value = rows || []
}

async function onTplPackClick(row) {
  await selectTplPack(row)
}

async function onTplCurrentChange(row) {
  if (!row) return
  await selectTplPack(row)
}

async function selectTplPack(row) {
  tplActiveId.value = row?.id || ''
  tplTableRef.value?.setCurrentRow?.(row || null)
  if (!row?.id) {
    tplProducts.value = []
    return
  }
  if (tplDetailCache.has(row.id)) {
    tplProducts.value = tplDetailCache.get(row.id) || []
    return
  }
  tplDetailLoading.value = true
  try {
    const detail = await loadTemplateDetail(row.id)
    const products = detail.products || []
    tplDetailCache.set(row.id, products)
    if (tplActiveId.value === row.id) tplProducts.value = products
  } finally {
    tplDetailLoading.value = false
  }
}

async function confirmTplPacks() {
  const rows = tplSelected.value || []
  if (!rows.length) {
    ElMessage.warning('请选择包模板')
    return
  }
  for (const row of rows) {
    await addTemplateLine(row)
  }
  tplVisible.value = false
}

async function loadTemplateDetail(templateId) {
  if (!templateId) return { packCategory: '', products: [] }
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
    return { packCategory: tpl.packCategory || '', products }
  } catch {
    return { packCategory: '', products: [] }
  }
}

async function addTemplateLine(tpl) {
  if (!tpl?.id) return
  const hit = lines.value.find((x) => x.templateId === tpl.id)
  if (hit) {
    hit.qty = Number(hit.qty || 0) + Number(pickQty.value || 1)
    activeLine.value = hit
  } else {
    const detail = await loadTemplateDetail(tpl.id)
    const line = {
      templateId: tpl.id,
      templateCode: tpl.templateCode || '',
      templateName: tpl.templateName || '',
      packCategory: tpl.packCategory || detail.packCategory || '',
      qty: Number(pickQty.value || 1),
      products: detail.products
    }
    lines.value.push(line)
    activeLine.value = line
  }
  pickPackCode.value = ''
  pickQty.value = 1
  nextTick(() => {
    linkedTableRef.value?.setCurrentRow?.(activeLine.value)
    packCodeInputRef.value?.focus?.()
  })
}

function findTemplateByCode(code) {
  const key = String(code || '').trim().toLowerCase()
  if (!key) return null
  const list = tpls.value || []
  return list.find((t) => String(t.templateCode || '').trim().toLowerCase() === key)
    || list.find((t) => String(t.shortCode || '').trim().toLowerCase() === key)
    || list.find((t) => String(t.namePinyin || '').trim().toLowerCase() === key)
    || list.find((t) => String(t.templateName || '').trim().toLowerCase() === key)
    || null
}

async function addDetailLine() {
  const tpl = findTemplateByCode(pickPackCode.value)
  if (!tpl) {
    ElMessage.warning('未找到对应包模板')
    return
  }
  await addTemplateLine(tpl)
}

function onLinkedCurrentChange(row) {
  activeLine.value = row || null
}

function removeLine(index) {
  const removed = lines.value[index]
  lines.value.splice(index, 1)
  if (activeLine.value === removed) activeLine.value = lines.value[0] || null
}

function layoutBillTables() {
  nextTick(() => {
    linkedTableRef.value?.doLayout?.()
    productTableRef.value?.doLayout?.()
  })
}

function layoutTplTable() {
  nextTick(() => {
    tplTableRef.value?.doLayout?.()
    tplProductTableRef.value?.doLayout?.()
    if (!tplActiveId.value) selectTplPack(filteredTemplates.value[0] || null)
  })
}

function onTplSplitDown(ev) {
  const startX = ev.clientX
  const startW = tplLeftWidth.value
  const wrap = tplSplitRef.value
  const maxW = Math.max(360, (wrap?.clientWidth || 900) - 280)
  const onMove = (e) => {
    tplLeftWidth.value = Math.min(maxW, Math.max(320, startW + e.clientX - startX))
  }
  const onUp = () => {
    window.removeEventListener('mousemove', onMove)
    window.removeEventListener('mouseup', onUp)
    layoutTplTable()
  }
  window.addEventListener('mousemove', onMove)
  window.addEventListener('mouseup', onUp)
}

function onBillSplitDown(ev) {
  const startX = ev.clientX
  const startW = billLeftWidth.value
  const wrap = billSplitRef.value
  const maxW = Math.max(360, (wrap?.clientWidth || 900) - 280)
  const onMove = (e) => {
    billLeftWidth.value = Math.min(maxW, Math.max(320, startW + e.clientX - startX))
  }
  const onUp = () => {
    window.removeEventListener('mousemove', onMove)
    window.removeEventListener('mouseup', onUp)
    layoutBillTables()
  }
  window.addEventListener('mousemove', onMove)
  window.addEventListener('mouseup', onUp)
}

async function submitAdd() {
  if (!form.deptId) {
    ElMessage.warning('请选择科室')
    return
  }
  if (!lines.value.length) {
    ElMessage.warning('请添加申请明细')
    return
  }
  saving.value = true
  try {
    const payload = applyPayload()
    if (editingId.value) {
      await http.post('/apply/' + editingId.value, payload)
    } else {
      await http.post('/apply', payload)
    }
    ElMessage.success('申领已保存')
    addVisible.value = false
    await loadList()
    page.value = 1
  } finally {
    saving.value = false
  }
}

async function loadList() {
  loading.value = true
  try {
    const res = await http.get('/apply', { params: { size: 100 } }).catch(() => null)
    const records = res?.data?.records
    if (Array.isArray(records) && records.length) {
      const mapped = []
      for (const r of records) {
        let items = Array.isArray(r.items) ? r.items : []
        if (!items.length && r.id) {
          try {
            items = (await http.get('/apply/' + r.id + '/items'))?.data || []
          } catch {
            items = []
          }
        }
        const qty = items.reduce((sum, it) => sum + Number(it.qty || 0), 0)
        const distQty = items.reduce((sum, it) => sum + Number(it.distQty || 0), 0)
        mapped.push({
          id: r.id,
          billNo: r.billNo || r.applyNo || '',
          applySource: r.applyType || r.applySource || 'dept',
          applySourceLabel: sourceMap[r.applyType || r.applySource] || r.applySourceName || '科室申领',
          deptId: r.deptId || '',
          templateId: items[0]?.templateId || r.templateId || '',
          templateName: items.map((it) => it.templateName).filter(Boolean).join('、') || r.templateName || '',
          qty: qty || r.qty || 0,
          distQty: distQty || r.distQty || 0,
          sessionNo: r.sessionNo || r.surgeryCode || '-',
          status: mapBillStatus(r.billStatus || r.status),
          billStatus: r.billStatus || r.status || '',
          createdByName: r.createdByName || r.applicantName || '',
          createdAt: (r.createdAt || '').toString().slice(0, 10),
          submittedByName: mapBillStatus(r.billStatus || r.status) === 'draft' ? '' : (r.applicantName || r.submittedByName || r.createdByName || ''),
          submittedAt: mapBillStatus(r.billStatus || r.status) === 'draft' ? '' : (r.submittedAt || '').toString().slice(0, 10),
          surgeryCode: r.surgeryCode || '',
          surgeryName: r.surgeryName || '',
          patientName: r.patientName || '',
          contactPhone: r.contactPhone || '',
          remark: r.remark || '',
          applicantName: r.applicantName || '',
          surgeryNeedDate: (r.surgeryNeedDate || r.needAt || '').toString().slice(0, 10),
          needDate: (r.needDate || r.needAt || '').toString().slice(0, 10),
          surgeryDate: (r.surgeryDate || '').toString().slice(0, 10),
          priority: r.urgentFlag ? 'high' : (r.priority || 'normal'),
          priorityLabel: r.urgentFlag ? '加急' : (priorityMap[r.priority] || '普通'),
          urgentFlag: r.urgentFlag ? 1 : 0,
          urgentLabel: r.urgentFlag ? '加急' : '正常',
          surgeryCancelFlag: Number(r.surgeryCancelFlag) === 1 ? 1 : 0,
          surgeryCancelLabel: Number(r.surgeryCancelFlag) === 1 ? '手术取消' : '正常'
        })
      }
      rows.value = mapped
    } else if (!rows.value.length) {
      rows.value = demoRows()
    }
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  try {
    depts.value = (await http.get('/md/depts', { params: { size: 200 } })).data.records || []
  } catch { depts.value = [] }
  try {
    tpls.value = (await http.get('/md/templates', { params: { size: 200, status: 'active' } })).data.records || []
  } catch { tpls.value = [] }
  if (!query.deptId && depts.value[0]) query.deptId = ''
  await loadList()
})

onUnmounted(() => {
  tplVisible.value = false
  addVisible.value = false
})

async function apply() {
  const drafts = (selected.value || []).filter((r) => r.status === 'draft')
  if (!drafts.length) {
    ElMessage.warning('请选择未提交的申领单')
    return
  }
  try {
    await ElMessageBox.confirm(`确认提交选中的 ${drafts.length} 张申领单？`, '提交申领', { type: 'warning' })
  } catch {
    return
  }
  let ok = 0
  for (const row of drafts) {
    try {
      await http.post('/apply/' + row.id + '/submit')
      ok += 1
    } catch (e) {
      ElMessage.error(e?.message || `提交失败：${row.billNo || ''}`)
    }
  }
  if (ok) ElMessage.success(`已提交 ${ok} 张申领单`)
  await loadList()
}

async function markSelectedFlag(kind) {
  const selectedRows = selected.value || []
  if (!selectedRows.length) {
    ElMessage.warning('请选择申领单')
    return
  }
  const rows = selectedRows.filter((r) => r.status === 'pending')
  if (!rows.length) {
    const issued = selectedRows.some((r) => r.status === 'done' || r.status === 'partial')
    ElMessage.warning(issued ? '已发放申领单不能再加急或手术取消' : '仅待发放申领单可标记手术取消或加急')
    return
  }
  if (rows.length < selectedRows.length) {
    ElMessage.warning('已跳过非待发放申领单，仅待发放可标记')
  }
  const action = kind === 'surgeryCancel' ? '手术取消' : '加急'
  const allMarked = rows.every((r) => (kind === 'surgeryCancel' ? r.surgeryCancelFlag : r.urgentFlag))
  const nextOn = !allMarked
  if (kind === 'urgent' && nextOn && rows.some((r) => r.surgeryCancelFlag)) {
    ElMessage.warning('手术已取消，不能再加急')
    return
  }
  const confirmText = nextOn
    ? `确认将选中的 ${rows.length} 张待发放申领单标记为${action}？`
    : `确认取消选中的 ${rows.length} 张待发放申领单的${action}标记？`
  try {
    await ElMessageBox.confirm(confirmText, action, { type: 'warning' })
  } catch {
    return
  }
  let ok = 0
  for (const row of rows) {
    try {
      if (kind === 'surgeryCancel') {
        await http.post('/apply/' + row.id + '/surgery-cancel', { cancel: nextOn }, { silent: true })
      } else {
        await http.post('/apply/' + row.id + '/urgent', { urgent: nextOn }, { silent: true })
      }
      ok += 1
    } catch (e) {
      ElMessage.error(e?.message || `${action}失败：${row.billNo || ''}`)
    }
  }
  if (ok) ElMessage.success(nextOn ? `已${action} ${ok} 张申领单` : `已取消${action}标记 ${ok} 张申领单`)
  await loadList()
}

function markSurgeryCancel() {
  return markSelectedFlag('surgeryCancel')
}

function markUrgent() {
  return markSelectedFlag('urgent')
}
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
.search-date-row :deep(.el-form-item__content) {
  display: flex;
  align-items: center;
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
/* 仅加粗底部横向滚动条为黑色；纵向宽度不改 */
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
  transition: background 0.15s ease;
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
.detail-table :deep(.el-table__header th.el-table__cell:last-child) {
  border-right: none !important;
}
.detail-table :deep(.el-table__body td.el-table__cell) {
  border-right: 1px solid #eef1f5;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell),
.detail-table :deep(.el-table__fixed .el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__fixed .el-table__body tr.hover-row > td.el-table__cell),
.detail-table :deep(.el-table__fixed-right .el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__fixed-right .el-table__body tr.hover-row > td.el-table__cell) {
  background: #d6eaff !important;
  color: #0b5f8a !important;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell .cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell .cell),
.detail-table :deep(.el-table__fixed .el-table__body tr:hover > td.el-table__cell .cell),
.detail-table :deep(.el-table__fixed .el-table__body tr.hover-row > td.el-table__cell .cell),
.detail-table :deep(.el-table__fixed-right .el-table__body tr:hover > td.el-table__cell .cell),
.detail-table :deep(.el-table__fixed-right .el-table__body tr.hover-row > td.el-table__cell .cell) {
  color: #0b5f8a !important;
}
.detail-table :deep(.el-table__body tr:hover .el-button),
.detail-table :deep(.el-table__body tr.hover-row .el-button) {
  color: #087ea4 !important;
}
.detail-table :deep(.el-table__body tr:hover .prio),
.detail-table :deep(.el-table__body tr.hover-row .prio) {
  color: inherit;
}
.detail-table :deep(.el-table__body tr:hover .prio.high),
.detail-table :deep(.el-table__body tr.hover-row .prio.high) {
  color: #c41d4a !important;
}
.detail-pager {
  flex-shrink: 0;
  padding: 8px 12px;
  border-top: 1px solid #eef1f5;
  display: flex;
  justify-content: flex-end;
}
/* 比当前 small 略大一点 */
.detail-pager :deep(.el-pagination) {
  --el-pagination-font-size: 13px;
  --el-pagination-button-width: 30px;
  --el-pagination-button-height: 30px;
}
.detail-pager :deep(.el-pagination__total),
.detail-pager :deep(.el-pagination__sizes) {
  font-size: 13px;
}
.detail-pager :deep(.el-pagination__sizes .el-select .el-select__wrapper) {
  min-height: 30px;
  font-size: 13px;
}
.detail-pager :deep(.el-pager li) {
  min-width: 30px;
  height: 30px;
  line-height: 30px;
  font-size: 13px;
}
.detail-pager :deep(.btn-prev),
.detail-pager :deep(.btn-next) {
  width: 30px;
  height: 30px;
}
.prio.high { color: #e11d48; font-weight: 600; }
.prio.normal { color: #595959; }
.prio.low { color: #8c8c8c; }
.clinical-panel :deep(.clinical-dialog-modal.el-overlay),
.clinical-panel :deep(.clinical-tpl-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 20 !important;
}
.clinical-panel :deep(.clinical-tpl-modal.el-overlay) {
  z-index: 30 !important;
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
  top: auto !important;
  left: auto !important;
  transform: none !important;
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
.add-dialog-main {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.add-search-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 3px;
  margin: 0;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
  box-sizing: border-box;
}
.add-action-box {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 3px 8px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
  box-sizing: border-box;
}
.add-form-grid { margin: 0; padding: 0; }
.add-form-grid :deep(.el-form-item) { margin: 3px 8px 3px 0; }
.add-form-grid--row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
}
.add-form-grid--row :deep(.el-form-item) {
  margin: 2px 8px 2px 0;
  flex: 0 0 auto;
}
.add-form-grid--row :deep(.el-form-item__label) {
  width: auto !important;
  padding-right: 6px;
}
.add-form-status :deep(.el-form-item__content) { width: auto; }
.add-form-grid--row :deep(.add-field--emph .el-select__selected-item:not(.is-transparent)),
.add-form-grid--row :deep(.add-field--emph .el-select__placeholder:not(.is-transparent)),
.add-form-grid--row :deep(.add-field--emph .el-input__inner) {
  color: #f56c6c;
  -webkit-text-fill-color: #f56c6c;
}
.add-field--bill, .add-field--tpl { width: 220px; }
.add-field--dept { width: 160px; }
.add-field--staff { width: 120px; }
.add-field--src { width: 140px; }
.add-field--date { width: 150px; }
.add-field--qty, .line-qty { width: 72px; }
.add-field-remark { width: 180px; }
.bill-status-tag {
  min-width: 64px;
  justify-content: center;
  height: 32px;
  line-height: 30px;
}
.add-dialog-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  border: 1px solid #e6eaf0;
  border-radius: 4px;
}
.stock-pack-table-wrap {
  flex: 1;
  min-height: 0;
}
.add-dialog-ft {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  width: 100%;
  min-height: 32px;
}
.pack-cfg-body {
  flex: 1;
  min-height: 0;
  display: flex;
  overflow: hidden;
}
.bill-split-body { gap: 0; align-items: stretch; }
.pack-cfg-tree-pane {
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  overflow: hidden;
  box-sizing: border-box;
}
.pack-cfg-tree-pane--bill {
  width: 620px;
  flex: 0 0 620px;
  max-width: none;
  align-self: stretch;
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
  align-self: stretch;
}
.bill-split-handle {
  flex: 0 0 6px;
  width: 6px;
  align-self: stretch;
  cursor: col-resize;
  position: relative;
  background: transparent;
}
.bill-split-handle::after {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 2px;
  width: 2px;
  background: #d7dee8;
  border-radius: 1px;
}
.bill-split-handle:hover::after,
.bill-split-handle:active::after {
  background: #409eff;
}
.bill-detail-body { flex: 1; min-height: 0; align-items: stretch; }
.add-draft-table :deep(.el-table__header .el-table__cell) {
  height: 40px;
  padding-top: 0;
  padding-bottom: 0;
}
.add-draft-table :deep(.el-table__header-wrapper th) { height: 40px; }
.add-draft-table :deep(.el-table__body .el-table__cell) {
  height: 40px;
  padding-top: 8px;
  padding-bottom: 8px;
}
</style>
