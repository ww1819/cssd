<template>
  <div class="page apply-page">
    <div ref="applyPanelRef" class="apply-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="searchList">
          <div class="search-row">
            <el-form-item label="单号">
              <el-input
                v-model="query.formNo"
                clearable
                placeholder="单号"
                class="search-ctl search-ctl--bill"
                @keyup.enter="searchList"
              />
            </el-form-item>
            <el-form-item label="申领单号">
              <el-input
                v-model="query.billNo"
                clearable
                placeholder="申领单号"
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
                <el-option label="待发放" value="draft" />
                <el-option label="已经发放" value="submitted" />
                <el-option label="部分发放" value="partial" />
                <el-option label="已完成" value="closed" />
              </el-select>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div class="action-box">
        <el-button type="primary" @click="openAddDialog">新增单据</el-button>
        <el-button type="success" @click="submitSelected">确认发放</el-button>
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
        @opened="layoutBillTables"
        @closed="resetAddForm"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">{{ addDialogTitle }}</span>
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
                <el-input :model-value="form.formNo" disabled placeholder="保存后自动生成" class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="申领单号">
                <el-input :model-value="form.sourceApplyNo || form.billNo" disabled placeholder="引用科室申领单后带出" class="add-field add-field--bill" />
              </el-form-item>
              <el-form-item label="仓库">
                <el-select
                  v-model="form.warehouseId"
                  filterable
                  clearable
                  placeholder="请选择仓库"
                  class="add-field add-field--dept add-field--emph"
                  :disabled="viewOnly"
                  @change="onWarehouseChange"
                >
                  <el-option
                    v-for="w in warehouses"
                    :key="w.id"
                    :label="w.warehouseName || w.warehouseCode"
                    :value="w.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="科室">
                <el-select v-model="form.deptId" filterable clearable placeholder="请选择科室" class="add-field add-field--dept add-field--emph" :disabled="viewOnly || !!form.sourceApplyId">
                  <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
                </el-select>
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
          </div>
          <div v-if="!viewOnly" class="add-action-box">
            <el-button type="primary" @click="openSourceApplyDialog">引用科室申领单</el-button>
            <el-input
              ref="packCodeInputRef"
              v-model="pickPackCode"
              clearable
              placeholder="包编码"
              class="add-field add-field--tpl"
              @keyup.enter="addDetailLine"
            />
            <el-input-number v-model="pickQty" :min="1" :controls="false" class="add-field add-field--qty" />
            <span v-if="pickStockText" class="stock-hint">{{ pickStockText }}</span>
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
                  @row-click="onLinkedPackClick"
                  @current-change="onLinkedCurrentChange"
                >
                  <el-table-column prop="templateCode" label="包编码" min-width="110" show-overflow-tooltip />
                  <el-table-column prop="templateName" label="包名称" min-width="140" show-overflow-tooltip />
                  <el-table-column label="包类别" min-width="100" show-overflow-tooltip>
                    <template #default="{ row }">{{ formatPackCategory(row.packCategory) }}</template>
                  </el-table-column>
                  <el-table-column label="库存数量" width="90" align="center">
                    <template #default="{ row }">{{ stockQtyOf(row.templateId) }}</template>
                  </el-table-column>
                  <el-table-column label="数量" width="100" align="center">
                    <template #default="{ row }">
                      <el-input-number
                        v-if="!viewOnly"
                        v-model="row.qty"
                        :min="1"
                        :max="Math.max(1, stockQtyOf(row.templateId) || 1)"
                        :controls="false"
                        class="line-qty"
                        @click.stop
                      />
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
            <div
              class="bill-split-handle"
              title="左右拖动调整宽度"
              @mousedown.prevent="onBillSplitDown"
            ></div>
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
            <el-button v-if="!viewOnly" type="primary" @click="openStockDialog">添加明细</el-button>
            <el-button @click="addVisible = false">取消</el-button>
            <el-button v-if="!viewOnly" type="primary" :loading="saving" @click="saveBill">保存</el-button>
          </div>
        </template>
      </el-dialog>

      <el-dialog
        v-model="stockVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="applyPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="apply-stock-modal"
        class="add-item-dialog"
        @opened="layoutStockTable"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">仓库库存包 — {{ currentWarehouseName || '未选仓库' }}</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="stockVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main">
          <div class="add-search-box">
            <el-form :inline="true" class="add-form-grid add-form-grid--row" @submit.prevent="searchStockPacks">
              <el-form-item label="关键字">
                <el-input
                  v-model="stockKeyword"
                  clearable
                  placeholder="包编码 / 包名称"
                  class="add-field add-field--tpl"
                  @keyup.enter="searchStockPacks"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :icon="Search" @click="searchStockPacks">搜索</el-button>
                <el-button :icon="Refresh" @click="resetStockQuery">重置</el-button>
              </el-form-item>
            </el-form>
          </div>
          <div ref="stockSplitRef" class="pack-cfg-body bill-detail-body bill-split-body">
            <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill" :style="stockLeftPaneStyle">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="stockTableRef"
                  v-loading="stockLoading"
                  :data="filteredStockPacks"
                  border
                  height="100%"
                  class="detail-table add-draft-table"
                  empty-text="该仓库暂无库存包"
                  highlight-current-row
                  row-key="templateId"
                  @selection-change="onStockSelectionChange"
                  @row-click="onStockPackClick"
                  @current-change="onStockCurrentChange"
                >
                  <el-table-column type="selection" width="48" align="center" header-align="center" />
                  <el-table-column type="index" label="序号" width="64" align="center" />
                  <el-table-column prop="templateCode" label="包编码" min-width="120" show-overflow-tooltip />
                  <el-table-column prop="templateName" label="包名称" min-width="160" show-overflow-tooltip />
                  <el-table-column label="包类别" min-width="100" show-overflow-tooltip>
                    <template #default="{ row }">{{ formatPackCategory(row.packCategory) }}</template>
                  </el-table-column>
                  <el-table-column prop="stockQty" label="库存数量" width="90" align="center" />
                  <el-table-column prop="deptName" label="科室" min-width="120" show-overflow-tooltip />
                </el-table>
              </div>
            </div>
            <div
              class="bill-split-handle"
              title="左右拖动调整宽度"
              @mousedown.prevent="onStockSplitDown"
            ></div>
            <div class="pack-cfg-main">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="stockProductTableRef"
                  v-loading="stockDetailLoading"
                  :data="stockProducts"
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
            <el-button @click="stockVisible = false">取消</el-button>
            <el-button type="primary" @click="confirmStockPacks">确定</el-button>
          </div>
        </template>
      </el-dialog>

      <el-dialog
        v-model="sourceVisible"
        destroy-on-close
        :show-close="false"
        :append-to-body="false"
        :append-to="applyPanelRef || 'body'"
        :close-on-click-modal="false"
        modal-class="apply-stock-modal"
        class="add-item-dialog"
        @opened="layoutSourceTables"
      >
        <template #header>
          <div class="add-dialog-hd">
            <span class="add-dialog-title">引用科室申领单</span>
            <button type="button" class="add-dialog-close" title="关闭" @click="sourceVisible = false">关闭</button>
          </div>
        </template>
        <div class="add-dialog-main">
          <div class="add-search-box">
            <el-form :inline="true" class="add-form-grid add-form-grid--row" @submit.prevent="searchSourceApplies">
              <el-form-item label="申领单号">
                <el-input
                  v-model="sourceKeyword"
                  clearable
                  placeholder="申领单号 / 科室"
                  class="add-field add-field--tpl"
                  @keyup.enter="searchSourceApplies"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :icon="Search" @click="searchSourceApplies">搜索</el-button>
                <el-button :icon="Refresh" @click="resetSourceQuery">重置</el-button>
              </el-form-item>
            </el-form>
          </div>
          <div ref="sourceSplitRef" class="pack-cfg-body bill-detail-body bill-split-body">
            <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill" :style="sourceLeftPaneStyle">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="sourceTableRef"
                  v-loading="sourceLoading"
                  :data="filteredSourceApplies"
                  border
                  height="100%"
                  class="detail-table add-draft-table"
                  empty-text="暂无可引用的科室申领单"
                  highlight-current-row
                  @row-click="onSourceApplyClick"
                  @current-change="onSourceApplyCurrentChange"
                >
                  <el-table-column type="index" label="序号" width="64" align="center" />
                  <el-table-column prop="billNo" label="申领单号" min-width="150" show-overflow-tooltip />
                  <el-table-column prop="deptName" label="科室" min-width="120" show-overflow-tooltip />
                  <el-table-column prop="applySourceLabel" label="申领来源" min-width="100" align="center" />
                  <el-table-column prop="remainQty" label="剩余数量" width="90" align="center" />
                  <el-table-column prop="statusLabel" label="状态" width="96" align="center" />
                  <el-table-column prop="submittedAt" label="提交日期" width="120" align="center" />
                </el-table>
              </div>
            </div>
            <div
              class="bill-split-handle"
              title="左右拖动调整宽度"
              @mousedown.prevent="onSourceSplitDown"
            ></div>
            <div class="pack-cfg-main">
              <div class="add-dialog-table-wrap">
                <el-table
                  ref="sourceItemTableRef"
                  :data="sourceItems"
                  border
                  height="100%"
                  class="detail-table add-draft-table"
                  empty-text="请选择左侧申领单查看明细"
                >
                  <el-table-column type="index" label="序号" width="64" align="center" />
                  <el-table-column prop="templateCode" label="包编码" min-width="110" show-overflow-tooltip />
                  <el-table-column prop="templateName" label="包名称" min-width="140" show-overflow-tooltip />
                  <el-table-column prop="qty" label="申领数量" width="90" align="center" />
                  <el-table-column prop="distQty" label="已发数量" width="90" align="center" />
                  <el-table-column prop="remainQty" label="剩余数量" width="90" align="center" />
                  <el-table-column prop="stockQty" label="库存数量" width="90" align="center" />
                </el-table>
              </div>
            </div>
          </div>
        </div>
        <template #footer>
          <div class="add-dialog-ft">
            <el-button @click="sourceVisible = false">取消</el-button>
            <el-button type="primary" @click="confirmSourceApply">确定</el-button>
          </div>
        </template>
      </el-dialog>

      <div class="dist-print-host" aria-hidden="true">
        <div class="dist-print-sheet">
          <div class="dist-print-title">消毒供应中心发放单</div>
          <div class="dist-print-meta dist-print-meta--top">
            <div class="dist-print-fields">
              <span>发放单号：{{ printSheet.formNo }}</span>
              <span>打印时间：{{ printSheet.printAt }}</span>
              <span>申领科室：{{ printSheet.deptName }}</span>
              <span>申领类型：{{ printSheet.applyTypeLabel }}</span>
            </div>
            <div class="dist-print-copies">第 1 联 存根联　　第 2 联 签收联</div>
          </div>
          <div class="dist-print-meta">
            <span>手术日期：{{ printSheet.surgeryDate }}</span>
            <span>申领人：{{ printSheet.applicantName }}</span>
            <span>优先等级：{{ printSheet.priorityLabel }}</span>
            <span>需术日期：{{ printSheet.needSurgeryDate }}</span>
            <span>手术台次：{{ printSheet.sessionNo }}</span>
          </div>
          <table class="dist-print-table">
            <thead>
              <tr>
                <th class="col-idx">序号</th>
                <th>包名称</th>
                <th class="col-bc">包条码</th>
                <th class="col-qty">数量</th>
                <th class="col-batch">灭菌批次</th>
                <th class="col-exp">失效日期</th>
                <th class="col-imp">植入物</th>
                <th class="col-loc">库位</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(it, i) in printSheet.lines" :key="i">
                <td class="c">{{ i + 1 }}</td>
                <td>{{ it.templateName }}</td>
                <td class="c">{{ it.barcode }}</td>
                <td class="c">{{ it.qty }}</td>
                <td class="c">{{ it.sterBatch }}</td>
                <td class="c">{{ it.expireDate }}</td>
                <td class="c">{{ it.implant }}</td>
                <td class="c">{{ it.location }}</td>
              </tr>
            </tbody>
          </table>
          <div class="dist-print-sum">
            <span>申请：{{ printSheet.applyQty }}</span>
            <span>实发：{{ printSheet.distQty }}</span>
            <span>缺货：{{ printSheet.shortQty }}</span>
          </div>
          <div class="dist-print-sign">
            <span>科室签收：<i class="dist-print-line"></i> 签收人</span>
            <span>签收时间：<i class="dist-print-line"></i></span>
            <span>发放人：{{ printSheet.distStaff }}</span>
            <span>复放人：{{ printSheet.reviewer }}</span>
          </div>
          <div class="dist-print-note">请核对包条码、失效日期和包装完整性后签收</div>
        </div>
      </div>

      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table
            v-loading="listLoading"
            :data="pagedList"
            border
            height="100%"
            class="detail-table"
            empty-text="暂无发放登记"
            @selection-change="onSelectionChange"
            @sort-change="onSortChange"
          >
            <el-table-column type="selection" width="48" align="center" header-align="center" fixed :selectable="canSelectDraft" />
            <el-table-column type="index" label="序号" width="64" align="center" :index="itemIndex" fixed />
            <el-table-column prop="formNo" label="单号" min-width="170" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="warehouseName" label="仓库" min-width="140" show-overflow-tooltip />
            <el-table-column prop="displayApplyNo" label="申领单号" min-width="160" sortable="custom" show-overflow-tooltip />
            <el-table-column prop="deptName" label="申请科室" min-width="120" sortable="custom" show-overflow-tooltip />
            <el-table-column label="制单人" min-width="100" show-overflow-tooltip>
              <template #default="{ row }">{{ row.applicantName || row.createdByName || '' }}</template>
            </el-table-column>
            <el-table-column label="制单日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatCreatedAt(row.createdAt || row.submittedAt) }}</template>
            </el-table-column>
            <el-table-column prop="qty" label="数量" width="80" align="center" />
            <el-table-column label="状态" width="110" align="center">
              <template #default="{ row }">
                <el-tag :type="statusTagType(row.billStatus)" size="small" effect="light">
                  {{ formatStatus(row.billStatus) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="发放日期" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ formatDistAt(row) }}</template>
            </el-table-column>
            <el-table-column label="发放人" min-width="100" show-overflow-tooltip>
              <template #default="{ row }">{{ formatDistStaff(row) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="180" align="center" fixed="right">
              <template #default="{ row }">
                <template v-if="row.billStatus !== 'draft'">
                  <el-button type="primary" link size="small" @click="viewBill(row)">查看</el-button>
                  <el-button type="primary" link size="small" @click="printBill(row)">打印</el-button>
                </template>
                <template v-else>
                  <el-button type="primary" link size="small" @click="editBill(row)">修改</el-button>
                  <el-button type="danger" link size="small" @click="removeBill(row)">删除</el-button>
                </template>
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
import { Refresh, Search } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api'

const applyPanelRef = ref(null)
const listLoading = ref(false)
const dialogLoading = ref(false)
const saving = ref(false)
const addVisible = ref(false)
const viewOnly = ref(false)
const editingId = ref('')
const depts = ref([])
const templates = ref([])
const warehouses = ref([])
const warehouseStock = ref([])
const list = ref([])
const lines = ref([])
const selectedRows = ref([])
const pickPackCode = ref('')
const pickQty = ref(1)
const pickStockText = ref('')
const packCodeInputRef = ref(null)
const stockVisible = ref(false)
const sourceVisible = ref(false)
const sourceLoading = ref(false)
const sourceKeyword = ref('')
const sourceAppliedKeyword = ref('')
const sourceApplies = ref([])
const sourceActiveId = ref('')
const sourceItems = ref([])
const sourceTableRef = ref(null)
const sourceItemTableRef = ref(null)
const sourceSplitRef = ref(null)
const sourceLeftWidth = ref(620)
const sourceSplitDragging = ref(false)
const sourceLeftPaneStyle = computed(() => ({
  width: `${sourceLeftWidth.value}px`,
  flex: `0 0 ${sourceLeftWidth.value}px`,
  maxWidth: 'none'
}))
const printLoading = ref(false)
const printSheet = ref(createPrintSheet())
const stockLoading = ref(false)
const stockKeyword = ref('')
const stockAppliedKeyword = ref('')
const stockSelected = ref([])
const stockTableRef = ref(null)
const stockProductTableRef = ref(null)
const stockSplitRef = ref(null)
const stockLeftWidth = ref(620)
const stockSplitDragging = ref(false)
const stockActiveId = ref('')
const stockProducts = ref([])
const stockDetailLoading = ref(false)
const stockDetailCache = new Map()
const stockLeftPaneStyle = computed(() => ({
  width: `${stockLeftWidth.value}px`,
  flex: `0 0 ${stockLeftWidth.value}px`,
  maxWidth: 'none'
}))
const page = ref(1)
const pageSize = ref(10)
const sortProp = ref('')
const sortOrder = ref('')
const linkedActiveId = ref('')
const linkedTableRef = ref(null)
const productTableRef = ref(null)
const billSplitRef = ref(null)
const billLeftWidth = ref(620)
const billSplitDragging = ref(false)
const billLeftPaneStyle = computed(() => ({
  width: `${billLeftWidth.value}px`,
  flex: `0 0 ${billLeftWidth.value}px`,
  maxWidth: 'none'
}))

const packCategoryMap = {
  cssd_set: '常规包',
  or_set: '手术室包',
  loan: '寄消包',
  external: '外来器械包',
  once: '一次性',
  instrument: '常规包',
  dressing: '敷料包'
}

function formatLocalDate(d = new Date()) {
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}
function defaultDateRange() {
  const to = new Date()
  const from = new Date()
  from.setDate(from.getDate() - 5)
  return { dateFrom: formatLocalDate(from), dateTo: formatLocalDate(to) }
}
function createQuery() {
  const dates = defaultDateRange()
  return { formNo: '', billNo: '', deptId: '', dateFrom: dates.dateFrom, dateTo: dates.dateTo, status: '' }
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
    formNo: '',
    billNo: '',
    sourceApplyId: '',
    sourceApplyNo: '',
    billStatus: 'draft',
    warehouseId: warehouses.value[0]?.id || '',
    deptId: '',
    applicantName: currentStaffName(),
    remark: ''
  }
}
function createPrintSheet() {
  return {
    formNo: '',
    printAt: '',
    deptName: '',
    applyTypeLabel: '',
    surgeryDate: '',
    applicantName: '',
    priorityLabel: '普通',
    needSurgeryDate: '',
    sessionNo: '',
    lines: [],
    applyQty: 0,
    distQty: 0,
    shortQty: 0,
    distStaff: '',
    reviewer: ''
  }
}
const form = ref(createForm())

const addDialogTitle = computed(() => {
  if (viewOnly.value) return '查看单据'
  if (editingId.value) return '修改单据'
  return '新增单据'
})
const totalQty = computed(() => (lines.value || []).reduce((sum, row) => sum + Number(row.qty || 0), 0))
const currentWarehouseName = computed(() => {
  const hit = warehouses.value.find((w) => w.id === form.value.warehouseId)
  return hit?.warehouseName || hit?.warehouseCode || form.value.warehouseName || ''
})
const filteredSourceApplies = computed(() => {
  const kw = String(sourceAppliedKeyword.value || '').trim().toLowerCase()
  const rows = sourceApplies.value || []
  if (!kw) return rows
  return rows.filter((r) =>
    String(r.billNo || '').toLowerCase().includes(kw)
    || String(r.deptName || '').toLowerCase().includes(kw)
  )
})
const filteredStockPacks = computed(() => {
  const kw = String(stockAppliedKeyword.value || '').trim().toLowerCase()
  const rows = warehouseStock.value || []
  if (!kw) return rows
  return rows.filter((r) =>
    String(r.templateCode || '').toLowerCase().includes(kw)
    || String(r.templateName || '').toLowerCase().includes(kw)
  )
})
const selectedDrafts = computed(() => (selectedRows.value || []).filter((r) => r.billStatus === 'draft'))
const listDrafts = computed(() => (filteredList.value || []).filter((r) => r.billStatus === 'draft'))
const activePack = computed(() => (lines.value || []).find((x) => lineKey(x) === linkedActiveId.value) || null)
const activeProducts = computed(() => activePack.value?.products || [])

function lineKey(row) {
  return String(row?.id || row?.templateId || '')
}

function formatPackCategory(v) {
  const s = String(v || '').trim()
  return packCategoryMap[s] || s || ''
}

function stockQtyOf(templateId) {
  if (!templateId) return 0
  const hit = (warehouseStock.value || []).find((x) => x.templateId === templateId)
  return Number(hit?.stockQty || 0)
}

function isStockAvailable(row) {
  if (!row) return false
  if (Number(row.isolateFlag) === 1) return false
  const exp = String(row.expireDate || '').slice(0, 10)
  if (exp && exp < formatLocalDate()) return false
  return true
}

const filteredList = computed(() => {
  let rows = list.value || []
  const q = appliedQuery.value || {}
  const formNo = String(q.formNo || '').trim().toLowerCase()
  if (formNo) rows = rows.filter((r) => String(r.formNo || '').toLowerCase().includes(formNo))
  const billNo = String(q.billNo || '').trim().toLowerCase()
  if (billNo) rows = rows.filter((r) => String(r.displayApplyNo || r.sourceApplyNo || r.billNo || '').toLowerCase().includes(billNo))
  if (q.deptId) rows = rows.filter((r) => r.deptId === q.deptId)
  if (q.status) rows = rows.filter((r) => r.billStatus === q.status)
  const from = q.dateFrom || ''
  const to = q.dateTo || ''
  if (from || to) {
    rows = rows.filter((r) => {
      const d = formatCreatedAt(r.createdAt || r.submittedAt).slice(0, 10)
      if (!d) return false
      if (from && d < from) return false
      if (to && d > to) return false
      return true
    })
  }
  const listRows = [...rows]
  if (sortProp.value && sortOrder.value) {
    const dir = sortOrder.value === 'ascending' ? 1 : -1
    const prop = sortProp.value
    listRows.sort((a, b) => {
      const cmp = String(a?.[prop] ?? '').localeCompare(String(b?.[prop] ?? ''), 'zh-CN', { numeric: true, sensitivity: 'base' })
      return cmp === 0 ? 0 : cmp * dir
    })
    return listRows
  }
  return listRows.sort((a, b) => {
    const ta = Date.parse(a?.createdAt || a?.submittedAt || '') || 0
    const tb = Date.parse(b?.createdAt || b?.submittedAt || '') || 0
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

function canSelectDraft(row) {
  return row?.billStatus === 'draft'
}

function formatStatus(v) {
  if (v === 'draft') return '待发放'
  if (v === 'submitted') return '已经发放'
  if (v === 'partial') return '部分发放'
  if (v === 'closed') return '已完成'
  if (v === 'cancelled') return '已取消'
  return '待发放'
}

function statusTagType(v) {
  if (v === 'submitted' || v === 'closed') return 'success'
  if (v === 'partial' || v === 'draft') return 'warning'
  if (v === 'cancelled') return 'info'
  return 'info'
}

function formatDistAt(row) {
  if (!row || row.billStatus === 'draft') return ''
  return formatCreatedAt(row.submittedAt)
}

function formatDistStaff(row) {
  if (!row || row.billStatus === 'draft') return ''
  return row.updatedByName || ''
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

function onSelectionChange(rows) {
  selectedRows.value = rows || []
}

function onSortChange({ prop, order }) {
  sortProp.value = prop || ''
  sortOrder.value = order || ''
  page.value = 1
}

async function loadMasters() {
  depts.value = (await http.get('/md/depts', { params: { size: 200 } })).data.records || []
  templates.value = (await http.get('/md/templates', { params: { size: 200 } })).data.records || []
  warehouses.value = ((await http.get('/md/warehouses', { params: { size: 200 } })).data.records || [])
    .filter((w) => w.isActive !== 0)
}

async function loadPagedInstances(params = {}) {
  const size = 200
  const rows = []
  let pageNo = 1
  while (pageNo <= 50) {
    const res = await http.get('/instances', { params: { ...params, page: pageNo, size } })
    const records = res?.data?.records || []
    rows.push(...records)
    const total = Number(res?.data?.total || 0)
    if (rows.length >= total || records.length < size) break
    pageNo += 1
  }
  return rows
}

async function loadWarehouseStock(warehouseId) {
  if (!warehouseId) {
    warehouseStock.value = []
    return
  }
  stockLoading.value = true
  try {
    const rows = (await loadPagedInstances({ status: 'stored', warehouseId }))
      .filter((row) => (!warehouseId || row.warehouseId === warehouseId) && isStockAvailable(row))
    const grouped = new Map()
    for (const row of rows) {
      const templateId = row.templateId
      if (!templateId) continue
      const hit = grouped.get(templateId)
      if (hit) {
        hit.stockQty += 1
      } else {
        const tpl = templates.value.find((t) => t.id === templateId) || {}
        grouped.set(templateId, {
          templateId,
          templateCode: row.templateCode || tpl.templateCode || '',
          templateName: row.templateName || tpl.templateName || '',
          packCategory: row.packCategory || tpl.packCategory || '',
          deptName: row.ownerDeptName || tpl.ownerDeptName || '',
          stockQty: 1
        })
      }
    }
    warehouseStock.value = [...grouped.values()].sort((a, b) =>
      String(a.templateCode || '').localeCompare(String(b.templateCode || ''), 'zh-CN', { numeric: true })
    )
  } catch (e) {
    warehouseStock.value = []
    ElMessage.error(e?.message || '仓库库存加载失败')
  } finally {
    stockLoading.value = false
  }
}

async function onWarehouseChange() {
  pickPackCode.value = ''
  pickQty.value = 1
  pickStockText.value = ''
  await loadWarehouseStock(form.value.warehouseId)
}

function findStockPackByCode(code) {
  const key = String(code || '').trim().toLowerCase()
  if (!key) return null
  return (warehouseStock.value || []).find((x) => String(x.templateCode || '').trim().toLowerCase() === key) || null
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

async function enrichLine(it) {
  const tpl = templates.value.find((t) => t.id === it.templateId) || {}
  const detail = await loadTemplateDetail(it.templateId)
  return {
    id: it.id || it.templateId,
    templateId: it.templateId,
    templateCode: it.templateCode || tpl.templateCode || '',
    templateName: it.templateName || tpl.templateName || '',
    packCategory: it.packCategory || tpl.packCategory || detail.packCategory || '',
    qty: Number(it.qty || 1),
    stockQty: stockQtyOf(it.templateId),
    products: detail.products
  }
}

async function reload() {
  listLoading.value = true
  try {
    const records = ((await http.get('/apply', { params: { page: 1, size: 200 } }))?.data?.records || [])
      .filter((bill) => bill.warehouseId)
    const rows = []
    for (const bill of records) {
      let qty = 0
      try {
        const items = (await http.get('/apply/' + bill.id + '/items'))?.data || []
        qty = items.reduce((sum, it) => sum + Number(it.qty || 0), 0)
      } catch {
        qty = 0
      }
      rows.push({ ...bill, qty, displayApplyNo: bill.sourceApplyNo || bill.billNo || '' })
    }
    list.value = rows
  } catch (e) {
    list.value = []
    ElMessage.error(e?.message || '发放登记加载失败')
  } finally {
    listLoading.value = false
  }
}

async function openAddDialog() {
  viewOnly.value = false
  editingId.value = ''
  form.value = createForm()
  lines.value = []
  linkedActiveId.value = ''
  pickPackCode.value = ''
  pickQty.value = 1
  pickStockText.value = ''
  addVisible.value = true
  await loadWarehouseStock(form.value.warehouseId)
}

async function loadBillIntoDialog(row, readonly) {
  viewOnly.value = readonly
  editingId.value = readonly ? '' : (row.id || '')
  addVisible.value = true
  dialogLoading.value = true
  try {
    form.value = {
      formNo: row.formNo || '',
      billNo: row.billNo || '',
      sourceApplyId: row.sourceApplyId || '',
      sourceApplyNo: row.sourceApplyNo || '',
      billStatus: row.billStatus || '',
      warehouseId: row.warehouseId || '',
      warehouseName: row.warehouseName || '',
      deptId: row.deptId || '',
      applicantName: row.applicantName || row.createdByName || '',
      remark: row.remark || ''
    }
    if (row.warehouseId && !(warehouses.value || []).some((w) => w.id === row.warehouseId)) {
      warehouses.value = [
        { id: row.warehouseId, warehouseCode: row.warehouseCode, warehouseName: row.warehouseName },
        ...warehouses.value
      ]
    }
    await loadWarehouseStock(form.value.warehouseId)
    const items = (await http.get('/apply/' + row.id + '/items'))?.data || []
    const next = []
    for (const it of items) next.push(await enrichLine(it))
    lines.value = next
    linkedActiveId.value = next[0] ? lineKey(next[0]) : ''
    await nextTick()
    const hit = lines.value.find((x) => lineKey(x) === linkedActiveId.value)
    linkedTableRef.value?.setCurrentRow?.(hit || null)
  } catch (e) {
    ElMessage.error(e?.message || '申请明细加载失败')
  } finally {
    dialogLoading.value = false
  }
}

function viewBill(row) {
  return loadBillIntoDialog(row, true)
}

function editBill(row) {
  if (row?.billStatus !== 'draft') {
    ElMessage.warning('仅待发放单据可修改')
    return
  }
  return loadBillIntoDialog(row, false)
}

async function addStockLine(pack, qty) {
  const stock = Number(pack?.stockQty || stockQtyOf(pack?.templateId) || 0)
  if (!pack?.templateId) return
  if (stock <= 0) {
    ElMessage.warning((pack.templateName || '该包') + ' 当前仓库没有可用库存')
    return false
  }
  const addQty = Math.max(1, Number(qty || 1))
  const hit = lines.value.find((x) => x.templateId === pack.templateId)
  const nextQty = Number(hit?.qty || 0) + addQty
  if (nextQty > stock) {
    ElMessage.warning((pack.templateName || '该包') + ' 申请数量不能超过仓库库存 ' + stock)
    return false
  }
  if (hit) {
    hit.qty = nextQty
    hit.stockQty = stock
    linkedActiveId.value = lineKey(hit)
  } else {
    const line = await enrichLine({
      templateId: pack.templateId,
      templateCode: pack.templateCode,
      templateName: pack.templateName,
      packCategory: pack.packCategory,
      qty: addQty
    })
    line.stockQty = stock
    lines.value.push(line)
    linkedActiveId.value = lineKey(line)
  }
  return true
}

async function addDetailLine() {
  if (!form.value.warehouseId) {
    ElMessage.warning('请选择仓库')
    return
  }
  const code = String(pickPackCode.value || '').trim()
  if (!code) {
    ElMessage.warning('请输入包编码')
    return
  }
  if (!(warehouseStock.value || []).length) {
    await loadWarehouseStock(form.value.warehouseId)
  }
  const pack = findStockPackByCode(code)
  if (!pack || Number(pack.stockQty || 0) <= 0) {
    pickStockText.value = ''
    ElMessage.warning('没有库存')
    return
  }
  pickStockText.value = (pack.templateName || pack.templateCode || '') + '  仓库库存 ' + pack.stockQty
  const ok = await addStockLine(pack, pickQty.value)
  if (!ok) return
  pickPackCode.value = ''
  pickQty.value = 1
  await nextTick()
  const current = lines.value.find((x) => lineKey(x) === linkedActiveId.value)
  linkedTableRef.value?.setCurrentRow?.(current || null)
  packCodeInputRef.value?.focus?.()
}

async function openStockDialog() {
  if (!form.value.warehouseId) {
    ElMessage.warning('请先选择仓库')
    return
  }
  stockKeyword.value = ''
  stockAppliedKeyword.value = ''
  stockSelected.value = []
  stockActiveId.value = ''
  stockProducts.value = []
  stockVisible.value = true
  await loadWarehouseStock(form.value.warehouseId)
  await selectStockPack(filteredStockPacks.value[0] || null)
}

async function searchStockPacks() {
  stockAppliedKeyword.value = stockKeyword.value
  await nextTick()
  await selectStockPack(filteredStockPacks.value[0] || null)
}

async function resetStockQuery() {
  stockKeyword.value = ''
  stockAppliedKeyword.value = ''
  await nextTick()
  await selectStockPack(filteredStockPacks.value[0] || null)
}

function onStockSelectionChange(rows) {
  stockSelected.value = rows || []
}

async function onStockPackClick(row) {
  await selectStockPack(row)
}

async function onStockCurrentChange(row) {
  if (!row) return
  await selectStockPack(row)
}

async function selectStockPack(row) {
  stockActiveId.value = row?.templateId || ''
  stockTableRef.value?.setCurrentRow?.(row || null)
  if (!row?.templateId) {
    stockProducts.value = []
    return
  }
  if (stockDetailCache.has(row.templateId)) {
    stockProducts.value = stockDetailCache.get(row.templateId) || []
    return
  }
  stockDetailLoading.value = true
  try {
    const detail = await loadTemplateDetail(row.templateId)
    const products = detail.products || []
    stockDetailCache.set(row.templateId, products)
    if (stockActiveId.value === row.templateId) stockProducts.value = products
  } finally {
    stockDetailLoading.value = false
  }
}

async function confirmStockPacks() {
  const rows = stockSelected.value || []
  if (!rows.length) {
    ElMessage.warning('请选择仓库库存包')
    return
  }
  for (const row of rows) {
    await addStockLine(row, 1)
  }
  stockVisible.value = false
  await nextTick()
  const current = lines.value.find((x) => lineKey(x) === linkedActiveId.value)
  linkedTableRef.value?.setCurrentRow?.(current || null)
}

function layoutStockTable() {
  nextTick(() => {
    stockTableRef.value?.doLayout?.()
    stockProductTableRef.value?.doLayout?.()
  })
}

function layoutSourceTables() {
  nextTick(() => {
    sourceTableRef.value?.doLayout?.()
    sourceItemTableRef.value?.doLayout?.()
  })
}

function sourceStatusLabel(status) {
  if (status === 'submitted' || status === 'pending') return '待发放'
  if (status === 'partial') return '部分发放'
  return status || ''
}

function sourceApplySourceLabel(applyType) {
  if (applyType === 'surgery') return '手术申领'
  if (applyType === 'his') return 'HIS同步'
  return '科室申领'
}

async function loadSourceApplies() {
  sourceLoading.value = true
  try {
    const records = (await http.get('/apply', { params: { page: 1, size: 200 } }))?.data?.records || []
    const referenced = new Set(
      (list.value || [])
        .filter((row) => row.billStatus === 'draft' && row.sourceApplyId && row.id !== editingId.value)
        .map((row) => row.sourceApplyId)
    )
    const rows = []
    for (const bill of records) {
      if (bill.warehouseId) continue
      const status = bill.billStatus || bill.status || ''
      if (!['submitted', 'partial'].includes(status)) continue
      if (referenced.has(bill.id)) continue
      let items = []
      try {
        items = (await http.get('/apply/' + bill.id + '/items'))?.data || []
      } catch {
        items = []
      }
      const remainQty = items.reduce((sum, it) => {
        const qty = Number(it.qty || 0)
        const distQty = Number(it.distQty || 0)
        return sum + Math.max(0, qty - distQty)
      }, 0)
      if (remainQty <= 0) continue
      rows.push({
        ...bill,
        items,
        remainQty,
        applySourceLabel: sourceApplySourceLabel(bill.applyType),
        statusLabel: sourceStatusLabel(status),
        submittedAt: String(bill.submittedAt || '').slice(0, 10)
      })
    }
    sourceApplies.value = rows
  } catch (e) {
    sourceApplies.value = []
    ElMessage.error(e?.message || '科室申领单加载失败')
  } finally {
    sourceLoading.value = false
  }
}

async function openSourceApplyDialog() {
  if (!form.value.warehouseId) {
    ElMessage.warning('请先选择仓库')
    return
  }
  sourceKeyword.value = ''
  sourceAppliedKeyword.value = ''
  sourceActiveId.value = ''
  sourceItems.value = []
  sourceVisible.value = true
  await loadWarehouseStock(form.value.warehouseId)
  await loadSourceApplies()
  await selectSourceApply(filteredSourceApplies.value[0] || null)
}

async function searchSourceApplies() {
  sourceAppliedKeyword.value = sourceKeyword.value
  await nextTick()
  await selectSourceApply(filteredSourceApplies.value[0] || null)
}

async function resetSourceQuery() {
  sourceKeyword.value = ''
  sourceAppliedKeyword.value = ''
  await nextTick()
  await selectSourceApply(filteredSourceApplies.value[0] || null)
}

async function onSourceApplyClick(row) {
  await selectSourceApply(row)
}

async function onSourceApplyCurrentChange(row) {
  if (!row) return
  await selectSourceApply(row)
}

async function selectSourceApply(row) {
  sourceActiveId.value = row?.id || ''
  sourceTableRef.value?.setCurrentRow?.(row || null)
  if (!row) {
    sourceItems.value = []
    return
  }
  sourceItems.value = (row.items || []).map((it) => {
    const qty = Number(it.qty || 0)
    const distQty = Number(it.distQty || 0)
    return {
      ...it,
      qty,
      distQty,
      remainQty: Math.max(0, qty - distQty),
      stockQty: stockQtyOf(it.templateId)
    }
  }).filter((it) => it.remainQty > 0)
}

async function confirmSourceApply() {
  const row = (filteredSourceApplies.value || []).find((x) => x.id === sourceActiveId.value)
  if (!row) {
    ElMessage.warning('请选择科室申领单')
    return
  }
  if (lines.value.length) {
    try {
      await ElMessageBox.confirm('引用后将替换当前明细，是否继续？', '引用科室申领单', { type: 'warning' })
    } catch {
      return
    }
  }
  const next = []
  const missing = []
  for (const it of sourceItems.value || []) {
    const remain = Number(it.remainQty || 0)
    const stock = stockQtyOf(it.templateId)
    if (remain <= 0) continue
    if (stock <= 0) {
      missing.push(it.templateName || it.templateCode || '该包')
      continue
    }
    const qty = Math.min(remain, stock)
    const line = await enrichLine({
      templateId: it.templateId,
      templateCode: it.templateCode,
      templateName: it.templateName,
      qty
    })
    line.stockQty = stock
    next.push(line)
  }
  if (!next.length) {
    ElMessage.warning(missing.length ? ('当前仓库没有可发放库存：' + missing.join('、')) : '该申领单没有可引用明细')
    return
  }
  form.value.deptId = row.deptId || form.value.deptId
  form.value.sourceApplyId = row.id
  form.value.sourceApplyNo = row.billNo || ''
  form.value.billNo = row.billNo || ''
  if (!form.value.remark && row.remark) form.value.remark = row.remark
  lines.value = next
  linkedActiveId.value = next[0] ? lineKey(next[0]) : ''
  sourceVisible.value = false
  if (missing.length) {
    ElMessage.warning('已引用 ' + (row.billNo || '') + '，部分包当前仓库无库存：' + missing.join('、'))
  } else {
    ElMessage.success('已引用科室申领单 ' + (row.billNo || ''))
  }
  await nextTick()
  const current = lines.value.find((x) => lineKey(x) === linkedActiveId.value)
  linkedTableRef.value?.setCurrentRow?.(current || null)
}

let sourceSplitStartX = 0
let sourceSplitStartW = 620

function stopSourceSplitDrag() {
  if (!sourceSplitDragging.value) return
  sourceSplitDragging.value = false
  document.removeEventListener('mousemove', onSourceSplitMove)
  document.removeEventListener('mouseup', stopSourceSplitDrag)
  document.body.style.cursor = ''
  document.body.style.userSelect = ''
  layoutSourceTables()
}

function onSourceSplitMove(e) {
  if (!sourceSplitDragging.value) return
  const wrap = sourceSplitRef.value
  if (!wrap) return
  const total = wrap.clientWidth
  const minL = 280
  const minR = 360
  const handle = 6
  const maxL = Math.max(minL, total - minR - handle)
  const next = Math.min(maxL, Math.max(minL, sourceSplitStartW + (e.clientX - sourceSplitStartX)))
  sourceLeftWidth.value = next
  layoutSourceTables()
}

function onSourceSplitDown(e) {
  sourceSplitDragging.value = true
  sourceSplitStartX = e.clientX
  sourceSplitStartW = sourceLeftWidth.value
  document.addEventListener('mousemove', onSourceSplitMove)
  document.addEventListener('mouseup', stopSourceSplitDrag)
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
}

let stockSplitStartX = 0
let stockSplitStartW = 620

function stopStockSplitDrag() {
  if (!stockSplitDragging.value) return
  stockSplitDragging.value = false
  document.removeEventListener('mousemove', onStockSplitMove)
  document.removeEventListener('mouseup', stopStockSplitDrag)
  document.body.style.cursor = ''
  document.body.style.userSelect = ''
  layoutStockTable()
}

function onStockSplitMove(e) {
  if (!stockSplitDragging.value) return
  const wrap = stockSplitRef.value
  if (!wrap) return
  const total = wrap.clientWidth
  const minL = 280
  const minR = 360
  const handle = 6
  const maxL = Math.max(minL, total - minR - handle)
  const next = Math.min(maxL, Math.max(minL, stockSplitStartW + (e.clientX - stockSplitStartX)))
  stockLeftWidth.value = next
  layoutStockTable()
}

function onStockSplitDown(e) {
  stockSplitDragging.value = true
  stockSplitStartX = e.clientX
  stockSplitStartW = stockLeftWidth.value
  document.addEventListener('mousemove', onStockSplitMove)
  document.addEventListener('mouseup', stopStockSplitDrag)
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
}

function removeLine(index) {
  const row = lines.value[index]
  lines.value.splice(index, 1)
  if (row && lineKey(row) === linkedActiveId.value) {
    linkedActiveId.value = lines.value[0] ? lineKey(lines.value[0]) : ''
  }
}

function onLinkedPackClick(row) {
  if (!row) return
  linkedActiveId.value = lineKey(row)
}

function onLinkedCurrentChange(row) {
  linkedActiveId.value = row ? lineKey(row) : ''
}

async function saveBill() {
  if (!form.value.warehouseId) {
    ElMessage.warning('请选择仓库')
    return
  }
  if (!form.value.deptId) {
    ElMessage.warning('请选择科室')
    return
  }
  if (!lines.value.length) {
    ElMessage.warning('请添加申请明细')
    return
  }
  for (const row of lines.value) {
    const stock = stockQtyOf(row.templateId)
    if (Number(row.qty || 0) > stock) {
      ElMessage.warning((row.templateName || '该包') + ' 申请数量不能超过仓库库存 ' + stock)
      return
    }
  }
  saving.value = true
  try {
    const payload = {
      deptId: form.value.deptId,
      warehouseId: form.value.warehouseId,
      sourceApplyId: form.value.sourceApplyId || '',
      applyType: 'dept',
      remark: form.value.remark || '',
      draft: true,
      items: lines.value.map((x) => ({ templateId: x.templateId, qty: Number(x.qty || 1) }))
    }
    const res = editingId.value
      ? await http.post('/apply/' + editingId.value, payload)
      : await http.post('/apply', payload)
    const saved = res?.data || {}
    editingId.value = saved.id || editingId.value
    form.value.formNo = saved.formNo || form.value.formNo || ''
    form.value.billNo = saved.billNo || form.value.billNo || ''
    form.value.sourceApplyId = saved.sourceApplyId || form.value.sourceApplyId || ''
    form.value.sourceApplyNo = saved.sourceApplyNo || form.value.sourceApplyNo || ''
    form.value.billStatus = saved.billStatus || form.value.billStatus || 'draft'
    form.value.warehouseId = saved.warehouseId || form.value.warehouseId || ''
    form.value.warehouseName = saved.warehouseName || form.value.warehouseName || ''
    ElMessage.success(saved.formNo ? `已保存 ${saved.formNo}` : '已保存')
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function submitSelected() {
  const rows = selectedDrafts.value.length ? selectedDrafts.value : listDrafts.value
  if (!rows.length) {
    ElMessage.warning('没有可确认发放的待发放单据')
    return
  }
  try {
    await ElMessageBox.confirm(
      selectedDrafts.value.length
        ? `确认发放选中的 ${rows.length} 张单据？`
        : `确认发放当前列表中的 ${rows.length} 张待发放单据？`,
      '确认发放',
      { type: 'warning' }
    )
  } catch {
    return
  }
  let ok = 0
  for (const row of rows) {
    try {
      await http.post('/apply/' + row.id + '/submit')
      ok += 1
    } catch (e) {
      ElMessage.error(e?.message || `确认发放失败：${row.formNo || row.billNo || ''}`)
    }
  }
  if (ok) ElMessage.success(`已确认发放 ${ok} 张单据`)
  await reload()
}

function formatPrintTime(d = new Date()) {
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

function formatDateOnly(v) {
  if (!v) return ''
  const s = String(v)
  if (/^\d{4}-\d{2}-\d{2}/.test(s)) return s.slice(0, 10)
  const d = new Date(s)
  if (Number.isNaN(d.getTime())) return ''
  return formatLocalDate(d)
}

function formatApplyType(v) {
  if (v === 'surgery') return '手术申领'
  if (v === 'his') return 'HIS同步'
  return '科室申领'
}

function implantText(pack, templateId) {
  if (pack && pack.isImplant != null && pack.isImplant !== '') {
    return Number(pack.isImplant) === 1 ? '是' : '否'
  }
  const tpl = (templates.value || []).find((t) => t.id === templateId)
  return Number(tpl?.isImplant) === 1 ? '是' : '否'
}

function packLocation(pack, row) {
  return pack?.warehouseName || row?.warehouseName || pack?.warehouseCode || row?.warehouseCode || pack?.locDeptName || ''
}

function pickPrintPacks(items, stock, row) {
  const used = new Set()
  const lines = []
  let applyQty = 0
  for (const it of items || []) {
    const qty = Math.max(0, Number(it.qty || 0))
    applyQty += qty
    const cands = (stock || [])
      .filter((s) => s.templateId === it.templateId && !used.has(s.id || s.barcode))
      .sort((a, b) => String(a.expireDate || '9999-12-31').localeCompare(String(b.expireDate || '9999-12-31')))
    for (let i = 0; i < qty; i += 1) {
      const pack = cands[i]
      if (pack) {
        used.add(pack.id || pack.barcode)
        lines.push({
          templateName: pack.templateName || it.templateName || '',
          barcode: pack.barcode || '',
          qty: 1,
          sterBatch: pack.sterLoadNo || pack.loadNo || '',
          expireDate: formatDateOnly(pack.expireDate),
          implant: implantText(pack, it.templateId),
          location: packLocation(pack, row),
          urgent: Number(pack.urgentFlag) === 1,
          reviewerName: pack.reviewerName || ''
        })
      } else {
        lines.push({
          templateName: it.templateName || '',
          barcode: '',
          qty: 1,
          sterBatch: '',
          expireDate: '',
          implant: implantText(null, it.templateId),
          location: row?.warehouseName || row?.warehouseCode || '',
          urgent: false,
          reviewerName: ''
        })
      }
    }
  }
  const distQty = lines.filter((x) => x.barcode).length
  return {
    lines,
    applyQty,
    distQty,
    shortQty: Math.max(0, applyQty - distQty)
  }
}

async function printBill(row) {
  if (!row?.id) {
    ElMessage.warning('暂无单据可打印')
    return
  }
  if (printLoading.value) return
  printLoading.value = true
  printSheet.value = createPrintSheet()
  try {
    const items = (await http.get('/apply/' + row.id + '/items'))?.data || []
    if (!items.length) {
      ElMessage.warning('暂无明细可打印')
      return
    }
    let stock = []
    try {
      const issued = (await http.get('/apply/' + row.id + '/issued'))?.data || []
      if (issued.length) {
        stock = issued
      }
    } catch {
      stock = []
    }
    if (!stock.length) {
      try {
        stock = (await loadPagedInstances({
          status: 'stored',
          ...(row.warehouseId ? { warehouseId: row.warehouseId } : {})
        })).filter((pack) => (!row.warehouseId || pack.warehouseId === row.warehouseId) && isStockAvailable(pack))
      } catch {
        stock = []
      }
    }
    const picked = pickPrintPacks(items, stock, row)
    const urgent = picked.lines.some((x) => x.urgent) || Number(row.urgentFlag) === 1
    printSheet.value = {
      formNo: row.formNo || '',
      printAt: formatPrintTime(),
      deptName: row.deptName || '',
      applyTypeLabel: formatApplyType(row.applyType),
      surgeryDate: formatDateOnly(row.needAt || row.surgeryDate),
      applicantName: row.applicantName || row.createdByName || '',
      priorityLabel: urgent ? '加急' : '普通',
      needSurgeryDate: formatDateOnly(row.needAt || row.surgeryNeedDate || row.surgeryDate),
      sessionNo: row.surgeryCode || row.sessionNo || row.surgeryName || '',
      lines: picked.lines,
      applyQty: picked.applyQty,
      distQty: picked.distQty,
      shortQty: picked.shortQty,
      distStaff: row.updatedByName || currentStaffName() || '',
      reviewer: picked.lines.find((x) => x.reviewerName)?.reviewerName || ''
    }
    await nextTick()
    document.body.classList.add('cssd-dist-printing')
    const cleanup = () => {
      document.body.classList.remove('cssd-dist-printing')
      window.removeEventListener('afterprint', cleanup)
    }
    window.addEventListener('afterprint', cleanup)
    window.print()
    setTimeout(cleanup, 1000)
  } catch (e) {
    ElMessage.error(e?.message || '打印明细加载失败')
  } finally {
    printLoading.value = false
  }
}

async function removeBill(row) {
  if (row?.billStatus !== 'draft') {
    ElMessage.warning('仅待发放单据可删除')
    return
  }
  try {
    await ElMessageBox.confirm(`确认删除发放登记「${row.formNo || row.billNo || ''}」？`, '删除确认', { type: 'warning' })
  } catch {
    return
  }
  try {
    await http.post('/apply/' + row.id + '/delete')
    ElMessage.success('已删除')
    await reload()
  } catch (e) {
    ElMessage.error(e?.message || '删除失败')
  }
}

function resetAddForm() {
  form.value = createForm()
  lines.value = []
  linkedActiveId.value = ''
  warehouseStock.value = []
  stockVisible.value = false
  sourceVisible.value = false
  viewOnly.value = false
  editingId.value = ''
  saving.value = false
}

function layoutBillTables() {
  nextTick(() => {
    linkedTableRef.value?.doLayout?.()
    productTableRef.value?.doLayout?.()
  })
}

let billSplitStartX = 0
let billSplitStartW = 620

function stopBillSplitDrag() {
  if (!billSplitDragging.value) return
  billSplitDragging.value = false
  document.removeEventListener('mousemove', onBillSplitMove)
  document.removeEventListener('mouseup', stopBillSplitDrag)
  document.body.style.cursor = ''
  document.body.style.userSelect = ''
  layoutBillTables()
}

function onBillSplitMove(e) {
  if (!billSplitDragging.value) return
  const wrap = billSplitRef.value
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

function onBillSplitDown(e) {
  billSplitDragging.value = true
  billSplitStartX = e.clientX
  billSplitStartW = billLeftWidth.value
  document.addEventListener('mousemove', onBillSplitMove)
  document.addEventListener('mouseup', stopBillSplitDrag)
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
}

onBeforeUnmount(() => {
  stopBillSplitDrag()
  stopStockSplitDrag()
  stopSourceSplitDrag()
})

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
.apply-panel :deep(.apply-dialog-modal.el-overlay),
.apply-panel :deep(.apply-stock-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 20 !important;
}
.apply-panel :deep(.apply-stock-modal.el-overlay) {
  z-index: 30 !important;
}
.apply-panel :deep(.apply-dialog-modal .el-overlay-dialog),
.apply-panel :deep(.apply-stock-modal .el-overlay-dialog) {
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
.apply-panel :deep(.add-item-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  flex-shrink: 0;
}
.apply-panel :deep(.add-item-dialog .el-dialog__body) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  padding: 3px !important;
  display: flex;
  flex-direction: column;
}
.apply-panel :deep(.add-item-dialog .el-dialog__footer) {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 8px 16px !important;
  border-top: 1px solid #e6eaf0;
  box-sizing: border-box;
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
.search-row, .search-date-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 10px;
  width: 100%;
}
.search-form :deep(.el-form-item) { margin: 0; padding: 0; }
.search-form :deep(.el-form-item__label) {
  padding-right: 6px;
  height: 32px;
  line-height: 32px;
}
.search-ctl--bill { width: 180px; }
.search-ctl--dept { width: 220px; }
.search-ctl--date,
.search-form :deep(.search-ctl--date.el-input),
.search-form :deep(.search-ctl--date.el-select),
.search-form :deep(.search-ctl--date.el-date-editor) { width: 138px; }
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
.detail-table-wrap { flex: 1; min-height: 0; overflow: hidden; }
.detail-table-wrap :deep(.el-table__inner-wrapper),
.detail-table-wrap :deep(.el-table__body-wrapper),
.detail-table-wrap :deep(.el-scrollbar__wrap) { overflow-x: auto !important; }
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
.stock-hint {
  font-size: 13px;
  color: #606266;
}
.stock-pack-table-wrap {
  flex: 1;
  min-height: 0;
}
.add-field--dept { width: 160px; }
.add-field--staff { width: 120px; }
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
.dist-print-host {
  position: fixed;
  left: -10000px;
  top: 0;
  width: 241mm;
  pointer-events: none;
  z-index: -1;
}
.dist-print-sheet {
  width: 100%;
  margin: 0 auto;
  background: #fff;
  color: #1f2a37;
  padding: 18px 20px 16px;
  box-sizing: border-box;
  font-family: "Microsoft YaHei", "SimSun", sans-serif;
  font-size: 13px;
}
.dist-print-title {
  margin: 0 0 12px;
  text-align: center;
  color: #2f6fbf;
  font-size: 26px;
  font-weight: 700;
  letter-spacing: 1px;
  line-height: 36px;
}
.dist-print-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 18px;
  margin-bottom: 8px;
}
.dist-print-meta--top {
  justify-content: space-between;
  gap: 8px 16px;
}
.dist-print-fields {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 18px;
  min-width: 0;
}
.dist-print-copies {
  margin-left: auto;
  color: #2f6fbf;
  white-space: nowrap;
}
.dist-print-table {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
  margin-top: 8px;
}
.dist-print-table th,
.dist-print-table td {
  border: 1px solid #c5d0dc;
  padding: 6px 4px;
  font-size: 12px;
  word-break: keep-all;
  overflow-wrap: anywhere;
}
.dist-print-table th {
  background: #d6e4ff;
  font-weight: 700;
  text-align: center;
}
.dist-print-table tbody tr:nth-child(even) td { background: #f4f6f8; }
.dist-print-table .c { text-align: center; }
.dist-print-table .col-idx { width: 7%; }
.dist-print-table .col-bc { width: 18%; }
.dist-print-table .col-qty { width: 8%; }
.dist-print-table .col-batch { width: 16%; }
.dist-print-table .col-exp { width: 13%; }
.dist-print-table .col-imp { width: 9%; }
.dist-print-table .col-loc { width: 14%; }
.dist-print-sum {
  display: flex;
  gap: 28px;
  padding: 7px 10px;
  background: #eef3f8;
  border: 1px solid #c5d0dc;
  border-top: 0;
}
.dist-print-sign {
  display: flex;
  flex-wrap: wrap;
  gap: 16px 28px;
  margin-top: 16px;
}
.dist-print-line {
  display: inline-block;
  min-width: 88px;
  border-bottom: 1px solid #333;
  height: 16px;
  vertical-align: bottom;
}
.dist-print-note {
  margin-top: 10px;
  font-size: 12px;
  color: #334155;
}
</style>

<style>
@media print {
  @page { size: auto; margin: 8mm; }
  body.cssd-dist-printing * {
    visibility: hidden !important;
  }
  body.cssd-dist-printing .dist-print-host,
  body.cssd-dist-printing .dist-print-sheet,
  body.cssd-dist-printing .dist-print-sheet * {
    visibility: visible !important;
  }
  body.cssd-dist-printing .dist-print-host {
    position: absolute !important;
    left: 0 !important;
    top: 0 !important;
    width: 100% !important;
    z-index: auto !important;
    pointer-events: auto !important;
  }
  body.cssd-dist-printing .dist-print-sheet {
    position: absolute !important;
    left: 0 !important;
    top: 0 !important;
    width: 100% !important;
    max-width: none !important;
    margin: 0 !important;
    padding: 0 !important;
    background: #fff !important;
    -webkit-print-color-adjust: exact;
    print-color-adjust: exact;
  }
}
</style>
