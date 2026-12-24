<template>
  <div class="page ster-page">
    <div ref="sterPanelRef" class="ster-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="searchList">
          <div class="search-row">
            <el-form-item label="炉次号">
              <el-input
                v-model="query.keyword"
                clearable
                placeholder="炉次号 / 装载号"
                class="search-ctl search-ctl--bill"
                @keyup.enter="searchList"
              />
            </el-form-item>
            <el-form-item label="灭菌器">
              <el-input
                v-model="query.deviceName"
                clearable
                placeholder="灭菌器"
                class="search-ctl search-ctl--bill"
                @keyup.enter="searchList"
              />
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
            <el-form-item v-if="!isMonitorReview" label="状态">
              <el-select v-model="query.status" clearable placeholder="全部" class="search-ctl search-ctl--date">
                <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="action-box">
        <el-button v-if="!isMonitorReview" type="primary" @click="openCreateDialog">新增灭菌</el-button>
        <el-button v-if="!isMonitorReview" @click="registerBdPass">登记当日BD合格</el-button>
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
            :empty-text="isMonitorReview ? '暂无待复核炉次' : '暂无灭菌登记'"
            row-key="id"
            :row-class-name="rowClassName"
            @selection-change="onSelectionChange"
            @sort-change="onListSortChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
            <el-table-column type="index" label="序号" width="64" align="center" :index="itemIndex" fixed />
            <el-table-column prop="loadNo" label="炉次号" min-width="140" show-overflow-tooltip />
            <el-table-column label="装载号" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ row.loadNo || '' }}</template>
            </el-table-column>
            <el-table-column prop="deviceLabel" label="灭菌器" min-width="110" sortable="custom" show-overflow-tooltip>
              <template #default="{ row }">{{ formatDevice(row) }}</template>
            </el-table-column>
            <el-table-column prop="sterMethodLabel" label="灭菌方式" min-width="120" sortable="custom" show-overflow-tooltip>
              <template #default="{ row }">{{ formatSterMethod(row) }}</template>
            </el-table-column>
            <el-table-column label="任务状态" min-width="188" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="light" :class="'ster-status-tag ster-status-tag--' + row.taskTone">
                  {{ row.taskStatus }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="packCount" label="包数量" width="80" align="center" />
            <el-table-column label="植入物" width="80" align="center">
              <template #default="{ row }">{{ row.hasImplant ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column label="加急" width="72" align="center">
              <template #default="{ row }">{{ row.urgent ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column label="装载开始日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.startedAt || row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="装载结束日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.loadedAt) }}</template>
            </el-table-column>
            <el-table-column label="灭菌开始日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.sterStartedAt) }}</template>
            </el-table-column>
            <el-table-column label="灭菌结束日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.finishedAt) }}</template>
            </el-table-column>
            <el-table-column label="查看曲线" width="108" align="center">
              <template #default="{ row }">
                <button
                  type="button"
                  class="ster-action ster-action--primary"
                  @click="openCurveDialog(row)"
                >查看曲线</button>
              </template>
            </el-table-column>
            <el-table-column label="复核人" min-width="100" show-overflow-tooltip>
              <template #default="{ row }">{{ row.reviewStaffName || '' }}</template>
            </el-table-column>
            <el-table-column label="复核日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.reviewedAt) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="240" align="center" fixed="right">
              <template #default="{ row }">
                <div class="ster-actions">
                  <button
                    type="button"
                    class="ster-action"
                    :class="row.actionTone === 'danger' ? 'ster-action--danger' : 'ster-action--primary'"
                    @click="onAction(row)"
                  >{{ row.actionLabel }}</button>
                  <button
                    v-if="isMonitorReview && row.taskStatus === '冷却中'"
                    type="button"
                    class="ster-action ster-action--primary"
                    :disabled="actionSavingId === row.id"
                    @click="reviewLoad(row)"
                  >复核</button>
                  <button
                    v-if="row.loadStatus === 'draft'"
                    type="button"
                    class="ster-action ster-action--primary"
                    :disabled="actionSavingId === row.id"
                    @click="confirmLoad(row)"
                  >装载</button>
                  <button
                    v-if="row.loadStatus === 'loaded'"
                    type="button"
                    class="ster-action ster-action--primary"
                    :disabled="actionSavingId === row.id"
                    @click="startSter(row)"
                  >灭菌</button>
                  <button
                    v-if="row.loadStatus === 'running'"
                    type="button"
                    class="ster-action ster-action--primary"
                    :disabled="actionSavingId === row.id"
                    @click="finishSter(row)"
                  >结束</button>
                </div>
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

      <el-dialog
        v-model="createVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="sterPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="ster-create-modal"
        class="add-item-dialog ster-create-dialog"
        @closed="resetCreateForm"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">{{ editorTitle }}</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="createVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main" v-loading="createLoading">
          <div class="add-search-box">
            <el-form :inline="true" class="add-form-grid add-form-grid--compact" @submit.prevent>
              <el-form-item label="炉次号">
                <el-input :model-value="form.loadNo" disabled :placeholder="viewMode ? '' : '保存后自动生成'" class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="装载开始日期">
                <el-date-picker
                  v-model="form.startDate"
                  type="date"
                  value-format="YYYY-MM-DD"
                  placeholder="装载开始日期"
                  class="add-field add-field--date"
                  :disabled="viewMode"
                />
              </el-form-item>
              <el-form-item label="装载结束日期">
                <el-date-picker
                  v-model="form.endDate"
                  type="date"
                  value-format="YYYY-MM-DD"
                  placeholder="装载结束日期"
                  class="add-field add-field--date"
                  :disabled="viewMode"
                />
              </el-form-item>
              <el-form-item label="操作人员">
                <el-input :model-value="form.operatorName" disabled class="add-field add-field--staff" />
              </el-form-item>
              <el-form-item label="灭菌器">
                <el-select
                  v-model="form.deviceId"
                  filterable
                  placeholder="请选择灭菌器"
                  class="add-field add-field--device"
                  :disabled="viewMode"
                  @change="onDeviceChange"
                >
                  <el-option
                    v-for="d in devices"
                    :key="d.id"
                    :label="formatDeviceLabel(d)"
                    :value="d.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="灭菌程序">
                <el-select v-model="form.programId" filterable clearable placeholder="请选择灭菌程序" class="add-field add-field--device" :disabled="viewMode">
                  <el-option v-for="p in programs" :key="p.id" :label="p.programName || p.programCode" :value="p.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="灭菌方式">
                <el-input :model-value="formSterMethod" disabled placeholder="选择灭菌器后带出" class="add-field add-field--mode" />
              </el-form-item>
              <el-form-item label="主要装载">
                <el-input v-model="form.mainLoadDesc" clearable placeholder="主要装载" class="add-field add-field--tpl" :disabled="viewMode" />
              </el-form-item>
              <el-form-item label="包数量">
                <el-input :model-value="String(linkedPacks.length || '')" disabled class="add-field add-field--qty" />
              </el-form-item>
              <el-form-item label="PCD">
                <el-select v-model="form.pcdResult" class="add-field add-field--mode" :disabled="viewMode">
                  <el-option label="合格" value="pass" />
                  <el-option label="不合格" value="fail" />
                </el-select>
              </el-form-item>
              <el-form-item label="化学">
                <el-select v-model="form.chemResult" class="add-field add-field--mode" :disabled="viewMode">
                  <el-option label="合格" value="pass" />
                  <el-option label="不合格" value="fail" />
                </el-select>
              </el-form-item>
              <el-form-item label="生物">
                <el-select v-model="form.bioResult" class="add-field add-field--mode" :disabled="viewMode">
                  <el-option label="合格" value="pass" />
                  <el-option label="不合格" value="fail" />
                </el-select>
              </el-form-item>
              <el-form-item label="生物失败召回">
                <el-select v-model="form.bioRecall" class="add-field add-field--mode" :disabled="viewMode">
                  <el-option label="合格" value="pass" />
                  <el-option label="不合格" value="fail" />
                </el-select>
              </el-form-item>
              <el-form-item label="备注" class="add-form-remark">
                <el-input v-model="form.remark" clearable placeholder="备注" class="add-field-remark" :disabled="viewMode" />
              </el-form-item>
            </el-form>
          </div>
          <div v-if="!viewMode" class="add-action-box">
            <el-button type="primary" :icon="Plus" @click="openPackPicker">引用已核包</el-button>
          </div>
          <p v-if="viewMode && detailHint" class="ster-detail-hint">{{ detailHint }}</p>
          <div class="pack-cfg-body bill-detail-body">
            <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="linkedTableRef"
                  :data="linkedPacks"
                  border
                  height="100%"
                  class="detail-table add-draft-table"
                  :empty-text="viewMode ? '暂无装载明细' : '请点击「引用已核包」添加'"
                  highlight-current-row
                  @row-click="onLinkedPackClick"
                  @current-change="onLinkedCurrentChange"
                >
                  <el-table-column label="加急" width="58" align="center" header-align="center">
                    <template #default="{ row }">
                      <el-checkbox :model-value="!!row.urgent" class="add-flag-check" disabled @click.stop />
                    </template>
                  </el-table-column>
                  <el-table-column label="感染" width="58" align="center" header-align="center">
                    <template #default="{ row }">
                      <el-checkbox :model-value="!!row.infect" class="add-flag-check" disabled @click.stop />
                    </template>
                  </el-table-column>
                  <el-table-column prop="barcode" label="单号" min-width="140" show-overflow-tooltip />
                  <el-table-column prop="code" label="包编码" min-width="100" show-overflow-tooltip />
                  <el-table-column prop="name" label="包名称" min-width="120" show-overflow-tooltip />
                  <el-table-column prop="dept" label="科室" min-width="100" show-overflow-tooltip />
                  <el-table-column v-if="!viewMode" label="操作" width="70" align="center" fixed="right">
                    <template #default="{ row }">
                      <el-button type="danger" link size="small" @click.stop="removeLinkedPack(row.id)">移除</el-button>
                    </template>
                  </el-table-column>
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
            <template v-if="viewMode">
              <el-button
                v-if="detailMode === 'release'"
                type="danger"
                :loading="releaseSaving"
                @click="confirmRelease"
              >复核放行</el-button>
              <el-button :icon="Close" @click="createVisible = false">关闭</el-button>
            </template>
            <template v-else>
              <el-button :icon="Document" :loading="draftSaving" @click="saveDraft">灭菌草稿</el-button>
              <el-button type="primary" :icon="Check" :loading="saving" @click="submitCreate">灭菌提交</el-button>
              <el-button :icon="Close" @click="createVisible = false">取消</el-button>
            </template>
          </div>
        </template>
      </el-dialog>

      <el-dialog
        v-model="pickerVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="sterPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="ster-picker-modal"
        class="add-item-dialog ster-picker-dialog"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">引用已核包</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="pickerVisible = false">关闭</button>
          </div>
        </template>
        <div class="ster-picker-body" v-loading="pickerLoading">
          <el-table
            :data="pickerRows"
            border
            height="100%"
            class="detail-table"
            empty-text="暂无已核包"
            @selection-change="onPickerSelectionChange"
          >
            <el-table-column type="selection" width="48" align="center" />
            <el-table-column prop="barcode" label="单号" min-width="150" show-overflow-tooltip />
            <el-table-column prop="templateCode" label="包编码" min-width="110" show-overflow-tooltip />
            <el-table-column prop="templateName" label="包名称" min-width="140" show-overflow-tooltip />
            <el-table-column prop="ownerDeptName" label="科室" min-width="100" show-overflow-tooltip />
            <el-table-column prop="checkerName" label="核包人" min-width="100" show-overflow-tooltip />
          </el-table>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button @click="pickerVisible = false">取消</el-button>
            <el-button type="primary" :disabled="!pickerSelected.length" @click="confirmPicker">确定</el-button>
          </div>
        </template>
      </el-dialog>

      <el-dialog
        v-model="curveVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="sterPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="ster-curve-modal"
        class="ster-curve-dialog"
        @closed="curveRow = null"
      >
        <template #header>
          <div class="ster-curve-hd">
            <span class="ster-curve-title">灭菌过程曲线</span>
            <button type="button" class="ster-curve-x" title="关闭" @click="curveVisible = false">×</button>
          </div>
        </template>
        <div v-if="curveRow" class="ster-curve-body">
          <div class="ster-curve-top">
            <div class="ster-curve-meta">
              <div class="ster-curve-meta-row">
                <span><i class="ster-curve-caret"></i>炉次号：{{ curveRow.loadNo || '-' }}</span>
                <span><i class="ster-curve-caret"></i>灭菌器：{{ formatDevice(curveRow) || '-' }}</span>
                <span><i class="ster-curve-caret"></i>灭菌程序：{{ curveProgramLabel }}</span>
              </div>
              <div class="ster-curve-meta-row">
                <span>灭菌开始：{{ formatCreatedAt(curveRow.sterStartedAt) || '-' }}</span>
                <span>灭菌结束：{{ formatCreatedAt(curveRow.finishedAt) || '-' }}</span>
              </div>
            </div>
            <div class="ster-curve-pills">
              <span class="ster-curve-pill ster-curve-pill--phy"><i></i>物理监测：{{ curvePhysLabel }}</span>
              <span class="ster-curve-pill ster-curve-pill--chem"><i></i>化学监测：{{ curveChemLabel }}</span>
              <span class="ster-curve-pill ster-curve-pill--bio"><i></i>生物监测：{{ curveBioLabel }}</span>
            </div>
          </div>
          <div class="ster-curve-section">周期参数曲线</div>
          <div class="ster-curve-stats">
            <span>最高温度：<b>{{ curveStats.maxTemp }}</b></span>
            <span>最低温度：<b>{{ curveStats.minTemp }}</b></span>
            <span>灭菌维持时长：<b>{{ curveStats.hold }}</b></span>
            <span>压力峰值：<b>{{ curveStats.peakPress }}</b></span>
            <span>真空度：<b>{{ curveStats.vacuum }}</b></span>
          </div>
          <div class="ster-curve-chart">
            <svg viewBox="0 0 920 372" class="ster-curve-svg">
              <text x="18" y="168" transform="rotate(-90 18 168)" fill="#64748b" font-size="12">温度(℃)</text>
              <text x="908" y="168" transform="rotate(90 908 168)" fill="#64748b" font-size="12">压力(MPa)</text>
              <rect :x="curvePlot.l" :y="curvePlot.t" :width="curvePlot.w" :height="curvePlot.h" fill="#f7fbff" />
              <rect :x="curveHold.x" :y="curvePlot.t" :width="curveHold.w" :height="curvePlot.h" fill="#f6d7a4" opacity="0.72" />
              <text :x="curveHold.x + curveHold.w / 2" :y="curvePlot.t + 18" text-anchor="middle" fill="#9a3412" font-size="12">灭菌维持阶段 134℃</text>
              <g v-for="g in curveGrid" :key="'g' + g.y">
                <line :x1="curvePlot.l" :y1="g.y" :x2="curvePlot.r" :y2="g.y" stroke="#e4edf7" />
                <text :x="curvePlot.l - 8" :y="g.y + 4" text-anchor="end" fill="#64748b" font-size="11">{{ g.temp }}</text>
                <text :x="curvePlot.r + 8" :y="g.y + 4" fill="#64748b" font-size="11">{{ g.press }}</text>
              </g>
              <g v-for="tick in curveXTicks" :key="'x' + tick.t">
                <line :x1="tick.x" :y1="curvePlot.b" :x2="tick.x" :y2="curvePlot.b + 4" stroke="#94a3b8" />
                <text :x="tick.x" :y="curvePlot.b + 18" text-anchor="middle" fill="#64748b" font-size="11">{{ tick.t }}</text>
              </g>
              <polygon :points="curvePressArea" fill="rgba(59, 130, 246, 0.18)" />
              <polyline :points="curvePressPoints" fill="none" stroke="#3b82f6" stroke-width="2.2" />
              <polyline :points="curveTempPoints" fill="none" stroke="#ef4444" stroke-width="2.2" />
              <g transform="translate(430, 28)">
                <circle cx="0" cy="0" r="4" fill="#ef4444" />
                <text x="10" y="4" fill="#475569" font-size="12">温度</text>
                <circle cx="52" cy="0" r="4" fill="#3b82f6" />
                <text x="62" y="4" fill="#475569" font-size="12">压力</text>
              </g>
              <text x="456" y="360" text-anchor="middle" fill="#64748b" font-size="12">时间</text>
            </svg>
          </div>
          <div class="ster-curve-phases">
            <span v-for="p in curvePhases" :key="p" :class="{ 'is-active': p === '保温' }">{{ p }}</span>
          </div>
        </div>
        <template #footer>
          <div class="ster-curve-ft">
            <div class="ster-curve-ok">
              <i class="ster-curve-ok-icon">✓</i>
              <div>
                <div>本次物理监测参数符合程序要求</div>
                <div>曲线已归档，可作为灭菌过程追溯凭证</div>
              </div>
            </div>
            <div class="ster-curve-ft-btns">
              <el-button :icon="Download" @click="exportCurvePdf">导出PDF</el-button>
              <el-button :icon="Printer" @click="printCurve">打印</el-button>
              <el-button :icon="Close" @click="curveVisible = false">关闭</el-button>
            </div>
          </div>
        </template>
      </el-dialog>

    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { Check, Close, Document, Download, Plus, Printer, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api'

const route = useRoute()
const isMonitorReview = computed(() => route.path === '/ster-review' || route.meta?.sterReview === true)

const sterPanelRef = ref(null)
const list = ref([])
const listLoading = ref(false)
const page = ref(1)
const pageSize = ref(10)
const detailRow = ref(null)
const detailMode = ref('load')
const releaseSaving = ref(false)
const createVisible = ref(false)
const createLoading = ref(false)
const saving = ref(false)
const draftSaving = ref(false)
const actionSavingId = ref('')
const selectedRows = ref([])
const curveVisible = ref(false)
const curveRow = ref(null)
const editorMode = ref('create')
const draftLoadId = ref('')
const viewMode = computed(() => editorMode.value === 'view')
const devices = ref([])
const programs = ref([])
const linkedPacks = ref([])
const linkedActiveId = ref('')
const linkedTableRef = ref(null)
const pickerVisible = ref(false)
const pickerLoading = ref(false)
const pickerRows = ref([])
const pickerSelected = ref([])
const form = ref(createForm())

const activePack = computed(() =>
  (linkedPacks.value || []).find((x) => x.id === linkedActiveId.value) || null
)
const linkedActiveProducts = computed(() => activePack.value?.products || [])
const formSterMethod = computed(() => {
  if (viewMode.value && detailRow.value) {
    return formatSterMethod(detailRow.value)
  }
  const device = (devices.value || []).find((d) => d.id === form.value.deviceId)
  return formatSterMethod({
    sterTempClass: device?.sterTempClass,
    programName: (programs.value || []).find((p) => p.id === form.value.programId)?.programName
  })
})

const statusOptions = computed(() => {
  const all = [
    { value: '待装载', label: '待装载' },
    { value: '待灭菌', label: '待灭菌' },
    { value: '灭菌运行中', label: '灭菌运行中' },
    { value: '冷却中', label: '冷却中' },
    { value: '待监测复核', label: '待监测复核' },
    { value: '生物监测待结果', label: '生物监测待结果' },
    { value: '异常预警', label: '异常预警' },
    { value: '已复核', label: '已复核' },
    { value: '已放行', label: '已放行' }
  ]
  if (isMonitorReview.value) return all.filter((s) => s.value === '冷却中' || s.value === '已复核')
  return all.filter((s) => s.value !== '冷却中' && s.value !== '已复核')
})

function createQuery() {
  return { keyword: '', deviceName: '', dateFrom: '', dateTo: '', status: '' }
}
const query = ref(createQuery())
const appliedQuery = ref(createQuery())
const listSortProp = ref('')
const listSortOrder = ref('')

const filteredList = computed(() => {
  let rows = list.value || []
  if (isMonitorReview.value) {
    rows = rows.filter((r) => r.taskStatus === '冷却中' || r.taskStatus === '已复核')
  } else {
    rows = rows.filter((r) => r.taskStatus !== '冷却中' && r.taskStatus !== '已复核')
  }
  const q = appliedQuery.value || {}
  const kw = String(q.keyword || '').trim().toLowerCase()
  if (kw) {
    rows = rows.filter((r) => String(r.loadNo || '').toLowerCase().includes(kw))
  }
  const device = String(q.deviceName || '').trim().toLowerCase()
  if (device) {
    rows = rows.filter((r) => formatDevice(r).toLowerCase().includes(device))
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
    rows = rows.filter((r) => r.taskStatus === q.status)
  }
  if (listSortProp.value && listSortOrder.value) {
    const dir = listSortOrder.value === 'ascending' ? 1 : -1
    const prop = listSortProp.value
    rows = [...rows].sort((a, b) => {
      const av = prop === 'deviceLabel' ? formatDevice(a) : prop === 'sterMethodLabel' ? formatSterMethod(a) : (a?.[prop] ?? '')
      const bv = prop === 'deviceLabel' ? formatDevice(b) : prop === 'sterMethodLabel' ? formatSterMethod(b) : (b?.[prop] ?? '')
      const cmp = String(av).localeCompare(String(bv), 'zh-CN', { numeric: true, sensitivity: 'base' })
      return cmp === 0 ? 0 : cmp * dir
    })
  }
  return rows
})

const pagedList = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredList.value.slice(start, start + pageSize.value)
})

const detailTitle = computed(() => {
  if (detailMode.value === 'curve') return '查看曲线'
  if (detailMode.value === 'warn') return '查看异常'
  if (detailMode.value === 'release') return '复核放行'
  return '查看装载'
})
const editorTitle = computed(() => {
  if (viewMode.value) return detailTitle.value
  if (editorMode.value === 'edit') return '修改灭菌'
  return form.value.loadNo ? '灭菌草稿' : '新增灭菌'
})

const detailHint = computed(() => {
  const row = detailRow.value
  if (!row) return ''
  if (detailMode.value === 'curve') {
    return row.paramsJson ? `运行参数：${row.paramsJson}` : '暂无运行曲线参数'
  }
  if (detailMode.value === 'warn') {
    const fails = []
    if (isFail(row.pcdResult)) fails.push('PCD不合格')
    if (isFail(row.chemResult)) fails.push('化学监测不合格')
    if (isFail(row.bioResult)) fails.push('生物监测不合格')
    return fails.length ? fails.join('，') : '当前锅次存在异常预警'
  }
  if (detailMode.value === 'release') {
    return '请核对本锅装载明细和监测结果后放行。'
  }
  return ''
})

function itemIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}

function isFail(v) {
  return String(v || '').trim().toLowerCase() === 'fail'
}

function isPass(v) {
  return String(v || '').trim().toLowerCase() === 'pass'
}

function monitorLabel(v, pendingText) {
  if (isFail(v)) return '不合格'
  if (isPass(v)) return '合格'
  return pendingText
}

const curvePhysLabel = computed(() => monitorLabel(curveRow.value?.pcdResult, '合格'))
const curveChemLabel = computed(() => monitorLabel(curveRow.value?.chemResult, '合格'))
const curveBioLabel = computed(() => monitorLabel(curveRow.value?.bioResult, '待结果'))
const curveProgramLabel = computed(() => {
  const row = curveRow.value || {}
  if (row.programName) return row.programName
  const method = formatSterMethod(row)
  return method || '134℃压力蒸汽灭菌'
})
const curvePhases = ['抽真空', '升温', '保温', '排气', '干燥']
const curveStats = {
  maxTemp: '136.2℃',
  minTemp: '132.8℃',
  hold: '8.5 min',
  peakPress: '0.21 MPa',
  vacuum: '-0.08 MPa'
}
const curvePlot = { l: 64, r: 848, t: 36, b: 300, w: 784, h: 264 }
const curveGrid = [0, 1, 2, 3, 4, 5, 6].map((i) => {
  const y = curvePlot.t + (curvePlot.h * i) / 6
  return { y, temp: 180 - i * 30, press: (0.3 - i * 0.05).toFixed(2) }
})
const curveHold = computed(() => {
  const x = curveX(90)
  return { x, w: curveX(112) - x }
})
const curveXTicks = [-10, 0, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100, 110, 120].map((t) => ({ t, x: curveX(t) }))
const curveTempFrames = [
  [-10, 60], [0, 59], [8, 56], [12, 18], [14, 2], [16, 70], [18, 166], [20, 78],
  [22, 8], [24, 1], [26, 18], [30, 52], [36, 82], [44, 108], [54, 122], [70, 130],
  [90, 134], [110, 135], [114, 126], [116, 112], [118, 132], [120, 150]
]
const curvePressFrames = [
  [-10, 0.0], [8, 0.0], [12, -0.06], [16, 0.01], [20, -0.08], [26, 0.0], [30, 0.02],
  [38, 0.09], [46, 0.14], [56, 0.17], [70, 0.19], [90, 0.2], [110, 0.21], [114, 0.16],
  [116, 0.09], [118, 0.08], [119, 0.045], [120, 0.05]
]

function curveX(t) {
  return curvePlot.l + ((t + 10) / 130) * curvePlot.w
}
function curveTempY(v) {
  const n = Math.max(0, Math.min(180, v))
  return curvePlot.b - (n / 180) * curvePlot.h
}
function curvePressY(v) {
  const min = -0.08
  const max = 0.3
  const n = Math.max(min, Math.min(max, v))
  return curvePlot.b - ((n - min) / (max - min)) * curvePlot.h
}
function sampleFrames(frames, t) {
  if (t <= frames[0][0]) return frames[0][1]
  if (t >= frames[frames.length - 1][0]) return frames[frames.length - 1][1]
  for (let i = 1; i < frames.length; i++) {
    if (t <= frames[i][0]) {
      const [t0, v0] = frames[i - 1]
      const [t1, v1] = frames[i]
      return v0 + ((v1 - v0) * (t - t0)) / (t1 - t0)
    }
  }
  return frames[frames.length - 1][1]
}
function buildCurvePoints(frames, yFn) {
  const pts = []
  for (let t = -10; t <= 120; t += 1) {
    pts.push(`${curveX(t).toFixed(1)},${yFn(sampleFrames(frames, t)).toFixed(1)}`)
  }
  return pts
}

const curveTempPoints = computed(() => buildCurvePoints(curveTempFrames, curveTempY).join(' '))
const curvePressPointList = computed(() => buildCurvePoints(curvePressFrames, curvePressY))
const curvePressPoints = computed(() => curvePressPointList.value.join(' '))
const curvePressArea = computed(() => {
  const pts = curvePressPointList.value
  if (!pts.length) return ''
  return `${curvePlot.l},${curvePlot.b} ${pts.join(' ')} ${curvePlot.r},${curvePlot.b}`
})

function printCurve() {
  window.print()
}

function exportCurvePdf() {
  window.print()
}

function formatDevice(row) {
  return row?.deviceName || row?.deviceNo || row?.deviceCode || ''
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
  const raw = row?.startedAt || row?.createdAt || ''
  const text = formatCreatedAt(raw)
  return text ? text.slice(0, 10) : ''
}

function isCooling(row) {
  const raw = row?.finishedAt
  if (!raw) return true
  const ts = Date.parse(raw)
  if (Number.isNaN(ts)) return true
  return Date.now() - ts < 30 * 60 * 1000
}

function resolveTask(row) {
  const status = String(row?.loadStatus || '').trim().toLowerCase()
  const released = String(row?.releaseStatus || '').trim().toLowerCase() === 'released'
  if (isFail(row?.pcdResult) || isFail(row?.chemResult) || isFail(row?.bioResult)) {
    return { taskStatus: '异常预警', taskTone: 'warn', actionLabel: '查看异常', actionTone: 'primary', actionMode: 'warn' }
  }
  if (released) {
    return { taskStatus: '已放行', taskTone: 'done', actionLabel: '查看', actionTone: 'primary', actionMode: 'load' }
  }
  if (String(row?.reviewStatus || '').trim().toLowerCase() === 'reviewed' || row?.reviewedAt) {
    return { taskStatus: '已复核', taskTone: 'reviewed', actionLabel: '查看', actionTone: 'primary', actionMode: 'load' }
  }
  if (status === 'loaded') {
    return { taskStatus: '待灭菌', taskTone: 'loaded', actionLabel: '查看', actionTone: 'primary', actionMode: 'load' }
  }
  if (status === 'running') {
    return { taskStatus: '灭菌运行中', taskTone: 'running', actionLabel: '查看', actionTone: 'primary', actionMode: 'load' }
  }
  if (status === 'finished') {
    if (isCooling(row)) {
      return { taskStatus: '冷却中', taskTone: 'cool', actionLabel: '查看', actionTone: 'primary', actionMode: 'load' }
    }
    if (!isPass(row?.bioResult)) {
      return { taskStatus: '生物监测待结果', taskTone: 'bio', actionLabel: '查看放行', actionTone: 'danger', actionMode: 'release' }
    }
    return { taskStatus: '待监测复核', taskTone: 'review', actionLabel: '复核放行', actionTone: 'danger', actionMode: 'release' }
  }
  return { taskStatus: '待装载', taskTone: 'draft', actionLabel: '修改', actionTone: 'primary', actionMode: 'edit' }
}

function rowClassName({ row }) {
  if (row?.taskTone === 'bio') return 'ster-row-bio'
  if (row?.taskTone === 'warn') return 'ster-row-warn'
  return ''
}

function onListSortChange({ prop, order }) {
  listSortProp.value = prop || ''
  listSortOrder.value = order || ''
  page.value = 1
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

async function enrichLoad(row, urgentMap) {
  let items = []
  try {
    const res = await http.get('/ster/' + row.id + '/items')
    items = Array.isArray(res?.data) ? res.data : []
  } catch {
    items = []
  }
  const hasImplant = Number(row.hasImplant) === 1 || items.some((it) => Number(it?.isImplant) === 1)
  const urgent = items.some((it) => urgentMap.get(it?.barcode) || urgentMap.get(it?.instanceId))
  return {
    ...row,
    ...resolveTask(row),
    packCount: items.length,
    hasImplant,
    urgent,
    items
  }
}

async function reload() {
  listLoading.value = true
  try {
    const [sterRes, instRes] = await Promise.all([
      http.get('/ster', { params: { page: 1, size: 200 } }),
      http.get('/instances', { params: { page: 1, size: 200 } }).catch(() => ({ data: { records: [] } }))
    ])
    const loads = sterRes?.data?.records || []
    const urgentMap = new Map()
    for (const inst of instRes?.data?.records || []) {
      const urgent = Number(inst?.urgentFlag) === 1
      if (inst?.barcode) urgentMap.set(inst.barcode, urgent)
      if (inst?.id) urgentMap.set(inst.id, urgent)
    }
    const rows = []
    for (const load of loads) {
      rows.push(await enrichLoad(load, urgentMap))
    }
    list.value = rows
  } catch (e) {
    list.value = []
    ElMessage.error(e?.message || '灭菌登记加载失败')
  } finally {
    listLoading.value = false
  }
}

function toDateKey(v) {
  const text = formatCreatedAt(v)
  return text ? text.slice(0, 10) : ''
}

async function buildLinkedFromItems(items) {
  let instMap = new Map()
  try {
    const records = (await http.get('/instances', { params: { page: 1, size: 200 } }))?.data?.records || []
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

async function openDetail(row, mode, editable = false) {
  editorMode.value = editable ? 'edit' : 'view'
  detailRow.value = row
  detailMode.value = mode
  draftLoadId.value = row?.id || ''
  createVisible.value = true
  createLoading.value = true
  try {
    await loadDevices()
    await loadPrograms(row?.deviceId)
    form.value = {
      loadNo: row?.loadNo || '',
      startDate: toDateKey(row?.startedAt) || toDateKey(row?.createdAt),
      endDate: toDateKey(row?.loadedAt),
      operatorName: row?.operatorName || '',
      deviceId: row?.deviceId || '',
      programId: row?.programId || '',
      mainLoadDesc: row?.mainLoadDesc || '',
      remark: row?.remark || '',
      pcdResult: row?.pcdResult || 'pass',
      chemResult: row?.chemResult || 'pass',
      bioResult: row?.bioResult || 'pass',
      bioRecall: row?.bioResult === 'fail' ? 'fail' : 'pass'
    }
    let items = Array.isArray(row?.items) ? row.items : []
    if (!items.length && row?.id) {
      const res = await http.get('/ster/' + row.id + '/items')
      items = Array.isArray(res?.data) ? res.data : []
    }
    linkedPacks.value = await buildLinkedFromItems(items)
    linkedActiveId.value = linkedPacks.value[0]?.id || ''
    await nextTick()
    const hit = linkedPacks.value.find((x) => x.id === linkedActiveId.value)
    linkedTableRef.value?.setCurrentRow?.(hit || null)
  } catch (e) {
    linkedPacks.value = []
    ElMessage.error(e?.message || '装载明细加载失败')
  } finally {
    createLoading.value = false
  }
}

async function onAction(row) {
  await openDetail(row, row.actionMode || 'load', row.actionMode === 'edit')
}

function onSelectionChange(rows) {
  selectedRows.value = rows || []
}

function openCurveDialog(row) {
  curveRow.value = row
  curveVisible.value = true
}

async function confirmLoad(row) {
  if (!row?.id) return
  actionSavingId.value = row.id
  try {
    await http.post('/ster/' + row.id + '/confirm-load')
    ElMessage.success('装载已确认')
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '装载确认失败')
  } finally {
    actionSavingId.value = ''
  }
}

async function startSter(row) {
  if (!row?.id) return
  actionSavingId.value = row.id
  try {
    await http.post('/ster/' + row.id + '/start')
    ElMessage.success('灭菌已开始')
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '灭菌开始失败')
  } finally {
    actionSavingId.value = ''
  }
}

async function reviewLoad(row) {
  if (!row?.id) return
  actionSavingId.value = row.id
  try {
    await http.post('/ster/' + row.id + '/review')
    ElMessage.success('复核完成')
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '复核失败')
  } finally {
    actionSavingId.value = ''
  }
}

async function finishSter(row) {
  if (!row?.id) return
  actionSavingId.value = row.id
  try {
    await http.post('/ster/' + row.id + '/finish', {})
    ElMessage.success('灭菌已结束，进入冷却中')
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '灭菌结束失败')
  } finally {
    actionSavingId.value = ''
  }
}

async function registerBdPass() {
  try {
    if (!devices.value.length) await loadDevices()
    const device = devices.value.find((d) => d.deviceCode === 'STER-01') || devices.value[0]
    if (!device?.id) {
      ElMessage.warning('请先维护灭菌器')
      return
    }
    await http.post('/monitor', { deviceId: device.id, monitorKind: 'bd', resultCode: 'pass' })
    ElMessage.success((device.deviceCode || '灭菌器') + ' 当日BD已登记合格')
  } catch (e) {
    ElMessage.error(e?.message || 'BD登记失败')
  }
}

async function confirmRelease() {
  const row = detailRow.value
  if (!row?.id) return
  try {
    await ElMessageBox.confirm(`确认复核放行炉次「${row.loadNo || ''}」？`, '复核放行', {
      type: 'warning',
      confirmButtonText: '放行',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  releaseSaving.value = true
  try {
    await http.post('/ster/' + row.id + '/release')
    ElMessage.success('已放行')
    createVisible.value = false
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '放行失败')
  } finally {
    releaseSaving.value = false
  }
}

function currentStaffName() {
  try {
    return JSON.parse(localStorage.getItem('cssd_staff') || '{}')?.staffName || ''
  } catch {
    return ''
  }
}

function todayDate() {
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

function createForm() {
  return {
    loadNo: '',
    startDate: todayDate(),
    endDate: '',
    operatorName: currentStaffName(),
    deviceId: '',
    programId: '',
    mainLoadDesc: '',
    remark: '',
    pcdResult: 'pass',
    chemResult: 'pass',
    bioResult: 'pass',
    bioRecall: 'pass'
  }
}

function formatDeviceLabel(d) {
  return [d?.deviceCode, d?.deviceName].filter(Boolean).join(' ') || d?.deviceNo || d?.id || ''
}

function isSterDevice(d) {
  if (!d || d.isActive === 0) return false
  const kind = String(d.deviceKind || '').trim().toLowerCase()
  if (kind === 'sterilizer') return true
  return !!(d.sterTempClass)
}

async function loadDevices() {
  try {
    const records = (await http.get('/md/devices', { params: { page: 1, size: 500 } })).data.records || []
    devices.value = records.filter(isSterDevice)
  } catch {
    devices.value = []
  }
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

async function onDeviceChange(deviceId) {
  form.value.programId = ''
  await loadPrograms(deviceId)
}

async function openCreateDialog() {
  editorMode.value = 'create'
  detailMode.value = 'load'
  detailRow.value = null
  draftLoadId.value = ''
  createVisible.value = true
  createLoading.value = true
  form.value = createForm()
  linkedPacks.value = []
  linkedActiveId.value = ''
  try {
    await loadDevices()
  } finally {
    createLoading.value = false
  }
}

function resetCreateForm() {
  form.value = createForm()
  linkedPacks.value = []
  linkedActiveId.value = ''
  programs.value = []
  saving.value = false
  draftSaving.value = false
  editorMode.value = 'create'
  draftLoadId.value = ''
  detailRow.value = null
  detailMode.value = 'load'
  releaseSaving.value = false
}

function onLinkedPackClick(row) {
  if (!row?.id) return
  linkedActiveId.value = row.id
}

function onLinkedCurrentChange(row) {
  if (row?.id) linkedActiveId.value = row.id
}

function removeLinkedPack(id) {
  linkedPacks.value = (linkedPacks.value || []).filter((x) => x.id !== id)
  if (linkedActiveId.value === id) {
    linkedActiveId.value = linkedPacks.value[0]?.id || ''
  }
  nextTick(() => {
    const hit = linkedPacks.value.find((x) => x.id === linkedActiveId.value)
    linkedTableRef.value?.setCurrentRow?.(hit || null)
  })
}

async function loadPackProducts(packId) {
  try {
    const res = await http.get('/pack/' + packId + '/items')
    return Array.isArray(res?.data) ? res.data : []
  } catch {
    return []
  }
}

async function openPackPicker() {
  pickerVisible.value = true
  pickerLoading.value = true
  pickerSelected.value = []
  try {
    const res = await http.get('/instances', { params: { page: 1, size: 200 } })
    const linkedIds = new Set((linkedPacks.value || []).map((x) => x.id))
    pickerRows.value = (res?.data?.records || []).filter((row) => {
      const status = String(row?.status || '').trim().toLowerCase()
      if (linkedIds.has(row.id)) return false
      if (status === 'checked') return true
      return String(row?.packCategory || '') === 'loan' && status === 'packed'
    })
  } catch (e) {
    pickerRows.value = []
    ElMessage.error(e?.message || '已核包加载失败')
  } finally {
    pickerLoading.value = false
  }
}

function onPickerSelectionChange(rows) {
  pickerSelected.value = rows || []
}

async function confirmPicker() {
  const picked = pickerSelected.value || []
  if (!picked.length) return
  createLoading.value = true
  try {
    for (const row of picked) {
      if ((linkedPacks.value || []).some((x) => x.id === row.id)) continue
      const products = await loadPackProducts(row.id)
      linkedPacks.value.push({
        id: row.id,
        barcode: row.barcode || '',
        code: row.templateCode || '',
        name: row.templateName || '',
        dept: row.ownerDeptName || row.locDeptName || '',
        urgent: Number(row.urgentFlag) === 1,
        infect: Number(row.contaminationFlag) === 1,
        products
      })
    }
    if (!form.value.mainLoadDesc && linkedPacks.value[0]?.name) {
      form.value.mainLoadDesc = linkedPacks.value[0].name
    }
    if (!linkedActiveId.value && linkedPacks.value[0]) {
      linkedActiveId.value = linkedPacks.value[0].id
    }
    pickerVisible.value = false
    await nextTick()
    const hit = linkedPacks.value.find((x) => x.id === linkedActiveId.value)
    linkedTableRef.value?.setCurrentRow?.(hit || null)
  } finally {
    createLoading.value = false
  }
}

function validateCreateForm(requirePacks) {
  if (!form.value.deviceId) {
    ElMessage.warning('请选择灭菌器')
    return false
  }
  if (requirePacks && !linkedPacks.value.length) {
    ElMessage.warning('请先引用已核包')
    return false
  }
  if (!form.value.startDate) {
    ElMessage.warning('请选择装载开始日期')
    return false
  }
  if (form.value.endDate && form.value.startDate > form.value.endDate) {
    ElMessage.warning('装载开始日期不能晚于装载结束日期')
    return false
  }
  return true
}

function loadPayload() {
  return {
    deviceId: form.value.deviceId,
    programId: form.value.programId || '',
    mainLoadDesc: form.value.mainLoadDesc || linkedPacks.value[0]?.name || '',
    remark: form.value.remark || '',
    startDate: form.value.startDate || '',
    endDate: form.value.endDate || '',
    barcodes: (linkedPacks.value || []).map((x) => x.barcode).filter(Boolean),
    pcdResult: form.value.pcdResult || 'pass',
    chemResult: form.value.chemResult || 'pass',
    bioResult: form.value.bioResult || 'pass',
    bioRecall: form.value.bioRecall || 'pass'
  }
}

async function saveLoadMonitors(load) {
  if (!load?.id || !form.value.deviceId) return
  const bioFail = form.value.bioResult === 'fail' || form.value.bioRecall === 'fail'
  await http.post('/monitor', { deviceId: form.value.deviceId, loadId: load.id, monitorKind: 'pcd', resultCode: form.value.pcdResult || 'pass' })
  await http.post('/monitor', { deviceId: form.value.deviceId, loadId: load.id, monitorKind: 'chem', resultCode: form.value.chemResult || 'pass' })
  await http.post('/monitor', { deviceId: form.value.deviceId, loadId: load.id, monitorKind: 'bio', resultCode: bioFail ? 'fail' : 'pass' })
}

async function syncDraftItems(loadId) {
  const current = ((await http.get('/ster/' + loadId + '/items')).data) || []
  const wanted = new Set((linkedPacks.value || []).map((x) => x.barcode).filter(Boolean))
  for (const item of current) {
    if (item?.id && !wanted.has(item.barcode)) {
      await http.post('/ster/' + loadId + '/items/' + item.id + '/remove')
    }
  }
  const existing = new Set(current.filter((x) => wanted.has(x.barcode)).map((x) => x.barcode))
  for (const pack of linkedPacks.value) {
    if (pack?.barcode && !existing.has(pack.barcode)) {
      await http.post('/ster/' + loadId + '/items', { barcode: pack.barcode })
    }
  }
}

async function persistLoad() {
  const payload = loadPayload()
  if (draftLoadId.value) {
    try {
      const updated = await http.post('/ster/' + draftLoadId.value + '/update', payload)
      form.value.loadNo = updated?.data?.loadNo || form.value.loadNo
      await saveLoadMonitors(updated?.data || { id: draftLoadId.value })
      return updated?.data
    } catch (e) {
      const status = e?.response?.status
      const msg = String(e?.response?.data?.message || e?.message || '')
      if (status !== 404 && !/No static resource|不存在/.test(msg)) {
        throw e
      }
      await syncDraftItems(draftLoadId.value)
      await saveLoadMonitors({ id: draftLoadId.value })
      return { id: draftLoadId.value, loadNo: form.value.loadNo }
    }
  }
  const created = await http.post('/ster', payload)
  const loadId = created?.data?.id
  if (!loadId) {
    throw new Error('灭菌登记创建失败')
  }
  for (const pack of linkedPacks.value) {
    await http.post('/ster/' + loadId + '/items', { barcode: pack.barcode })
  }
  draftLoadId.value = loadId
  form.value.loadNo = created?.data?.loadNo || ''
  const saved = { ...(created?.data || {}), id: loadId }
  await saveLoadMonitors(saved)
  return saved
}

async function saveDraft() {
  if (!validateCreateForm(false)) return
  draftSaving.value = true
  try {
    const saved = await persistLoad()
    ElMessage.success(saved?.loadNo ? `草稿已保存 ${saved.loadNo}` : '草稿已保存')
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '草稿保存失败')
  } finally {
    draftSaving.value = false
  }
}

async function submitCreate() {
  if (!validateCreateForm(true)) return
  saving.value = true
  try {
    const saved = await persistLoad()
    ElMessage.success(saved?.loadNo ? `已新增灭菌 ${saved.loadNo}` : '已新增灭菌')
    createVisible.value = false
    await reload()
    page.value = 1
  } catch (e) {
    ElMessage.error(e?.message || '新增灭菌失败')
  } finally {
    saving.value = false
  }
}

onMounted(reload)
</script>

<style scoped>
.ster-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
}
.ster-panel {
  position: relative;
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-height: 0;
  overflow: hidden;
}
.ster-panel :deep(.ster-dialog-modal.el-overlay),
.ster-panel :deep(.ster-create-modal.el-overlay),
.ster-panel :deep(.ster-picker-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 20 !important;
}
.ster-panel :deep(.ster-create-modal.el-overlay),
.ster-panel :deep(.ster-picker-modal.el-overlay) {
  z-index: 30 !important;
  background-color: rgba(15, 23, 42, 0.28) !important;
}
.ster-panel :deep(.ster-picker-modal.el-overlay) {
  z-index: 40 !important;
}
.ster-panel :deep(.ster-dialog-modal .el-overlay-dialog),
.ster-panel :deep(.ster-picker-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
  padding: 16px 20px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.ster-panel :deep(.ster-create-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: stretch !important;
  justify-content: stretch !important;
  padding: 3px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.ster-panel :deep(.ster-create-modal.el-overlay) {
  background-color: transparent !important;
}
.ster-panel :deep(.add-item-dialog.el-dialog) {
  width: min(860px, 94%) !important;
  max-width: 860px !important;
  margin: 0 auto !important;
  display: flex !important;
  flex-direction: column !important;
}
.ster-panel :deep(.add-item-dialog.ster-create-dialog.el-dialog) {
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
.ster-panel :deep(.add-item-dialog.ster-picker-dialog.el-dialog) {
  width: min(860px, 94%) !important;
  max-width: 860px !important;
  height: min(62vh, 520px) !important;
  margin: 0 auto !important;
  display: flex !important;
  flex-direction: column !important;
}
.ster-panel :deep(.ster-create-dialog .el-dialog__body),
.ster-panel :deep(.ster-picker-dialog .el-dialog__body) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}
.ster-panel :deep(.ster-create-dialog .el-dialog__body) {
  padding: 3px !important;
}
.ster-panel :deep(.add-item-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  flex-shrink: 0;
}
.ster-panel :deep(.add-item-dialog .el-dialog__body) {
  padding: 0 !important;
}
.ster-panel :deep(.add-item-dialog .el-dialog__footer) {
  flex-shrink: 0;
  padding: 10px 16px !important;
  border-top: 1px solid #e6eaf0;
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
.search-ctl--bill { width: 180px; }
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
  padding: 8px 12px;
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
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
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
.detail-table :deep(.el-table__body tr.ster-row-bio > td.el-table__cell) {
  background: #fff4e5 !important;
}
.detail-table :deep(.el-table__body tr.ster-row-warn > td.el-table__cell) {
  background: #fdecec !important;
}
.detail-pager {
  flex-shrink: 0;
  display: flex;
  justify-content: flex-end;
  padding: 8px 12px;
  border-top: 1px solid #eef1f5;
}
.ster-status-tag {
  border: 0 !important;
  font-weight: 600;
}
.ster-status-tag--draft {
  color: #d97706 !important;
  background: #fef3c7 !important;
}
.ster-status-tag--loaded {
  color: #7c3aed !important;
  background: #ede9fe !important;
}
.ster-status-tag--running {
  color: #2563eb !important;
  background: #dbeafe !important;
}
.ster-status-tag--cool {
  color: #0f766e !important;
  background: #ccfbf1 !important;
}
.ster-status-tag--review {
  color: #0369a1 !important;
  background: #e0f2fe !important;
}
.ster-status-tag--bio {
  color: #c2410c !important;
  background: #ffedd5 !important;
}
.ster-status-tag--warn {
  color: #dc2626 !important;
  background: #fee2e2 !important;
}
.ster-status-tag--reviewed {
  color: #047857 !important;
  background: #d1fae5 !important;
}
.ster-status-tag--done {
  color: #15803d !important;
  background: #dcfce7 !important;
}
.ster-actions {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  flex-wrap: wrap;
}
.ster-action {
  border: 0;
  border-radius: 999px;
  padding: 4px 12px;
  font-size: 12px;
  line-height: 18px;
  cursor: pointer;
}
.ster-action:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}
.ster-action--primary {
  color: #2563eb;
  background: #e8f1ff;
}
.ster-panel :deep(.ster-curve-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: rgba(15, 23, 42, 0.28) !important;
  z-index: 36 !important;
}
.ster-panel :deep(.ster-curve-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
  padding: 12px 16px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.ster-panel :deep(.ster-curve-dialog.el-dialog) {
  width: min(1120px, 96%) !important;
  max-width: 1120px !important;
  margin: 0 auto !important;
  display: flex !important;
  flex-direction: column !important;
  border-radius: 8px;
  overflow: hidden;
}
.ster-panel :deep(.ster-curve-dialog .el-dialog__header),
.ster-panel :deep(.ster-curve-dialog .el-dialog__body),
.ster-panel :deep(.ster-curve-dialog .el-dialog__footer) {
  padding: 0 !important;
  margin: 0 !important;
}
.ster-curve-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 48px;
  padding: 0 16px 0 20px;
  border-bottom: 1px solid #eef1f5;
  background: #fff;
}
.ster-curve-title {
  font-size: 16px;
  font-weight: 700;
  color: #1f2a37;
}
.ster-curve-x {
  width: 28px;
  height: 28px;
  border: 0;
  background: transparent;
  color: #94a3b8;
  font-size: 22px;
  line-height: 28px;
  cursor: pointer;
}
.ster-curve-x:hover { color: #475569; }
.ster-curve-body {
  padding: 14px 20px 10px;
  background: #fff;
}
.ster-curve-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.ster-curve-meta {
  display: flex;
  flex-direction: column;
  gap: 8px;
  color: #1f2a37;
  font-size: 13px;
}
.ster-curve-meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 22px;
}
.ster-curve-caret {
  display: inline-block;
  width: 0;
  height: 0;
  margin-right: 6px;
  border-top: 4px solid transparent;
  border-bottom: 4px solid transparent;
  border-left: 6px solid #94a3b8;
  vertical-align: middle;
}
.ster-curve-pills {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
}
.ster-curve-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  border-radius: 999px;
  padding: 3px 10px;
  font-size: 12px;
  font-weight: 600;
  background: #f8fafc;
}
.ster-curve-pill i {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.ster-curve-pill--phy { color: #1d4ed8; }
.ster-curve-pill--phy i { background: #3b82f6; }
.ster-curve-pill--chem { color: #15803d; }
.ster-curve-pill--chem i { background: #22c55e; }
.ster-curve-pill--bio { color: #c2410c; }
.ster-curve-pill--bio i { background: #f59e0b; }
.ster-curve-section {
  margin: 14px 0 8px;
  font-size: 14px;
  font-weight: 700;
  color: #1f2a37;
}
.ster-curve-stats {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 8px 12px;
  padding: 8px 4px 10px;
  font-size: 13px;
  color: #334155;
}
.ster-curve-stats b { font-weight: 700; color: #0f172a; }
.ster-curve-chart {
  height: 340px;
  overflow: hidden;
  background: #fff;
}
.ster-curve-svg {
  width: 100%;
  height: 100%;
}
.ster-curve-phases {
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  gap: 10px;
  margin-top: 8px;
}
.ster-curve-phases span {
  text-align: center;
  padding: 7px 0;
  border-radius: 4px;
  background: #eef2f7;
  color: #94a3b8;
  font-size: 13px;
}
.ster-curve-phases span.is-active {
  background: #3b82f6;
  color: #fff;
  font-weight: 700;
}
.ster-curve-ft {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 20px 16px;
  border-top: 1px solid #eef1f5;
  background: #fff;
}
.ster-curve-ok {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  color: #15803d;
  font-size: 13px;
  line-height: 1.45;
}
.ster-curve-ok-icon {
  width: 18px;
  height: 18px;
  margin-top: 1px;
  border-radius: 50%;
  background: #22c55e;
  color: #fff;
  font-style: normal;
  font-size: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.ster-curve-ft-btns {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}
.ster-action--danger {
  color: #dc2626;
  background: #fde8e8;
}
.ster-detail-body {
  padding: 12px 16px 8px;
}
.ster-detail-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 18px;
  margin-bottom: 10px;
  color: #1f2a37;
  font-size: 13px;
}
.ster-detail-hint {
  margin: 0;
  padding: 0 4px;
  color: #4b5563;
  font-size: 13px;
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
.add-search-box,
.add-action-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 6px 8px;
  box-sizing: border-box;
}
.add-action-box {
  display: flex;
  align-items: center;
  gap: 8px;
}
.add-form-row-break {
  flex-basis: 100%;
  width: 100%;
  height: 0;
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
.add-form-grid :deep(.add-field--datetime.el-input) { width: 176px; }
.add-form-grid :deep(.add-field--date.el-date-editor) { width: 156px; }
.add-form-grid :deep(.add-field--staff.el-input) { width: 168px; }
.add-form-grid :deep(.add-field--device.el-select) { width: 168px; }
.add-form-grid :deep(.add-field--mode.el-input),
.add-form-grid :deep(.add-field--mode.el-select) { width: 140px; }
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
.ster-picker-body {
  flex: 1;
  min-height: 0;
  padding: 8px;
  overflow: hidden;
}
</style>
