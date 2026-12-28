<template>
  <div class="page wash-page">
    <!-- 清洗登记 -->
    <template v-if="active === 'register'">
      <div ref="washPanelRef" class="wash-panel">
        <div class="search-box">
          <el-form :inline="true" class="search-form" @submit.prevent="searchList">
            <div class="search-row">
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
                <el-select v-model="query.deviceId" clearable filterable placeholder="全部清洗机" class="search-ctl search-ctl--bill">
                  <el-option
                    v-for="d in devices"
                    :key="d.id"
                    :label="d.deviceName || d.deviceNo || d.id"
                    :value="d.id"
                  />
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
          <el-button type="success" :disabled="!selectedDrafts.length" @click="startSelectedDrafts">开始清洗</el-button>
          <el-button :icon="Refresh" @click="reload">刷新</el-button>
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
          @closed="resetCreateForm"
        >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">{{ editingBatchId ? '修改清洗批' : '新建清洗批' }}</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="createVisible = false">关闭</button>
            </div>
          </template>
          <div class="add-dialog-main">
            <div class="add-search-box">
              <el-form :inline="true" class="add-form-grid add-form-grid--compact" @submit.prevent>
                <el-form-item label="单号">
                  <el-input v-model="form.batchNo" disabled placeholder="保存后自动生成" class="add-field add-field--bill" />
                </el-form-item>
                <el-form-item label="开始时间" required>
                  <el-date-picker
                    v-model="form.startTime"
                    type="datetime"
                    placeholder="开始时间"
                    format="YYYY-MM-DD HH:mm:ss"
                    value-format="YYYY-MM-DD HH:mm:ss"
                    :default-time="washPickerDefaultTime()"
                    class="add-field add-field--datetime"
                    @visible-change="onStartTimeVisible"
                  />
                </el-form-item>
                <el-form-item label="结束时间" required>
                  <el-date-picker
                    v-model="form.endTime"
                    type="datetime"
                    placeholder="结束时间"
                    format="YYYY-MM-DD HH:mm:ss"
                    value-format="YYYY-MM-DD HH:mm:ss"
                    :default-time="washPickerDefaultTime()"
                    class="add-field add-field--datetime"
                  />
                </el-form-item>
                <el-form-item label="清洗设备">
                  <el-select v-model="form.deviceId" filterable placeholder="请选择清洗设备" class="add-field add-field--device" @change="onDeviceChange">
                    <el-option
                      v-for="d in devices"
                      :key="d.id"
                      :label="d.deviceName || d.deviceNo || d.id"
                      :value="d.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item label="清洗程序">
                  <el-select v-model="form.programId" filterable placeholder="请选择清洗程序" class="add-field add-field--program">
                    <el-option
                      v-for="p in programs"
                      :key="p.id"
                      :label="p.programName"
                      :value="p.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item label="清洗方式">
                  <el-select v-model="form.washMode" disabled placeholder="请选择清洗方式" class="add-field add-field--mode">
                    <el-option label="机洗" value="machine" />
                    <el-option label="手工" value="hand" />
                  </el-select>
                </el-form-item>
                <div class="add-form-row-break" />
                <el-form-item label="清洗执行人">
                  <el-select v-model="form.operatorId" filterable clearable placeholder="请选择清洗执行人" class="add-field add-field--staff">
                    <el-option
                      v-for="s in staffs"
                      :key="s.id"
                      :label="s.staffName"
                      :value="s.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item label="复核人">
                  <el-select v-model="form.checkerId" filterable clearable placeholder="请选择复核人" class="add-field add-field--staff">
                    <el-option
                      v-for="s in staffs"
                      :key="s.id"
                      :label="s.staffName"
                      :value="s.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item label="清洗结果">
                  <el-select v-model="form.checkResult" clearable placeholder="请选择清洗结果" class="add-field add-field--result">
                    <el-option label="合格" value="pass" />
                    <el-option label="不合格" value="fail" />
                  </el-select>
                </el-form-item>
                <el-form-item label="消毒包">
                  <el-input v-model="form.sterilePack" clearable placeholder="消毒包" class="add-field add-field--pack" />
                </el-form-item>
                <el-form-item label="备注" class="add-form-remark">
                  <el-input v-model="form.remark" clearable placeholder="备注" class="add-field-remark" />
                </el-form-item>
              </el-form>
            </div>
            <div class="add-action-box">
              <el-button type="primary" :icon="Plus" @click="openManualPackDialog">手工新增包</el-button>
              <el-button type="primary" :icon="Plus" @click="openRefBillDialog">引用回收单</el-button>
            </div>
            <div ref="billSplitRef" class="pack-cfg-body bill-detail-body bill-split-body">
              <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill" :style="billLeftPaneStyle">
                <div class="add-dialog-table-wrap">
                  <el-table
                    ref="linkedTableRef"
                    :data="linkedPacks"
                    border
                    height="100%"
                    class="detail-table add-draft-table"
                    empty-text="请点击「手工新增包」或「引用回收单」添加"
                    highlight-current-row
                    @row-click="onLinkedPackClick"
                    @current-change="onLinkedCurrentChange"
                  >
                    <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
                    <el-table-column label="加急" width="58" align="center" header-align="center">
                      <template #default="{ row }">
                        <el-checkbox :model-value="!!row.urgent" class="add-flag-check add-flag-check--ro" disabled @click.stop />
                      </template>
                    </el-table-column>
                    <el-table-column label="感染" width="58" align="center" header-align="center">
                      <template #default="{ row }">
                        <el-checkbox :model-value="!!row.infect" class="add-flag-check add-flag-check--ro" disabled @click.stop />
                      </template>
                    </el-table-column>
                    <el-table-column prop="code" label="包编码" min-width="100" show-overflow-tooltip />
                    <el-table-column prop="name" label="包名称" min-width="120" show-overflow-tooltip />
                    <el-table-column label="包类别" min-width="100" show-overflow-tooltip>
                      <template #default="{ row }">{{ formatPackCategory(row.category) || row.category || '' }}</template>
                    </el-table-column>
                    <el-table-column prop="dept" label="科室" min-width="100" show-overflow-tooltip />
                    <el-table-column label="操作" width="70" align="center" fixed="right">
                      <template #default="{ row }">
                        <el-button type="danger" link size="small" @click.stop="removeLinkedPack(row.id)">移除</el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </div>
              </div>
              <div
                class="bill-split-handle"
                title="左右拖动调整宽度"
                @mousedown.prevent="onBillSplitDown"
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
                    <el-table-column prop="unitName" label="单位" width="70" align="center" show-overflow-tooltip />
                    <el-table-column prop="qty" label="数量" width="70" align="center" />
                    <el-table-column label="清洗状态" width="108" align="center" header-align="center">
                      <template #default="{ row }">
                        <el-select
                          v-model="row.washStatus"
                          size="small"
                          class="wash-status-select"
                          @click.stop
                        >
                          <el-option label="合格" value="合格" />
                          <el-option label="不合格" value="不合格" />
                        </el-select>
                      </template>
                    </el-table-column>
                    <el-table-column prop="riskLevel" label="风险等级" min-width="90" show-overflow-tooltip />
                    <el-table-column prop="materialName" label="材质" min-width="90" show-overflow-tooltip />
                    <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="barcode" label="器械条码" min-width="120" show-overflow-tooltip />
                    <el-table-column label="操作" width="70" align="center">
                      <template #default><span class="muted-op">—</span></template>
                    </el-table-column>
                  </el-table>
                </div>
              </div>
            </div>
          </div>
          <template #footer>
            <div class="add-dialog-ft">
              <el-button :loading="saving" @click="saveBatch('draft')">保存草稿</el-button>
              <el-button type="warning" :loading="saving" @click="saveBatch('hand')">手工登记</el-button>
              <el-button type="primary" :loading="saving" @click="saveBatch('machine')">机洗登记</el-button>
              <el-button :icon="Close" @click="createVisible = false">取消</el-button>
            </div>
          </template>
        </el-dialog>

        <!-- 手工新增包：包配置 — 未选科室，列出全部未停用包 -->
        <el-dialog
          v-model="manualPackVisible"
          destroy-on-close
          :show-close="false"
          :append-to-body="false"
          :append-to="washPanelRef || 'body'"
          :close-on-click-modal="false"
          modal-class="wash-pack-cfg-modal"
          class="add-item-dialog pack-cfg-dialog"
          @opened="loadManualPackPage"
          @closed="resetManualPackDialog"
        >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">包配置 — 未选科室</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="manualPackVisible = false">关闭</button>
            </div>
          </template>
          <div class="add-dialog-main" v-loading="manualPackLoading">
            <div class="add-search-box">
              <el-form :inline="true" label-width="72px" class="add-form-grid" @submit.prevent="searchManualPackPage">
                <el-form-item label="关键字">
                  <el-input
                    v-model="manualPackKeyword"
                    clearable
                    placeholder="包编码 / 名称 / 简码"
                    class="add-field-remark"
                    @keyup.enter="searchManualPackPage"
                  />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" :icon="Search" @click="searchManualPackPage">搜索</el-button>
                  <el-button :icon="Refresh" @click="resetManualPackQuery">重置</el-button>
                </el-form-item>
              </el-form>
            </div>
            <div class="pack-cfg-body">
              <div class="pack-cfg-tree-pane pack-cfg-tree-pane--wide">
                <div class="pack-cfg-tree-hd pack-cfg-tree-hd--wide">
                  <span class="pack-cfg-tree-col pack-cfg-tree-col--code">包编码</span>
                  <span class="pack-cfg-tree-col pack-cfg-tree-col--name">包名称</span>
                  <span class="pack-cfg-tree-col pack-cfg-tree-col--cat">包类别</span>
                  <span class="pack-cfg-tree-col pack-cfg-tree-col--dept">科室</span>
                </div>
                <el-tree
                  ref="manualPackTreeRef"
                  class="pack-cfg-tree"
                  :data="manualPackTreeData"
                  node-key="id"
                  highlight-current
                  :expand-on-click-node="false"
                  empty-text="暂无数据"
                  @node-click="onManualPackTreeClick"
                  @current-change="onManualPackTreeCurrentChange"
                >
                  <template #default="{ data }">
                    <div class="pack-cfg-tree-leaf">
                      <span class="pack-cfg-tree-col pack-cfg-tree-col--code" :title="data.code">{{ data.code }}</span>
                      <span class="pack-cfg-tree-col pack-cfg-tree-col--name" :title="data.name">{{ data.name }}</span>
                      <span class="pack-cfg-tree-col pack-cfg-tree-col--cat" :title="data.category">{{ data.category }}</span>
                      <span class="pack-cfg-tree-col pack-cfg-tree-col--dept" :title="data.dept">{{ data.dept }}</span>
                    </div>
                  </template>
                </el-tree>
              </div>
              <div class="pack-cfg-main">
                <div class="add-dialog-table-wrap">
                  <el-table
                    ref="manualPackTableRef"
                    v-loading="manualPackItemLoading"
                    :data="manualPackPagedItems"
                    border
                    height="100%"
                    class="detail-table"
                    empty-text="暂无数据"
                    @selection-change="onManualPackItemSelectionChange"
                  >
                    <el-table-column type="selection" width="48" align="center" header-align="center" />
                    <el-table-column type="index" label="序号" width="64" align="center" :index="manualPackItemIndex" />
                    <el-table-column prop="instrumentCode" label="产品编码" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="instrumentName" label="产品名称" min-width="140" show-overflow-tooltip />
                    <el-table-column prop="spec" label="规格" min-width="100" show-overflow-tooltip />
                    <el-table-column prop="model" label="型号" min-width="100" show-overflow-tooltip />
                    <el-table-column prop="unitName" label="单位" width="80" align="center" show-overflow-tooltip />
                    <el-table-column prop="qty" label="数量" width="80" align="center" />
                    <el-table-column label="单价" width="90" align="right" header-align="center" show-overflow-tooltip>
                      <template #default="{ row }">{{ formatPackCfgPrice(row.unitPrice ?? row.costPrice) }}</template>
                    </el-table-column>
                    <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="barcode" label="器械条码" min-width="120" show-overflow-tooltip />
                  </el-table>
                </div>
                <div class="pack-cfg-pager">
                  <el-pagination
                    :current-page="manualPackPage"
                    :page-size="manualPackPageSize"
                    :total="manualPackItemRows.length"
                    :page-sizes="[10, 20, 50]"
                    layout="total, sizes, prev, pager, next"
                    background
                    @current-change="onManualPackPageChange"
                    @size-change="onManualPackPageSizeChange"
                  />
                </div>
              </div>
            </div>
          </div>
          <template #footer>
            <div class="add-dialog-ft">
              <el-button @click="manualPackVisible = false">取消</el-button>
              <el-button type="primary" :disabled="!manualPackSelectedPack" @click="confirmManualPacks">确定</el-button>
            </div>
          </template>
        </el-dialog>

        <!-- 引用回收单弹窗 -->
        <el-dialog
          v-model="refBillVisible"
          destroy-on-close
          :show-close="false"
          :append-to-body="false"
          :append-to="washPanelRef || 'body'"
          :close-on-click-modal="false"
          modal-class="wash-ref-bill-modal"
          class="add-item-dialog ref-bill-dialog"
          @opened="loadRefBillCandidates"
          @closed="resetRefBillDialog"
        >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">引用回收单</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="refBillVisible = false">关闭</button>
            </div>
          </template>
          <div class="add-dialog-main" v-loading="refBillLoading">
            <div class="add-action-box">
              <span class="manage-view-hint">请勾选已审核回收单后确定</span>
              <el-button size="small" :icon="Refresh" @click="loadRefBillCandidates">刷新</el-button>
            </div>
            <div class="add-dialog-table-wrap">
              <el-table
                ref="refBillTableRef"
                :data="refBillCandidates"
                border
                height="100%"
                class="detail-table add-draft-table"
                empty-text="暂无可引用的已审核回收单"
                @selection-change="onRefBillSelectionChange"
              >
                <el-table-column type="selection" width="48" align="center" header-align="center" fixed :selectable="refBillSelectable" />
                <el-table-column type="index" label="序号" width="64" align="center" fixed />
                <el-table-column prop="billNo" label="回收单号" min-width="160" show-overflow-tooltip />
                <el-table-column prop="deptName" label="科室" min-width="120" show-overflow-tooltip />
                <el-table-column prop="packCount" label="包数" width="70" align="center" />
                <el-table-column label="加急" width="58" align="center" header-align="center">
                  <template #default="{ row }">
                    <el-checkbox :model-value="!!row.urgent" class="add-flag-check add-flag-check--ro" disabled @click.stop />
                  </template>
                </el-table-column>
                <el-table-column label="感染" width="58" align="center" header-align="center">
                  <template #default="{ row }">
                    <el-checkbox :model-value="!!row.infect" class="add-flag-check add-flag-check--ro" disabled @click.stop />
                  </template>
                </el-table-column>
                <el-table-column label="状态" width="96" align="center" header-align="center">
                  <template #default="{ row }">
                    <el-tag :type="refStatusTagType(billRefStatus(row))" size="small" effect="light">{{ billRefStatus(row) }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="回收时间" min-width="160" show-overflow-tooltip>
                  <template #default="{ row }">{{ formatCreatedAt(row.recycAt) }}</template>
                </el-table-column>
              </el-table>
            </div>
          </div>
          <template #footer>
            <div class="add-dialog-ft">
              <el-button :icon="Close" @click="refBillVisible = false">取消</el-button>
              <el-button type="primary" :icon="Check" :disabled="!refBillSelected.length" @click="confirmRefBills">确定</el-button>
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
              empty-text="暂无清洗批"
              @selection-change="onSelectionChange"
              @sort-change="onRegisterSortChange"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
              <el-table-column type="index" label="序号" width="64" align="center" :index="itemIndex" fixed />
              <el-table-column prop="batchNo" label="单号" min-width="160" sortable="custom" show-overflow-tooltip />
              <el-table-column prop="deviceName" label="清洗机" min-width="140" sortable="custom" show-overflow-tooltip>
                <template #default="{ row }">{{ formatDevice(row) }}</template>
              </el-table-column>
              <el-table-column prop="programName" label="程序" min-width="120" show-overflow-tooltip />
              <el-table-column label="清洗开始时间" min-width="170" show-overflow-tooltip>
                <template #default="{ row }">{{ formatCreatedAt(row.startedAt) || '-' }}</template>
              </el-table-column>
              <el-table-column label="清洗结束时间" min-width="170" show-overflow-tooltip>
                <template #default="{ row }">{{ formatCreatedAt(row.finishedAt) || '-' }}</template>
              </el-table-column>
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
              <el-table-column label="操作" width="140" align="center" fixed="right">
                <template #default="{ row }">
                  <template v-if="normalizeStatus(row.batchStatus) === 'draft'">
                    <el-button type="primary" link size="small" @click="editBatch(row)">修改</el-button>
                    <el-button type="danger" link size="small" @click="deleteDraft(row)">删除</el-button>
                  </template>
                  <el-button v-else type="primary" link size="small" @click="viewBatch(row)">查看</el-button>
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
    </template>

    <!-- 清洗检查 -->
    <template v-else-if="active === 'manage'">
      <div ref="washPanelRef" class="wash-panel">
        <div class="search-box">
          <el-form :inline="true" class="search-form" @submit.prevent="searchManage">
            <div class="search-row">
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
            </div>
          </el-form>
        </div>
        <div class="action-box">
          <el-button :icon="Refresh" @click="reload">刷新</el-button>
        </div>
        <div class="detail-box">
          <div class="detail-table-wrap">
            <el-table
              v-loading="listLoading"
              :data="pagedManageList"
              border
              height="100%"
              class="detail-table"
              @sort-change="onManageSortChange"
            >
              <el-table-column type="index" label="序号" width="64" align="center" :index="manageItemIndex" fixed />
              <el-table-column prop="batchNo" label="单号" min-width="150" sortable="custom" show-overflow-tooltip />
              <el-table-column prop="deviceName" label="清洗机" min-width="140" sortable="custom" show-overflow-tooltip>
                <template #default="{ row }">{{ formatDevice(row) }}</template>
              </el-table-column>
              <el-table-column prop="programName" label="程序" min-width="120" show-overflow-tooltip />
              <el-table-column label="清洗开始时间" min-width="170" show-overflow-tooltip>
                <template #default="{ row }">{{ formatCreatedAt(row.startedAt) || '-' }}</template>
              </el-table-column>
              <el-table-column label="清洗结束时间" min-width="170" show-overflow-tooltip>
                <template #default="{ row }">{{ formatCreatedAt(row.finishedAt) || '-' }}</template>
              </el-table-column>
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
              <el-table-column label="操作" width="400" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button type="primary" link size="small" @click="act('/wash/' + row.id + '/start')">开始</el-button>
                  <el-button type="primary" link size="small" @click="act('/wash/' + row.id + '/finish')">结束</el-button>
                  <el-button type="success" link size="small" @click="act('/wash/' + row.id + '/check', { checkResult: 'pass' })">合格</el-button>
                  <el-button type="danger" link size="small" @click="act('/wash/' + row.id + '/check', { checkResult: 'fail' })">不合格</el-button>
                  <el-button link size="small" @click="act('/wash/' + row.id + '/rewash')">复洗</el-button>
                  <el-button type="primary" link size="small" @click="viewBatch(row)">查看</el-button>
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

    <!-- 查看批次明细：清洗登记、清洗检查共用 -->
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
          <el-form :inline="true" class="add-form-grid add-form-grid--compact" @submit.prevent>
            <el-form-item label="单号">
              <el-input :model-value="viewBatchRow?.batchNo || ''" disabled class="add-field add-field--bill" />
            </el-form-item>
            <el-form-item label="开始时间">
              <el-input :model-value="formatCreatedAt(viewBatchRow?.startedAt)" disabled class="add-field add-field--datetime" />
            </el-form-item>
            <el-form-item label="结束时间">
              <el-input :model-value="formatCreatedAt(viewBatchRow?.finishedAt)" disabled class="add-field add-field--datetime" />
            </el-form-item>
            <el-form-item label="清洗设备">
              <el-input :model-value="formatDevice(viewBatchRow)" disabled class="add-field add-field--device" />
            </el-form-item>
            <el-form-item label="清洗程序">
              <el-input :model-value="viewBatchRow?.programName || ''" disabled class="add-field add-field--program" />
            </el-form-item>
            <el-form-item label="清洗方式">
              <el-input :model-value="formatWashMode(viewBatchRow?.washMode)" disabled class="add-field add-field--mode" />
            </el-form-item>
            <div class="add-form-row-break" />
            <el-form-item label="清洗执行人">
              <el-input :model-value="viewBatchRow?.operatorName || ''" disabled class="add-field add-field--staff" />
            </el-form-item>
            <el-form-item label="复核人">
              <el-input :model-value="viewBatchRow?.checkerName || ''" disabled class="add-field add-field--staff" />
            </el-form-item>
            <el-form-item label="清洗结果">
              <el-input :model-value="formatCheckResult(viewBatchRow?.checkResult) === '-' ? '' : formatCheckResult(viewBatchRow?.checkResult)" disabled class="add-field add-field--result" />
            </el-form-item>
            <el-form-item label="消毒包">
              <el-input :model-value="parseWashRemark(viewBatchRow?.remark).sterilePack" disabled class="add-field add-field--pack" />
            </el-form-item>
            <el-form-item label="备注" class="add-form-remark">
              <el-input :model-value="parseWashRemark(viewBatchRow?.remark).remark" disabled class="add-field-remark" />
            </el-form-item>
          </el-form>
        </div>
        <div ref="viewSplitRef" class="pack-cfg-body bill-detail-body bill-split-body">
          <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill" :style="billLeftPaneStyle">
            <div class="add-dialog-table-wrap">
              <el-table
                ref="viewLinkedTableRef"
                :data="viewLinkedPacks"
                border
                height="100%"
                class="detail-table add-draft-table"
                empty-text="暂无入洗明细"
                highlight-current-row
                @row-click="onViewLinkedPackClick"
                @current-change="onViewLinkedCurrentChange"
              >
                <el-table-column label="加急" width="58" align="center" header-align="center">
                  <template #default="{ row }">
                    <el-checkbox :model-value="!!row.urgent" class="add-flag-check add-flag-check--ro" disabled @click.stop />
                  </template>
                </el-table-column>
                <el-table-column label="感染" width="58" align="center" header-align="center">
                  <template #default="{ row }">
                    <el-checkbox :model-value="!!row.infect" class="add-flag-check add-flag-check--ro" disabled @click.stop />
                  </template>
                </el-table-column>
                <el-table-column prop="code" label="包编码" min-width="100" show-overflow-tooltip />
                <el-table-column prop="name" label="包名称" min-width="120" show-overflow-tooltip />
                <el-table-column label="包类别" min-width="100" show-overflow-tooltip>
                  <template #default="{ row }">{{ formatPackCategory(row.category) || row.category || '' }}</template>
                </el-table-column>
                <el-table-column prop="dept" label="科室" min-width="100" show-overflow-tooltip />
              </el-table>
            </div>
          </div>
          <div
            class="bill-split-handle"
            title="左右拖动调整宽度"
            @mousedown.prevent="onViewSplitDown"
          ></div>
          <div class="pack-cfg-main">
            <div class="add-dialog-table-wrap">
              <el-table
                ref="viewProductTableRef"
                :data="viewLinkedActiveProducts"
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
                <el-table-column label="清洗状态" width="108" align="center" header-align="center">
                  <template #default="{ row }">{{ row.washStatus || '合格' }}</template>
                </el-table-column>
                <el-table-column prop="riskLevel" label="风险等级" min-width="90" show-overflow-tooltip />
                <el-table-column prop="materialName" label="材质" min-width="90" show-overflow-tooltip />
                <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" show-overflow-tooltip />
                <el-table-column prop="barcode" label="器械条码" min-width="120" show-overflow-tooltip />
              </el-table>
            </div>
          </div>
        </div>
      </div>
      <template #footer>
        <div class="add-dialog-ft">
          <el-button
            v-if="normalizeStatus(viewBatchRow?.batchStatus) === 'draft'"
            type="success"
            @click="act('/wash/' + viewBatchRow.id + '/start')"
          >开始清洗</el-button>
          <el-button :icon="Close" @click="viewVisible = false">取消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Check, Close, Plus, Refresh, Search } from '@element-plus/icons-vue'
import http from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
function isWashRoute() {
  return route.path === '/wash' || route.path.endsWith('/wash')
}
function washTab(tab) {
  const next = tab || 'register'
  return next === 'machine-end' ? 'register' : next
}
const active = ref(isWashRoute() ? washTab(route.query.tab) : 'register')
watch(
  () => [route.path, route.query.tab],
  () => {
    if (!isWashRoute()) return
    const next = washTab(route.query.tab)
    if (active.value !== next) active.value = next
  }
)

const washPanelRef = ref(null)
const devices = ref([])
const programs = ref([])
const staffs = ref([])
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
const registerSortProp = ref('')
const registerSortOrder = ref('')

const manageQuery = ref({ batchNo: '', status: '' })
const manageApplied = ref({ batchNo: '', status: '' })
const managePage = ref(1)
const managePageSize = ref(10)
const manageSortProp = ref('')
const manageSortOrder = ref('')

const runningPage = ref(1)
const runningPageSize = ref(10)

const createVisible = ref(false)
const saving = ref(false)
const editingBatchId = ref('')
const editingBatchItemIds = ref(new Set())
/** 已引用到清洗批的包明细（左侧列表，对齐回收审批） */
const linkedPacks = ref([])
const linkedActiveId = ref('')
const linkedTableRef = ref(null)
const linkedProductTableRef = ref(null)
const billSplitRef = ref(null)
const viewSplitRef = ref(null)
const viewProductTableRef = ref(null)
const billLeftWidth = ref(620)
const billSplitDragging = ref(false)
const billLeftPaneStyle = computed(() => ({
  width: `${billLeftWidth.value}px`,
  flex: `0 0 ${billLeftWidth.value}px`,
  maxWidth: 'none'
}))
const form = ref({
  batchNo: '',
  startTime: '',
  endTime: '',
  deviceId: '',
  sterilePack: '',
  programId: '',
  washMode: 'machine',
  operatorId: '',
  checkerId: '',
  checkResult: '',
  remark: ''
})
const linkedActivePack = computed(() =>
  (linkedPacks.value || []).find((x) => x.id === linkedActiveId.value) || null
)
const linkedActiveProducts = computed(() => linkedActivePack.value?.products || [])
const linkedPackIds = computed(() => {
  const set = new Set()
  for (const p of linkedPacks.value || []) {
    if (p.id) set.add(p.id)
  }
  return set
})

const savedReferencedItemIds = ref(new Set())

function isPackReferenced(pack) {
  const id = pack?.recycleItemId || pack?.id
  if (!id) return false
  return linkedPackIds.value.has(id) || savedReferencedItemIds.value.has(id)
}

function billRefStatus(row) {
  const packs = row?.packs || []
  if (!packs.length) return '未引用'
  let n = 0
  for (const pack of packs) {
    if (isPackReferenced(pack)) n += 1
  }
  if (n <= 0) return '未引用'
  if (n >= packs.length) return '已引用'
  return '部分引用'
}

function refStatusTagType(status) {
  if (status === '已引用') return 'success'
  if (status === '部分引用') return 'warning'
  return 'info'
}

function refBillSelectable(row) {
  return billRefStatus(row) === '未引用'
}

/** 手工新增包弹窗：包配置 — 未选科室 */
const manualPackVisible = ref(false)
const manualPackLoading = ref(false)
const manualPackItemLoading = ref(false)
const manualPackKeyword = ref('')
const manualPackAllRows = ref([])
const manualPackSelectedPack = ref(null)
const manualPackCurrentPackId = ref('')
const manualPackItemRows = ref([])
const manualPackItemSelected = ref([])
const manualPackPage = ref(1)
const manualPackPageSize = ref(10)
const manualPackTreeRef = ref(null)
const manualPackTableRef = ref(null)
const manualPackTreeSource = computed(() => {
  let rows = (manualPackAllRows.value || []).filter(isPackEnabled)
  const kw = manualPackKeyword.value?.trim().toLowerCase()
  if (kw) {
    rows = rows.filter((r) => {
      const text = `${r.templateCode || ''} ${r.templateName || ''} ${r.shortCode || ''}`.toLowerCase()
      return text.includes(kw)
    })
  }
  return rows
})
const manualPackTreeData = computed(() =>
  (manualPackTreeSource.value || []).map((row) => ({
    id: row.id,
    code: row.templateCode || '',
    name: row.templateName || '',
    category: formatPackCategory(row.packCategory) || '',
    dept: row.ownerDeptName || '',
    raw: row
  }))
)
const manualPackPagedItems = computed(() => {
  const start = (manualPackPage.value - 1) * manualPackPageSize.value
  return (manualPackItemRows.value || []).slice(start, start + manualPackPageSize.value)
})

/** 引用回收单弹窗 */
const refBillVisible = ref(false)
const refBillLoading = ref(false)
const refBillCandidates = ref([])
const refBillSelected = ref([])
const refBillTableRef = ref(null)

const viewVisible = ref(false)
const viewLoading = ref(false)
const viewBatchRow = ref(null)
const viewLinkedPacks = ref([])
const viewLinkedActiveId = ref('')
const viewLinkedTableRef = ref(null)
const viewLinkedActivePack = computed(() =>
  (viewLinkedPacks.value || []).find((x) => x.id === viewLinkedActiveId.value) || null
)
const viewLinkedActiveProducts = computed(() => viewLinkedActivePack.value?.products || [])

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

function formatWashMode(v) {
  const s = String(v || '').trim().toLowerCase()
  if (s === 'hand' || s === 'manual') return '手工'
  return '机洗'
}

function nowDateTime() {
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}
function washPickerDefaultTime() {
  return new Date()
}
function onStartTimeVisible(visible) {
  if (visible && !form.value.startTime) {
    form.value.startTime = nowDateTime()
  }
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

const selectedDrafts = computed(() =>
  (selected.value || []).filter((r) => normalizeStatus(r.batchStatus) === 'draft')
)

function compareTextAsc(a, b, prop) {
  const av = prop === 'deviceName' ? formatDevice(a) : String(a?.[prop] ?? '')
  const bv = prop === 'deviceName' ? formatDevice(b) : String(b?.[prop] ?? '')
  return av.localeCompare(bv, 'zh-CN', { numeric: true, sensitivity: 'base' })
}

function onRegisterSortChange({ prop, order }) {
  registerSortProp.value = prop || ''
  registerSortOrder.value = order || ''
  page.value = 1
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
  const listRows = [...rows]
  if (registerSortProp.value && registerSortOrder.value) {
    const dir = registerSortOrder.value === 'ascending' ? 1 : -1
    const prop = registerSortProp.value
    listRows.sort((a, b) => {
      const cmp = compareTextAsc(a, b, prop)
      return cmp === 0 ? 0 : cmp * dir
    })
    return listRows
  }
  return listRows.sort((a, b) => {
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
  const listRows = [...rows]
  if (manageSortProp.value && manageSortOrder.value) {
    const dir = manageSortOrder.value === 'ascending' ? 1 : -1
    const prop = manageSortProp.value
    listRows.sort((a, b) => {
      const cmp = compareTextAsc(a, b, prop)
      return cmp === 0 ? 0 : cmp * dir
    })
    return listRows
  }
  return listRows.sort((a, b) => {
    const ta = Date.parse(a?.createdAt || '') || 0
    const tb = Date.parse(b?.createdAt || '') || 0
    return tb - ta
  })
})

function onManageSortChange({ prop, order }) {
  manageSortProp.value = prop || ''
  manageSortOrder.value = order || ''
  managePage.value = 1
}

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

function isWashLedgerDevice(d) {
  if (!d || d.isActive === 0) return false
  const status = String(d.deviceStatus || '').trim()
  return !status || status === '在用'
}
async function loadWashDevices() {
  try {
    const records = (await http.get('/md/devices', { params: { page: 1, size: 500 } })).data.records || []
    devices.value = records.filter(isWashLedgerDevice)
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
    programs.value = (await http.get('/md/programs', { params: { size: 50, deviceId } })).data.records || []
    programs.value = programs.value.filter((p) => p && p.isActive !== 0)
  } catch {
    programs.value = []
  }
}

function preferredWashProgramId() {
  const hit = programs.value.find((p) => p?.programName === '正常清洗')
  return hit?.id || programs.value[0]?.id || ''
}

async function onDeviceChange(id) {
  form.value.programId = ''
  await loadPrograms(id)
  form.value.programId = preferredWashProgramId()
}

const packCategoryOptions = [
  { value: 'cssd_set', label: '常规包' },
  { value: 'or_set', label: '手术室包' },
  { value: 'loan', label: '寄消包' },
  { value: 'external', label: '外来器械包' },
  { value: 'test_bd', label: 'BD试验包' },
  { value: 'test_pcd', label: 'PCD试验包' },
  { value: 'test_bio', label: '生物试验包' },
  { value: 'once', label: '一次性' },
  { value: 'instrument', label: '常规包' },
  { value: 'dressing', label: '敷料包' }
]

function formatPackCategory(v) {
  const s = String(v || '').trim()
  if (!s) return ''
  return packCategoryOptions.find((x) => x.value === s || x.label === s)?.label || s
}

function isPackEnabled(row) {
  const v = row?.isActive
  if (v == null || v === '') return true
  return Number(v) !== 0
}

function formatPackCfgPrice(v) {
  if (v == null || v === '') return ''
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(4).replace(/\.?0+$/, '') : String(v)
}

function mapTemplateProduct(row) {
  return {
    id: row?.id || '',
    instrumentId: row?.instrumentId || '',
    instrumentCode: row?.instrumentCode || '',
    instrumentName: row?.instrumentName || '',
    spec: row?.spec || '',
    model: row?.model || '',
    unitName: row?.unitName || '',
    unitPrice: row?.unitPrice ?? row?.costPrice ?? null,
    costPrice: row?.costPrice ?? row?.unitPrice ?? null,
    manufacturerName: row?.manufacturerName || '',
    barcode: row?.barcode || '',
    materialName: row?.materialName || '',
    riskLevel: row?.instrumentCategory || row?.riskLevel || '',
    washStatus: row?.washStatus || '合格',
    qty: row?.qty ?? 1
  }
}

function cloneTemplateProducts(items) {
  return (items || []).map((row) => mapTemplateProduct(row))
}

const instrumentSnapCache = new Map()

async function fillProductSnapshots(products) {
  const need = (products || []).filter((p) => p.instrumentId && (!p.materialName || !p.riskLevel))
  if (!need.length) return products
  const missingIds = [...new Set(need.map((p) => p.instrumentId).filter((id) => id && !instrumentSnapCache.has(id)))]
  if (missingIds.length) {
    try {
      const res = await http.get('/md/instruments', { params: { page: 1, size: 2000 }, silent: true })
      const records = res?.data?.records || []
      for (const inst of records) {
        if (inst?.id) instrumentSnapCache.set(inst.id, inst)
      }
    } catch { /* ignore */ }
  }
  for (const p of products || []) {
    const inst = instrumentSnapCache.get(p.instrumentId)
    if (!inst) continue
    if (!p.materialName) p.materialName = inst.materialName || ''
    if (!p.riskLevel) p.riskLevel = inst.instrumentCategory || ''
  }
  return products
}

function currentStaffId() {
  try {
    return JSON.parse(localStorage.getItem('cssd_staff') || '{}')?.id || ''
  } catch {
    return ''
  }
}
async function allocWashBillNo() {
  try {
    const res = await http.get('/wash/next-bill-no', { silent: true })
    const no = res?.data
    if (no && typeof no === 'string') return no
    if (no != null && typeof no !== 'object') return String(no)
  } catch { /* 后端未重启时先空着，保存时再生成 */ }
  return ''
}
function parseWashRemark(remark) {
  const s = String(remark || '')
  const m = s.match(/^消毒包:([^；]*)(?:；(.*))?$/)
  if (m) return { sterilePack: m[1] || '', remark: m[2] || '' }
  return { sterilePack: '', remark: s }
}

async function openCreateDialog() {
  editingBatchId.value = ''
  editingBatchItemIds.value = new Set()
  await loadWashDevices()
  form.value = {
    batchNo: '',
    startTime: nowDateTime(),
    endTime: '',
    deviceId: devices.value[0]?.id || '',
    sterilePack: '',
    programId: '',
    washMode: 'machine',
    operatorId: currentStaffId(),
    checkerId: '',
    checkResult: '',
    remark: ''
  }
  linkedPacks.value = []
  linkedActiveId.value = ''
  createVisible.value = true
  form.value.batchNo = await allocWashBillNo()
  if (form.value.deviceId) {
    loadPrograms(form.value.deviceId).then(() => {
      form.value.programId = preferredWashProgramId()
    })
  }
}

function resetCreateForm() {
  linkedPacks.value = []
  linkedActiveId.value = ''
  saving.value = false
  refBillVisible.value = false
  manualPackVisible.value = false
  editingBatchId.value = ''
  editingBatchItemIds.value = new Set()
}

async function editBatch(row) {
  if (!row?.id || normalizeStatus(row.batchStatus) !== 'draft') {
    ElMessage.warning('仅草稿状态可修改')
    return
  }
  await loadWashDevices()
  const parsed = parseWashRemark(row.remark)
  editingBatchId.value = row.id
  form.value = {
    batchNo: row.batchNo || '',
    startTime: formatCreatedAt(row.startedAt) || '',
    endTime: formatCreatedAt(row.finishedAt) || '',
    deviceId: row.deviceId || '',
    sterilePack: parsed.sterilePack,
    programId: row.programId || '',
    washMode: row.washMode === 'hand' || row.washMode === 'manual' ? 'hand' : 'machine',
    operatorId: row.operatorId || currentStaffId(),
    checkerId: row.checkerId || '',
    checkResult: row.checkResult || '',
    remark: parsed.remark
  }
  linkedPacks.value = []
  linkedActiveId.value = ''
  createVisible.value = true
  if (form.value.deviceId) {
    await loadPrograms(form.value.deviceId)
  }
  try {
    const items = (await http.get(`/wash/${row.id}/items`)).data || []
    const arr = Array.isArray(items) ? items : []
    editingBatchItemIds.value = new Set(arr.map((x) => x.recycleItemId).filter(Boolean))
    const packs = await buildLinkedPacksFromWashItems(arr)
    linkedPacks.value = packs
    linkedActiveId.value = packs[0]?.id || ''
    await nextTick()
    const hit = linkedPacks.value.find((x) => x.id === linkedActiveId.value)
    linkedTableRef.value?.setCurrentRow?.(hit || null)
  } catch (e) {
    ElMessage.error(e?.message || '加载草稿明细失败')
  }
}

async function deleteDraft(row) {
  if (!row?.id || normalizeStatus(row.batchStatus) !== 'draft') {
    ElMessage.warning('仅草稿状态可删除')
    return
  }
  try {
    await ElMessageBox.confirm(`确认删除清洗草稿「${row.batchNo || ''}」？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await http.post(`/wash/${row.id}/delete`, {})
    ElMessage.success('已删除')
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '删除失败')
  }
}

function onLinkedPackClick(row) {
  if (!row?.id) return
  linkedActiveId.value = row.id
}

function onLinkedCurrentChange(row) {
  linkedActiveId.value = row?.id || ''
}

function removeLinkedPack(id) {
  if (!id) return
  linkedPacks.value = linkedPacks.value.filter((x) => x.id !== id)
  if (linkedActiveId.value === id) {
    linkedActiveId.value = linkedPacks.value[0]?.id || ''
  }
  nextTick(() => {
    const hit = linkedPacks.value.find((x) => x.id === linkedActiveId.value)
    linkedTableRef.value?.setCurrentRow?.(hit || null)
  })
}

function openManualPackDialog() {
  manualPackVisible.value = true
}

function resetManualPackDialog() {
  manualPackKeyword.value = ''
  manualPackAllRows.value = []
  manualPackSelectedPack.value = null
  manualPackCurrentPackId.value = ''
  manualPackItemRows.value = []
  manualPackItemSelected.value = []
  manualPackPage.value = 1
  manualPackPageSize.value = 10
  manualPackLoading.value = false
  manualPackItemLoading.value = false
}

function searchManualPackPage() {
  manualPackPage.value = 1
  manualPackItemRows.value = []
  manualPackCurrentPackId.value = ''
  loadManualPackPage()
}

function resetManualPackQuery() {
  manualPackKeyword.value = ''
  searchManualPackPage()
}

function onManualPackPageChange(p) {
  manualPackPage.value = Number(p) || 1
}

function onManualPackPageSizeChange(size) {
  manualPackPageSize.value = Number(size) || 10
  manualPackPage.value = 1
}

function manualPackItemIndex(i) {
  return (manualPackPage.value - 1) * manualPackPageSize.value + i + 1
}

function onManualPackItemSelectionChange(rows) {
  manualPackItemSelected.value = rows || []
}

function onManualPackTreeCurrentChange(data) {
  if (!data?.id || !data?.raw) {
    manualPackSelectedPack.value = null
    manualPackCurrentPackId.value = ''
    return
  }
  manualPackSelectedPack.value = data.raw
  manualPackCurrentPackId.value = data.id
}

async function onManualPackTreeClick(data) {
  if (!data?.id || !data?.raw) return
  manualPackSelectedPack.value = data.raw
  manualPackCurrentPackId.value = data.id
  manualPackTreeRef.value?.setCurrentKey?.(data.id)
  manualPackPage.value = 1
  await loadManualPackItems(data.id)
}

async function loadManualPackItems(templateId) {
  manualPackItemRows.value = []
  manualPackItemSelected.value = []
  if (!templateId) return
  manualPackItemLoading.value = true
  try {
    const res = await http.get(`/md/templates/${templateId}`)
    const items = (res?.data?.items || []).map(mapTemplateProduct)
    await fillProductSnapshots(items)
    manualPackItemRows.value = items
  } catch (e) {
    manualPackItemRows.value = []
    ElMessage.error(e?.message || '器械包明细加载失败')
  } finally {
    manualPackItemLoading.value = false
  }
}

async function fetchActivePackTemplates(keyword) {
  const size = 200
  let page = 1
  const all = []
  while (page <= 50) {
    const params = { page, size, status: 'active' }
    const kw = String(keyword || '').trim()
    if (kw) params.keyword = kw
    const res = await http.get('/md/templates', { params })
    const records = res?.data?.records || []
    all.push(...records)
    const total = Number(res?.data?.total || 0)
    if (!records.length || all.length >= total) break
    page += 1
  }
  return all.filter(isPackEnabled)
}

async function loadManualPackPage() {
  manualPackLoading.value = true
  try {
    manualPackAllRows.value = await fetchActivePackTemplates(manualPackKeyword.value)
    const first = manualPackTreeSource.value[0]
    if (first?.id) {
      manualPackSelectedPack.value = first
      manualPackCurrentPackId.value = first.id
      await loadManualPackItems(first.id)
      await nextTick()
      manualPackTreeRef.value?.setCurrentKey?.(first.id)
    } else {
      manualPackSelectedPack.value = null
      manualPackCurrentPackId.value = ''
      manualPackItemRows.value = []
    }
  } catch (e) {
    manualPackAllRows.value = []
    manualPackItemRows.value = []
    ElMessage.error(e?.message || '器械包列表加载失败')
  } finally {
    manualPackLoading.value = false
  }
}

async function confirmManualPacks() {
  const pack = manualPackSelectedPack.value
  if (!pack?.id) {
    ElMessage.warning('请先在左侧选择一个器械包')
    return
  }
  if (!isPackEnabled(pack)) {
    ElMessage.warning('该器械包已停用')
    return
  }
  const exist = (linkedPacks.value || []).find((x) => x.manual && x.templateId === pack.id)
  if (exist) {
    linkedActiveId.value = exist.id
    manualPackVisible.value = false
    ElMessage.warning(`「${exist.name || exist.code}」已在列表中`)
    nextTick(() => {
      const hit = linkedPacks.value.find((x) => x.id === linkedActiveId.value)
      linkedTableRef.value?.setCurrentRow?.(hit || null)
    })
    return
  }
  try {
    let products = cloneTemplateProducts(manualPackItemRows.value)
    if (manualPackCurrentPackId.value !== pack.id || !products.length) {
      const res = await http.get(`/md/templates/${pack.id}`)
      products = cloneTemplateProducts(res?.data?.items || [])
    }
    await fillProductSnapshots(products)
    const row = {
      id: `manual-${pack.id}`,
      recycleItemId: '',
      templateId: pack.id,
      manual: true,
      billId: '',
      billNo: '',
      code: pack.templateCode || '',
      name: pack.templateName || '',
      category: formatPackCategory(pack.packCategory) || pack.packCategory || '',
      dept: pack.ownerDeptName || '',
      urgent: false,
      infect: false,
      products
    }
    linkedPacks.value = [...linkedPacks.value, row]
    linkedActiveId.value = row.id
    manualPackVisible.value = false
    nextTick(() => {
      const hit = linkedPacks.value.find((x) => x.id === linkedActiveId.value)
      linkedTableRef.value?.setCurrentRow?.(hit || null)
    })
    ElMessage.success(`已新增「${row.name || row.code}」`)
  } catch (e) {
    ElMessage.error(e?.message || '加载器械包明细失败')
  }
}

function openRefBillDialog() {
  refBillSelected.value = []
  refBillVisible.value = true
}

function resetRefBillDialog() {
  refBillCandidates.value = []
  refBillSelected.value = []
  refBillLoading.value = false
}

function onRefBillSelectionChange(rows) {
  refBillSelected.value = rows || []
}

async function buildRecycleBillCandidate(bill, tplCache) {
  const items = (await http.get(`/recycle/${bill.id}/items`)).data || []
  const arr = Array.isArray(items) ? items : []
  if (!arr.length) return null
  const recycAt = bill.recycAt || bill.createdAt || ''
  const packs = []
  for (const it of arr) {
    const templateId = it.templateId || ''
    let products = []
    let category = ''
    if (templateId) {
      if (!tplCache.has(templateId)) {
        try {
          const res = await http.get(`/md/templates/${templateId}`, { silent: true })
          tplCache.set(templateId, {
            tpl: res?.data?.template || {},
            items: (res?.data?.items || []).map(mapTemplateProduct)
          })
        } catch {
          tplCache.set(templateId, { tpl: {}, items: [] })
        }
      }
      const cached = tplCache.get(templateId)
      products = cloneTemplateProducts(cached?.items || [])
      await fillProductSnapshots(products)
      category = formatPackCategory(cached?.tpl?.packCategory) || ''
    }
    packs.push({
      id: it.id,
      recycleItemId: it.id,
      billId: bill.id,
      billNo: bill.billNo || it.billNo || '',
      code: it.templateCode || '',
      name: it.templateName || '',
      category: category || '',
      dept: bill.deptName || '',
      recycAt,
      urgent: Number(it.urgentFlag) === 1,
      infect: Number(it.contaminationFlag || it.infectFlag) === 1,
      products
    })
  }
  return {
    id: bill.id,
    billNo: bill.billNo || '',
    deptName: bill.deptName || '',
    recycAt,
    packCount: packs.length,
    urgent: packs.some((p) => p.urgent),
    infect: packs.some((p) => p.infect),
    packs
  }
}

async function loadSavedReferencedItemIds() {
  const ids = new Set()
  try {
    const res = await http.get('/wash/referenced-items', { silent: true })
    const arr = res?.data?.recycleItemIds || res?.data || []
    for (const id of Array.isArray(arr) ? arr : []) {
      if (id) ids.add(id)
    }
    for (const id of editingBatchItemIds.value || []) ids.delete(id)
    savedReferencedItemIds.value = ids
    return
  } catch { /* 后端未重启时走列表回退 */ }
  try {
    const batches = (await http.get('/wash', { params: { page: 1, size: 200 }, silent: true })).data?.records || []
    await Promise.all(
      (batches || []).map(async (batch) => {
        const status = String(batch?.batchStatus || '').trim().toLowerCase()
        if (!batch?.id || status === 'voided' || batch?.checkResult === 'fail') return
        if (editingBatchId.value && batch.id === editingBatchId.value) return
        try {
          const items = (await http.get(`/wash/${batch.id}/items`, { silent: true })).data || []
          for (const it of Array.isArray(items) ? items : []) {
            if (it?.recycleItemId) ids.add(it.recycleItemId)
          }
        } catch { /* skip */ }
      })
    )
  } catch { /* ignore */ }
  for (const id of editingBatchItemIds.value || []) ids.delete(id)
  savedReferencedItemIds.value = ids
}

async function loadRefBillCandidates() {
  refBillLoading.value = true
  try {
    await loadSavedReferencedItemIds()
    const bills = (await http.get('/recycle', { params: { page: 1, size: 200 } })).data.records || []
    const approved = bills.filter((b) => isApprovedBill(b.billStatus))
    const tplCache = new Map()
    const rows = []
    await Promise.all(
      approved.map(async (bill) => {
        if (!bill?.id) return
        try {
          const row = await buildRecycleBillCandidate(bill, tplCache)
          if (row) rows.push(row)
        } catch { /* skip */ }
      })
    )
    rows.sort((a, b) => {
      const ta = Date.parse(a?.recycAt || '') || 0
      const tb = Date.parse(b?.recycAt || '') || 0
      return tb - ta
    })
    refBillCandidates.value = rows
    refBillSelected.value = []
  } catch {
    refBillCandidates.value = []
    ElMessage.error('加载回收单失败')
  } finally {
    refBillLoading.value = false
  }
}

function confirmRefBills() {
  const picked = (refBillSelected.value || []).filter((row) => billRefStatus(row) === '未引用')
  if (!picked.length) {
    ElMessage.warning('请先勾选未引用的回收单')
    return
  }
  const existPackIds = new Set((linkedPacks.value || []).map((x) => x.id))
  const toAdd = []
  for (const bill of picked) {
    for (const pack of bill.packs || []) {
      const rid = pack?.recycleItemId || pack?.id
      if (rid && !existPackIds.has(rid) && !savedReferencedItemIds.value.has(rid)) {
        toAdd.push(pack)
        existPackIds.add(rid)
      }
    }
  }
  if (!toAdd.length) {
    ElMessage.warning('所选回收单已引用，不能重复引用')
    return
  }
  linkedPacks.value = [...linkedPacks.value, ...toAdd]
  if (!linkedActiveId.value && linkedPacks.value.length) {
    linkedActiveId.value = linkedPacks.value[0].id
  } else if (toAdd[0]?.id) {
    linkedActiveId.value = toAdd[0].id
  }
  refBillVisible.value = false
  nextTick(() => {
    const hit = linkedPacks.value.find((x) => x.id === linkedActiveId.value)
    linkedTableRef.value?.setCurrentRow?.(hit || null)
  })
  ElMessage.success(`已引用 ${picked.length} 张回收单，共 ${toAdd.length} 个包`)
}

async function saveBatch(mode = 'machine') {
  const isDraft = mode === 'draft'
  const washMode = isDraft
    ? (form.value.washMode === 'hand' ? 'hand' : 'machine')
    : (mode === 'hand' || mode === 'manual' ? 'hand' : 'machine')
  form.value.washMode = washMode
  if (!isDraft && !form.value.deviceId) {
    ElMessage.warning('请选择清洗设备')
    return
  }
  if (!isDraft && washMode === 'machine' && !form.value.programId) {
    ElMessage.warning('请选择清洗程序')
    return
  }
  if (!form.value.startTime) {
    ElMessage.warning('请选择开始时间')
    return
  }
  if (!form.value.endTime) {
    ElMessage.warning('请选择结束时间')
    return
  }
  if (form.value.startTime > form.value.endTime) {
    ElMessage.warning('开始时间不能晚于结束时间')
    return
  }
  const ids = []
  const templateIds = []
  for (const pack of linkedPacks.value || []) {
    if (pack?.recycleItemId) {
      if (!ids.includes(pack.recycleItemId)) ids.push(pack.recycleItemId)
    } else if (pack?.templateId) {
      if (!templateIds.includes(pack.templateId)) templateIds.push(pack.templateId)
    }
  }
  if (!ids.length && !templateIds.length) {
    ElMessage.warning('请先引用回收单或手工新增包')
    return
  }
  saving.value = true
  try {
    const remarkParts = []
    if (form.value.sterilePack) remarkParts.push(`消毒包:${form.value.sterilePack}`)
    if (form.value.remark) remarkParts.push(form.value.remark)
    const payload = {
      batchNo: form.value.batchNo || null,
      washMode,
      deviceId: form.value.deviceId,
      programId: form.value.programId || null,
      startTime: form.value.startTime || null,
      endTime: form.value.endTime || null,
      operatorId: form.value.operatorId || null,
      checkerId: form.value.checkerId || null,
      checkResult: form.value.checkResult || null,
      sterilePack: form.value.sterilePack || '',
      remark: remarkParts.join('；') || '',
      recycleItemIds: ids,
      templateIds
    }
    if (editingBatchId.value) {
      await http.post(`/wash/${editingBatchId.value}/update`, payload)
    } else {
      await http.post('/wash', payload)
    }
    ElMessage.success(isDraft ? '草稿已保存' : (editingBatchId.value ? '修改已保存' : (washMode === 'hand' ? '手工登记已保存' : '机洗登记已保存')))
    createVisible.value = false
    await reload()
    page.value = 1
  } catch (e) {
    ElMessage.error(e?.message || '建批失败')
  } finally {
    saving.value = false
  }
}

async function buildLinkedPacksFromWashItems(arr) {
  const items = Array.isArray(arr) ? arr : []
  const itemIds = new Set(items.map((x) => x.recycleItemId).filter(Boolean))
  const billIds = [...new Set(items.map((x) => x.recycleBillId).filter(Boolean))]
  const bills = (await http.get('/recycle', { params: { page: 1, size: 200 } })).data.records || []
  const billMap = new Map((bills || []).map((b) => [b.id, b]))
  const tplCache = new Map()
  const packs = []
  for (const billId of billIds) {
    const bill = billMap.get(billId) || { id: billId, billNo: items.find((x) => x.recycleBillId === billId)?.recycleBillNo || '' }
    const candidate = await buildRecycleBillCandidate(bill, tplCache)
    for (const pack of candidate?.packs || []) {
      if (itemIds.has(pack.id)) packs.push(pack)
    }
  }
  for (const it of items) {
    if (it?.recycleItemId) continue
    if (!it?.templateId && !it?.id) continue
    const templateId = it.templateId || ''
    let products = []
    let category = ''
    let dept = ''
    if (templateId) {
      if (!tplCache.has(templateId)) {
        try {
          const res = await http.get(`/md/templates/${templateId}`, { silent: true })
          tplCache.set(templateId, {
            tpl: res?.data?.template || {},
            items: (res?.data?.items || []).map(mapTemplateProduct)
          })
        } catch {
          tplCache.set(templateId, { tpl: {}, items: [] })
        }
      }
      const cached = tplCache.get(templateId)
      products = cloneTemplateProducts(cached?.items || [])
      await fillProductSnapshots(products)
      category = formatPackCategory(cached?.tpl?.packCategory) || ''
      dept = cached?.tpl?.ownerDeptName || ''
    }
    packs.push({
      id: it.id || `manual-${templateId}`,
      recycleItemId: '',
      templateId,
      manual: true,
      billId: '',
      billNo: '',
      code: it.templateCode || '',
      name: it.templateName || '',
      category,
      dept,
      urgent: false,
      infect: false,
      products
    })
  }
  return packs
}

function onViewLinkedPackClick(row) {
  if (!row?.id) return
  viewLinkedActiveId.value = row.id
}

function onViewLinkedCurrentChange(row) {
  viewLinkedActiveId.value = row?.id || ''
}

async function viewBatch(row) {
  viewBatchRow.value = row
  viewLinkedPacks.value = []
  viewLinkedActiveId.value = ''
  viewVisible.value = true
  viewLoading.value = true
  try {
    const items = (await http.get(`/wash/${row.id}/items`)).data || []
    const packs = await buildLinkedPacksFromWashItems(items)
    viewLinkedPacks.value = packs
    viewLinkedActiveId.value = packs[0]?.id || ''
    await nextTick()
    const hit = viewLinkedPacks.value.find((x) => x.id === viewLinkedActiveId.value)
    viewLinkedTableRef.value?.setCurrentRow?.(hit || null)
  } catch {
    viewLinkedPacks.value = []
    viewLinkedActiveId.value = ''
    ElMessage.error('加载批次明细失败')
  } finally {
    viewLoading.value = false
  }
}

function resetView() {
  viewBatchRow.value = null
  viewLinkedPacks.value = []
  viewLinkedActiveId.value = ''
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

async function startSelectedDrafts() {
  const rows = selectedDrafts.value
  if (!rows.length) {
    ElMessage.warning('请先勾选草稿状态的清洗批')
    return
  }
  let ok = 0
  for (const row of rows) {
    try {
      await http.post(`/wash/${row.id}/start`, {})
      ok += 1
    } catch {
      /* continue */
    }
  }
  selected.value = []
  await reload()
  if (ok) ElMessage.success(`已开始 ${ok} 个清洗批`)
  else ElMessage.error('开始清洗失败')
}

let billSplitStartX = 0
let billSplitStartW = 620
let billSplitWrap = null

function layoutBillTables() {
  nextTick(() => {
    linkedTableRef.value?.doLayout?.()
    linkedProductTableRef.value?.doLayout?.()
    viewLinkedTableRef.value?.doLayout?.()
    viewProductTableRef.value?.doLayout?.()
  })
}

function stopBillSplitDrag() {
  if (!billSplitDragging.value) return
  billSplitDragging.value = false
  billSplitWrap = null
  document.removeEventListener('mousemove', onBillSplitMove)
  document.removeEventListener('mouseup', stopBillSplitDrag)
  document.body.style.cursor = ''
  document.body.style.userSelect = ''
  layoutBillTables()
}

function onBillSplitMove(e) {
  if (!billSplitDragging.value) return
  const wrap = billSplitWrap
  if (!wrap) return
  const total = wrap.clientWidth
  const minL = 280
  const minR = 360
  const handle = 6
  const maxL = Math.max(minL, total - minR - handle)
  const next = Math.min(maxL, Math.max(minL, billSplitStartW + (e.clientX - billSplitStartX)))
  billLeftWidth.value = next
  layoutBillTables()
}

function startBillSplitDrag(e, wrap) {
  if (!wrap) return
  billSplitDragging.value = true
  billSplitWrap = wrap
  billSplitStartX = e.clientX
  billSplitStartW = billLeftWidth.value
  document.addEventListener('mousemove', onBillSplitMove)
  document.addEventListener('mouseup', stopBillSplitDrag)
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
}

function onBillSplitDown(e) {
  startBillSplitDrag(e, billSplitRef.value)
}

function onViewSplitDown(e) {
  startBillSplitDrag(e, viewSplitRef.value)
}

onBeforeUnmount(stopBillSplitDrag)

onMounted(async () => {
  await loadWashDevices()
  if (devices.value[0]?.id) {
    await loadPrograms(devices.value[0].id)
  }
  try {
    staffs.value = ((await http.get('/md/staffs', { params: { size: 200 } })).data.records || [])
      .filter((s) => s.isActive !== 0)
  } catch {
    staffs.value = []
  }
  await reload()
})

watch(active, (tab) => {
  createVisible.value = false
  viewVisible.value = false
  refBillVisible.value = false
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
.wash-panel :deep(.wash-dialog-modal.el-overlay),
.wash-panel :deep(.wash-ref-bill-modal.el-overlay),
.wash-panel :deep(.wash-pack-cfg-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 20 !important;
}
.wash-panel :deep(.wash-ref-bill-modal.el-overlay),
.wash-panel :deep(.wash-pack-cfg-modal.el-overlay) {
  z-index: 30 !important;
  background-color: rgba(15, 23, 42, 0.28) !important;
}
.wash-panel :deep(.wash-dialog-modal .el-overlay-dialog),
.wash-panel :deep(.wash-ref-bill-modal .el-overlay-dialog),
.wash-panel :deep(.wash-pack-cfg-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: stretch !important;
  justify-content: stretch !important;
  padding: 3px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.wash-panel :deep(.wash-ref-bill-modal .el-overlay-dialog) {
  align-items: center !important;
  justify-content: center !important;
  padding: 40px !important;
}
.wash-panel :deep(.wash-pack-cfg-modal .el-overlay-dialog) {
  padding: 3px !important;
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
.wash-panel :deep(.add-item-dialog.ref-bill-dialog.el-dialog) {
  width: min(1080px, 94%) !important;
  max-width: 1080px !important;
  height: min(70vh, 640px) !important;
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
  padding: 6px 8px;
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
.add-form-row-break {
  flex-basis: 100%;
  width: 100%;
  height: 0;
  margin: 0;
  padding: 0;
}
.add-field { width: 200px; }
.add-field--bill { width: 168px; }
.add-field--sm { width: 140px; }
.add-field--datetime { width: 186px; }
.add-field--device { width: 156px; }
.add-field--program { width: 140px; }
.add-field--mode { width: 96px; }
.add-field--staff { width: 118px; }
.add-field--result { width: 108px; }
.add-field--pack { width: 112px; }
.add-form-grid :deep(.add-field--bill.el-input) { width: 168px; }
.add-form-grid :deep(.add-field--datetime.el-date-editor),
.add-form-grid :deep(.add-field--datetime.el-input) { width: 186px; }
.add-form-grid :deep(.add-field--device.el-input) { width: 156px; }
.add-form-grid :deep(.add-field--program.el-input) { width: 140px; }
.add-form-grid :deep(.add-field--mode.el-input) { width: 96px; }
.add-form-grid :deep(.add-field--staff.el-input) { width: 118px; }
.add-form-grid :deep(.add-field--result.el-input) { width: 108px; }
.add-form-grid :deep(.add-field--device.el-select) { width: 156px; }
.add-form-grid :deep(.add-field--program.el-select) { width: 140px; }
.add-form-grid :deep(.add-field--mode.el-select) { width: 96px; }
.add-form-grid :deep(.add-field--staff.el-select) { width: 118px; }
.add-form-grid :deep(.add-field--result.el-select) { width: 108px; }
.add-form-grid :deep(.add-field--pack.el-input) { width: 112px; }
.add-field-remark { width: 220px; }
.add-form-grid :deep(.add-field-remark.el-input) { width: 220px; }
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
.pack-cfg-body {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 3px;
  overflow: hidden;
}
.pack-cfg-tree-pane {
  width: 320px;
  flex-shrink: 0;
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
  max-width: 58%;
}
.bill-split-body {
  align-items: stretch;
  gap: 0;
}
.bill-split-body .pack-cfg-tree-pane--bill {
  max-width: none;
  align-self: stretch;
  min-height: 0;
}
.bill-split-body .pack-cfg-main {
  align-self: stretch;
  min-height: 0;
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
.pack-cfg-tree-pane--wide {
  width: 420px;
}
.pack-cfg-tree-hd {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 2px;
  height: 34px;
  padding: 0 8px 0 42px;
  background: #d6e4ff;
  border-bottom: 1px solid #91caff;
  color: #1f2a37;
  font-size: 12px;
  font-weight: 700;
  box-sizing: border-box;
}
.pack-cfg-tree-hd--wide {
  padding-left: 28px;
}
.pack-cfg-tree {
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding: 6px 4px;
  background: #fafbfc;
}
.pack-cfg-tree :deep(.el-tree-node__content) {
  height: auto;
  min-height: 30px;
  align-items: center;
  padding-top: 4px;
  padding-bottom: 4px;
}
.pack-cfg-tree-leaf {
  display: flex;
  align-items: center;
  gap: 2px;
  width: 100%;
  min-width: 0;
  font-size: 12px;
  color: #334155;
  line-height: 18px;
  box-sizing: border-box;
}
.pack-cfg-tree-col {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.pack-cfg-tree-col--code {
  width: 72px;
  flex: 0 0 72px;
  color: #0b5f8a;
  font-weight: 600;
}
.pack-cfg-tree-col--name {
  width: 100px;
  flex: 0 0 100px;
  min-width: 0;
}
.pack-cfg-tree-col--cat {
  width: 72px;
  flex: 0 0 72px;
  color: #64748b;
}
.pack-cfg-tree-col--dept {
  width: 72px;
  flex: 0 0 72px;
  color: #64748b;
}
.pack-cfg-pager {
  flex-shrink: 0;
  display: flex;
  justify-content: flex-end;
  padding: 6px 8px;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  box-sizing: border-box;
}
.pack-cfg-pager :deep(.el-pagination) {
  --el-pagination-font-size: 13px;
  --el-pagination-button-width: 30px;
  --el-pagination-button-height: 30px;
}
.add-flag-check {
  height: 22px;
}
.add-draft-table :deep(.add-flag-check .el-checkbox__label) {
  display: none;
}
.add-draft-table :deep(.add-flag-check--ro.is-disabled) {
  cursor: default;
}
.add-draft-table :deep(.add-flag-check--ro .el-checkbox__input.is-disabled .el-checkbox__inner) {
  background-color: #fff;
  border-color: #dcdfe6;
}
.add-draft-table :deep(.add-flag-check--ro .el-checkbox__input.is-disabled.is-checked .el-checkbox__inner) {
  background-color: #f56c6c;
  border-color: #f56c6c;
}
.add-draft-table :deep(.add-flag-check--ro .el-checkbox__input.is-disabled.is-checked .el-checkbox__inner::after) {
  border-color: #fff;
}
.wash-status-select {
  width: 92px;
}
.bill-detail-body .add-draft-table :deep(.wash-status-select .el-select__wrapper) {
  min-height: 24px;
  padding: 0 8px;
}
.muted-op {
  color: #94a3b8;
}
.bill-detail-body {
  flex: 1;
  min-height: 0;
}
.bill-detail-body .add-draft-table :deep(.el-table__header .el-table__cell) {
  height: 40px;
  padding-top: 0;
  padding-bottom: 0;
}
.pack-cfg-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
  overflow: hidden;
}
.pack-cfg-main .add-dialog-table-wrap {
  flex: 1;
  min-height: 0;
}
.add-dialog-ft {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  width: 100%;
}
.bill-status-tag {
  vertical-align: middle;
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
.search-ctl--dept { width: 220px; }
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
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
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
.detail-table :deep(.el-table__body td.el-table__cell) {
  border-right: 1px solid #eef1f5;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell) {
  background: #d6eaff !important;
  color: #0b5f8a !important;
}
.detail-pager {
  flex-shrink: 0;
  display: flex;
  justify-content: flex-end;
  padding: 8px 12px;
  border-top: 1px solid #eef1f5;
}
.detail-pager :deep(.el-pagination) {
  --el-pagination-font-size: 13px;
  --el-pagination-button-width: 30px;
  --el-pagination-button-height: 30px;
}
</style>
