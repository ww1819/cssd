<template>
  <div class="page pack-page">
    <div ref="packPanelRef" class="pack-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="searchList">
          <div class="search-row">
            <el-form-item label="单号">
              <el-input
                v-model="query.keyword"
                clearable
                placeholder="单号 / 包编码 / 包名称"
                class="search-ctl search-ctl--bill"
                @keyup.enter="searchList"
              />
            </el-form-item>
            <el-form-item label="包装人员">
              <el-input
                v-model="query.packerName"
                clearable
                placeholder="包装人员"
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
            <el-form-item label="状态">
              <el-select v-model="query.status" clearable placeholder="全部" class="search-ctl search-ctl--date">
                <el-option v-for="s in statusOptions" :key="s.value" :label="s.label" :value="s.value" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="action-box">
        <el-button type="primary" @click="openCreateDialog">新建包装登记</el-button>
        <el-button v-if="isPackQc" type="success" :disabled="!selectedPacked.length" @click="checkSelectedPacked">核包通过</el-button>
        <el-button :icon="Refresh" @click="reload">刷新</el-button>
      </div>

      <el-dialog
        v-model="createVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="packPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="pack-dialog-modal"
        class="add-item-dialog"
        @closed="resetCreateForm"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">{{ editingPackId ? '修改包装登记' : '新建包装登记' }}</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="createVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main" v-loading="createLoading">
          <div class="add-search-box">
            <el-form :inline="true" class="add-form-grid add-form-grid--compact" @submit.prevent>
              <el-form-item label="单号">
                <el-input v-model="form.barcode" disabled :placeholder="editingPackId ? '' : '提交后自动生成'" class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="配包时间">
                <el-input :model-value="form.packedAt" disabled class="add-field add-field--datetime" />
              </el-form-item>
              <el-form-item label="包装人员">
                <el-select v-model="form.packerId" filterable placeholder="请选择包装人员" class="add-field add-field--staff">
                  <el-option v-for="s in staffs" :key="s.id" :label="s.staffName" :value="s.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="复核人员">
                <el-select v-model="form.reviewerId" filterable clearable placeholder="请选择复核人员" class="add-field add-field--staff">
                  <el-option v-for="s in staffs" :key="'rv-' + s.id" :label="s.staffName" :value="s.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="包装材料">
                <el-select v-model="form.materialName" clearable placeholder="请选择包装材料" class="add-field add-field--pack">
                  <el-option v-for="m in packMaterialOptions" :key="m" :label="m" :value="m" />
                </el-select>
              </el-form-item>
              <el-form-item label="灭菌设备">
                <el-select v-model="form.deviceId" filterable clearable placeholder="请选择灭菌设备" class="add-field add-field--device">
                  <el-option
                    v-for="d in packDeviceOptions"
                    :key="d.id"
                    :label="formatDeviceLabel(d)"
                    :value="d.id"
                  />
                </el-select>
              </el-form-item>
              <div class="add-form-row-break" />
              <el-form-item label="清洗单号">
                <el-input :model-value="activePack?.washBatchNo || activePack?.billNo || ''" disabled placeholder="引用清洗单后带出" class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="包名称">
                <el-input :model-value="activePack?.name || ''" disabled placeholder="选择左侧包后带出" class="add-field add-field--tpl" />
              </el-form-item>
              <el-form-item label="本次数量">
                <el-input-number
                  v-if="activePack && !editingPackId"
                  v-model="activePack.packQty"
                  :min="1"
                  :max="activePack.remainQty || 1"
                  class="add-field add-field--qty"
                />
                <el-input v-else :model-value="activePack ? String(activePack.packQty || 1) : ''" disabled class="add-field add-field--qty" />
              </el-form-item>
              <el-form-item label="包重量kg">
                <el-input-number
                  v-model="form.packWeightKg"
                  :min="0"
                  :max="9999"
                  :precision="3"
                  :step="0.1"
                  controls-position="right"
                  placeholder="包重量"
                  class="add-field add-field--qty"
                />
              </el-form-item>
              <el-form-item label="包装状态">
                <el-select v-model="form.packResult" clearable placeholder="请选择包装状态" class="add-field add-field--mode">
                  <el-option label="合格" value="pass" />
                  <el-option label="不合格" value="fail" />
                </el-select>
              </el-form-item>
              <el-form-item label="备注" class="add-form-remark">
                <el-input v-model="form.remark" clearable placeholder="备注" class="add-field-remark" />
              </el-form-item>
            </el-form>
          </div>
          <div v-if="!editingPackId" class="add-action-box">
            <el-button type="primary" :icon="Plus" @click="openManualPackDialog">手工新增包</el-button>
            <el-button type="primary" :icon="Plus" @click="openRefBillDialog">引用清洗单</el-button>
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
                  empty-text="请点击「手工新增包」或「引用清洗单」添加"
                  highlight-current-row
                  @row-click="onLinkedPackClick"
                  @current-change="onLinkedCurrentChange"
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
                  <el-table-column prop="washBatchNo" label="清洗单号" min-width="140" show-overflow-tooltip />
                  <el-table-column label="数量" width="70" align="center">
                    <template #default="{ row }">{{ row.packQty || 1 }}</template>
                  </el-table-column>
                  <el-table-column v-if="!editingPackId" label="操作" width="70" align="center" fixed="right">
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
                  <el-table-column label="实点数量" width="108" align="center" header-align="center">
                    <template #default="{ row }">
                      <el-input-number v-model="row.actualQty" :min="0" :max="999" size="small" class="pack-actual-qty" @click.stop />
                    </template>
                  </el-table-column>
                  <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" show-overflow-tooltip />
                  <el-table-column prop="barcode" label="器械条码" min-width="120" show-overflow-tooltip />
                </el-table>
              </div>
              <div v-if="activePackImages.length" class="pack-graph-box">
                <span class="pack-graph-label">配包图谱</span>
                <img :src="activePackImages[packGraphIndex].dataUrl" alt="配包图谱" class="pack-graph-img" />
                <el-button v-if="activePackImages.length > 1" size="small" @click="shiftPackGraph(-1)">上一张</el-button>
                <el-button v-if="activePackImages.length > 1" size="small" @click="shiftPackGraph(1)">下一张</el-button>
              </div>
            </div>
          </div>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button type="primary" :loading="saving" @click="submitPack">{{ editingPackId ? '保存' : '配包提交' }}</el-button>
            <el-button :icon="Close" @click="createVisible = false">取消</el-button>
          </div>
        </template>
      </el-dialog>

      <el-dialog
        v-model="manualPackVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="packPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="pack-cfg-modal"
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
                  v-loading="manualPackItemLoading"
                  :data="manualPackPagedItems"
                  border
                  height="100%"
                  class="detail-table"
                  empty-text="暂无数据"
                >
                  <el-table-column type="index" label="序号" width="64" align="center" :index="manualPackItemIndex" />
                  <el-table-column prop="instrumentCode" label="产品编码" min-width="120" show-overflow-tooltip />
                  <el-table-column prop="instrumentName" label="产品名称" min-width="140" show-overflow-tooltip />
                  <el-table-column prop="spec" label="规格" min-width="100" show-overflow-tooltip />
                  <el-table-column prop="model" label="型号" min-width="100" show-overflow-tooltip />
                  <el-table-column prop="unitName" label="单位" width="80" align="center" show-overflow-tooltip />
                  <el-table-column prop="qty" label="数量" width="80" align="center" />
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

      <el-dialog
        v-model="refBillVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="packPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="pack-ref-bill-modal"
        class="add-item-dialog ref-bill-dialog"
        @opened="loadRefBillCandidates"
        @closed="resetRefBillDialog"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">引用清洗单</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="refBillVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main" v-loading="refBillLoading">
          <div class="add-action-box">
            <span class="manage-view-hint">状态为已清洗、未清洗、清洗中。仅已清洗且检测合格、仍有剩余数量的清洗单可勾选；未检测、不合格、未清洗和清洗中不能打包</span>
            <el-button size="small" :icon="Refresh" @click="loadRefBillCandidates">刷新</el-button>
          </div>
          <div class="add-dialog-table-wrap">
            <el-table
              ref="refBillTableRef"
              :data="refBillCandidates"
              border
              height="100%"
              class="detail-table add-draft-table"
              empty-text="暂无可引用的清洗单"
              @selection-change="onRefBillSelectionChange"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" fixed :selectable="refBillSelectable" />
              <el-table-column type="index" label="序号" width="64" align="center" fixed />
              <el-table-column prop="billNo" label="清洗单号" min-width="160" show-overflow-tooltip />
              <el-table-column prop="deviceName" label="清洗机" min-width="120" show-overflow-tooltip />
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
                  <el-tag :type="refStatusTagType(billWashStatus(row))" size="small" effect="light">{{ billWashStatus(row) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="检测" width="88" align="center" header-align="center">
                <template #default="{ row }">{{ billCheckLabel(row) }}</template>
              </el-table-column>
              <el-table-column label="完成时间" min-width="160" show-overflow-tooltip>
                <template #default="{ row }">{{ formatCreatedAt(row.finishedAt) }}</template>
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

      <el-dialog
        v-model="viewVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="packPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="pack-dialog-modal"
        class="add-item-dialog"
        @closed="resetView"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">查看包装登记</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="viewVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main" v-loading="viewLoading">
          <div class="add-search-box">
            <el-form :inline="true" class="add-form-grid add-form-grid--compact">
              <el-form-item label="单号">
                <el-input :model-value="viewRow?.barcode || ''" disabled class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="配包时间">
                <el-input :model-value="formatCreatedAt(viewRow?.packedAt)" disabled class="add-field add-field--datetime" />
              </el-form-item>
              <el-form-item label="包装人员">
                <el-input :model-value="viewRow?.packerName || ''" disabled class="add-field add-field--staff" />
              </el-form-item>
              <el-form-item label="复核人员">
                <el-input :model-value="viewRow?.reviewerName || ''" disabled class="add-field add-field--staff" />
              </el-form-item>
              <el-form-item label="包装材料">
                <el-input :model-value="viewRow?.materialName || ''" disabled class="add-field add-field--pack" />
              </el-form-item>
              <el-form-item label="灭菌设备">
                <el-input :model-value="formatPackDevice(viewRow)" disabled class="add-field add-field--device" />
              </el-form-item>
              <div class="add-form-row-break" />
              <el-form-item label="清洗单号">
                <el-input :model-value="viewRow?.washBatchNo || viewPack?.washBatchNo || ''" disabled class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="包名称">
                <el-input :model-value="viewPack?.name || viewRow?.templateName || ''" disabled class="add-field add-field--tpl" />
              </el-form-item>
              <el-form-item label="本次数量">
                <el-input :model-value="String(viewPack?.packQty || 1)" disabled class="add-field add-field--qty" />
              </el-form-item>
              <el-form-item label="包重量kg">
                <el-input :model-value="formatPackWeight(viewRow?.packWeightKg)" disabled class="add-field add-field--qty" />
              </el-form-item>
              <el-form-item label="包装状态">
                <el-input :model-value="formatPackResult(viewRow?.packResult)" disabled class="add-field add-field--mode" />
              </el-form-item>
              <el-form-item label="备注" class="add-form-remark">
                <el-input :model-value="viewRow?.remark || ''" disabled class="add-field-remark" />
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
                  empty-text="暂无包明细"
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
                  <el-table-column prop="washBatchNo" label="清洗单号" min-width="140" show-overflow-tooltip />
                  <el-table-column label="数量" width="70" align="center">
                    <template #default="{ row }">{{ row.packQty || 1 }}</template>
                  </el-table-column>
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
                  <el-table-column prop="actualQty" label="实点数量" width="90" align="center" />
                  <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" show-overflow-tooltip />
                  <el-table-column prop="barcode" label="器械条码" min-width="120" show-overflow-tooltip />
                </el-table>
              </div>
              <div v-if="viewPackImages.length" class="pack-graph-box">
                <span class="pack-graph-label">配包图谱</span>
                <img :src="viewPackImages[viewGraphIndex].dataUrl" alt="配包图谱" class="pack-graph-img" />
                <el-button v-if="viewPackImages.length > 1" size="small" @click="shiftViewPackGraph(-1)">上一张</el-button>
                <el-button v-if="viewPackImages.length > 1" size="small" @click="shiftViewPackGraph(1)">下一张</el-button>
              </div>
            </div>
          </div>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button
              v-if="isPackQc && normalizeStatus(viewRow?.status) === 'packed'"
              type="success"
              @click="check(viewRow, 1)"
            >核包通过</el-button>
            <el-button :icon="Close" @click="viewVisible = false">取消</el-button>
          </div>
        </template>
      </el-dialog>

      <el-dialog
        v-model="printVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="packPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="pack-print-modal"
        class="add-item-dialog pack-print-dialog"
        @closed="resetPrintDialog"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">标签预览</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="printVisible = false">关闭</button>
          </div>
        </template>
        <div class="pack-print-body">
          <div ref="packLabelRef" class="pack-label-card">
            <div class="pack-label-title">无菌物品包</div>
            <div class="pack-label-main">
              <div class="pack-label-qr-wrap">
                <img v-if="printQrUrl" :src="printQrUrl" alt="包条码" class="pack-label-qr" />
                <div class="pack-label-qr-tip">扫码追溯</div>
              </div>
              <div class="pack-label-fields">
                <div v-for="(col, colIndex) in printLabelColumns" :key="colIndex" class="pack-label-col">
                  <div v-for="item in col" :key="item.label" class="pack-label-row">
                    <span>{{ item.label }}</span>
                    <b :class="{ 'pack-label-expire': item.expire }">{{ item.value }}</b>
                  </div>
                </div>
              </div>
            </div>
            <div class="pack-label-foot">
              <span>装载号：{{ printRow?.sterLoadNo || '' }}</span>
              <span>器械数量：{{ printItemCount }}件</span>
              <span class="pack-label-quality">
                质量状态：
                <em :class="printQualityClass(printRow)">{{ formatPackResult(printRow?.packResult) || '' }}</em>
              </span>
            </div>
          </div>
          <el-form label-width="84px" class="pack-print-form" @submit.prevent>
            <el-form-item label="标签模板">
              <el-select v-model="printTemplateName" class="pack-print-ctl">
                <el-option label="常规包标准标签" value="常规包标准标签" />
              </el-select>
            </el-form-item>
            <el-form-item label="打印机">
              <el-select v-model="printPrinterName" class="pack-print-ctl">
                <el-option label="标签打印机-01" value="标签打印机-01" />
              </el-select>
            </el-form-item>
            <el-form-item label="打印份数">
              <el-input-number v-model="printCopies" :min="1" :max="20" class="pack-print-copies" />
            </el-form-item>
          </el-form>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button type="primary" :loading="printSaving" @click="confirmPrintLabel">打印</el-button>
            <el-button @click="printVisible = false">取消</el-button>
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
            empty-text="暂无包装登记"
            @selection-change="onSelectionChange"
            @sort-change="onListSortChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
            <el-table-column type="index" label="序号" width="64" align="center" :index="itemIndex" fixed />
            <el-table-column prop="barcode" label="单号" min-width="160" show-overflow-tooltip />
            <el-table-column prop="templateCode" label="包编码" min-width="110" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="templateName" label="包名称" min-width="140" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="packerName" label="包装人员" min-width="100" show-overflow-tooltip />
            <el-table-column prop="reviewerName" label="复核人员" min-width="100" show-overflow-tooltip />
            <el-table-column prop="checkerName" label="核包人" min-width="100" show-overflow-tooltip />
            <el-table-column prop="materialName" label="包装材料" min-width="100" show-overflow-tooltip />
            <el-table-column label="包装状态" width="96" align="center">
              <template #default="{ row }">{{ formatPackResult(row.packResult) }}</template>
            </el-table-column>
            <el-table-column label="制单日期" min-width="160" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.packedAt || row.createdAt) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="120" align="center">
              <template #default="{ row }">
                <el-tag :type="statusTagType(row.status)" size="small" effect="light">
                  {{ formatStatus(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="280" align="center" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="normalizeStatus(row.status) === 'packed'"
                  type="primary"
                  link
                  size="small"
                  @click="editInstance(row)"
                >修改</el-button>
                <el-button v-else type="primary" link size="small" @click="viewInstance(row)">查看</el-button>
                <template v-if="normalizeStatus(row.status) === 'packed'">
                  <el-button v-if="isPackQc" type="success" link size="small" @click="check(row, 1)">核包通过</el-button>
                  <el-button v-if="isPackQc" type="warning" link size="small" @click="check(row, 0)">不通过</el-button>
                  <el-button type="danger" link size="small" @click="voidRow(row)">作废</el-button>
                </template>
                <el-button v-if="canPrintLabel(row)" type="primary" link size="small" @click="openPrintDialog(row)">打印</el-button>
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
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { Check, Close, Plus, Refresh, Search } from '@element-plus/icons-vue'
import http from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'

const route = useRoute()
const isPackQc = computed(() => route.path === '/pack-qc' || route.meta?.packQc === true)

const packPanelRef = ref(null)
const list = ref([])
const listLoading = ref(false)
const selected = ref([])
const page = ref(1)
const pageSize = ref(10)
const templates = ref([])
const packableItems = ref([])
const staffs = ref([])
const devices = ref([])
const packMaterialOptions = ['纸塑', '无纺布', '硬质容器']
const createVisible = ref(false)
const createLoading = ref(false)
const saving = ref(false)
const editingPackId = ref('')
const viewVisible = ref(false)
const viewLoading = ref(false)
const viewRow = ref(null)
const viewLinkedPacks = ref([])
const viewLinkedActiveId = ref('')
const viewLinkedTableRef = ref(null)
const viewProductTableRef = ref(null)
const viewSplitRef = ref(null)
const viewGraphIndex = ref(0)
const printVisible = ref(false)
const printSaving = ref(false)
const printRow = ref(null)
const printCopies = ref(1)
const printTemplateName = ref('常规包标准标签')
const printPrinterName = ref('标签打印机-01')
const packLabelRef = ref(null)
const printQrUrl = computed(() => packQrUrl(printRow.value?.barcode))
const printItemCount = ref(0)
const printLabelColumns = computed(() => {
  const row = printRow.value || {}
  return [
    [
      { label: '包名称：', value: row.templateName || '' },
      { label: '包编码：', value: row.templateCode || '' },
      { label: '包装批次：', value: row.barcode || '' },
      { label: '申领科室：', value: printDeptName(row) },
      { label: '手术台次：', value: printSurgerySeq(row) },
      { label: '灭菌方式：', value: formatPrintSterMethod(row.sterMethod) }
    ],
    [
      { label: '包装材料：', value: row.materialName || '' },
      { label: '包装人：', value: row.packerName || '' },
      { label: '复核人：', value: row.reviewerName || '' },
      { label: '灭菌批次：', value: row.sterLoadNo || '' },
      { label: '灭菌日期：', value: formatExpireDate(row.sterilizeDate) },
      { label: '失效日期：', value: formatExpireDate(row.expireDate), expire: true }
    ]
  ]
})
const viewPack = computed(() =>
  (viewLinkedPacks.value || []).find((x) => x.id === viewLinkedActiveId.value) || null
)
const viewLinkedActiveProducts = computed(() => viewPack.value?.products || [])
const viewPackImages = computed(() => toImageList(viewPack.value?.imageUrl))
const linkedPacks = ref([])
const linkedActiveId = ref('')
const linkedTableRef = ref(null)
const linkedProductTableRef = ref(null)
const billSplitRef = ref(null)
const billLeftWidth = ref(620)
const billSplitDragging = ref(false)
const billLeftPaneStyle = computed(() => ({
  width: `${billLeftWidth.value}px`,
  flex: `0 0 ${billLeftWidth.value}px`,
  maxWidth: 'none'
}))
const packGraphIndex = ref(0)
const manualPackVisible = ref(false)
const manualPackLoading = ref(false)
const manualPackItemLoading = ref(false)
const manualPackKeyword = ref('')
const manualPackAllRows = ref([])
const manualPackSelectedPack = ref(null)
const manualPackCurrentPackId = ref('')
const manualPackItemRows = ref([])
const manualPackPage = ref(1)
const manualPackPageSize = ref(10)
const manualPackTreeRef = ref(null)
const refBillVisible = ref(false)
const refBillLoading = ref(false)
const refBillCandidates = ref([])
const refBillSelected = ref([])
const refBillTableRef = ref(null)
const tplCache = new Map()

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

const statusOptions = [
  { value: 'packed', label: '已配包未核' },
  { value: 'checked', label: '已核包' },
  { value: 'in_ster', label: '已装锅未完成' },
  { value: 'ster_done', label: '灭菌结束' },
  { value: 'released', label: '监测放行' },
  { value: 'stored', label: '无菌库在库' },
  { value: 'distributed', label: '已发放未接收' },
  { value: 'received', label: '科室已接收' },
  { value: 'recycled', label: '已回收' },
  { value: 'voided', label: '作废' }
]

function createQuery() {
  return { keyword: '', packerName: '', dateFrom: '', dateTo: '', status: '' }
}
const query = ref(createQuery())
const appliedQuery = ref(createQuery())
const listSortProp = ref('')
const listSortOrder = ref('')
const form = ref(createForm())

const selectedPacked = computed(() =>
  (selected.value || []).filter((r) => normalizeStatus(r.status) === 'packed')
)

const activePack = computed(() =>
  (linkedPacks.value || []).find((x) => x.id === linkedActiveId.value) || null
)

const packDeviceOptions = computed(() => devices.value || [])

const linkedActiveProducts = computed(() => activePack.value?.products || [])

const activePackImages = computed(() => toImageList(activePack.value?.imageUrl))

const linkedPackIds = computed(() => new Set((linkedPacks.value || []).map((x) => x.washItemId || x.id).filter(Boolean)))

const manualPackTreeData = computed(() =>
  (manualPackAllRows.value || []).map((row) => ({
    id: row.id,
    code: row.templateCode || '',
    name: row.templateName || '',
    category: formatPackCategory(row.packCategory) || row.packCategory || '',
    dept: row.ownerDeptName || '',
    raw: row
  }))
)

const manualPackPagedItems = computed(() => {
  const start = (manualPackPage.value - 1) * manualPackPageSize.value
  return (manualPackItemRows.value || []).slice(start, start + manualPackPageSize.value)
})

const filteredList = computed(() => {
  let rows = list.value || []
  const q = appliedQuery.value || {}
  const kw = String(q.keyword || '').trim().toLowerCase()
  if (kw) {
    rows = rows.filter((r) => {
      const text = `${r.barcode || ''} ${r.templateCode || ''} ${r.templateName || ''}`.toLowerCase()
      return text.includes(kw)
    })
  }
  const packer = String(q.packerName || '').trim().toLowerCase()
  if (packer) {
    rows = rows.filter((r) => String(r.packerName || '').toLowerCase().includes(packer))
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
    rows = rows.filter((r) => normalizeStatus(r.status) === normalizeStatus(q.status))
  }
  const listRows = [...rows]
  if (listSortProp.value && listSortOrder.value) {
    const dir = listSortOrder.value === 'ascending' ? 1 : -1
    const prop = listSortProp.value
    listRows.sort((a, b) => {
      const cmp = String(a?.[prop] ?? '').localeCompare(String(b?.[prop] ?? ''), 'zh-CN', {
        numeric: true,
        sensitivity: 'base'
      })
      return cmp === 0 ? 0 : cmp * dir
    })
    return listRows
  }
  return listRows.sort((a, b) => {
    const ta = Date.parse(a?.packedAt || a?.createdAt || '') || 0
    const tb = Date.parse(b?.packedAt || b?.createdAt || '') || 0
    return tb - ta
  })
})

const pagedList = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredList.value.slice(start, start + pageSize.value)
})

function itemIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}

function normalizeStatus(v) {
  return String(v || '').trim().toLowerCase()
}

function formatStatus(v) {
  const s = normalizeStatus(v)
  return statusOptions.find((x) => x.value === s)?.label || v || '-'
}

function statusTagType(v) {
  const s = normalizeStatus(v)
  if (s === 'packed') return 'warning'
  if (s === 'checked' || s === 'released' || s === 'stored') return 'success'
  if (s === 'voided' || s === 'ster_failed') return 'info'
  if (s === 'recycled') return 'info'
  return ''
}

function formatExpireDate(v) {
  if (!v) return ''
  const s = String(v)
  if (/^\d{4}-\d{2}-\d{2}/.test(s)) return s.slice(0, 10)
  return formatCreatedAt(v).slice(0, 10)
}

function packQrUrl(code) {
  const text = String(code || '').trim()
  if (!text) return ''
  return `https://api.qrserver.com/v1/create-qr-code/?size=160x160&margin=4&data=${encodeURIComponent(text)}`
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
  const raw = row?.packedAt || row?.createdAt || ''
  if (!raw) return ''
  if (/^\d{4}-\d{2}-\d{2}T/.test(String(raw))) {
    const d = new Date(raw)
    if (!Number.isNaN(d.getTime())) {
      const pad = (n) => String(n).padStart(2, '0')
      return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
    }
  }
  if (/^\d{4}-\d{2}-\d{2}/.test(String(raw))) return String(raw).slice(0, 10)
  return ''
}

function formatPackCategory(v) {
  const s = String(v || '').trim()
  if (!s) return ''
  return packCategoryOptions.find((x) => x.value === s || x.label === s)?.label || s
}

function formatSterMethod(v) {
  const s = String(v || '').trim().toLowerCase()
  if (s === 'normal' || s === '常温') return '常温'
  if (s === 'high' || s === '高温') return '高温'
  if (s === 'low' || s === '低温') return '低温'
  return v || ''
}

function formatDeviceLabel(d) {
  return [d?.deviceCode, d?.deviceName].filter(Boolean).join(' ') || d?.deviceNo || d?.id || ''
}

function formatPackDevice(row) {
  if (!row) return ''
  const hit = (devices.value || []).find((d) => d.id === row.deviceId)
  if (hit) return formatDeviceLabel(hit)
  return [row.deviceCode, row.deviceName].filter(Boolean).join(' ') || row.deviceNo || ''
}

function formatPrintSterMethod(v) {
  const s = String(v || '').trim().toLowerCase()
  if (!s) return ''
  if (s === 'normal' || s === '常温') return '常温'
  if (s === 'high' || s === '高温' || s.includes('蒸汽')) return '压力蒸汽灭菌'
  if (s === 'low' || s === '低温') return '低温灭菌'
  return v || ''
}

function printDeptName(row) {
  return row?.ownerDeptName || row?.locDeptName || ''
}

function printSurgerySeq(row) {
  return row?.surgeryCode || row?.surgeryName || ''
}

function printQualityClass(row) {
  const text = formatPackResult(row?.packResult)
  if (text === '合格') return 'is-pass'
  if (text === '不合格') return 'is-fail'
  return ''
}

const printableStatus = new Set([
  'checked', 'in_ster', 'ster_done', 'ster_failed', 'released',
  'stored', 'distributed', 'received', 'recycled'
])

function canPrintLabel(row) {
  const status = normalizeStatus(row?.status)
  if (!row?.barcode || status === 'packed' || status === 'voided') return false
  if (printableStatus.has(status)) return true
  return !!(row?.checkedAt || row?.checkerName)
}

function isPackEnabled(row) {
  const v = row?.isActive
  if (v == null || v === '') return true
  return Number(v) !== 0
}

function nowDateTime() {
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

function currentStaffName() {
  try {
    return JSON.parse(localStorage.getItem('cssd_staff') || '{}')?.staffName || ''
  } catch {
    return ''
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

function normalizePackMaterial(raw) {
  const s = String(raw || '').trim()
  if (!s) return ''
  if (s.includes('纸塑')) return '纸塑'
  if (s.includes('无纺布')) return '无纺布'
  if (s.includes('硬质')) return '硬质容器'
  return packMaterialOptions.includes(s) ? s : ''
}

function formatPackResult(v) {
  const s = String(v || '').trim().toLowerCase()
  if (s === 'pass' || s === '合格') return '合格'
  if (s === 'fail' || s === '不合格') return '不合格'
  return v || ''
}

function formatPackWeight(v) {
  if (v == null || v === '') return ''
  const n = Number(v)
  return Number.isFinite(n) ? String(n) : String(v)
}

function applyPackMaterialDefault(pack) {
  if (form.value.materialName) return
  const mapped = normalizePackMaterial(pack?.materialName)
  if (mapped) form.value.materialName = mapped
}

function parseInstrumentJsonList(raw) {
  if (Array.isArray(raw)) return raw
  if (!raw) return []
  try {
    const v = typeof raw === 'string' ? JSON.parse(raw) : raw
    return Array.isArray(v) ? v : []
  } catch {
    return []
  }
}

function toImageList(raw) {
  const list = parseInstrumentJsonList(raw)
    .map((x) => ({ name: x?.name || 'image', dataUrl: x?.dataUrl || '' }))
    .filter((x) => x.dataUrl)
  if (list.length) return list
  const s = String(raw || '').trim()
  if (s.startsWith('data:') || s.startsWith('http://') || s.startsWith('https://') || s.startsWith('/')) {
    return [{ name: 'image', dataUrl: s }]
  }
  return []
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
    manufacturerName: row?.manufacturerName || '',
    barcode: row?.barcode || '',
    qty: row?.qty ?? 1,
    actualQty: row?.actualQty ?? row?.qty ?? 1
  }
}

function cloneTemplateProducts(items) {
  return (items || []).map((row) => mapTemplateProduct(row))
}

function createForm() {
  return {
    barcode: '',
    packedAt: nowDateTime(),
    packerId: currentStaffId(),
    packerName: currentStaffName(),
    reviewerId: '',
    materialName: '',
    deviceId: '',
    packWeightKg: null,
    packResult: 'pass',
    remark: ''
  }
}

function onSelectionChange(rows) {
  selected.value = rows || []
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

async function reload() {
  listLoading.value = true
  try {
    const res = await http.get('/instances', { params: { page: 1, size: 200 } })
    list.value = res?.data?.records || []
  } catch {
    list.value = []
  } finally {
    listLoading.value = false
  }
}

async function loadPackableItems() {
  try {
    const res = await http.get('/pack/packable')
    packableItems.value = Array.isArray(res?.data) ? res.data : []
  } catch {
    packableItems.value = []
  }
}

async function fetchTemplateBundle(templateId) {
  if (!templateId) return { tpl: {}, items: [] }
  if (tplCache.has(templateId)) return tplCache.get(templateId)
  try {
    const res = await http.get(`/md/templates/${templateId}`, { silent: true })
    const bundle = {
      tpl: res?.data?.template || {},
      items: cloneTemplateProducts(res?.data?.items || [])
    }
    tplCache.set(templateId, bundle)
    return bundle
  } catch {
    const empty = { tpl: {}, items: [] }
    tplCache.set(templateId, empty)
    return empty
  }
}

async function buildLinkedPackFromPackable(it) {
  const bundle = await fetchTemplateBundle(it.templateId)
  const remain = Math.max(0, Number(it.remainQty || 0))
  return {
    id: it.washItemId || it.id,
    washItemId: it.washItemId || it.id,
    washBatchId: it.washBatchId || '',
    washBatchNo: it.washBatchNo || '',
    recycleItemId: it.recycleItemId || '',
    templateId: it.templateId || '',
    manual: false,
    billId: it.washBatchId || it.billId || '',
    billNo: it.washBatchNo || it.billNo || '',
    code: it.templateCode || bundle.tpl.templateCode || '',
    name: it.templateName || bundle.tpl.templateName || '',
    category: formatPackCategory(it.packCategory || bundle.tpl.packCategory) || '',
    dept: it.deptName || it.ownerDeptName || bundle.tpl.ownerDeptName || '',
    urgent: Number(it.urgentFlag) === 1,
    infect: Number(it.contaminationFlag) === 1,
    remainQty: remain,
    packQty: 1,
    materialName: it.materialName || bundle.tpl.materialName || '',
    sterMethod: it.sterMethod || bundle.tpl.sterMethod || '',
    imageUrl: it.imageUrl || bundle.tpl.imageUrl || '',
    products: cloneTemplateProducts(bundle.items)
  }
}

function findUnusedPackable(templateId) {
  const used = {}
  for (const pack of linkedPacks.value || []) {
    const key = pack?.washItemId || pack?.id
    if (!key) continue
    used[key] = (used[key] || 0) + Number(pack.packQty || 1)
  }
  return (packableItems.value || []).find((it) => {
    if (!isWashItemPackReady(it)) return false
    if (templateId && it.templateId !== templateId) return false
    const remain = Number(it.remainQty || 0) - Number(used[it.washItemId || it.id] || 0)
    return remain > 0
  }) || null
}

async function openCreateDialog() {
  editingPackId.value = ''
  createVisible.value = true
  createLoading.value = true
  form.value = createForm()
  linkedPacks.value = []
  linkedActiveId.value = ''
  packGraphIndex.value = 0
  tplCache.clear()
  try {
    await loadPackableItems()
  } finally {
    createLoading.value = false
  }
}

function resetCreateForm() {
  editingPackId.value = ''
  form.value = createForm()
  linkedPacks.value = []
  linkedActiveId.value = ''
  packGraphIndex.value = 0
  saving.value = false
}

function onLinkedPackClick(row) {
  if (!row?.id) return
  linkedActiveId.value = row.id
  packGraphIndex.value = 0
  applyPackMaterialDefault(row)
}

function onLinkedCurrentChange(row) {
  if (row?.id) {
    linkedActiveId.value = row.id
    packGraphIndex.value = 0
    applyPackMaterialDefault(row)
  }
}

function removeLinkedPack(id) {
  linkedPacks.value = (linkedPacks.value || []).filter((x) => x.id !== id)
  if (linkedActiveId.value === id) {
    linkedActiveId.value = linkedPacks.value[0]?.id || ''
    packGraphIndex.value = 0
  }
  nextTick(() => {
    const hit = linkedPacks.value.find((x) => x.id === linkedActiveId.value)
    linkedTableRef.value?.setCurrentRow?.(hit || null)
  })
}

function shiftPackGraph(step) {
  const total = activePackImages.value.length
  if (total <= 1) return
  packGraphIndex.value = (packGraphIndex.value + step + total) % total
}

function actualQtyMap(products) {
  const out = {}
  for (const p of products || []) {
    if (!p?.id) continue
    out[p.id] = Number(p.actualQty ?? p.qty ?? 1)
  }
  return out
}

async function submitPack() {
  if (!linkedPacks.value.length) {
    ElMessage.warning('请先添加待配包')
    return
  }
  if (!form.value.packerId) {
    ElMessage.warning('请选择包装人员')
    return
  }
  if (!form.value.materialName) {
    ElMessage.warning('请选择包装材料')
    return
  }
  if (!form.value.packResult) {
    ElMessage.warning('请选择包装状态')
    return
  }
  if (form.value.reviewerId && form.value.reviewerId === form.value.packerId) {
    ElMessage.warning('包装人员与复核人员不得为同一人')
    return
  }
  if (form.value.packWeightKg != null && Number(form.value.packWeightKg) < 0) {
    ElMessage.warning('包重量不能为负数')
    return
  }
  if (!editingPackId.value) {
    for (const pack of linkedPacks.value) {
      if (!pack.washItemId && !pack.recycleItemId) {
        ElMessage.warning(`「${pack.name || pack.code}」缺少已清洗完成的来源明细`)
        return
      }
      const qty = Number(pack.packQty || 1)
      if (qty < 1 || qty > Number(pack.remainQty || 1)) {
        ElMessage.warning(`「${pack.name || pack.code}」本次数量须在 1～剩余可配数量之间`)
        return
      }
    }
  }
  saving.value = true
  try {
    if (editingPackId.value) {
      const pack = linkedPacks.value[0]
      await http.post('/pack/' + editingPackId.value + '/update', {
        packerId: form.value.packerId,
        reviewerId: form.value.reviewerId || '',
        materialName: form.value.materialName,
        deviceId: form.value.deviceId || '',
        packWeightKg: form.value.packWeightKg,
        packResult: form.value.packResult,
        remark: form.value.remark || '',
        items: (pack?.products || []).map((p) => ({
          id: p.id,
          actualQty: Number(p.actualQty ?? p.qty ?? 0)
        }))
      })
      ElMessage.success('修改已保存')
    } else {
      const barcodes = []
      for (const pack of linkedPacks.value) {
        const res = await http.post('/pack', {
          templateId: pack.templateId,
          washItemId: pack.washItemId || '',
          washBatchId: pack.washBatchId || '',
          recycleItemId: pack.recycleItemId || '',
          qty: Number(pack.packQty || 1),
          actualQty: actualQtyMap(pack.products),
          packerId: form.value.packerId,
          reviewerId: form.value.reviewerId || '',
          materialName: form.value.materialName,
          deviceId: form.value.deviceId || '',
          packWeightKg: form.value.packWeightKg,
          packResult: form.value.packResult,
          remark: form.value.remark || ''
        })
        if (res?.data?.barcode) barcodes.push(res.data.barcode)
      }
      ElMessage.success(barcodes.length ? `已配包 ${barcodes.length} 件` : '已配包')
    }
    createVisible.value = false
    await reload()
    page.value = 1
  } catch (e) {
    ElMessage.error(e?.message || (editingPackId.value ? '修改失败' : '配包失败'))
  } finally {
    saving.value = false
  }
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
  if (!templateId) return
  manualPackItemLoading.value = true
  try {
    const bundle = await fetchTemplateBundle(templateId)
    manualPackItemRows.value = cloneTemplateProducts(bundle.items)
  } catch (e) {
    manualPackItemRows.value = []
    ElMessage.error(e?.message || '器械包明细加载失败')
  } finally {
    manualPackItemLoading.value = false
  }
}

async function fetchActivePackTemplates(keyword) {
  const size = 200
  let pageNo = 1
  const all = []
  while (pageNo <= 50) {
    const params = { page: pageNo, size, status: 'active' }
    const kw = String(keyword || '').trim()
    if (kw) params.keyword = kw
    const res = await http.get('/md/templates', { params })
    const records = res?.data?.records || []
    all.push(...records)
    const total = Number(res?.data?.total || 0)
    if (!records.length || all.length >= total) break
    pageNo += 1
  }
  return all.filter(isPackEnabled)
}

async function loadManualPackPage() {
  manualPackLoading.value = true
  try {
    manualPackAllRows.value = await fetchActivePackTemplates(manualPackKeyword.value)
    const first = manualPackAllRows.value[0]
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
  const source = findUnusedPackable(pack.id)
  if (!source) {
    ElMessage.warning('该器械包暂无已清洗完成且仍有剩余的清洗明细')
    return
  }
  if ((linkedPacks.value || []).some((x) => (x.washItemId || x.id) === (source.washItemId || source.id))) {
    ElMessage.warning('该清洗明细已在列表中')
    return
  }
  try {
    const row = await buildLinkedPackFromPackable(source)
    linkedPacks.value = [...linkedPacks.value, row]
    linkedActiveId.value = row.id
    packGraphIndex.value = 0
    applyPackMaterialDefault(row)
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

function normalizeWashBatchStatus(v) {
  return String(v || '').trim().toLowerCase()
}

function billWashStatus(row) {
  const labeled = String(row?.washStatus || '').trim()
  if (labeled === '已清洗' || labeled === '未清洗' || labeled === '清洗中') return labeled
  const status = normalizeWashBatchStatus(row?.batchStatus)
  if (status === 'draft') return '未清洗'
  if (status === 'running') return '清洗中'
  if (status === 'finished' || status === 'done') return '已清洗'
  const packs = row?.packs || []
  if (packs.length) return billWashStatus(packs[0])
  return labeled || '未清洗'
}

function isWashCheckPass(v) {
  const s = String(v || '').trim().toLowerCase()
  return s === 'pass' || s === '合格'
}

function billCheckLabel(row) {
  const raw = row?.checkResult || row?.packs?.[0]?.checkResult || ''
  if (isWashCheckPass(raw)) return '合格'
  const s = String(raw).trim().toLowerCase()
  if (s === 'fail' || s === '不合格') return '不合格'
  return '未检测'
}

function isWashItemPackReady(it) {
  if (!it) return false
  if (it.packReady === true || it.packReady === 'true') {
    return Number(it.remainQty || 0) > 0
  }
  const status = normalizeWashBatchStatus(it.batchStatus)
  const finished = status === 'finished' || status === 'done' || it.washStatus === '已清洗'
  return finished && isWashCheckPass(it.checkResult) && Number(it.remainQty || 0) > 0
}

function billAlreadyLinked(row) {
  const packs = row?.packs || []
  if (!packs.length) return false
  return packs.every((pack) => linkedPackIds.value.has(pack.washItemId || pack.id))
}

function refStatusTagType(status) {
  if (status === '已清洗') return 'success'
  if (status === '清洗中') return 'warning'
  return 'info'
}

function refBillSelectable(row) {
  if (billWashStatus(row) !== '已清洗') return false
  if (!isWashCheckPass(row?.checkResult || row?.packs?.[0]?.checkResult)) return false
  if (billAlreadyLinked(row)) return false
  if (!(row?.packs || []).some((it) => isWashItemPackReady(it))) return false
  return true
}

async function loadRefBillCandidates() {
  refBillLoading.value = true
  try {
    await loadPackableItems()
    const grouped = new Map()
    for (const it of packableItems.value || []) {
      const billId = it.washBatchId || ''
      if (!billId) continue
      if (!grouped.has(billId)) {
        grouped.set(billId, {
          id: billId,
          billNo: it.washBatchNo || '',
          deviceName: [it.deviceNo, it.deviceName].filter(Boolean).join(' ') || '',
          finishedAt: it.finishedAt || it.createdAt || '',
          batchStatus: it.batchStatus || '',
          checkResult: it.checkResult || '',
          washStatus: it.washStatus || '',
          packs: []
        })
      }
      grouped.get(billId).packs.push(it)
    }
    const rows = [...grouped.values()].map((bill) => ({
      ...bill,
      packCount: bill.packs.length,
      urgent: bill.packs.some((p) => Number(p.urgentFlag) === 1),
      infect: bill.packs.some((p) => Number(p.contaminationFlag) === 1)
    }))
    rows.sort((a, b) => (Date.parse(b?.finishedAt || '') || 0) - (Date.parse(a?.finishedAt || '') || 0))
    refBillCandidates.value = rows
    refBillSelected.value = []
  } catch {
    refBillCandidates.value = []
    ElMessage.error('加载清洗单失败')
  } finally {
    refBillLoading.value = false
  }
}

async function confirmRefBills() {
  const picked = (refBillSelected.value || []).filter((row) => refBillSelectable(row))
  if (!picked.length) {
    ElMessage.warning('请先勾选已清洗、检测合格且仍有剩余的清洗单')
    return
  }
  const exist = new Set((linkedPacks.value || []).map((x) => x.washItemId || x.id).filter(Boolean))
  const toAdd = []
  for (const bill of picked) {
    for (const it of bill.packs || []) {
      const rid = it.washItemId || it.id
      if (!rid || exist.has(rid) || !isWashItemPackReady(it)) continue
      toAdd.push(await buildLinkedPackFromPackable(it))
      exist.add(rid)
    }
  }
  if (!toAdd.length) {
    ElMessage.warning('所选清洗单没有剩余可配数量')
    return
  }
  linkedPacks.value = [...linkedPacks.value, ...toAdd]
  if (!linkedActiveId.value && linkedPacks.value.length) linkedActiveId.value = linkedPacks.value[0].id
  else if (toAdd[0]?.id) linkedActiveId.value = toAdd[0].id
  packGraphIndex.value = 0
  applyPackMaterialDefault(linkedPacks.value.find((x) => x.id === linkedActiveId.value) || toAdd[0])
  refBillVisible.value = false
  nextTick(() => {
    const hit = linkedPacks.value.find((x) => x.id === linkedActiveId.value)
    linkedTableRef.value?.setCurrentRow?.(hit || null)
  })
  ElMessage.success(`已引用 ${picked.length} 张清洗单，共 ${toAdd.length} 个包`)
}

function onViewLinkedPackClick(row) {
  if (!row?.id) return
  viewLinkedActiveId.value = row.id
  viewGraphIndex.value = 0
}

function onViewLinkedCurrentChange(row) {
  viewLinkedActiveId.value = row?.id || ''
  viewGraphIndex.value = 0
}

function shiftViewPackGraph(step) {
  const total = viewPackImages.value.length
  if (total <= 1) return
  viewGraphIndex.value = (viewGraphIndex.value + step + total) % total
}

function ensurePackDeviceOption(row) {
  if (!row?.deviceId) return
  if ((devices.value || []).some((d) => d.id === row.deviceId)) return
  devices.value = [{
    id: row.deviceId,
    deviceCode: row.deviceCode || '',
    deviceName: row.deviceName || '',
    deviceNo: row.deviceNo || ''
  }, ...(devices.value || [])]
}

async function editInstance(row) {
  if (!row?.id) return
  if (normalizeStatus(row.status) !== 'packed') {
    ElMessage.warning('仅已配包未核的包装登记可修改')
    return
  }
  ensurePackDeviceOption(row)
  editingPackId.value = row.id
  createVisible.value = true
  createLoading.value = true
  form.value = {
    barcode: row.barcode || '',
    packedAt: formatCreatedAt(row.packedAt) || '',
    packerId: row.packerId || '',
    packerName: row.packerName || '',
    reviewerId: row.reviewerId || '',
    materialName: normalizePackMaterial(row.materialName) || row.materialName || '',
    deviceId: row.deviceId || '',
    packWeightKg: row.packWeightKg == null || row.packWeightKg === '' ? null : Number(row.packWeightKg),
    packResult: row.packResult || 'pass',
    remark: row.remark || ''
  }
  linkedPacks.value = []
  linkedActiveId.value = ''
  packGraphIndex.value = 0
  try {
    const bundle = row.templateId ? await fetchTemplateBundle(row.templateId) : { tpl: {}, items: [] }
    let products = []
    try {
      const res = await http.get('/pack/' + row.id + '/items')
      const items = Array.isArray(res?.data) ? res.data : []
      products = items.length ? items.map((it) => mapTemplateProduct(it)) : cloneTemplateProducts(bundle.items)
    } catch {
      products = cloneTemplateProducts(bundle.items)
    }
    const pack = {
      id: row.id,
      templateId: row.templateId || '',
      code: row.templateCode || bundle.tpl.templateCode || '',
      name: row.templateName || bundle.tpl.templateName || '',
      category: formatPackCategory(row.packCategory || bundle.tpl.packCategory) || '',
      dept: row.ownerDeptName || bundle.tpl.ownerDeptName || '',
      washBatchNo: row.washBatchNo || '',
      packQty: 1,
      remainQty: 1,
      urgent: Number(row.urgentFlag) === 1,
      infect: Number(row.contaminationFlag) === 1,
      imageUrl: bundle.tpl.imageUrl || '',
      materialName: row.materialName || '',
      products
    }
    linkedPacks.value = [pack]
    linkedActiveId.value = pack.id
    await nextTick()
    linkedTableRef.value?.setCurrentRow?.(pack)
  } catch (e) {
    ElMessage.error(e?.message || '加载包装登记失败')
    createVisible.value = false
  } finally {
    createLoading.value = false
  }
}

async function viewInstance(row) {
  viewRow.value = row
  viewLinkedPacks.value = []
  viewLinkedActiveId.value = ''
  viewGraphIndex.value = 0
  viewVisible.value = true
  viewLoading.value = true
  try {
    const bundle = row?.templateId ? await fetchTemplateBundle(row.templateId) : { tpl: {}, items: [] }
    let products = []
    try {
      const res = await http.get('/pack/' + row.id + '/items')
      const items = Array.isArray(res?.data) ? res.data : []
      products = items.length ? items.map((it) => mapTemplateProduct(it)) : cloneTemplateProducts(bundle.items)
    } catch {
      products = cloneTemplateProducts(bundle.items)
    }
    const pack = {
      id: row.id,
      code: row.templateCode || bundle.tpl.templateCode || '',
      name: row.templateName || bundle.tpl.templateName || '',
      category: formatPackCategory(row.packCategory || bundle.tpl.packCategory) || '',
      dept: row.ownerDeptName || bundle.tpl.ownerDeptName || '',
      washBatchNo: row.washBatchNo || '',
      packQty: 1,
      urgent: Number(row.urgentFlag) === 1,
      infect: Number(row.contaminationFlag) === 1,
      imageUrl: bundle.tpl.imageUrl || '',
      products
    }
    viewLinkedPacks.value = [pack]
    viewLinkedActiveId.value = pack.id
    await nextTick()
    viewLinkedTableRef.value?.setCurrentRow?.(pack)
  } catch {
    viewLinkedPacks.value = []
    viewLinkedActiveId.value = ''
  } finally {
    viewLoading.value = false
  }
}

function resetView() {
  viewRow.value = null
  viewLinkedPacks.value = []
  viewLinkedActiveId.value = ''
  viewGraphIndex.value = 0
}

async function check(row, pass) {
  if (!isPackQc.value) return
  if (!row?.id) return
  try {
    await http.post('/pack/' + row.id + '/check', { pass, reason: pass ? '' : '清单不符' })
    ElMessage.success(pass ? '已核包' : '保持未核')
    viewVisible.value = false
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '核包失败')
  }
}

async function checkSelectedPacked() {
  if (!isPackQc.value) return
  const rows = selectedPacked.value
  if (!rows.length) {
    ElMessage.warning('请先勾选已配包未核的包装登记')
    return
  }
  let ok = 0
  for (const row of rows) {
    try {
      await http.post('/pack/' + row.id + '/check', { pass: 1, reason: '' })
      ok += 1
    } catch {
      /* continue */
    }
  }
  selected.value = []
  await reload()
  if (ok) ElMessage.success(`已核包 ${ok} 条`)
  else ElMessage.error('核包失败')
}

async function voidRow(row) {
  if (!row?.id) return
  try {
    await ElMessageBox.confirm(`确认作废包装「${row.barcode || row.templateName || ''}」？`, '作废确认', {
      type: 'warning',
      confirmButtonText: '作废',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await http.post('/pack/' + row.id + '/void')
    ElMessage.success('已作废')
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '作废失败')
  }
}

async function openPrintDialog(row) {
  if (!canPrintLabel(row)) {
    ElMessage.warning('核包通过后才能打印')
    return
  }
  if (!row?.barcode) {
    ElMessage.warning('该包装登记没有条码，不能打印')
    return
  }
  printRow.value = row
  printCopies.value = 1
  printItemCount.value = 0
  printTemplateName.value = '常规包标准标签'
  printPrinterName.value = '标签打印机-01'
  printVisible.value = true
  try {
    const res = await http.get('/pack/' + row.id + '/items')
    const items = Array.isArray(res?.data) ? res.data : []
    printItemCount.value = items.reduce((sum, it) => sum + Number(it?.actualQty ?? it?.qty ?? 0), 0)
  } catch {
    printItemCount.value = 0
  }
}

function resetPrintDialog() {
  printRow.value = null
  printSaving.value = false
  printCopies.value = 1
  printItemCount.value = 0
}

function escapePrintText(v) {
  return String(v || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
}

function buildPrintLabelHtml() {
  const row = printRow.value || {}
  const copies = Math.max(1, Number(printCopies.value || 1))
  const qr = packQrUrl(row.barcode)
  const quality = formatPackResult(row.packResult) || ''
  const qualityClass = printQualityClass(row)
  const columns = printLabelColumns.value || []
  const fieldHtml = columns.map((col) => {
    const rows = (col || []).map((item) =>
      `<div class="row"><span>${escapePrintText(item.label)}</span><b class="${item.expire ? 'expire' : ''}">${escapePrintText(item.value)}</b></div>`
    ).join('')
    return `<div class="col">${rows}</div>`
  }).join('')
  const card = `<div class="card">
    <div class="title">无菌物品包</div>
    <div class="main">
      <div class="qr"><img src="${qr}" alt="包条码" /><div>扫码追溯</div></div>
      <div class="fields">${fieldHtml}</div>
    </div>
    <div class="foot">
      <span>装载号：${escapePrintText(row.sterLoadNo)}</span>
      <span>器械数量：${Number(printItemCount.value || 0)}件</span>
      <span>质量状态：<em class="${qualityClass}">${escapePrintText(quality)}</em></span>
    </div>
  </div>`
  return Array.from({ length: copies }, () => card).join('')
}

async function confirmPrintLabel() {
  const row = printRow.value
  if (!canPrintLabel(row)) {
    ElMessage.warning('核包通过后才能打印')
    return
  }
  if (!row?.barcode) return
  printSaving.value = true
  try {
    await http.post('/print', { barcode: row.barcode, phase: 'process', writeRfid: false })
    const win = window.open('', '_blank', 'width=720,height=640')
    if (!win) {
      ElMessage.warning('浏览器拦截了打印窗口，请允许弹窗后重试')
      return
    }
    win.document.write(`<!DOCTYPE html><html><head><meta charset="utf-8"><title>包装标签</title>
<style>
  body{margin:16px;font-family:Microsoft YaHei,sans-serif;color:#1f2a37}
  .card{width:560px;padding:12px 16px 10px;border:1px solid #d1d5db;border-radius:10px;margin-bottom:12px;box-sizing:border-box}
  .title{text-align:center;font-size:20px;font-weight:700;margin-bottom:8px}
  .main{display:flex;align-items:center;gap:14px}
  .qr{width:108px;flex-shrink:0;text-align:center}
  .qr img{width:100px;height:100px}
  .qr div{margin-top:4px;font-size:12px}
  .fields{flex:1;min-width:0;display:grid;grid-template-columns:minmax(0,1.12fr) minmax(0,.88fr);column-gap:18px;align-items:start}
  .col{display:flex;flex-direction:column;gap:2px;min-width:0}
  .row{display:flex;align-items:baseline;gap:2px;font-size:13px;line-height:1.45}
  .row span{flex-shrink:0;white-space:nowrap}
  .row b{font-weight:600;word-break:break-all}
  .row b.expire{color:#dc2626}
  .foot{display:flex;align-items:center;justify-content:space-between;margin-top:8px;font-size:13px}
  .foot em{font-style:normal;padding:1px 8px;border-radius:4px}
  .foot em.is-pass{background:#22c55e;color:#fff}
  .foot em.is-fail{background:#ef4444;color:#fff}
</style></head><body>${buildPrintLabelHtml()}</body></html>`)
    win.document.close()
    win.focus()
    setTimeout(() => {
      win.print()
      win.close()
    }, 400)
    printVisible.value = false
    ElMessage.success('已发送打印')
  } catch (e) {
    ElMessage.error(e?.message || '打印失败')
  } finally {
    printSaving.value = false
  }
}

async function loadStaffs() {
  try {
    staffs.value = ((await http.get('/md/staffs', { params: { size: 200 } })).data.records || [])
      .filter((s) => s.isActive !== 0)
  } catch {
    staffs.value = []
  }
}

async function loadDevices() {
  try {
    devices.value = ((await http.get('/md/devices', { params: { page: 1, size: 500 } })).data.records || [])
      .filter((d) => d && d.isActive !== 0)
  } catch {
    devices.value = []
  }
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
  await loadStaffs()
  await loadDevices()
  await reload()
})
</script>

<style scoped>
.pack-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
}
.pack-panel {
  position: relative;
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-height: 0;
  overflow: hidden;
}
.pack-panel :deep(.pack-dialog-modal.el-overlay),
.pack-panel :deep(.pack-ref-bill-modal.el-overlay),
.pack-panel :deep(.pack-cfg-modal.el-overlay),
.pack-panel :deep(.pack-print-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 20 !important;
}
.pack-panel :deep(.pack-ref-bill-modal.el-overlay),
.pack-panel :deep(.pack-cfg-modal.el-overlay),
.pack-panel :deep(.pack-print-modal.el-overlay) {
  z-index: 30 !important;
  background-color: rgba(15, 23, 42, 0.28) !important;
}
.pack-panel :deep(.pack-dialog-modal .el-overlay-dialog),
.pack-panel :deep(.pack-ref-bill-modal .el-overlay-dialog),
.pack-panel :deep(.pack-cfg-modal .el-overlay-dialog),
.pack-panel :deep(.pack-print-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: stretch !important;
  justify-content: stretch !important;
  padding: 3px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.pack-panel :deep(.pack-ref-bill-modal .el-overlay-dialog),
.pack-panel :deep(.pack-print-modal .el-overlay-dialog) {
  align-items: center !important;
  justify-content: center !important;
  padding: 40px !important;
}
.pack-panel :deep(.add-item-dialog.el-dialog) {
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
.pack-panel :deep(.add-item-dialog.ref-bill-dialog.el-dialog) {
  width: min(1080px, 94%) !important;
  max-width: 1080px !important;
  height: min(70vh, 640px) !important;
}
.pack-panel :deep(.add-item-dialog.pack-print-dialog.el-dialog) {
  width: min(620px, 94%) !important;
  max-width: 620px !important;
  height: auto !important;
  max-height: min(90vh, 820px) !important;
}
.pack-panel :deep(.add-item-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  flex-shrink: 0;
}
.pack-panel :deep(.add-item-dialog .el-dialog__body) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  padding: 3px !important;
  display: flex;
  flex-direction: column;
}
.pack-panel :deep(.add-item-dialog .el-dialog__footer) {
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
.manage-view-hint {
  font-size: 13px;
  color: #606266;
  padding-left: 4px;
}
.add-form-row-break {
  flex-basis: 100%;
  width: 100%;
  height: 0;
  margin: 0;
  padding: 0;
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
.add-field--bill { width: 168px; }
.add-field--tpl { width: 240px; }
.add-field--item { width: 320px; }
.add-field--qty { width: 140px; }
.add-field--sm { width: 140px; }
.add-field--datetime { width: 186px; }
.add-field--staff { width: 200px; }
.add-field--pack { width: 160px; }
.add-field--mode { width: 120px; }
.add-field--device { width: 180px; }
.add-field-remark { width: 220px; }
.add-form-grid :deep(.add-field--bill.el-input) { width: 168px; }
.add-form-grid :deep(.add-field--tpl.el-input),
.add-form-grid :deep(.add-field--tpl.el-select) { width: 240px; }
.add-form-grid :deep(.add-field--item.el-select) { width: 320px; }
.add-form-grid :deep(.add-field--sm.el-input) { width: 140px; }
.add-form-grid :deep(.add-field--datetime.el-input) { width: 186px; }
.add-form-grid :deep(.add-field--staff.el-input),
.add-form-grid :deep(.add-field--staff.el-select) { width: 200px; }
.add-form-grid :deep(.add-field--pack.el-input),
.add-form-grid :deep(.add-field--pack.el-select) { width: 160px; }
.add-form-grid :deep(.add-field--mode.el-input),
.add-form-grid :deep(.add-field--mode.el-select) { width: 120px; }
.add-form-grid :deep(.add-field--device.el-input),
.add-form-grid :deep(.add-field--device.el-select) { width: 180px; }
.add-form-grid :deep(.add-field--qty.el-input-number),
.add-form-grid :deep(.add-field--qty.el-input) { width: 140px; }
.add-form-grid :deep(.add-field-remark.el-input) { width: 220px; }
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
.bill-detail-body {
  flex: 1;
  min-height: 0;
}
.bill-detail-body .add-draft-table :deep(.el-table__header .el-table__cell) {
  height: 40px;
  padding-top: 0;
  padding-bottom: 0;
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
.pack-actual-qty {
  width: 92px;
}
.pack-graph-box {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  min-height: 72px;
  padding: 6px 8px;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
}
.pack-graph-label {
  font-size: 13px;
  color: #334155;
  font-weight: 600;
}
.pack-graph-img {
  height: 60px;
  max-width: 160px;
  object-fit: contain;
  border: 1px solid #e6eaf0;
  border-radius: 4px;
  background: #f8fafc;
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
  padding: 10px 12px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
  box-sizing: border-box;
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
.pack-print-body {
  padding: 16px 18px 8px;
  overflow: auto;
}
.pack-label-card {
  padding: 12px 16px 10px;
  background: #f8fafc;
  border: 1px solid #d1d5db;
  border-radius: 10px;
}
.pack-label-title {
  text-align: center;
  font-size: 20px;
  font-weight: 700;
  color: #111827;
  margin-bottom: 8px;
}
.pack-label-main {
  display: flex;
  align-items: center;
  gap: 14px;
}
.pack-label-qr-wrap {
  width: 108px;
  flex-shrink: 0;
  text-align: center;
}
.pack-label-qr {
  width: 100px;
  height: 100px;
  background: #fff;
}
.pack-label-qr-tip {
  margin-top: 4px;
  font-size: 12px;
  color: #1f2a37;
}
.pack-label-fields {
  flex: 1;
  min-width: 0;
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(0, 0.88fr);
  column-gap: 18px;
  align-items: start;
}
.pack-label-col {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}
.pack-label-row {
  display: flex;
  align-items: baseline;
  gap: 2px;
  font-size: 13px;
  line-height: 1.45;
  color: #1f2a37;
}
.pack-label-row span {
  flex-shrink: 0;
  white-space: nowrap;
}
.pack-label-row b {
  font-weight: 600;
  word-break: break-all;
}
.pack-label-expire {
  color: #dc2626;
}
.pack-label-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
  font-size: 13px;
  color: #1f2a37;
}
.pack-label-quality em {
  font-style: normal;
  padding: 1px 8px;
  border-radius: 4px;
}
.pack-label-quality em.is-pass {
  background: #22c55e;
  color: #fff;
}
.pack-label-quality em.is-fail {
  background: #ef4444;
  color: #fff;
}
.pack-print-form {
  margin-top: 16px;
}
.pack-print-ctl {
  width: 240px;
}
.pack-print-copies {
  width: 140px;
}
</style>
