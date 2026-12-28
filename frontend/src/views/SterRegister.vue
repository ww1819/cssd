<template>
  <div class="page ster-page">
    <div ref="sterPanelRef" class="ster-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="searchList">
          <div class="search-row">
            <el-form-item :label="isSterCount ? '单号' : '炉次号'">
              <el-input
                v-model="query.keyword"
                clearable
                :placeholder="isSterCount ? '单号' : '炉次号 / 装载号'"
                class="search-ctl search-ctl--bill"
                @keyup.enter="searchList"
              />
            </el-form-item>
            <el-form-item :label="isDeptCount ? '科室' : (isSterCount ? '仓库' : '灭菌器')">
              <el-input
                v-model="query.deviceName"
                clearable
                :placeholder="isDeptCount ? '科室' : (isSterCount ? '仓库' : '灭菌器')"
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
              <el-select v-model="query.status" :clearable="!isSterStore && !isSterCount" placeholder="全部" class="search-ctl search-ctl--date">
                <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="action-box">
        <el-button v-if="!isMonitorReview && !isSterStore && !isSterCount" type="primary" @click="openCreateDialog">新增灭菌</el-button>
        <el-button v-if="!isMonitorReview && !isSterStore && !isSterCount" @click="registerBdPass">登记当日BD合格</el-button>
        <el-button v-if="isSterCount" type="primary" @click="openCountDialog">新增盘点</el-button>
        <el-button v-if="isSterCount" type="primary" @click="auditCountBills">审核</el-button>
        <el-button v-if="isSterCount" @click="handleCountProfitLoss">盈亏处理</el-button>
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
            :empty-text="isSterCount ? (isDeptCount ? '暂无科室盘点单' : '暂无库存盘点单') : (isSterStore ? '暂无复核入库炉次' : (isMonitorReview ? '暂无待复核炉次' : '暂无灭菌登记'))"
            row-key="id"
            :row-class-name="rowClassName"
            @selection-change="onSelectionChange"
            @sort-change="onListSortChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
            <el-table-column type="index" label="序号" width="64" align="center" :index="itemIndex" fixed />
            <el-table-column v-if="isSterCount" prop="billNo" label="单号" min-width="160" sortable="custom" show-overflow-tooltip />
            <el-table-column v-if="isSterCount && !isDeptCount" prop="warehouseName" label="仓库" min-width="120" sortable="custom" show-overflow-tooltip />
            <el-table-column v-if="isDeptCount" prop="deptName" label="科室" min-width="120" sortable="custom" show-overflow-tooltip />
            <el-table-column v-if="isSterCount && !isDeptCount" prop="deptName" label="盘点科室" min-width="120" show-overflow-tooltip />
            <el-table-column v-if="isSterCount" label="盘点状态" min-width="110" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="light" :class="'ster-status-tag ster-status-tag--' + row.taskTone">
                  {{ row.taskStatus }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column v-if="isSterCount" prop="qty" label="数量" width="80" align="center" />
            <el-table-column v-if="isSterCount" prop="countedQty" label="已盘点" width="80" align="center" />
            <el-table-column v-if="isSterCount" prop="pendingQty" label="未盘点" width="80" align="center" />
            <el-table-column v-if="isSterCount" prop="profitLossQty" label="盈亏数量" width="90" align="center" />
            <el-table-column v-if="isSterCount" prop="senderName" label="盘点人" min-width="100" show-overflow-tooltip />
            <el-table-column v-if="isSterCount" prop="receiverName" label="审核人" min-width="100" show-overflow-tooltip />
            <el-table-column v-if="isSterCount" label="盘点日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.createdAt) }}</template>
            </el-table-column>
            <el-table-column v-if="isSterCount" prop="remark" label="备注" min-width="120" show-overflow-tooltip />
            <el-table-column v-if="!isSterCount" prop="loadNo" label="炉次号" min-width="140" show-overflow-tooltip />
            <el-table-column v-if="!isSterCount" label="装载号" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ row.loadNo || '' }}</template>
            </el-table-column>
            <el-table-column v-if="!isSterCount" prop="deviceLabel" label="灭菌器" min-width="110" sortable="custom" show-overflow-tooltip>
              <template #default="{ row }">{{ formatDevice(row) }}</template>
            </el-table-column>
            <el-table-column v-if="!isSterCount" prop="sterMethodLabel" label="灭菌方式" min-width="120" sortable="custom" show-overflow-tooltip>
              <template #default="{ row }">{{ formatSterMethod(row) }}</template>
            </el-table-column>
            <el-table-column v-if="!isSterCount" label="任务状态" width="112" align="center">
              <template #default="{ row }">
                <el-tag size="small" effect="light" :class="'ster-status-tag ster-status-tag--' + row.taskTone">
                  {{ row.taskStatus }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column v-if="!isSterCount" label="查看曲线" width="108" align="center">
              <template #default="{ row }">
                <button
                  type="button"
                  class="ster-action ster-action--primary"
                  @click="openCurveDialog(row)"
                >查看曲线</button>
              </template>
            </el-table-column>
            <el-table-column v-if="!isSterCount" prop="packCount" label="包数量" width="80" align="center" />
            <el-table-column v-if="!isSterCount" label="植入物" width="80" align="center">
              <template #default="{ row }">{{ row.hasImplant ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column v-if="!isSterCount" label="加急" width="72" align="center">
              <template #default="{ row }">{{ row.urgent ? '是' : '否' }}</template>
            </el-table-column>
            <el-table-column v-if="!isSterCount" label="装载开始日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.startedAt || row.createdAt) }}</template>
            </el-table-column>
            <el-table-column v-if="!isSterCount" label="装载结束日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.loadedAt) }}</template>
            </el-table-column>
            <el-table-column v-if="!isSterCount" label="灭菌开始日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.sterStartedAt) }}</template>
            </el-table-column>
            <el-table-column v-if="!isSterCount" label="灭菌结束日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.finishedAt) }}</template>
            </el-table-column>
            <el-table-column v-if="!isSterCount" label="复核人" min-width="100" show-overflow-tooltip>
              <template #default="{ row }">{{ row.reviewStaffName || '' }}</template>
            </el-table-column>
            <el-table-column v-if="!isSterCount" label="复核日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.reviewedAt) }}</template>
            </el-table-column>
            <el-table-column v-if="isSterStore" label="入库日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.storedAt) }}</template>
            </el-table-column>
            <el-table-column v-if="isSterStore" prop="warehouseName" label="仓库" min-width="120" show-overflow-tooltip />
            <el-table-column label="操作" :width="isSterCount ? 280 : 240" align="center" fixed="right">
              <template #default="{ row }">
                <div class="ster-actions">
                  <button
                    v-if="isSterCount"
                    type="button"
                    class="ster-action ster-action--primary"
                    :disabled="actionSavingId === row.id"
                    @click="exportCountBill(row)"
                  >导出</button>
                  <button
                    type="button"
                    class="ster-action"
                    :class="row.actionTone === 'danger' ? 'ster-action--danger' : 'ster-action--primary'"
                    @click="onCountOrSterAction(row)"
                  >{{ row.actionLabel }}</button>
                  <button
                    v-if="isMonitorReview && (row.taskStatus === '冷却中' || row.taskStatus === '待监测复核' || row.taskStatus === '待复核')"
                    type="button"
                    class="ster-action ster-action--primary"
                    :disabled="actionSavingId === row.id"
                    @click="reviewLoad(row)"
                  >复核</button>
                  <button
                    v-if="isSterStore && row.taskStatus === '未入库'"
                    type="button"
                    class="ster-action ster-action--primary"
                    :disabled="actionSavingId === row.id"
                    @click="storeLoad(row)"
                  >入库</button>
                  <button
                    v-if="isSterCount && row.taskStatus === '未审核'"
                    type="button"
                    class="ster-action ster-action--danger"
                    :disabled="actionSavingId === row.id"
                    @click="deleteCountBill(row)"
                  >删除</button>
                  <button
                    v-if="!isSterCount && row.loadStatus === 'draft'"
                    type="button"
                    class="ster-action ster-action--primary"
                    :disabled="actionSavingId === row.id"
                    @click="confirmLoad(row)"
                  >装载</button>
                  <button
                    v-if="!isSterCount && row.loadStatus === 'loaded'"
                    type="button"
                    class="ster-action ster-action--primary"
                    :disabled="actionSavingId === row.id"
                    @click="startSter(row)"
                  >灭菌</button>
                  <button
                    v-if="!isSterCount && row.loadStatus === 'running'"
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
          <div ref="linkedSplitRef" class="pack-cfg-body bill-detail-body bill-split-body">
            <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill" :style="linkedLeftPaneStyle">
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
            <div
              class="count-split-handle"
              title="左右拖动调整宽度"
              @mousedown.prevent="onLinkedSplitDown"
            ></div>
            <div class="pack-cfg-main">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="linkedProductTableRef"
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
        @closed="onCurveClosed"
      >
        <template #header>
          <div class="ster-curve-hd">
            <span class="ster-curve-title">灭菌过程曲线</span>
            <button type="button" class="ster-curve-x" title="关闭" @click="curveVisible = false">×</button>
          </div>
        </template>
        <div v-if="curveRow" class="ster-curve-body">
          <div class="ster-curve-layout">
            <div class="ster-curve-left">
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
                    <span>操作人：{{ curveRow.operatorName || '-' }}</span>
                  </div>
                  <div class="ster-curve-meta-row">
                    <span>锅号-锅次：{{ curvePotCycle }}</span>
                    <span>运转次数：{{ curveRunCount }}</span>
                    <span>脉动次数：{{ curvePulseCount }}</span>
                    <span>脉动上限：{{ curvePulseHigh }}</span>
                    <span>脉动下限：{{ curvePulseLow }}</span>
                  </div>
                  <div class="ster-curve-meta-row">
                    <span>灭菌温度：{{ curveSetTemp }}</span>
                    <span>灭菌压力：{{ curveSetPress }}</span>
                    <span>干燥时间：{{ curveDryTime }}</span>
                    <span>运行时间：{{ curveRunTime }}</span>
                    <span>运行结果：{{ curveRunResult }}</span>
                  </div>
                </div>
                <div class="ster-curve-pills">
                  <span class="ster-curve-pill ster-curve-pill--phy"><i></i>物理监测：{{ curvePhysLabel }}</span>
                </div>
              </div>
              <div class="ster-curve-section">周期参数曲线</div>
              <div class="ster-curve-stats">
                <span>最高温度：<b>{{ curveStats.maxTemp }}</b></span>
                <span>最低温度：<b>{{ curveStats.minTemp }}</b></span>
                <span>{{ curveStats.durationLabel }}：<b>{{ curveStats.hold }}</b></span>
                <span>压力峰值：<b>{{ curveStats.peakPress }}</b></span>
                <span>真空度：<b>{{ curveStats.vacuum }}</b></span>
              </div>
              <div class="ster-curve-legend">
                <span><i class="ster-curve-legend-line ster-curve-legend-line--temp"></i>温度</span>
                <span><i class="ster-curve-legend-line ster-curve-legend-line--press"></i>压力</span>
                <span><i class="ster-curve-legend-dot" style="background:#eab308"></i>脉动升温</span>
                <span><i class="ster-curve-legend-dot" style="background:#22c55e"></i>升温灭菌</span>
                <span><i class="ster-curve-legend-dot" style="background:#a855f7"></i>灭菌排气</span>
                <span><i class="ster-curve-legend-dot" style="background:#ec4899"></i>批汽干燥</span>
              </div>
              <div class="ster-curve-chart">
                <svg viewBox="0 0 920 372" class="ster-curve-svg">
                  <text x="18" y="168" transform="rotate(-90 18 168)" fill="#64748b" font-size="12">温度(℃)</text>
                  <text x="908" y="168" transform="rotate(90 908 168)" fill="#64748b" font-size="12">压力(MPa)</text>
                  <rect :x="curvePlot.l" :y="curvePlot.t" :width="curvePlot.w" :height="curvePlot.h" fill="#f7fbff" />
                  <rect :x="curveHold.x" :y="curvePlot.t" :width="curveHold.w" :height="curvePlot.h" :fill="curveHold.fill" opacity="0.72" />
                  <text :x="curveHold.x + curveHold.w / 2" :y="curvePlot.t + 18" text-anchor="middle" fill="#9a3412" font-size="12">{{ curveHold.label }}</text>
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
                  <g v-for="m in curvePhaseMarks" :key="'m' + m.t">
                    <line :x1="m.x" :y1="curvePlot.t" :x2="m.x" :y2="curvePlot.b" :stroke="m.color" stroke-dasharray="4 3" stroke-width="1.4" />
                    <polygon :points="`${m.x - 4},${curvePlot.t} ${m.x + 4},${curvePlot.t} ${m.x},${curvePlot.t + 8}`" :fill="m.color" />
                  </g>
                  <text x="456" y="360" text-anchor="middle" fill="#64748b" font-size="12">时间</text>
                </svg>
              </div>
              <div class="ster-curve-phases">
                <button
                  v-for="p in curvePhases"
                  :key="p"
                  type="button"
                  :class="{ 'is-active': p === curvePhase }"
                  @click="curvePhase = p"
                >{{ p }}</button>
              </div>
            </div>
            <aside class="ster-curve-right">
              <div class="ster-curve-load-types">
                <span class="ster-curve-right-label">灭菌装载主要物品：</span>
                <span
                  v-for="t in curveLoadTypes"
                  :key="t.key"
                  class="ster-curve-check"
                  :class="{ 'is-on': t.on }"
                >{{ t.label }}</span>
              </div>
              <div class="ster-curve-record">
                <div class="ster-curve-record-row">
                  <div class="ster-curve-record-block">
                    <div class="ster-curve-right-label">化学PCD检测结果：</div>
                    <div class="ster-curve-result-opts">
                      <span :class="{ 'is-on': curveChemPass }">合格</span>
                      <span :class="{ 'is-on': curveChemFail }">不合格</span>
                      <em>签名：{{ curveChemSign }}</em>
                    </div>
                    <div class="ster-curve-paste">化学PCD检测卡粘贴处</div>
                  </div>
                  <div class="ster-curve-record-block">
                    <div class="ster-curve-right-label">提前放行器械：<b>{{ curveEarlyRelease }}</b></div>
                    <div class="ster-curve-right-label">前放行PCD检测结果：</div>
                    <div class="ster-curve-result-opts">
                      <span :class="{ 'is-on': curveEarlyPcdPass }">合格</span>
                      <span :class="{ 'is-on': curveEarlyPcdFail }">不合格</span>
                      <em>检测卡粘贴处</em>
                    </div>
                  </div>
                </div>
                <div class="ster-curve-record-row">
                  <div class="ster-curve-record-block">
                    <div class="ster-curve-right-label">生物PCD监测结果：</div>
                    <div class="ster-curve-result-opts">
                      <span :class="{ 'is-on': curveBioPass }">合格</span>
                      <span :class="{ 'is-on': curveBioFail }">不合格</span>
                      <em>签名：{{ curveBioSign }}</em>
                    </div>
                    <div class="ster-curve-right-label">生物PCD监测卡（对照）：</div>
                    <div class="ster-curve-paste">检测卡粘贴处</div>
                  </div>
                  <div class="ster-curve-record-block">
                    <div class="ster-curve-right-label">复核人：{{ curveReviewName }}</div>
                    <div class="ster-curve-right-label">起止日期：{{ curveBioRange }}</div>
                    <div class="ster-curve-paste ster-curve-paste--bio">检测卡粘贴处</div>
                  </div>
                </div>
              </div>
              <div class="ster-curve-pack-hd">
                本批次的灭菌包：共 <b>{{ curvePackKinds }}</b> 种，<b>{{ curvePackTotal }}</b> 个
              </div>
              <div class="ster-curve-pack-wrap">
                <table class="ster-curve-pack-table">
                  <thead>
                    <tr>
                      <th>包名称</th>
                      <th>包个数</th>
                      <th>包名称</th>
                      <th>包个数</th>
                      <th>包名称</th>
                      <th>包个数</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr v-if="!curvePackRows.length">
                      <td colspan="6" class="ster-curve-pack-empty">{{ curveItemsLoading ? '装载明细加载中' : '暂无灭菌包' }}</td>
                    </tr>
                    <tr v-for="(row, idx) in curvePackRows" :key="'p' + idx">
                      <td>{{ row[0]?.name || '' }}</td>
                      <td>{{ row[0]?.qty || '' }}</td>
                      <td>{{ row[1]?.name || '' }}</td>
                      <td>{{ row[1]?.qty || '' }}</td>
                      <td>{{ row[2]?.name || '' }}</td>
                      <td>{{ row[2]?.qty || '' }}</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </aside>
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

      <el-dialog
        v-model="countVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="sterPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="ster-create-modal"
        class="add-item-dialog ster-create-dialog ster-count-dialog"
        @opened="layoutCountTables"
        @closed="resetCountForm"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">{{ countDialogTitle }}</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="countVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main">
          <div class="add-search-box">
            <el-form :inline="true" label-width="auto" class="add-form-grid add-form-grid--row" @submit.prevent>
              <el-form-item label="单据状态" class="add-form-status">
                <el-tag type="info" size="default" effect="light" class="bill-status-tag">{{ countForm.taskStatus || '未审核' }}</el-tag>
              </el-form-item>
              <el-form-item label="单号">
                <el-input v-model="countForm.billNo" disabled class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item v-if="!isDeptCount" label="仓库">
                <el-select v-model="countForm.warehouseId" filterable clearable placeholder="请选择仓库" class="add-field add-field--dept add-field--emph" :disabled="countViewOnly">
                  <el-option v-for="w in countWarehouses" :key="w.id" :label="w.warehouseName || w.warehouseCode" :value="w.id" />
                </el-select>
              </el-form-item>
              <el-form-item :label="isDeptCount ? '科室' : '盘点科室'">
                <el-select v-model="countForm.deptId" filterable :clearable="!isDeptCount" placeholder="请选择科室" class="add-field add-field--dept add-field--emph" :disabled="countViewOnly">
                  <el-option v-for="d in countDepts" :key="d.id" :label="d.deptName" :value="d.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="盘点数量">
                <el-input-number v-model="countForm.qty" :min="0" :controls="false" disabled class="add-field add-field--qty add-field--emph" />
              </el-form-item>
              <el-form-item label="盘点人">
                <el-select v-model="countForm.senderId" filterable clearable placeholder="请选择盘点人" class="add-field add-field--staff add-field--emph" :disabled="countViewOnly">
                  <el-option v-for="s in countStaffs" :key="s.id" :label="s.staffName" :value="s.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="审核人">
                <el-select v-model="countForm.receiverId" filterable clearable placeholder="请选择审核人" class="add-field add-field--staff add-field--emph" :disabled="countViewOnly">
                  <el-option v-for="s in countStaffs" :key="s.id" :label="s.staffName" :value="s.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="备注" class="add-form-remark">
                <el-input v-model="countForm.remark" clearable placeholder="备注" class="add-field-remark" :disabled="countViewOnly" />
              </el-form-item>
            </el-form>
          </div>
          <div class="add-action-box">
            <template v-if="!countViewOnly">
              <el-button type="primary" @click="openCountPackPicker">包配置</el-button>
              <span class="add-action-label">包编码</span>
              <el-input
                ref="countPackCodeRef"
                v-model="countForm.packCode"
                clearable
                placeholder="包编码"
                class="add-field add-field--pack"
                :disabled="countPackLoading"
                @keyup.enter="applyCountPackByCode"
              />
            </template>
            <span class="add-action-label">已盘点</span>
            <span class="count-stat-num">{{ countDoneQty }}</span>
            <span class="add-action-label">未盘点</span>
            <span class="count-stat-num">{{ countPendingQty }}</span>
          </div>
          <div ref="countSplitRef" class="pack-cfg-body bill-detail-body">
            <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill" :style="countLeftPaneStyle">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="countPackTableRef"
                  :data="countPacks"
                  border
                  height="100%"
                  class="detail-table add-draft-table"
                  empty-text="请点击「盘点初始化」载入库存"
                  highlight-current-row
                  row-key="id"
                  @row-click="onCountPackRowClick"
                >
                  <el-table-column label="加急" width="58" align="center" header-align="center">
                    <template #default="{ row }">
                      <el-checkbox v-model="row.urgent" class="add-flag-check" :disabled="countViewOnly" @click.stop />
                    </template>
                  </el-table-column>
                  <el-table-column label="感染" width="58" align="center" header-align="center">
                    <template #default="{ row }">
                      <el-checkbox v-model="row.infect" class="add-flag-check" :disabled="countViewOnly" @click.stop />
                    </template>
                  </el-table-column>
                  <el-table-column prop="code" label="包编码" min-width="100" show-overflow-tooltip />
                  <el-table-column prop="name" label="包名称" min-width="120" show-overflow-tooltip />
                  <el-table-column prop="qty" label="库存数量" width="90" align="center" />
                  <el-table-column label="盘点数量" width="100" align="center" header-align="center">
                    <template #default="{ row }">
                      <el-input-number
                        v-if="!countViewOnly && countQtyEditId === row.id"
                        ref="countQtyInputRef"
                        v-model="row.countQty"
                        :min="0"
                        :controls="false"
                        class="count-qty-input"
                        @click.stop
                        @change="markCountFilled(row)"
                        @blur="finishCountQtyEdit(row)"
                        @keyup.enter="finishCountQtyEdit(row)"
                      />
                      <span
                        v-else
                        class="count-qty-text"
                        :class="{ 'is-editable': !countViewOnly }"
                        @click.stop="startCountQtyEdit(row)"
                      >{{ stockCountQty(row.countQty, 0) }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column prop="category" label="包类别" min-width="90" show-overflow-tooltip />
                  <el-table-column prop="dept" label="科室" min-width="90" show-overflow-tooltip />
                  <el-table-column v-if="!countViewOnly" label="操作" width="70" align="center" fixed="right">
                    <template #default="{ row }">
                      <el-button type="danger" link size="small" @click.stop="removeCountPack(row.id)">删除</el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>
            <div
              class="count-split-handle"
              title="左右拖动调整宽度"
              @mousedown.prevent="onCountSplitDown"
            ></div>
            <div class="pack-cfg-main">
              <div class="add-dialog-table-wrap">
                <el-table ref="countProductTableRef" :data="countActiveProducts" border height="100%" class="detail-table add-draft-table" empty-text="暂无数据">
                  <el-table-column type="index" label="序号" width="64" align="center" />
                  <el-table-column prop="instrumentCode" label="产品编码" min-width="120" sortable show-overflow-tooltip />
                  <el-table-column prop="instrumentName" label="产品名称" min-width="140" sortable show-overflow-tooltip />
                  <el-table-column prop="spec" label="规格" min-width="100" show-overflow-tooltip />
                  <el-table-column prop="model" label="型号" min-width="100" show-overflow-tooltip />
                  <el-table-column prop="unitName" label="单位" width="70" align="center" show-overflow-tooltip />
                  <el-table-column prop="qty" label="数量" width="80" align="center" />
                  <el-table-column prop="unitPrice" label="单价" width="90" align="right" header-align="center" show-overflow-tooltip />
                  <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" show-overflow-tooltip />
                  <el-table-column prop="barcode" label="器械条码" min-width="120" show-overflow-tooltip />
                </el-table>
              </div>
            </div>
          </div>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button v-if="!countViewOnly" type="primary" plain :icon="Plus" :loading="countInitLoading" @click="initCountStock">盘点初始化</el-button>
            <el-button :icon="Close" @click="countVisible = false">{{ countViewOnly ? '关闭' : '取消' }}</el-button>
            <el-button v-if="!countViewOnly" type="primary" :icon="Check" :loading="countSaving" @click="saveCountBill">保存</el-button>
          </div>
        </template>
      </el-dialog>

      <el-dialog
        v-model="countPickerVisible"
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
            <span class="add-dialog-title">包配置</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="countPickerVisible = false">关闭</button>
          </div>
        </template>
        <div class="ster-picker-body">
          <el-table
            v-loading="countPickerLoading"
            :data="countPickerRows"
            border
            height="100%"
            class="detail-table"
            empty-text="暂无在库包"
            @selection-change="onCountPickerChange"
          >
            <el-table-column type="selection" width="48" align="center" />
            <el-table-column prop="barcode" label="包条码" min-width="140" show-overflow-tooltip />
            <el-table-column prop="templateCode" label="包编码" min-width="110" show-overflow-tooltip />
            <el-table-column prop="templateName" label="包名称" min-width="130" show-overflow-tooltip />
            <el-table-column :prop="isDeptCount ? 'locDeptName' : 'ownerDeptName'" label="科室" min-width="110" show-overflow-tooltip />
          </el-table>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button @click="countPickerVisible = false">取消</el-button>
            <el-button type="primary" @click="confirmCountPicker">确定</el-button>
          </div>
        </template>
      </el-dialog>

      <el-dialog
        v-model="storeVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="sterPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="ster-picker-modal"
        class="add-item-dialog ster-store-dialog"
        @closed="resetStoreForm"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">入库</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="storeVisible = false">关闭</button>
          </div>
        </template>
        <div class="ster-store-body">
          <el-form label-width="72px" @submit.prevent>
            <el-form-item label="炉次号">
              <el-input :model-value="storeRow?.loadNo || ''" disabled />
            </el-form-item>
            <el-form-item label="仓库" required>
              <el-select v-model="storeWarehouseId" filterable clearable placeholder="请选择仓库" style="width: 100%">
                <el-option v-for="w in storeWarehouses" :key="w.id" :label="w.warehouseName || w.warehouseCode" :value="w.id" />
              </el-select>
            </el-form-item>
          </el-form>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button @click="storeVisible = false">取消</el-button>
            <el-button type="primary" :loading="!!actionSavingId" @click="confirmStore">确定入库</el-button>
          </div>
        </template>
      </el-dialog>

    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { Check, Close, Document, Download, Plus, Printer, Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import * as XLSX from 'xlsx'
import http from '../api'

const route = useRoute()
const isMonitorReview = computed(() => route.path === '/ster-review' || route.meta?.sterReview === true)
const isSterStore = computed(() => route.path === '/ster-store' || route.meta?.sterStore === true)
const isSterCount = computed(() => route.path === '/ster-count' || route.path === '/dept/count' || route.meta?.sterCount === true)
const isDeptCount = computed(() => route.path === '/dept/count' || route.meta?.deptCount === true)

const storeVisible = ref(false)
const storeRow = ref(null)
const storeWarehouseId = ref('')
const storeWarehouses = ref([])

const countVisible = ref(false)
const countSaving = ref(false)
const countPackLoading = ref(false)
const countPickerVisible = ref(false)
const countPickerLoading = ref(false)
const countPickerRows = ref([])
const countPickerSelected = ref([])
const countDepts = ref([])
const countStaffs = ref([])
const countWarehouses = ref([])
const countViewOnly = ref(false)
const countInitLoading = ref(false)
const countEditId = ref('')
const countDialogTitle = computed(() => {
  if (countViewOnly.value) return '查看盘点'
  return countEditId.value ? '修改盘点' : '新增盘点'
})
const countPacks = ref([])
const countActivePackId = ref('')
const countPackCodeRef = ref(null)
const countPackTableRef = ref(null)
const countProductTableRef = ref(null)
const countQtyEditId = ref('')
const countQtyInputRef = ref(null)
const countSplitRef = ref(null)
const countLeftWidth = ref(572)
const countSplitDragging = ref(false)
const countForm = ref(createCountForm())
const countLeftPaneStyle = computed(() => ({
  width: `${countLeftWidth.value}px`,
  flex: `0 0 ${countLeftWidth.value}px`,
  maxWidth: 'none'
}))
const countPackCategoryMap = {
  cssd_set: '常规包',
  or_set: '手术室包',
  loan: '寄消包',
  external: '外来器械包',
  test_bd: 'BD试验包',
  test_pcd: 'PCD试验包',
  test_bio: '生物试验包',
  once: '一次性',
  instrument: '常规包',
  dressing: '敷料包'
}
const countActivePack = computed(() => (countPacks.value || []).find((x) => x.id === countActivePackId.value) || null)
const countActiveProducts = computed(() => countActivePack.value?.products || [])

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
const curveItems = ref([])
const curveItemsLoading = ref(false)
const curvePhase = ref('保温')
const editorMode = ref('create')
const draftLoadId = ref('')
const viewMode = computed(() => editorMode.value === 'view')
const devices = ref([])
const programs = ref([])
const linkedPacks = ref([])
const linkedActiveId = ref('')
const linkedTableRef = ref(null)
const linkedProductTableRef = ref(null)
const linkedSplitRef = ref(null)
const linkedLeftWidth = ref(520)
const linkedSplitDragging = ref(false)
const linkedLeftPaneStyle = computed(() => ({
  width: `${linkedLeftWidth.value}px`,
  flex: `0 0 ${linkedLeftWidth.value}px`,
  maxWidth: 'none'
}))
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
    { value: '待复核', label: '待复核' },
    { value: '生物监测待结果', label: '生物监测待结果' },
    { value: '异常预警', label: '异常预警' },
    { value: '已复核', label: '已复核' },
    { value: '待入库', label: '待入库' },
    { value: '未入库', label: '未入库' },
    { value: '已入库', label: '已入库' },
    { value: '未审核', label: '未审核' },
    { value: '已审核', label: '已审核' },
    { value: '已放行', label: '已放行' }
  ]
  if (isSterCount.value) {
    return [
      { value: '', label: '全部' },
      { value: '未审核', label: '未审核' },
      { value: '已审核', label: '已审核' }
    ]
  }
  if (isSterStore.value) {
    return [
      { value: '', label: '全部' },
      { value: '未入库', label: '未入库' },
      { value: '已入库', label: '已入库' }
    ]
  }
  if (isMonitorReview.value) return all.filter((s) => s.value === '冷却中' || s.value === '待监测复核' || s.value === '待复核' || s.value === '已复核')
  return all.filter((s) => s.value !== '冷却中' && s.value !== '待监测复核' && s.value !== '待入库' && s.value !== '未入库' && s.value !== '已入库' && s.value !== '未审核' && s.value !== '已审核')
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
  if (isSterCount.value) {
    rows = rows.filter((r) => r.taskStatus === '未审核' || r.taskStatus === '已审核')
  } else if (isSterStore.value) {
    rows = rows.filter((r) => r.taskStatus === '未入库' || r.taskStatus === '已入库')
  } else if (isMonitorReview.value) {
    rows = rows.filter((r) => r.taskStatus === '冷却中' || r.taskStatus === '待监测复核' || r.taskStatus === '待复核' || r.taskStatus === '已复核')
  } else {
    rows = rows.filter((r) => r.taskStatus !== '待入库' && r.taskStatus !== '未入库' && r.taskStatus !== '已入库' && r.taskStatus !== '未审核' && r.taskStatus !== '已审核')
  }
  const q = appliedQuery.value || {}
  const kw = String(q.keyword || '').trim().toLowerCase()
  if (kw) {
    rows = rows.filter((r) => String((isSterCount.value ? r.billNo : r.loadNo) || '').toLowerCase().includes(kw))
  }
  const device = String(q.deviceName || '').trim().toLowerCase()
  if (device) {
    rows = rows.filter((r) => {
      if (isDeptCount.value) {
        return String(r.deptName || r.deptCode || '').toLowerCase().includes(device)
      }
      if (isSterCount.value) {
        return String(r.warehouseName || r.warehouseCode || '').toLowerCase().includes(device)
      }
      return formatDevice(r).toLowerCase().includes(device)
    })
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
const curveProgramLabel = computed(() => {
  const row = curveRow.value || {}
  if (row.programName) return row.programName
  const method = formatSterMethod(row)
  return method || '134℃压力蒸汽灭菌'
})
const curveParams = computed(() => parseCurveParams(curveRow.value?.paramsJson))
const curveIsLow = computed(() => {
  const row = curveRow.value || {}
  const cls = String(row.sterTempClass || '').trim().toLowerCase()
  const program = String(row.programName || '')
  return cls === 'low' || cls === '低温' || program.includes('低温') || program.includes('环氧')
})
const curvePotCycle = computed(() => {
  const row = curveRow.value || {}
  const pot = String(row.deviceNo || row.deviceCode || '').trim() || '-'
  return `${pot}-${curveCycleIndex.value}`
})
const curveCycleIndex = computed(() => {
  const row = curveRow.value || {}
  const loads = curveDeviceLoads(row)
  const idx = loads.findIndex((x) => x.id === row.id)
  return idx >= 0 ? idx + 1 : (loads.length || 1)
})
const curveRunCount = computed(() => {
  const loads = curveDeviceLoads(curveRow.value || {})
  return loads.length ? `${loads.length}次` : '-'
})
const curvePulseCount = computed(() => {
  const n = curveParams.value.pulseCount
  if (n != null && n !== '') return `${n}次`
  return curveIsLow.value ? '0次' : '3次'
})
const curvePulseHigh = computed(() => {
  const v = curveParams.value.pulseHigh
  if (v != null && v !== '') return formatKpa(v)
  return curveIsLow.value ? '-' : '80Kpa'
})
const curvePulseLow = computed(() => {
  const v = curveParams.value.pulseLow
  if (v != null && v !== '') return formatKpa(v)
  return curveIsLow.value ? '-' : '-80Kpa'
})
const curveSetTemp = computed(() => {
  const v = curveParams.value.temp ?? curveParams.value.tempC
  if (v != null && v !== '') return `${v}℃`
  const program = String(curveRow.value?.programName || '')
  const m = program.match(/(\d+(?:\.\d+)?)\s*℃/)
  if (m) return `${m[1]}℃`
  return curveIsLow.value ? '121℃' : '134℃'
})
const curveSetPress = computed(() => {
  const v = curveParams.value.pressureKpa ?? curveParams.value.pressure
  if (v != null && v !== '') return formatKpa(v)
  return curveIsLow.value ? '-' : '210Kpa'
})
const curveDryTime = computed(() => {
  const v = curveParams.value.drySec ?? curveParams.value.dryTime
  if (v != null && v !== '') return /秒|分/.test(String(v)) ? String(v) : `${v}秒`
  return curveIsLow.value ? '1200秒' : '900秒'
})
const curveRunTime = computed(() => formatDurationText(curveRow.value?.sterStartedAt, curveRow.value?.finishedAt))
const curveRunResult = computed(() => {
  const row = curveRow.value || {}
  if (!row.finishedAt) return row.sterStartedAt ? '运行中' : '-'
  if (isFail(row.pcdResult) || isFail(row.chemResult) || isFail(row.bioResult)) return '异常结束'
  return '正常结束'
})
const curveChemPass = computed(() => {
  const v = curveRow.value?.chemResult
  if (isFail(v)) return false
  if (isPass(v)) return true
  return !String(v || '').trim()
})
const curveChemFail = computed(() => isFail(curveRow.value?.chemResult))
const curveBioPass = computed(() => isPass(curveRow.value?.bioResult))
const curveBioFail = computed(() => isFail(curveRow.value?.bioResult))
const curveChemSign = computed(() => curveRow.value?.operatorName || '')
const curveBioSign = computed(() => curveRow.value?.reviewStaffName || curveRow.value?.operatorName || '')
const curveReviewName = computed(() => curveRow.value?.reviewStaffName || '')
const curveEarlyRelease = computed(() => '无')
const curveEarlyPcdPass = computed(() => false)
const curveEarlyPcdFail = computed(() => false)
const curveBioRange = computed(() => {
  const start = formatCreatedAt(curveRow.value?.sterStartedAt).slice(0, 10)
  const end = formatCreatedAt(curveRow.value?.reviewedAt || curveRow.value?.finishedAt).slice(0, 10)
  if (!start && !end) return '-'
  return `${start || '-'} ~ ${end || '-'}`
})
const curveClinicalItems = computed(() => (curveItems.value || []).filter((it) => !isCurveTestPack(it)))
const curveLoadTypes = computed(() => {
  const hits = { surgery: false, dressing: false, public: false, endoscope: false, other: false }
  const desc = String(curveRow.value?.mainLoadDesc || '')
  for (const it of curveClinicalItems.value) {
    const name = String(it?.templateName || it?.packName || '')
    const cat = String(it?.packCategory || '').trim()
    if (name.includes('腔镜')) hits.endoscope = true
    else if (cat === 'dressing' || name.includes('辅料') || name.includes('敷料')) hits.dressing = true
    else if (cat === 'or_set' || name.includes('手术')) hits.surgery = true
    else if (cat === 'cssd_set' || cat === 'instrument' || name.includes('治疗')) hits.public = true
    else hits.other = true
  }
  if (desc.includes('腔镜')) hits.endoscope = true
  if (desc.includes('手术辅料') || desc.includes('敷料')) hits.dressing = true
  if (desc.includes('手术器械')) hits.surgery = true
  if (desc.includes('公用治疗')) hits.public = true
  if (!curveClinicalItems.value.length && desc) hits.other = true
  return [
    { key: 'surgery', label: '手术器械', on: hits.surgery },
    { key: 'dressing', label: '手术辅料包', on: hits.dressing },
    { key: 'public', label: '公用治疗包', on: hits.public },
    { key: 'endoscope', label: '腔镜器械', on: hits.endoscope },
    { key: 'other', label: '其他', on: hits.other }
  ]
})
const curvePackGroups = computed(() => {
  const map = new Map()
  for (const it of curveClinicalItems.value) {
    const name = String(it?.templateName || it?.packName || it?.templateCode || it?.barcode || '').trim() || '未命名包'
    map.set(name, (map.get(name) || 0) + 1)
  }
  return [...map.entries()].map(([name, qty]) => ({ name, qty }))
})
const curvePackKinds = computed(() => curvePackGroups.value.length)
const curvePackTotal = computed(() => curveClinicalItems.value.length)
const curvePackRows = computed(() => {
  const rows = []
  const packs = curvePackGroups.value
  for (let i = 0; i < packs.length; i += 3) {
    rows.push([packs[i] || null, packs[i + 1] || null, packs[i + 2] || null])
  }
  return rows
})
const curvePhases = ['抽真空', '升温', '保温', '排气', '干燥']
const curvePhaseDefs = [
  { key: '抽真空', from: -10, to: 30, fill: '#fde68a', label: '抽真空阶段', durationLabel: '抽真空时长' },
  { key: '升温', from: 30, to: 90, fill: '#bbf7d0', label: '升温阶段', durationLabel: '升温时长' },
  { key: '保温', from: 90, to: 112, fill: '#f6d7a4', label: '灭菌维持阶段', durationLabel: '灭菌维持时长' },
  { key: '排气', from: 112, to: 118, fill: '#e9d5ff', label: '排气阶段', durationLabel: '排气时长' },
  { key: '干燥', from: 118, to: 120, fill: '#fbcfe8', label: '干燥阶段', durationLabel: '干燥时长' }
]
const curveActivePhase = computed(() => curvePhaseDefs.find((p) => p.key === curvePhase.value) || curvePhaseDefs[2])
const curveStats = computed(() => {
  if (curvePhase.value === '保温') {
    return {
      maxTemp: '136.2℃',
      minTemp: '132.8℃',
      hold: '8.5 min',
      durationLabel: '灭菌维持时长',
      peakPress: '0.21 MPa',
      vacuum: '-0.08 MPa'
    }
  }
  return buildCurvePhaseStats(curveActivePhase.value)
})
const curvePlot = { l: 64, r: 848, t: 36, b: 300, w: 784, h: 264 }
const curveGrid = [0, 1, 2, 3, 4, 5, 6].map((i) => {
  const y = curvePlot.t + (curvePlot.h * i) / 6
  return { y, temp: 180 - i * 30, press: (0.3 - i * 0.05).toFixed(2) }
})
const curveHold = computed(() => {
  const phase = curveActivePhase.value
  const x = curveX(phase.from)
  const label = phase.key === '保温' ? `${phase.label} ${curveSetTemp.value}` : phase.label
  return { x, w: Math.max(4, curveX(phase.to) - x), fill: phase.fill, label }
})
const curvePhaseMarks = computed(() => [
  { t: 16, color: '#eab308', x: curveX(16) },
  { t: 30, color: '#22c55e', x: curveX(30) },
  { t: 112, color: '#a855f7', x: curveX(112) },
  { t: 118, color: '#ec4899', x: curveX(118) }
])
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
function buildCurvePhaseStats(phase) {
  const from = Number(phase?.from)
  const to = Number(phase?.to)
  let maxTemp = -Infinity
  let minTemp = Infinity
  let peakPress = -Infinity
  let vacuum = Infinity
  const start = Number.isFinite(from) ? from : -10
  const end = Number.isFinite(to) ? to : 120
  for (let t = start; t <= end + 1e-6; t += 0.5) {
    const temp = sampleFrames(curveTempFrames, t)
    const press = sampleFrames(curvePressFrames, t)
    if (temp > maxTemp) maxTemp = temp
    if (temp < minTemp) minTemp = temp
    if (press > peakPress) peakPress = press
    if (press < vacuum) vacuum = press
  }
  const duration = Math.max(0, end - start)
  return {
    maxTemp: `${maxTemp.toFixed(1)}℃`,
    minTemp: `${minTemp.toFixed(1)}℃`,
    hold: `${duration.toFixed(1)} min`,
    durationLabel: phase?.durationLabel || '阶段时长',
    peakPress: `${peakPress.toFixed(2)} MPa`,
    vacuum: `${vacuum.toFixed(2)} MPa`
  }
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

function parseCurveParams(raw) {
  if (!raw) return {}
  if (typeof raw === 'object') return raw
  try {
    const parsed = JSON.parse(String(raw))
    return parsed && typeof parsed === 'object' ? parsed : {}
  } catch {
    return {}
  }
}

function formatKpa(v) {
  const n = Number(v)
  if (!Number.isFinite(n)) return String(v)
  const kpa = Math.abs(n) <= 1 ? Math.round(n * 1000) : n
  return `${kpa}Kpa`
}

function formatDurationText(from, to) {
  const a = Date.parse(from)
  const b = Date.parse(to)
  if (!Number.isFinite(a) || !Number.isFinite(b) || b < a) return '-'
  const sec = Math.round((b - a) / 1000)
  const m = Math.floor(sec / 60)
  const s = sec % 60
  return `${m}分钟${String(s).padStart(2, '0')}秒`
}

function curveDeviceLoads(row) {
  const deviceId = row?.deviceId
  const deviceNo = String(row?.deviceNo || '').trim()
  return (list.value || [])
    .filter((x) => {
      if (deviceId && x?.deviceId === deviceId) return true
      return !deviceId && deviceNo && String(x?.deviceNo || '').trim() === deviceNo
    })
    .filter((x) => x?.sterStartedAt || x?.finishedAt)
    .sort((a, b) => Date.parse(a.sterStartedAt || a.startedAt || 0) - Date.parse(b.sterStartedAt || b.startedAt || 0))
}

function isCurveTestPack(it) {
  const cat = String(it?.packCategory || '').trim()
  return cat === 'test_bd' || cat === 'test_pcd' || cat === 'test_bio'
}

function onCurveClosed() {
  curveRow.value = null
  curveItems.value = []
  curveItemsLoading.value = false
  curvePhase.value = '保温'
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

function isReviewedLoad(row) {
  return String(row?.reviewStatus || '').trim().toLowerCase() === 'reviewed' || !!row?.reviewedAt
}

function isStoredLoad(row) {
  return String(row?.storeStatus || '').trim().toLowerCase() === 'stored' || !!row?.storedAt
}

function isCountedLoad(row) {
  return String(row?.countStatus || '').trim().toLowerCase() === 'counted' || !!row?.countedAt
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
  const task = resolveTask(row)
  if (isSterCount.value && isStoredLoad(row)) {
    const counted = isCountedLoad(row)
    return {
      ...row,
      taskStatus: counted ? '已审核' : '未审核',
      taskTone: counted ? 'reviewed' : 'store',
      actionLabel: counted ? '查看' : '修改',
      actionTone: 'primary',
      actionMode: 'load',
      packCount: items.length,
      hasImplant,
      urgent,
      items
    }
  }
  if (isSterStore.value && isReviewedLoad(row)) {
    const stored = isStoredLoad(row)
    return {
      ...row,
      taskStatus: stored ? '已入库' : '未入库',
      taskTone: stored ? 'reviewed' : 'store',
      actionLabel: '查看',
      actionTone: 'primary',
      actionMode: 'load',
      packCount: items.length,
      hasImplant,
      urgent,
      items
    }
  }
  if (!isMonitorReview.value && !isSterStore.value && !isSterCount.value
      && (task.taskStatus === '冷却中' || task.taskStatus === '待监测复核' || task.taskStatus === '生物监测待结果')) {
    return {
      ...row,
      ...task,
      taskStatus: '待复核',
      taskTone: 'review',
      actionLabel: '查看',
      actionTone: 'primary',
      actionMode: 'load',
      packCount: items.length,
      hasImplant,
      urgent,
      items
    }
  }
  return {
    ...row,
    ...task,
    packCount: items.length,
    hasImplant,
    urgent,
    items
  }
}

function isCountedBill(row) {
  const status = String(row?.billStatus || '').trim().toLowerCase()
  return status === 'counted' || status === 'submitted'
}

function mapCountBill(row) {
  const counted = isCountedBill(row)
  const qty = Number(row?.qty)
  const countedQty = Number(row?.countedQty)
  const pendingQty = Number(row?.pendingQty)
  const profitLossQty = Number(row?.profitLossQty)
  return {
    ...row,
    qty: Number.isFinite(qty) ? qty : 0,
    countedQty: row?.countedQty == null ? null : (Number.isFinite(countedQty) ? countedQty : 0),
    pendingQty: row?.pendingQty == null ? null : (Number.isFinite(pendingQty) ? pendingQty : 0),
    profitLossQty: row?.profitLossQty == null ? null : (Number.isFinite(profitLossQty) ? profitLossQty : 0),
    taskStatus: counted ? '已审核' : '未审核',
    taskTone: counted ? 'reviewed' : 'store',
    actionLabel: counted ? '查看' : '修改',
    actionTone: 'primary',
    actionMode: counted ? 'view' : 'edit'
  }
}

function isCountItemFilled(item) {
  return Number(item?.countQty) > 0 || Number(item?.countedFlag) === 1
}

function countItemStats(items) {
  const rows = Array.isArray(items) ? items : []
  const countedRows = rows.filter((item) => isCountItemFilled(item))
  const countedQty = countedRows.length
  const profitLossQty = countedRows.reduce((sum, item) => {
    const stockQty = item?.qty == null ? 1 : Number(item.qty)
    const countQty = item?.countQty == null ? 0 : Number(item.countQty)
    return sum + (countQty - stockQty)
  }, 0)
  return {
    qty: rows.length,
    countedQty,
    pendingQty: Math.max(0, rows.length - countedQty),
    profitLossQty
  }
}

async function fillCountBillStats(rows) {
  const listRows = rows || []
  await Promise.all(listRows.map(async (row) => {
    if (!row?.id) return
    if (row.countedQty != null && row.pendingQty != null && row.profitLossQty != null) return
    try {
      const res = await http.get('/stock-count/' + row.id, { silent: true })
      Object.assign(row, countItemStats(res?.data?.items))
    } catch {
      /* 列表统计失败时保持原值 */
    }
  }))
}

async function exportCountBill(row) {
  if (!row?.id) return
  actionSavingId.value = row.id
  try {
    const res = await http.get('/stock-count/' + row.id)
    const bill = res?.data?.bill || row
    const items = Array.isArray(res?.data?.items) ? res.data.items : []
    const header = ['加急', '感染', '包编码', '包名称', '库存数量', '盘点数量', '包类别', '科室', '包条码']
    const aoa = [
      isDeptCount.value
        ? ['单号', bill.billNo || row.billNo || '', '科室', bill.deptName || row.deptName || '', '', '']
        : ['单号', bill.billNo || row.billNo || '', '仓库', bill.warehouseName || row.warehouseName || '', '盘点科室', bill.deptName || row.deptName || ''],
      ['盘点状态', isCountedBill(bill) ? '已审核' : '未审核', '数量', items.length, '已盘点', items.filter((item) => Number(item?.countQty) > 0).length, '未盘点', items.filter((item) => !(Number(item?.countQty) > 0)).length],
      [],
      header,
      ...items.map((item) => [
        Number(item.urgentFlag) === 1 ? '是' : '否',
        Number(item.infectFlag) === 1 ? '是' : '否',
        item.templateCode || '',
        item.templateName || '',
        item.qty == null ? 1 : item.qty,
        item.countQty == null ? 0 : item.countQty,
        formatCountPackCategory(item.packCategory),
        item.deptName || '',
        item.barcode || ''
      ])
    ]
    const ws = XLSX.utils.aoa_to_sheet(aoa)
    ws['!cols'] = header.map(() => ({ wch: 14 }))
    const wb = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(wb, ws, '盘点明细')
    XLSX.writeFile(wb, `${bill.billNo || row.billNo || '盘点单'}.xlsx`)
    ElMessage.success('盘点单已导出')
  } catch (e) {
    ElMessage.error(e?.message || '盘点单导出失败')
  } finally {
    actionSavingId.value = ''
  }
}

async function reload() {
  listLoading.value = true
  try {
    if (isSterCount.value) {
      const res = await http.get('/stock-count', { params: { page: 1, size: 200, kind: isDeptCount.value ? 'dept' : 'warehouse' } })
      const rows = (res?.data?.records || []).map(mapCountBill)
      await fillCountBillStats(rows)
      list.value = rows
      return
    }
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
    ElMessage.error(e?.message || (isDeptCount.value ? '科室盘点加载失败' : (isSterCount.value ? '库存盘点加载失败' : '灭菌登记加载失败')))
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

async function openCurveDialog(row) {
  curveRow.value = row
  curveItems.value = Array.isArray(row?.items) ? row.items : []
  curvePhase.value = '保温'
  curveVisible.value = true
  if (!row?.id || curveItems.value.length) return
  curveItemsLoading.value = true
  try {
    const res = await http.get('/ster/' + row.id + '/items')
    if (curveRow.value?.id === row.id) {
      curveItems.value = Array.isArray(res?.data) ? res.data : []
    }
  } catch {
    if (curveRow.value?.id === row.id) curveItems.value = []
  } finally {
    if (curveRow.value?.id === row.id) curveItemsLoading.value = false
  }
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

async function loadStoreWarehouses() {
  try {
    const res = await http.get('/md/warehouses', { params: { size: 200 } })
    storeWarehouses.value = res?.data?.records || []
  } catch {
    storeWarehouses.value = []
  }
}

async function storeLoad(row) {
  if (!row?.id) return
  storeRow.value = row
  storeWarehouseId.value = ''
  storeVisible.value = true
  await loadStoreWarehouses()
}

function resetStoreForm() {
  storeRow.value = null
  storeWarehouseId.value = ''
}

async function confirmStore() {
  const row = storeRow.value
  if (!row?.id) return
  if (!storeWarehouseId.value) {
    ElMessage.warning('请选择仓库')
    return
  }
  actionSavingId.value = row.id
  try {
    await http.post('/ster/' + row.id + '/store', { warehouseId: storeWarehouseId.value })
    ElMessage.success('入库完成')
    storeVisible.value = false
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '入库失败')
  } finally {
    actionSavingId.value = ''
  }
}

function onCountOrSterAction(row) {
  if (!isSterCount.value) {
    onAction(row)
    return
  }
  if (row?.taskStatus === '未审核') {
    openCountEdit(row)
    return
  }
  openCountView(row)
}

function selectedCountBills() {
  return (selectedRows.value || []).filter((row) => row?.id)
}

async function auditCountBills() {
  const rows = selectedCountBills()
  if (!rows.length) {
    ElMessage.warning('请先勾选盘点单')
    return
  }
  const pending = rows.filter((row) => row.taskStatus === '未审核')
  if (!pending.length) {
    ElMessage.warning('请勾选未审核盘点单')
    return
  }
  try {
    await ElMessageBox.confirm(`确认审核选中的 ${pending.length} 张盘点单？`, '审核确认', {
      type: 'warning',
      confirmButtonText: '审核',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    for (const row of pending) {
      await http.post('/stock-count/' + row.id + '/submit')
    }
    ElMessage.success('盘点单已审核')
    await reload()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '盘点单审核失败')
  }
}

async function handleCountProfitLoss() {
  const rows = selectedCountBills()
  if (!rows.length) {
    ElMessage.warning('请先勾选盘点单')
    return
  }
  const audited = rows.filter((row) => row.taskStatus === '已审核')
  if (!audited.length) {
    ElMessage.warning('请勾选已审核盘点单')
    return
  }
  const unfinished = audited.filter((row) => Number(row.pendingQty) > 0)
  if (unfinished.length) {
    ElMessage.warning('仍有未盘点明细，不能做盈亏处理')
    return
  }
  const done = audited.filter((row) => String(row.profitLossStatus || '') === 'done')
  if (done.length === audited.length) {
    ElMessage.warning('所选盘点单已做盈亏处理')
    return
  }
  const targets = audited.filter((row) => String(row.profitLossStatus || '') !== 'done')
  const lossText = targets.map((row) => `${row.billNo || ''}（盈亏数量 ${row.profitLossQty ?? 0}）`).join('、')
  try {
    await ElMessageBox.confirm(`确认对以下盘点单做盈亏处理？${lossText}`, '盈亏处理', {
      type: 'warning',
      confirmButtonText: '处理',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    for (const row of targets) {
      await http.post('/stock-count/' + row.id + '/adjust')
    }
    ElMessage.success('盈亏处理完成')
    await reload()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '盈亏处理失败')
  }
}

async function deleteCountBill(row) {
  if (!row?.id) return
  try {
    await ElMessageBox.confirm(`确认删除盘点单「${row.billNo || ''}」？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  actionSavingId.value = row.id
  try {
    await http.post('/stock-count/' + row.id + '/delete', {}, { silent: true })
    ElMessage.success('盘点单已删除')
    await reload()
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '盘点单删除失败')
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

function createCountForm() {
  return {
    billNo: '',
    warehouseId: '',
    deptId: '',
    qty: 0,
    senderId: '',
    receiverId: '',
    remark: '',
    packCode: '',
    taskStatus: '未审核'
  }
}

function currentStaffId() {
  try {
    const s = JSON.parse(localStorage.getItem('cssd_staff') || '{}')
    return s?.staffId || s?.id || ''
  } catch {
    return ''
  }
}

function formatCountPackCategory(v) {
  const s = String(v || '').trim()
  return countPackCategoryMap[s] || s || ''
}

function stockCountQty(v, fallback = 1) {
  const n = Number(v)
  return Number.isFinite(n) && n >= 0 ? n : fallback
}

function isCountFilled(pack) {
  return stockCountQty(pack?.countQty, 0) > 0
}

function markCountFilled(row) {
  if (!row || countViewOnly.value) return
  row.countQty = stockCountQty(row.countQty, 0)
  row.counted = row.countQty > 0
  syncCountQty()
}

function startCountQtyEdit(row) {
  if (countViewOnly.value || !row?.id) return
  countQtyEditId.value = row.id
  selectCountPack(row.id)
  nextTick(() => {
    const input = countQtyInputRef.value
    input?.focus?.()
    input?.$el?.querySelector?.('input')?.focus?.()
    input?.$el?.querySelector?.('input')?.select?.()
  })
}

function finishCountQtyEdit(row) {
  if (!row || countViewOnly.value) {
    countQtyEditId.value = ''
    return
  }
  row.countQty = stockCountQty(row.countQty, 0)
  row.counted = row.countQty > 0
  syncCountQty()
  if (countQtyEditId.value === row?.id) countQtyEditId.value = ''
}

function syncCountQty() {
  countForm.value.qty = (countPacks.value || []).reduce((sum, pack) => sum + stockCountQty(pack.countQty, 0), 0)
}

const countDoneQty = computed(() => (countPacks.value || []).filter((pack) => isCountFilled(pack)).length)
const countPendingQty = computed(() => Math.max(0, (countPacks.value || []).length - countDoneQty.value))

async function loadCountMasters() {
  try {
    const [deptRes, staffRes, whRes] = await Promise.all([
      http.get('/md/depts', { params: { size: 200 } }),
      http.get('/md/staffs', { params: { size: 200 } }),
      http.get('/md/warehouses', { params: { size: 200 } })
    ])
    countDepts.value = deptRes?.data?.records || []
    countStaffs.value = staffRes?.data?.records || []
    countWarehouses.value = whRes?.data?.records || []
  } catch {
    countDepts.value = []
    countStaffs.value = []
    countWarehouses.value = []
  }
}

async function allocCountBillNo() {
  try {
    const res = await http.get('/stock-count/next-bill-no', { silent: true })
    const no = res?.data
    if (no && typeof no === 'string') return no
  } catch { /* 后端未就绪时本地生成 */ }
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `PD-${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}${String(Date.now()).slice(-4)}`
}

async function openCountDialog() {
  countViewOnly.value = false
  countEditId.value = ''
  countForm.value = createCountForm()
  countForm.value.senderId = currentStaffId()
  countForm.value.billNo = await allocCountBillNo()
  countPacks.value = []
  countActivePackId.value = ''
  countVisible.value = true
  await loadCountMasters()
  await nextTick()
  focusCountPackCode()
}

async function openCountEdit(row) {
  await openCountBill(row, false)
}

async function openCountView(row) {
  await openCountBill(row, true)
}

async function openCountBill(row, viewOnly) {
  if (!row?.id) return
  countViewOnly.value = !!viewOnly
  countEditId.value = viewOnly ? '' : row.id
  countForm.value = createCountForm()
  countPacks.value = []
  countActivePackId.value = ''
  countVisible.value = true
  await loadCountMasters()
  try {
    const res = await http.get('/stock-count/' + row.id)
    const bill = res?.data?.bill || row
    const items = Array.isArray(res?.data?.items) ? res.data.items : []
    countForm.value = {
      billNo: bill.billNo || '',
      warehouseId: bill.warehouseId || '',
      deptId: bill.deptId || '',
      qty: bill.qty == null ? items.length : bill.qty,
      senderId: bill.senderId || '',
      receiverId: bill.receiverId || '',
      remark: bill.remark || '',
      packCode: '',
      taskStatus: isCountedBill(bill) ? '已审核' : '未审核'
    }
    if (bill.warehouseId && !(countWarehouses.value || []).some((w) => w.id === bill.warehouseId)) {
      countWarehouses.value = [
        { id: bill.warehouseId, warehouseCode: bill.warehouseCode, warehouseName: bill.warehouseName },
        ...(countWarehouses.value || [])
      ]
    }
    const packs = []
    for (const item of items) {
      packs.push({
        id: item.instanceId || item.id,
        barcode: item.barcode || '',
        code: item.templateCode || item.barcode || '',
        name: item.templateName || '',
        qty: stockCountQty(item.qty, 1),
        countQty: stockCountQty(item.countQty, 0),
        counted: stockCountQty(item.countQty, 0) > 0,
        category: formatCountPackCategory(item.packCategory),
        dept: item.deptName || '',
        urgent: Number(item.urgentFlag) === 1,
        infect: Number(item.infectFlag) === 1,
        products: item.instanceId ? await loadCountPackProducts(item.instanceId) : []
      })
    }
    countPacks.value = packs
    countActivePackId.value = packs[0]?.id || ''
  } catch (e) {
    ElMessage.error(e?.message || '盘点单加载失败')
  }
}

function resetCountForm() {
  stopCountSplitDrag()
  countViewOnly.value = false
  countEditId.value = ''
  countForm.value = createCountForm()
  countPacks.value = []
  countActivePackId.value = ''
  countQtyEditId.value = ''
  countPickerVisible.value = false
  countPickerRows.value = []
  countPickerSelected.value = []
  countPackLoading.value = false
  countSaving.value = false
}

function focusCountPackCode() {
  nextTick(() => countPackCodeRef.value?.focus?.())
}

function layoutCountTables() {
  nextTick(() => {
    countPackTableRef.value?.doLayout?.()
    countProductTableRef.value?.doLayout?.()
  })
}

let countSplitStartX = 0
let countSplitStartW = 572

function stopCountSplitDrag() {
  if (!countSplitDragging.value) return
  countSplitDragging.value = false
  document.removeEventListener('mousemove', onCountSplitMove)
  document.removeEventListener('mouseup', stopCountSplitDrag)
  document.body.style.cursor = ''
  document.body.style.userSelect = ''
  layoutCountTables()
}

function onCountSplitMove(e) {
  if (!countSplitDragging.value) return
  const wrap = countSplitRef.value
  if (!wrap) return
  const total = wrap.clientWidth
  const minL = 280
  const minR = 360
  const handle = 6
  const maxL = Math.max(minL, total - minR - handle)
  const next = Math.min(maxL, Math.max(minL, countSplitStartW + (e.clientX - countSplitStartX)))
  countLeftWidth.value = next
  layoutCountTables()
}

function onCountSplitDown(e) {
  countSplitDragging.value = true
  countSplitStartX = e.clientX
  countSplitStartW = countLeftWidth.value
  document.addEventListener('mousemove', onCountSplitMove)
  document.addEventListener('mouseup', stopCountSplitDrag)
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
}

function layoutLinkedTables() {
  nextTick(() => {
    linkedTableRef.value?.doLayout?.()
    linkedProductTableRef.value?.doLayout?.()
  })
}

let linkedSplitStartX = 0
let linkedSplitStartW = 520

function stopLinkedSplitDrag() {
  if (!linkedSplitDragging.value) return
  linkedSplitDragging.value = false
  document.removeEventListener('mousemove', onLinkedSplitMove)
  document.removeEventListener('mouseup', stopLinkedSplitDrag)
  document.body.style.cursor = ''
  document.body.style.userSelect = ''
  layoutLinkedTables()
}

function onLinkedSplitMove(e) {
  if (!linkedSplitDragging.value) return
  const wrap = linkedSplitRef.value
  if (!wrap) return
  const total = wrap.clientWidth
  const minL = 280
  const minR = 360
  const handle = 6
  const maxL = Math.max(minL, total - minR - handle)
  const next = Math.min(maxL, Math.max(minL, linkedSplitStartW + (e.clientX - linkedSplitStartX)))
  linkedLeftWidth.value = next
  layoutLinkedTables()
}

function onLinkedSplitDown(e) {
  linkedSplitDragging.value = true
  linkedSplitStartX = e.clientX
  linkedSplitStartW = linkedLeftWidth.value
  document.addEventListener('mousemove', onLinkedSplitMove)
  document.addEventListener('mouseup', stopLinkedSplitDrag)
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
}

function onCountPackRowClick(row) {
  if (!row?.id) return
  selectCountPack(row.id)
}

async function selectCountPack(id) {
  countActivePackId.value = id || ''
  const pack = (countPacks.value || []).find((x) => x.id === id)
  if (pack && !Array.isArray(pack.products)) {
    pack.products = await loadCountPackProducts(pack.id)
  }
  nextTick(() => countPackTableRef.value?.setCurrentRow?.(pack || null))
}

function removeCountPack(id) {
  countPacks.value = (countPacks.value || []).filter((x) => x.id !== id)
  if (countActivePackId.value === id) {
    const nextId = countPacks.value[0]?.id || ''
    if (nextId) selectCountPack(nextId)
    else {
      countActivePackId.value = ''
      nextTick(() => countPackTableRef.value?.setCurrentRow?.(null))
    }
  }
  syncCountQty()
}

async function loadCountPackProducts(packId) {
  try {
    const res = await http.get('/pack/' + packId + '/items')
    return Array.isArray(res?.data) ? res.data : []
  } catch {
    return []
  }
}

async function appendCountPack(inst) {
  if (!inst?.id) return
  const existed = countPacks.value.find((x) => x.id === inst.id || x.barcode === inst.barcode)
  if (existed) {
    selectCountPack(existed.id)
    ElMessage.warning(`包「${inst.barcode || inst.templateCode}」已在列表中`)
    return
  }
  const status = String(inst.status || '')
  if (isDeptCount.value) {
    if (status !== 'received' || !inst.locDeptId) {
      ElMessage.warning('仅科室二级库在库包可盘点')
      return
    }
    if (countForm.value.deptId && inst.locDeptId !== countForm.value.deptId) {
      ElMessage.warning('只能盘点当前科室的库存包')
      return
    }
  } else {
    if (status !== 'stored' && status !== 'released') {
      ElMessage.warning('仅在库包可盘点')
      return
    }
    if (countForm.value.warehouseId && inst.warehouseId && inst.warehouseId !== countForm.value.warehouseId) {
      ElMessage.warning('只能盘点当前仓库的库存包')
      return
    }
  }
  const pack = {
    id: inst.id,
    barcode: inst.barcode || '',
    code: inst.templateCode || inst.barcode || '',
    name: inst.templateName || '',
    qty: 1,
    countQty: 0,
    counted: false,
    category: formatCountPackCategory(inst.packCategory),
    dept: isDeptCount.value ? (inst.locDeptName || inst.ownerDeptName || '') : (inst.ownerDeptName || inst.locDeptName || ''),
    urgent: Number(inst.urgentFlag) === 1,
    infect: false,
    products: await loadCountPackProducts(inst.id)
  }
  countPacks.value = [...countPacks.value, pack]
  if (isDeptCount.value) {
    if (inst.locDeptId && !countForm.value.deptId) countForm.value.deptId = inst.locDeptId
  } else if (inst.ownerDeptId && !countForm.value.deptId) {
    countForm.value.deptId = inst.ownerDeptId
  }
  selectCountPack(pack.id)
  syncCountQty()
}

function matchCountPacksByScan(code) {
  const lower = String(code || '').trim().toLowerCase()
  if (!lower) return []
  const packs = countPacks.value || []
  const byBarcode = packs.filter((p) => String(p.barcode || '').toLowerCase() === lower)
  if (byBarcode.length) return byBarcode
  return packs.filter((p) => String(p.code || '').toLowerCase() === lower)
}

async function applyCountPackByCode() {
  const code = String(countForm.value.packCode || '').trim()
  if (!code || countPackLoading.value) return
  if (!(countPacks.value || []).length) {
    ElMessage.warning('请先盘点初始化，再扫码盘点')
    return
  }
  const matched = matchCountPacksByScan(code)
  if (!matched.length) {
    ElMessage.warning(`当前盘点单中未找到「${code}」`)
    countForm.value.packCode = ''
    focusCountPackCode()
    return
  }
  const pack = matched.find((p) => !isCountFilled(p)) || null
  if (!pack) {
    ElMessage.warning(`「${code}」已盘点，不能重复扫描`)
    countForm.value.packCode = ''
    focusCountPackCode()
    return
  }
  pack.countQty = stockCountQty(pack.countQty, 0) + 1
  pack.counted = true
  selectCountPack(pack.id)
  syncCountQty()
  countForm.value.packCode = ''
  focusCountPackCode()
}

async function loadWarehouseStock(warehouseId) {
  const rows = []
  for (const status of ['stored', 'released']) {
    let pageNo = 1
    while (pageNo <= 20) {
      const res = await http.get('/instances', { params: { page: pageNo, size: 200, status, warehouseId } })
      const rec = res?.data?.records || []
      rows.push(...rec)
      if (rec.length < 200) break
      pageNo += 1
    }
  }
  return rows.filter((row) => !warehouseId || !row.warehouseId || row.warehouseId === warehouseId)
}

async function loadDeptStock(deptId) {
  let rows = []
  try {
    rows = (await http.get('/dept/stock'))?.data || []
  } catch {
    let pageNo = 1
    while (pageNo <= 20) {
      const res = await http.get('/instances', { params: { page: pageNo, size: 200, status: 'received' } })
      const rec = res?.data?.records || []
      rows.push(...rec)
      if (rec.length < 200) break
      pageNo += 1
    }
  }
  return (Array.isArray(rows) ? rows : []).filter((row) => {
    if (String(row?.status || '') !== 'received' || !row?.locDeptId) return false
    return !deptId || row.locDeptId === deptId
  })
}

async function initCountStock() {
  if (isDeptCount.value) {
    if (!countForm.value.deptId) {
      ElMessage.warning('请先选择科室')
      return
    }
  } else if (!countForm.value.warehouseId) {
    ElMessage.warning('请先选择仓库')
    return
  }
  if ((countPacks.value || []).length) {
    try {
      await ElMessageBox.confirm(
        isDeptCount.value ? '盘点初始化将重新载入该科室全部库存，是否继续？' : '盘点初始化将重新载入该仓库全部库存，是否继续？',
        '盘点初始化',
        {
          type: 'warning',
          confirmButtonText: '确定',
          cancelButtonText: '取消'
        }
      )
    } catch {
      return
    }
  }
  countInitLoading.value = true
  try {
    const stock = isDeptCount.value
      ? await loadDeptStock(countForm.value.deptId)
      : await loadWarehouseStock(countForm.value.warehouseId)
    const packs = stock.filter((inst) => inst?.id).map((inst) => ({
      id: inst.id,
      barcode: inst.barcode || '',
      code: inst.templateCode || inst.barcode || '',
      name: inst.templateName || '',
      qty: 1,
      countQty: 0,
      counted: false,
      category: formatCountPackCategory(inst.packCategory),
      dept: isDeptCount.value ? (inst.locDeptName || inst.ownerDeptName || '') : (inst.ownerDeptName || inst.locDeptName || ''),
      urgent: Number(inst.urgentFlag) === 1,
      infect: false,
      products: null
    }))
    countPacks.value = packs
    countActivePackId.value = packs[0]?.id || ''
    if (packs[0]?.id) await selectCountPack(packs[0].id)
    syncCountQty()
    layoutCountTables()
    if (!packs.length) ElMessage.warning(isDeptCount.value ? '该科室暂无库存' : '该仓库暂无库存')
    else ElMessage.success(`已载入 ${packs.length} 个库存包`)
  } catch (e) {
    ElMessage.error(e?.message || '盘点初始化失败')
  } finally {
    countInitLoading.value = false
  }
}

async function openCountPackPicker() {
  if (isDeptCount.value && !countForm.value.deptId) {
    ElMessage.warning('请先选择科室')
    return
  }
  countPickerVisible.value = true
  countPickerLoading.value = true
  countPickerSelected.value = []
  try {
    const linked = new Set((countPacks.value || []).map((x) => x.id))
    const seen = new Set()
    let rows = []
    if (isDeptCount.value) {
      rows = await loadDeptStock(countForm.value.deptId)
    } else {
      const warehouseId = countForm.value.warehouseId || undefined
      const [storedRes, releasedRes] = await Promise.all([
        http.get('/instances', { params: { page: 1, size: 200, status: 'stored', warehouseId } }),
        http.get('/instances', { params: { page: 1, size: 200, status: 'released', warehouseId } })
      ])
      rows = [...(storedRes?.data?.records || []), ...(releasedRes?.data?.records || [])].filter((row) => {
        if (warehouseId && row.warehouseId && row.warehouseId !== warehouseId) return false
        return true
      })
    }
    countPickerRows.value = rows.filter((row) => {
      if (!row?.id || seen.has(row.id) || linked.has(row.id)) return false
      seen.add(row.id)
      return true
    })
  } catch (e) {
    countPickerRows.value = []
    ElMessage.error(e?.message || '在库包加载失败')
  } finally {
    countPickerLoading.value = false
  }
}

function onCountPickerChange(rows) {
  countPickerSelected.value = rows || []
}

async function confirmCountPicker() {
  for (const row of countPickerSelected.value || []) {
    await appendCountPack(row)
  }
  countPickerVisible.value = false
}

async function saveCountBill() {
  if (isDeptCount.value) {
    if (!countForm.value.deptId) {
      ElMessage.warning('请选择科室')
      return
    }
  } else if (!countForm.value.warehouseId) {
    ElMessage.warning('请选择仓库')
    return
  }
  countSaving.value = true
  try {
    await http.post('/stock-count', {
      id: countEditId.value || undefined,
      billNo: countForm.value.billNo,
      countKind: isDeptCount.value ? 'dept' : 'warehouse',
      warehouseId: isDeptCount.value ? undefined : countForm.value.warehouseId,
      deptId: countForm.value.deptId,
      senderId: countForm.value.senderId,
      receiverId: countForm.value.receiverId,
      remark: countForm.value.remark,
      items: (countPacks.value || []).map((p) => ({
        instanceId: p.id,
        barcode: p.barcode,
        urgent: !!p.urgent,
        infect: !!p.infect,
        qty: stockCountQty(p.qty, 1),
        countQty: stockCountQty(p.countQty, 0),
        counted: isCountFilled(p)
      }))
    })
    ElMessage.success('盘点单已保存')
    countVisible.value = false
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '盘点单保存失败')
  } finally {
    countSaving.value = false
  }
}

onMounted(reload)
onBeforeUnmount(() => {
  stopCountSplitDrag()
  stopLinkedSplitDrag()
})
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
.ster-panel :deep(.add-item-dialog.ster-store-dialog.el-dialog) {
  width: min(420px, 92%) !important;
  max-width: 420px !important;
  height: auto !important;
  margin: 0 auto !important;
  display: flex !important;
  flex-direction: column !important;
}
.ster-store-body {
  padding: 16px 16px 4px;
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
.ster-status-tag--store {
  color: #1d4ed8 !important;
  background: #dbeafe !important;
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
  width: min(1480px, 98%) !important;
  max-width: 1480px !important;
  max-height: calc(100% - 8px) !important;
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
.ster-panel :deep(.ster-curve-dialog .el-dialog__body) {
  min-height: 0;
  overflow: auto;
}
.ster-curve-body {
  padding: 14px 20px 10px;
  background: #fff;
}
.ster-curve-layout {
  display: flex;
  align-items: stretch;
  gap: 16px;
}
.ster-curve-left {
  flex: 1 1 62%;
  min-width: 0;
}
.ster-curve-right {
  flex: 0 0 430px;
  width: 430px;
  min-width: 360px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding: 10px 12px 8px;
  border: 1px solid #dbe4ee;
  border-radius: 6px;
  background: #fbfdff;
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
.ster-curve-legend {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 14px;
  padding: 0 4px 8px;
  color: #475569;
  font-size: 12px;
}
.ster-curve-legend span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.ster-curve-legend-line {
  display: inline-block;
  width: 18px;
  height: 3px;
  border-radius: 2px;
}
.ster-curve-legend-line--temp { background: #ef4444; }
.ster-curve-legend-line--press { background: #3b82f6; }
.ster-curve-legend-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.ster-curve-chart {
  height: 300px;
  overflow: hidden;
  background: #fff;
}
.ster-curve-load-types {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px 10px;
  color: #1f2a37;
  font-size: 13px;
}
.ster-curve-right-label {
  color: #334155;
  font-size: 13px;
  line-height: 1.5;
}
.ster-curve-right-label b { font-weight: 700; color: #0f172a; }
.ster-curve-check {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #64748b;
}
.ster-curve-check::before {
  content: '';
  width: 12px;
  height: 12px;
  border: 1px solid #94a3b8;
  border-radius: 2px;
  background: #fff;
}
.ster-curve-check.is-on { color: #1f2a37; }
.ster-curve-check.is-on::before {
  border-color: #2563eb;
  background: #2563eb;
  box-shadow: inset 0 0 0 2px #fff;
}
.ster-curve-record {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.ster-curve-record-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}
.ster-curve-record-block {
  min-width: 0;
}
.ster-curve-result-opts {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 12px;
  margin: 2px 0 6px;
  color: #64748b;
  font-size: 12px;
}
.ster-curve-result-opts span::before {
  content: '○';
  margin-right: 4px;
}
.ster-curve-result-opts span.is-on {
  color: #0f172a;
  font-weight: 700;
}
.ster-curve-result-opts span.is-on::before { content: '●'; }
.ster-curve-result-opts em {
  font-style: normal;
  color: #475569;
}
.ster-curve-paste {
  min-height: 72px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px dashed #94a3b8;
  border-radius: 4px;
  background: #fff;
  color: #94a3b8;
  font-size: 12px;
}
.ster-curve-paste--bio { min-height: 92px; }
.ster-curve-pack-hd {
  color: #1f2a37;
  font-size: 13px;
}
.ster-curve-pack-hd b { font-weight: 700; }
.ster-curve-pack-wrap {
  flex: 1 1 auto;
  min-height: 140px;
  overflow: auto;
  border: 1px solid #dbe4ee;
  background: #fff;
}
.ster-curve-pack-table {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
  font-size: 12px;
}
.ster-curve-pack-table th,
.ster-curve-pack-table td {
  border: 1px solid #e5edf5;
  padding: 5px 6px;
  text-align: left;
  color: #334155;
}
.ster-curve-pack-table th {
  background: #f1f5f9;
  color: #475569;
  font-weight: 600;
  text-align: center;
}
.ster-curve-pack-table td:nth-child(even) {
  width: 52px;
  text-align: center;
}
.ster-curve-pack-empty {
  text-align: center !important;
  color: #94a3b8;
  padding: 16px 8px !important;
}
@media (max-width: 1280px) {
  .ster-curve-layout { flex-direction: column; }
  .ster-curve-right {
    flex: 1 1 auto;
    width: auto;
    min-width: 0;
  }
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
.ster-curve-phases button {
  text-align: center;
  padding: 7px 0;
  border: 0;
  border-radius: 4px;
  background: #eef2f7;
  color: #94a3b8;
  font-size: 13px;
  cursor: pointer;
}
.ster-curve-phases button:hover {
  color: #334155;
  background: #e2e8f0;
}
.ster-curve-phases button.is-active {
  background: #3b82f6;
  color: #fff;
  font-weight: 700;
}
.ster-curve-phases button.is-active:hover {
  background: #2563eb;
  color: #fff;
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
.ster-create-dialog .bill-split-body {
  align-items: stretch;
  gap: 0;
}
.ster-create-dialog .bill-split-body .pack-cfg-tree-pane--bill {
  max-width: none;
  height: auto;
  align-self: stretch;
  min-height: 0;
}
.ster-create-dialog .bill-split-body .pack-cfg-main {
  height: auto;
  align-self: stretch;
  min-height: 0;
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
.ster-count-dialog .add-form-grid--row {
  display: flex;
  flex-wrap: nowrap;
  align-items: center;
}
.ster-count-dialog .add-form-grid--row :deep(.el-form-item) {
  margin: 2px 8px 2px 0;
  flex: 0 0 auto;
}
.ster-count-dialog .add-form-grid--row :deep(.el-form-item__label) {
  width: auto !important;
  padding-right: 6px;
}
.ster-count-dialog .add-form-grid :deep(.add-field--bill.el-input) { width: 184px; }
.ster-count-dialog .add-form-grid :deep(.add-field--dept.el-select) { width: 132px; }
.ster-count-dialog .add-form-grid :deep(.add-field--staff.el-select) { width: 120px; }
.ster-count-dialog .add-form-grid :deep(.add-field--qty.el-input-number) { width: 72px; }
.ster-count-dialog .add-form-grid :deep(.add-field-remark.el-input) { width: 140px; }
.ster-count-dialog .add-form-grid--row :deep(.add-field--emph .el-select__selected-item:not(.is-transparent)),
.ster-count-dialog .add-form-grid--row :deep(.add-field--emph .el-input__inner),
.ster-count-dialog .add-form-grid--row :deep(.add-field--emph.el-input-number .el-input__inner),
.ster-count-dialog .add-form-grid--row :deep(.add-field--emph.el-input-number.is-disabled .el-input__inner) {
  color: #f56c6c;
  -webkit-text-fill-color: #f56c6c;
}
.ster-count-dialog .bill-status-tag {
  min-width: 64px;
  justify-content: center;
  height: 32px;
  line-height: 30px;
}
.ster-count-dialog .add-action-label {
  font-size: 14px;
  color: #606266;
  white-space: nowrap;
}
.ster-count-dialog .count-stat-num {
  min-width: 20px;
  color: #f56c6c;
  font-size: 14px;
  font-weight: 700;
}
.ster-count-dialog .add-action-box :deep(.add-field--pack.el-input) { width: 128px; }
.ster-count-dialog .bill-detail-body {
  align-items: stretch;
  gap: 0;
}
.ster-count-dialog .pack-cfg-tree-pane--bill {
  width: 572px;
  flex: 0 0 572px;
  max-width: none;
  height: auto;
  align-self: stretch;
  min-height: 0;
}
.ster-count-dialog .pack-cfg-main {
  height: auto;
  align-self: stretch;
  min-height: 0;
}
.count-split-handle {
  flex: 0 0 6px;
  width: 6px;
  align-self: stretch;
  cursor: col-resize;
  position: relative;
  background: transparent;
}
.count-split-handle::after {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 2px;
  width: 2px;
  background: #d7dee8;
  border-radius: 1px;
}
.count-split-handle:hover::after,
.count-split-handle:active::after {
  background: #409eff;
}
.pack-cfg-tree-hd--bill,
.pack-cfg-tree-leaf {
  display: flex;
  align-items: center;
  gap: 4px;
  min-height: 32px;
  padding: 0 6px;
  box-sizing: border-box;
}
.pack-cfg-tree-hd--bill {
  flex-shrink: 0;
  background: #d6e4ff;
  color: #1f2a37;
  font-weight: 700;
  font-size: 13px;
  border-bottom: 1px solid #91caff;
}
.pack-cfg-tree-leaf {
  border-bottom: 1px solid #eef1f5;
  cursor: pointer;
  font-size: 13px;
}
.pack-cfg-tree-leaf.is-active {
  background: #e8f1ff;
}
.pack-cfg-tree-col { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.pack-cfg-tree-col--flag { width: 42px; flex: 0 0 42px; text-align: center; }
.pack-cfg-tree-col--code { width: 88px; flex: 0 0 88px; }
.pack-cfg-tree-col--name { flex: 1; min-width: 72px; }
.pack-cfg-tree-col--qty { width: 42px; flex: 0 0 42px; text-align: center; }
.pack-cfg-tree-col--cat { width: 64px; flex: 0 0 64px; }
.pack-cfg-tree-col--dept { width: 72px; flex: 0 0 72px; }
.pack-cfg-tree-col--op { width: 48px; flex: 0 0 48px; text-align: center; }
.ster-count-dialog .pack-cfg-tree-pane {
  display: flex;
  flex-direction: column;
}
.ster-count-dialog .pack-cfg-tree-pane .add-dialog-table-wrap,
.ster-count-dialog .pack-cfg-main .add-dialog-table-wrap {
  flex: 1;
  min-height: 0;
  height: 100%;
}
.ster-count-dialog .add-dialog-table-wrap :deep(.el-table) {
  height: 100% !important;
}
.ster-count-dialog .bill-detail-body .add-draft-table :deep(.el-table__header .el-table__cell) {
  height: 40px;
  padding-top: 0;
  padding-bottom: 0;
}
.ster-count-dialog .bill-detail-body .add-draft-table :deep(.el-table__body .el-table__cell) {
  height: 40px;
  padding-top: 8px;
  padding-bottom: 8px;
}
.ster-count-dialog .bill-detail-body .add-draft-table :deep(.el-table__body .cell) {
  line-height: 23px;
}
.ster-count-dialog .add-flag-check {
  height: 22px;
  margin: 0;
}
.ster-count-dialog .add-draft-table :deep(.add-flag-check .el-checkbox__label) {
  display: none;
}
.ster-count-dialog .add-draft-table :deep(.el-button.is-link) {
  height: 23px;
  padding: 0;
  line-height: 23px;
}
.ster-count-dialog .count-qty-text {
  display: inline-block;
  min-width: 72px;
  line-height: 23px;
}
.ster-count-dialog .count-qty-text.is-editable {
  cursor: pointer;
}
.ster-count-dialog .count-qty-input {
  width: 72px;
}
.ster-count-dialog .count-qty-input :deep(.el-input__wrapper) {
  padding: 0 6px;
}
.ster-count-dialog .count-qty-input :deep(.el-input__inner) {
  height: 22px;
  line-height: 22px;
  text-align: center;
}
</style>
