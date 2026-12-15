<template>
  <div class="page wash-page">
    <!-- 清洗登记 -->
    <template v-if="active === 'register'">
      <div ref="washPanelRef" class="wash-panel">
        <div class="search-box">
          <el-form :inline="true" class="search-form" @submit.prevent="searchList">
            <el-form-item label="单号">
              <el-input
                v-model="query.batchNo"
                clearable
                placeholder="单号"
                class="search-ctl search-ctl--bill"
                @keyup.enter="searchList"
              />
            </el-form-item>
            <el-form-item label="清洗机">
              <el-select v-model="query.deviceId" clearable filterable placeholder="全部" class="search-ctl search-ctl--dept">
                <el-option
                  v-for="d in devices"
                  :key="d.id"
                  :label="(d.deviceNo || '') + ' ' + (d.deviceName || '')"
                  :value="d.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchList">搜索</el-button>
              <el-button :icon="Refresh" @click="resetQuery">重置</el-button>
            </el-form-item>
            <div class="search-row-break" />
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
                  <el-option label="草稿" value="draft" />
                  <el-option label="进行中" value="running" />
                  <el-option label="已结束" value="finished" />
                  <el-option label="作废" value="voided" />
                </el-select>
              </el-form-item>
            </div>
          </el-form>
        </div>

        <div class="action-box">
          <el-button type="primary" @click="openCreateDialog">新建清洗批</el-button>
          <el-button :icon="Refresh" @click="reload">刷新</el-button>
        </div>

        <div class="detail-box">
          <div class="detail-table-wrap">
            <el-table
              v-loading="listLoading"
              :data="pagedList"
              border
              height="100%"
              class="detail-table"
              @selection-change="onSelectionChange"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
              <el-table-column type="index" label="序号" width="64" align="center" :index="itemIndex" fixed />
              <el-table-column prop="batchNo" label="单号" min-width="150" show-overflow-tooltip />
              <el-table-column label="清洗机" min-width="140" show-overflow-tooltip>
                <template #default="{ row }">{{ formatDevice(row) }}</template>
              </el-table-column>
              <el-table-column prop="programName" label="程序" min-width="120" show-overflow-tooltip />
              <el-table-column prop="operatorName" label="操作人" min-width="100" show-overflow-tooltip />
              <el-table-column label="制单日期" min-width="160" show-overflow-tooltip>
                <template #default="{ row }">{{ formatCreatedAt(row.createdAt) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="96" align="center">
                <template #default="{ row }">
                  <el-tag :type="statusTagType(row.batchStatus)" size="small" effect="light">
                    {{ formatBatchStatus(row.batchStatus) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="检测" width="90" align="center">
                <template #default="{ row }">{{ formatCheckResult(row.checkResult) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="160" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button type="primary" link size="small" @click="viewBatch(row)">查看</el-button>
                  <el-button
                    v-if="normalizeStatus(row.batchStatus) === 'draft'"
                    type="success"
                    link
                    size="small"
                    @click="act('/wash/' + row.id + '/start')"
                  >开始</el-button>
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

        <!-- 新建清洗批 -->
        <el-dialog
          v-model="createVisible"
          destroy-on-close
          :show-close="false"
          :append-to-body="false"
          :append-to="washPanelRef || 'body'"
          :close-on-click-modal="false"
          modal-class="wash-dialog-modal"
          class="add-item-dialog"
          @opened="loadPendingRecycleItems"
          @closed="resetCreateForm"
        >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">新建清洗批</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="createVisible = false">关闭</button>
            </div>
          </template>
          <div class="add-dialog-main" v-loading="pendingLoading">
            <div class="add-search-box">
              <el-form :inline="true" label-width="84px" class="add-form-grid" @submit.prevent>
                <el-form-item label="清洗机">
                  <el-select v-model="form.deviceId" filterable placeholder="请选择清洗机" class="add-field" @change="onDeviceChange">
                    <el-option
                      v-for="d in devices"
                      :key="d.id"
                      :label="(d.deviceNo || '') + ' ' + (d.deviceName || '')"
                      :value="d.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item label="程序">
                  <el-select v-model="form.programId" filterable placeholder="请选择程序" class="add-field">
                    <el-option
                      v-for="p in programs"
                      :key="p.id"
                      :label="p.programName"
                      :value="p.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item label="备注" class="add-form-remark">
                  <el-input v-model="form.remark" clearable placeholder="备注" class="add-field-remark" />
                </el-form-item>
              </el-form>
            </div>
            <div class="add-action-box">
              <span class="manage-view-hint">待入洗回收明细（请勾选）</span>
              <el-button size="small" :icon="Refresh" @click="loadPendingRecycleItems">刷新明细</el-button>
            </div>
            <div class="add-dialog-table-wrap">
              <el-table
                ref="pendingTableRef"
                :data="pendingItems"
                border
                height="100%"
                class="detail-table add-draft-table"
                @selection-change="onPendingSelectionChange"
              >
                <el-table-column type="selection" width="48" align="center" header-align="center" />
                <el-table-column type="index" label="序号" width="64" align="center" />
                <el-table-column prop="billNo" label="回收单号" min-width="150" show-overflow-tooltip />
                <el-table-column prop="templateCode" label="包编码" min-width="110" show-overflow-tooltip />
                <el-table-column prop="templateName" label="包名称" min-width="140" show-overflow-tooltip />
                <el-table-column prop="qty" label="数量" width="80" align="center" />
                <el-table-column prop="deptName" label="科室" min-width="110" show-overflow-tooltip />
                <el-table-column label="加急" width="70" align="center">
                  <template #default="{ row }">
                    <el-tag v-if="row.urgentFlag" type="danger" size="small" effect="light">是</el-tag>
                    <span v-else>否</span>
                  </template>
                </el-table-column>
                <el-table-column label="感染" width="70" align="center">
                  <template #default="{ row }">
                    <el-tag v-if="row.infectFlag" type="warning" size="small" effect="light">是</el-tag>
                    <span v-else>否</span>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </div>
          <template #footer>
            <div class="add-dialog-ft">
              <el-button :icon="Close" @click="createVisible = false">取消</el-button>
              <el-button type="primary" :icon="Check" :loading="saving" @click="saveBatch">保存</el-button>
            </div>
          </template>
        </el-dialog>

        <!-- 查看批次明细 -->
        <el-dialog
          v-model="viewVisible"
          destroy-on-close
          :show-close="false"
          :append-to-body="false"
          :append-to="washPanelRef || 'body'"
          :close-on-click-modal="false"
          modal-class="wash-dialog-modal"
          class="add-item-dialog"
          @closed="resetView"
        >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">查看清洗批</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="viewVisible = false">关闭</button>
            </div>
          </template>
          <div class="add-dialog-main" v-loading="viewLoading">
            <div class="add-search-box">
              <el-form :inline="true" label-width="84px" class="add-form-grid" @submit.prevent>
                <el-form-item label="单号">
                  <el-input :model-value="viewBatchRow?.batchNo || ''" disabled class="add-field" />
                </el-form-item>
                <el-form-item label="清洗机">
                  <el-input :model-value="formatDevice(viewBatchRow)" disabled class="add-field" />
                </el-form-item>
                <el-form-item label="程序">
                  <el-input :model-value="viewBatchRow?.programName || ''" disabled class="add-field" />
                </el-form-item>
                <el-form-item label="状态">
                  <el-input :model-value="formatBatchStatus(viewBatchRow?.batchStatus)" disabled class="add-field add-field--sm" />
                </el-form-item>
                <el-form-item label="操作人">
                  <el-input :model-value="viewBatchRow?.operatorName || ''" disabled class="add-field" />
                </el-form-item>
                <el-form-item label="制单日期">
                  <el-input :model-value="formatCreatedAt(viewBatchRow?.createdAt)" disabled class="add-field" />
                </el-form-item>
              </el-form>
            </div>
            <div class="add-action-box">
              <span class="manage-view-hint">入洗明细</span>
            </div>
            <div class="add-dialog-table-wrap">
              <el-table :data="viewItems" border height="100%" class="detail-table add-draft-table">
                <el-table-column type="index" label="序号" width="64" align="center" />
                <el-table-column prop="recycleBillNo" label="回收单号" min-width="140" show-overflow-tooltip />
                <el-table-column prop="basketCode" label="网篮编码" min-width="110" show-overflow-tooltip />
                <el-table-column prop="basketName" label="网篮名称" min-width="120" show-overflow-tooltip />
                <el-table-column prop="templateCode" label="包编码" min-width="110" show-overflow-tooltip />
                <el-table-column prop="templateName" label="包名称" min-width="140" show-overflow-tooltip />
                <el-table-column prop="barcode" label="条码" min-width="120" show-overflow-tooltip />
              </el-table>
            </div>
          </div>
          <template #footer>
            <div class="add-dialog-ft">
              <el-button :icon="Close" @click="viewVisible = false">关闭</el-button>
              <el-button
                v-if="normalizeStatus(viewBatchRow?.batchStatus) === 'draft'"
                type="success"
                @click="act('/wash/' + viewBatchRow.id + '/start')"
              >开始清洗</el-button>
            </div>
          </template>
        </el-dialog>
      </div>
    </template>

    <!-- 清洗登记管理 -->
    <template v-else-if="active === 'manage'">
      <div class="wash-panel">
        <div class="search-box">
          <el-form :inline="true" class="search-form" @submit.prevent="searchManage">
            <el-form-item label="单号">
              <el-input
                v-model="manageQuery.batchNo"
                clearable
                placeholder="单号"
                class="search-ctl search-ctl--bill"
                @keyup.enter="searchManage"
              />
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="manageQuery.status" clearable placeholder="全部" class="search-ctl search-ctl--date">
                <el-option label="草稿" value="draft" />
                <el-option label="进行中" value="running" />
                <el-option label="已结束" value="finished" />
                <el-option label="作废" value="voided" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchManage">搜索</el-button>
              <el-button :icon="Refresh" @click="resetManageQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="action-box">
          <el-button :icon="Refresh" @click="reload">刷新</el-button>
        </div>
        <div class="detail-box">
          <div class="detail-table-wrap">
            <el-table v-loading="listLoading" :data="pagedManageList" border height="100%" class="detail-table">
              <el-table-column type="index" label="序号" width="64" align="center" :index="manageItemIndex" fixed />
              <el-table-column prop="batchNo" label="单号" min-width="150" show-overflow-tooltip />
              <el-table-column label="清洗机" min-width="140" show-overflow-tooltip>
                <template #default="{ row }">{{ formatDevice(row) }}</template>
              </el-table-column>
              <el-table-column prop="programName" label="程序" min-width="120" show-overflow-tooltip />
              <el-table-column prop="operatorName" label="操作人" min-width="100" show-overflow-tooltip />
              <el-table-column label="制单日期" min-width="160" show-overflow-tooltip>
                <template #default="{ row }">{{ formatCreatedAt(row.createdAt) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="96" align="center">
                <template #default="{ row }">
                  <el-tag :type="statusTagType(row.batchStatus)" size="small" effect="light">
                    {{ formatBatchStatus(row.batchStatus) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="检测" width="90" align="center">
                <template #default="{ row }">{{ formatCheckResult(row.checkResult) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="360" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button type="primary" link size="small" @click="act('/wash/' + row.id + '/start')">开始</el-button>
                  <el-button type="primary" link size="small" @click="act('/wash/' + row.id + '/finish')">结束</el-button>
                  <el-button type="success" link size="small" @click="act('/wash/' + row.id + '/check', { checkResult: 'pass' })">合格</el-button>
                  <el-button type="danger" link size="small" @click="act('/wash/' + row.id + '/check', { checkResult: 'fail' })">不合格</el-button>
                  <el-button link size="small" @click="act('/wash/' + row.id + '/rewash')">复洗</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="detail-pager">
            <el-pagination
              v-model:current-page="managePage"
              v-model:page-size="managePageSize"
              :total="filteredManageList.length"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
            />
          </div>
        </div>
      </div>
    </template>

    <!-- 清洗机运行结束 -->
    <template v-else-if="active === 'machine-end'">
      <div class="wash-panel">
        <div class="action-box">
          <el-button :icon="Refresh" @click="reload">刷新</el-button>
          <span class="hint">对待结束的清洗批次执行「结束」</span>
        </div>
        <div class="detail-box">
          <div class="detail-table-wrap">
            <el-table v-loading="listLoading" :data="pagedRunningList" border height="100%" class="detail-table">
              <el-table-column type="index" label="序号" width="64" align="center" :index="runningItemIndex" fixed />
              <el-table-column prop="batchNo" label="单号" min-width="150" show-overflow-tooltip />
              <el-table-column label="清洗机" min-width="140" show-overflow-tooltip>
                <template #default="{ row }">{{ formatDevice(row) }}</template>
              </el-table-column>
              <el-table-column prop="programName" label="程序" min-width="120" show-overflow-tooltip />
              <el-table-column label="状态" width="96" align="center">
                <template #default="{ row }">
                  <el-tag :type="statusTagType(row.batchStatus)" size="small" effect="light">
                    {{ formatBatchStatus(row.batchStatus) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="检测" width="90" align="center">
                <template #default="{ row }">{{ formatCheckResult(row.checkResult) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="140" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button type="primary" link size="small" @click="act('/wash/' + row.id + '/finish')">运行结束</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="detail-pager">
            <el-pagination
              v-model:current-page="runningPage"
              v-model:page-size="runningPageSize"
              :total="runningList.length"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
            />
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Check, Close, Refresh, Search } from '@element-plus/icons-vue'
import http from '../api'
import { ElMessage } from 'element-plus'

const route = useRoute()
function isWashRoute() {
  return route.path === '/wash' || route.path.endsWith('/wash')
}
const active = ref(isWashRoute() ? (route.query.tab || 'register') : 'register')
watch(
  () => [route.path, route.query.tab],
  () => {
    if (!isWashRoute()) return
    const next = route.query.tab || 'register'
    if (active.value !== next) active.value = next
  }
)

const washPanelRef = ref(null)
const devices = ref([])
const programs = ref([])
const list = ref([])
const listLoading = ref(false)
const selected = ref([])

function createQuery() {
  return { batchNo: '', deviceId: '', dateFrom: '', dateTo: '', status: '' }
}
const query = ref(createQuery())
const appliedQuery = ref(createQuery())
const page = ref(1)
const pageSize = ref(10)

const manageQuery = ref({ batchNo: '', status: '' })
const manageApplied = ref({ batchNo: '', status: '' })
const managePage = ref(1)
const managePageSize = ref(10)

const runningPage = ref(1)
const runningPageSize = ref(10)

const createVisible = ref(false)
const saving = ref(false)
const pendingLoading = ref(false)
const pendingItems = ref([])
const pendingSelected = ref([])
const pendingTableRef = ref(null)
const form = ref({
  deviceId: '',
  programId: '',
  remark: ''
})

const viewVisible = ref(false)
const viewLoading = ref(false)
const viewBatchRow = ref(null)
const viewItems = ref([])

function normalizeStatus(v) {
  return String(v || '').trim().toLowerCase()
}

function formatBatchStatus(v) {
  const s = normalizeStatus(v)
  if (s === 'draft') return '草稿'
  if (s === 'running') return '进行中'
  if (s === 'finished' || s === 'done') return '已结束'
  if (s === 'voided' || s === 'cancelled') return '作废'
  return v || '-'
}

function statusTagType(v) {
  const s = normalizeStatus(v)
  if (s === 'running') return 'warning'
  if (s === 'finished' || s === 'done') return 'success'
  if (s === 'voided' || s === 'cancelled') return 'info'
  return 'info'
}

function formatCheckResult(v) {
  if (!v) return '-'
  const s = String(v).toLowerCase()
  if (s === 'pass') return '合格'
  if (s === 'fail') return '不合格'
  return v
}

function formatDevice(row) {
  if (!row) return ''
  const no = row.deviceNo || row.deviceCode || ''
  const name = row.deviceName || ''
  return `${no} ${name}`.trim() || '-'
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

function rowDateKey(row) {
  const raw = row?.createdAt || ''
  if (!raw) return ''
  if (/^\d{4}-\d{2}-\d{2}/.test(String(raw))) return String(raw).slice(0, 10)
  return ''
}

function isApprovedBill(status) {
  const s = String(status || '').trim().toLowerCase()
  return s === 'approved' || s === '已审核'
}

const filteredList = computed(() => {
  let rows = list.value || []
  const q = appliedQuery.value || {}
  const batchNo = String(q.batchNo || '').trim().toLowerCase()
  if (batchNo) {
    rows = rows.filter((r) => String(r.batchNo || '').toLowerCase().includes(batchNo))
  }
  if (q.deviceId) {
    rows = rows.filter((r) => r.deviceId === q.deviceId)
  }
  const from = q.dateFrom || ''
  const to = q.dateTo || ''
  if (from || to) {
    rows = rows.filter((r) => {
      const d = rowDateKey(r)
      if (!d) return false
      if (from && d < from) return false
      if (to && d > to) return false
      return true
    })
  }
  if (q.status) {
    rows = rows.filter((r) => normalizeStatus(r.batchStatus) === normalizeStatus(q.status))
  }
  return [...rows].sort((a, b) => {
    const ta = Date.parse(a?.createdAt || '') || 0
    const tb = Date.parse(b?.createdAt || '') || 0
    if (tb !== ta) return tb - ta
    return String(b?.batchNo || '').localeCompare(String(a?.batchNo || ''))
  })
})

const pagedList = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredList.value.slice(start, start + pageSize.value)
})

function itemIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}

const filteredManageList = computed(() => {
  let rows = list.value || []
  const q = manageApplied.value || {}
  const batchNo = String(q.batchNo || '').trim().toLowerCase()
  if (batchNo) {
    rows = rows.filter((r) => String(r.batchNo || '').toLowerCase().includes(batchNo))
  }
  if (q.status) {
    rows = rows.filter((r) => normalizeStatus(r.batchStatus) === normalizeStatus(q.status))
  }
  return [...rows].sort((a, b) => {
    const ta = Date.parse(a?.createdAt || '') || 0
    const tb = Date.parse(b?.createdAt || '') || 0
    return tb - ta
  })
})

const pagedManageList = computed(() => {
  const start = (managePage.value - 1) * managePageSize.value
  return filteredManageList.value.slice(start, start + managePageSize.value)
})

function manageItemIndex(i) {
  return (managePage.value - 1) * managePageSize.value + i + 1
}

const runningList = computed(() =>
  (list.value || []).filter((r) => {
    const s = normalizeStatus(r.batchStatus)
    return s === 'running'
  }).sort((a, b) => {
    const ta = Date.parse(a?.createdAt || '') || 0
    const tb = Date.parse(b?.createdAt || '') || 0
    return tb - ta
  })
)

const pagedRunningList = computed(() => {
  const start = (runningPage.value - 1) * runningPageSize.value
  return runningList.value.slice(start, start + runningPageSize.value)
})

function runningItemIndex(i) {
  return (runningPage.value - 1) * runningPageSize.value + i + 1
}

function onSelectionChange(rows) {
  selected.value = rows || []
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

function searchManage() {
  manageApplied.value = { ...manageQuery.value }
  managePage.value = 1
}

function resetManageQuery() {
  manageQuery.value = { batchNo: '', status: '' }
  manageApplied.value = { batchNo: '', status: '' }
  managePage.value = 1
}

async function reload() {
  listLoading.value = true
  try {
    const res = await http.get('/wash', { params: { page: 1, size: 200 } })
    list.value = res?.data?.records || []
  } catch {
    list.value = []
  } finally {
    listLoading.value = false
  }
}

async function loadPrograms(deviceId) {
  if (!deviceId) {
    programs.value = []
    return
  }
  try {
    programs.value = (await http.get('/md/programs', { params: { size: 50, deviceId } })).data.records || []
  } catch {
    programs.value = []
  }
}

async function onDeviceChange(id) {
  form.value.programId = ''
  await loadPrograms(id)
  if (programs.value.length) {
    form.value.programId = programs.value[0].id
  }
}

function openCreateDialog() {
  form.value = {
    deviceId: devices.value[0]?.id || '',
    programId: '',
    remark: ''
  }
  pendingSelected.value = []
  createVisible.value = true
  if (form.value.deviceId) {
    loadPrograms(form.value.deviceId).then(() => {
      form.value.programId = programs.value[0]?.id || ''
    })
  }
}

function resetCreateForm() {
  pendingItems.value = []
  pendingSelected.value = []
  saving.value = false
}

function onPendingSelectionChange(rows) {
  pendingSelected.value = rows || []
}

async function loadPendingRecycleItems() {
  pendingLoading.value = true
  try {
    const bills = (await http.get('/recycle', { params: { page: 1, size: 200 } })).data.records || []
    const approved = bills.filter((b) => isApprovedBill(b.billStatus))
    const rows = []
    await Promise.all(
      approved.map(async (bill) => {
        try {
          const items = (await http.get(`/recycle/${bill.id}/items`)).data || []
          for (const it of Array.isArray(items) ? items : []) {
            rows.push({
              id: it.id,
              billNo: it.billNo || bill.billNo || '',
              templateCode: it.templateCode || '',
              templateName: it.templateName || '',
              qty: it.qty ?? 1,
              deptName: bill.deptName || '',
              urgentFlag: Number(it.urgentFlag) === 1 ? 1 : 0,
              infectFlag: Number(it.contaminationFlag || it.infectFlag) === 1 ? 1 : 0
            })
          }
        } catch { /* skip bill */ }
      })
    )
    pendingItems.value = rows
  } catch {
    pendingItems.value = []
    ElMessage.error('加载待入洗明细失败')
  } finally {
    pendingLoading.value = false
  }
}

async function saveBatch() {
  if (!form.value.deviceId) {
    ElMessage.warning('请选择清洗机')
    return
  }
  if (!form.value.programId) {
    ElMessage.warning('请选择程序')
    return
  }
  const ids = pendingSelected.value.map((x) => x.id).filter(Boolean)
  if (!ids.length) {
    ElMessage.warning('请勾选待入洗回收明细')
    return
  }
  saving.value = true
  try {
    await http.post('/wash', {
      washMode: 'machine',
      deviceId: form.value.deviceId,
      programId: form.value.programId,
      remark: form.value.remark || '',
      recycleItemIds: ids
    })
    ElMessage.success('清洗批已保存')
    createVisible.value = false
    await reload()
    page.value = 1
  } catch (e) {
    ElMessage.error(e?.message || '建批失败')
  } finally {
    saving.value = false
  }
}

async function viewBatch(row) {
  viewBatchRow.value = row
  viewItems.value = []
  viewVisible.value = true
  viewLoading.value = true
  try {
    const items = (await http.get(`/wash/${row.id}/items`)).data || []
    viewItems.value = Array.isArray(items) ? items : []
  } catch {
    viewItems.value = []
    ElMessage.error('加载批次明细失败')
  } finally {
    viewLoading.value = false
  }
}

function resetView() {
  viewBatchRow.value = null
  viewItems.value = []
  viewLoading.value = false
}

async function act(url, body) {
  try {
    await http.post(url, body || {})
    ElMessage.success('已执行')
    await reload()
    if (viewVisible.value && viewBatchRow.value?.id) {
      const hit = list.value.find((x) => x.id === viewBatchRow.value.id)
      if (hit) viewBatchRow.value = hit
    }
  } catch (e) {
    ElMessage.error(e?.message || '操作失败')
  }
}

onMounted(async () => {
  try {
    const records = (await http.get('/md/devices', { params: { size: 50 } })).data.records || []
    devices.value = records.filter((d) => d.deviceKind === 'washer')
  } catch {
    devices.value = []
  }
  if (devices.value[0]?.id) {
    await loadPrograms(devices.value[0].id)
  }
  await reload()
})

watch(active, (tab) => {
  createVisible.value = false
  viewVisible.value = false
  if (tab === 'manage' || tab === 'machine-end' || tab === 'register') reload()
})
</script>

<style scoped>
.wash-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
}
.wash-panel {
  position: relative;
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-height: 0;
  overflow: hidden;
}
.wash-panel :deep(.wash-dialog-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 20 !important;
}
.wash-panel :deep(.wash-dialog-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: stretch !important;
  justify-content: stretch !important;
  padding: 3px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.wash-panel :deep(.add-item-dialog.el-dialog) {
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
.wash-panel :deep(.add-item-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  flex-shrink: 0;
}
.wash-panel :deep(.add-item-dialog .el-dialog__body) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  padding: 3px !important;
  display: flex;
  flex-direction: column;
}
.wash-panel :deep(.add-item-dialog .el-dialog__footer) {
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
  padding: 3px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
  box-sizing: border-box;
}
.add-action-box {
  display: flex;
  align-items: center;
  gap: 8px;
}
.add-form-grid {
  margin: 0;
  padding: 0;
}
.add-form-grid :deep(.el-form-item) {
  margin: 3px 8px 3px 0;
}
.add-field { width: 200px; }
.add-field--sm { width: 140px; }
.add-field-remark { width: 320px; }
.manage-view-hint {
  font-size: 13px;
  color: #606266;
  padding-left: 4px;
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
  margin: 0;
}
.search-form :deep(.el-form-item) {
  margin: 0 12px 8px 0;
}
.search-row-break {
  flex-basis: 100%;
  width: 100%;
  height: 0;
}
.search-date-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  width: 100%;
}
.search-ctl--bill { width: 180px; }
.search-ctl--dept { width: 200px; }
.search-ctl--date { width: 150px; }
.action-box {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 8px 12px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
  box-sizing: border-box;
}
.hint {
  color: #5a7380;
  font-size: 13px;
}
.detail-box {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  overflow: hidden;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
}
.detail-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}
.detail-pager {
  flex-shrink: 0;
  display: flex;
  justify-content: flex-end;
  padding: 6px 10px;
  border-top: 1px solid #e6eaf0;
}
</style>
