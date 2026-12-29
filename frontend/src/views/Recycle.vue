<template>
  <div class="page recycle-page">
    <!-- 常规回收 / 外器回收：登记提交（布局一致，包类别与草稿分库隔离） -->
    <template v-if="isRegisterTab">
      <div ref="recyclePanelRef" class="recycle-panel">
        <div class="search-box">
          <el-form :inline="true" class="search-form" @submit.prevent="searchItems">
            <div class="search-row">
              <el-form-item label="单号">
                <el-input
                  v-model="query.billNo"
                  clearable
                  placeholder="单号"
                  class="search-ctl search-ctl--bill"
                  @keyup.enter="searchItems"
                />
              </el-form-item>
              <el-form-item label="科室">
                <el-select v-model="query.deptId" clearable filterable placeholder="全部科室" class="search-ctl search-ctl--dept">
                  <el-option
                    v-for="d in depts"
                    :key="d.id"
                    :label="d.deptCode + ' ' + d.deptName"
                    :value="d.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :icon="Search" @click="searchItems">搜索</el-button>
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
                  <el-option label="未提交" :value="BILL_STATUS.DRAFT" />
                  <el-option label="未审核" :value="BILL_STATUS.SUBMITTED" />
                  <el-option label="已审核" :value="BILL_STATUS.APPROVED" />
                </el-select>
              </el-form-item>
            </div>
          </el-form>
        </div>

        <div class="action-box">
          <el-button type="primary" @click="openAddDialog">新增单据</el-button>
          <el-button type="success" @click="submit">提交回收</el-button>
        </div>

        <el-dialog
          v-model="addVisible"
          destroy-on-close
          :show-close="false"
          :append-to-body="false"
          :append-to="recyclePanelRef || 'body'"
          :close-on-click-modal="false"
          modal-class="recycle-dialog-modal"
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
              <el-form :inline="true" label-width="auto" class="add-form-grid add-form-grid--row" @submit.prevent>
                <el-form-item label="单据状态" class="add-form-status">
                  <el-tag :type="statusTagType(currentBillStatus)" size="default" effect="light" class="bill-status-tag">
                    {{ formatBillStatus(currentBillStatus) }}
                  </el-tag>
                </el-form-item>
                <el-form-item label="单号">
                  <el-input
                    v-model="form.billNo"
                    clearable
                    placeholder="单号"
                    class="add-field add-field--bill"
                    :disabled="editingIndex >= 0 || billViewOnly"
                  />
                </el-form-item>
                <el-form-item label="回收科室">
                  <el-select v-model="form.deptId" filterable clearable placeholder="请选择科室" class="add-field add-field--dept add-field--emph" :disabled="billViewOnly">
                    <el-option
                      v-for="d in depts"
                      :key="d.id"
                      :label="d.deptName"
                      :value="d.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item label="回收数量">
                  <el-input-number
                    v-model="form.qty"
                    :min="0"
                    :controls="false"
                    disabled
                    class="add-field add-field--qty add-field--emph"
                  />
                </el-form-item>
                <el-form-item label="下收人">
                  <el-select v-model="form.senderId" filterable clearable placeholder="请选择下收人" class="add-field add-field--staff add-field--emph" :disabled="billViewOnly">
                    <el-option
                      v-for="s in staffs"
                      :key="s.id"
                      :label="s.staffName"
                      :value="s.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item label="接收人">
                  <el-select v-model="form.receiverId" filterable clearable placeholder="请选择接收人" class="add-field add-field--staff add-field--emph" :disabled="billViewOnly">
                    <el-option
                      v-for="s in staffs"
                      :key="s.id"
                      :label="s.staffName"
                      :value="s.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item label="核对人">
                  <el-select v-model="form.checkerId" filterable clearable placeholder="请选择核对人" class="add-field add-field--staff add-field--emph" :disabled="billViewOnly">
                    <el-option
                      v-for="s in staffs"
                      :key="s.id"
                      :label="s.staffName"
                      :value="s.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item label="备注" class="add-form-remark">
                  <el-input v-model="form.remark" clearable placeholder="备注" class="add-field-remark" :disabled="billViewOnly" />
                </el-form-item>
              </el-form>
            </div>

            <div class="add-action-box">
              <el-button
                v-if="isExtRecycle && formatBillStatus(currentBillStatus) !== BILL_STATUS.APPROVED"
                type="warning"
                :disabled="billViewOnly ? !billPackEntries.length : !hasCheckedExtPack"
                @click="openExtInfoDialog()"
              >外来器械信息</el-button>
              <el-button v-if="!billViewOnly" type="primary" @click="onPackConfig">包配置</el-button>
              <span class="add-action-label">包编码</span>
              <el-input
                ref="packCodeInputRef"
                v-model="form.packCode"
                clearable
                placeholder="包编码"
                class="add-field add-field--pack"
                :disabled="packCodeLoading || billViewOnly"
                @keyup.enter="onPackCodeEnter"
                @clear="onPackCodeClear"
              />
              <el-button
                v-if="isExtRecycle"
                type="primary"
                plain
                :icon="Printer"
                @click="printExtRecycleReceipt"
              >打印</el-button>
            </div>

            <!-- 外来器械信息（仅外器回收） -->
            <el-dialog
              v-model="extInfoVisible"
              destroy-on-close
              :show-close="false"
              :append-to-body="false"
              :append-to="recyclePanelRef || 'body'"
              :close-on-click-modal="false"
              width="960px"
              modal-class="recycle-ext-info-modal"
              class="ext-info-dialog"
              @opened="ensureVendorsLoaded"
            >
              <template #header>
                <div class="add-dialog-hd">
                  <span class="add-dialog-title">外来器械信息</span>
                  <button type="button" class="add-dialog-close" title="关闭" @click="extInfoVisible = false">关闭</button>
                </div>
              </template>
              <div class="ext-info-body">
                <div class="ext-info-section">
                  <div class="ext-info-section-title">外来器械基本信息</div>
                  <el-form :model="extInfo" label-width="84px" class="ext-info-basic-form" @submit.prevent>
                    <el-form-item label="单号">
                      <el-input :model-value="form.billNo" disabled class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="回收科室">
                      <el-select v-model="form.deptId" filterable clearable placeholder="请选择科室" class="ext-info-field">
                        <el-option
                          v-for="d in depts"
                          :key="d.id"
                          :label="d.deptName"
                          :value="d.id"
                        />
                      </el-select>
                    </el-form-item>
                    <el-form-item label="包编码">
                      <el-input :model-value="extInfoPackCode" disabled placeholder="录入包后自动带出" class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="包名称">
                      <el-input :model-value="extInfoPackName" disabled placeholder="录入包后自动带出" class="ext-info-field" />
                    </el-form-item>
                  </el-form>
                </div>

                <div class="ext-info-detail-box">
                  <el-table
                    :data="extInfo.attrs"
                    border
                    height="168"
                    class="detail-table"
                    @selection-change="onExtAttrSelectionChange"
                  >
                    <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
                    <el-table-column type="index" label="序号" width="58" align="center" fixed />
                    <el-table-column prop="boxName" label="器械盒名称" min-width="140" show-overflow-tooltip />
                    <el-table-column label="工具数量" width="96" align="center">
                      <template #default="{ row }">
                        <el-input-number
                          v-model="row.toolQty"
                          :min="0"
                          :controls="false"
                          class="ext-attr-num"
                          @change="onExtAttrChanged(row)"
                        />
                      </template>
                    </el-table-column>
                    <el-table-column label="钢板数量" width="96" align="center">
                      <template #default="{ row }">
                        <el-input-number
                          v-model="row.plateQty"
                          :min="0"
                          :controls="false"
                          class="ext-attr-num"
                          @change="onExtAttrChanged(row)"
                        />
                      </template>
                    </el-table-column>
                    <el-table-column label="钉子数量" width="96" align="center">
                      <template #default="{ row }">
                        <el-input-number
                          v-model="row.screwQty"
                          :min="0"
                          :controls="false"
                          class="ext-attr-num"
                          @change="onExtAttrChanged(row)"
                        />
                      </template>
                    </el-table-column>
                    <el-table-column label="动力数量" width="96" align="center">
                      <template #default="{ row }">
                        <el-input-number
                          v-model="row.powerQty"
                          :min="0"
                          :controls="false"
                          class="ext-attr-num"
                          @change="onExtAttrChanged(row)"
                        />
                      </template>
                    </el-table-column>
                    <el-table-column label="其他数量" width="96" align="center">
                      <template #default="{ row }">
                        <el-input-number
                          v-model="row.otherQty"
                          :min="0"
                          :controls="false"
                          class="ext-attr-num"
                          @change="onExtAttrChanged(row)"
                        />
                      </template>
                    </el-table-column>
                    <el-table-column prop="total" label="总数" width="72" align="center" />
                    <el-table-column label="重量(公斤)" width="110" align="center">
                      <template #default="{ row }">
                        <el-input-number
                          v-model="row.weight"
                          :min="0"
                          :precision="2"
                          :controls="false"
                          class="ext-attr-num"
                        />
                      </template>
                    </el-table-column>
                    <el-table-column label="价格(元)" width="110" align="center">
                      <template #default="{ row }">
                        <el-input-number
                          v-model="row.price"
                          :min="0"
                          :precision="2"
                          :controls="false"
                          class="ext-attr-num"
                          @change="onExtAttrChanged(row)"
                        />
                      </template>
                    </el-table-column>
                    <el-table-column label="备注" min-width="140">
                      <template #default="{ row }">
                        <el-input v-model="row.remark" clearable placeholder="备注" />
                      </template>
                    </el-table-column>
                  </el-table>
                </div>

                <div class="ext-info-section">
                  <div class="ext-info-section-title">费用结算</div>
                  <el-form :model="extInfo.fee" label-width="84px" class="ext-info-fee-form" @submit.prevent>
                    <el-form-item label="枪数量">
                      <el-input-number v-model="extInfo.fee.gunQty" :min="0" :controls="false" class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="小计价格">
                      <el-input-number
                        v-model="extInfo.fee.subtotal"
                        :min="0"
                        :precision="2"
                        :controls="false"
                        class="ext-info-field"
                        @change="syncExtFeeTotal"
                      />
                    </el-form-item>
                    <el-form-item label="加急">
                      <el-radio-group v-model="extInfo.fee.urgent" @change="syncExtFeeTotal">
                        <el-radio :value="true">是</el-radio>
                        <el-radio :value="false">否</el-radio>
                      </el-radio-group>
                    </el-form-item>
                    <el-form-item label="加急费用">
                      <el-input-number
                        v-model="extInfo.fee.urgentFee"
                        :min="0"
                        :precision="2"
                        :controls="false"
                        :disabled="!extInfo.fee.urgent"
                        class="ext-info-field"
                        @change="syncExtFeeTotal"
                      />
                    </el-form-item>
                    <el-form-item label="总价">
                      <el-input-number
                        v-model="extInfo.fee.totalPrice"
                        :min="0"
                        :precision="2"
                        :controls="false"
                        disabled
                        class="ext-info-field"
                      />
                    </el-form-item>
                    <el-form-item label="送包人">
                      <el-input v-model="extInfo.fee.senderName" clearable placeholder="送包人" class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="电话">
                      <el-input v-model="extInfo.fee.phone" clearable placeholder="电话" class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="供货商">
                      <el-input v-model="extInfo.fee.supplierName" clearable placeholder="供货商" class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="备注" class="ext-info-span-2">
                      <el-input v-model="extInfo.fee.remark" clearable placeholder="备注" class="ext-info-field" />
                    </el-form-item>
                  </el-form>
                </div>

                <div class="ext-info-section">
                  <div class="ext-info-section-title">外来器械使用信息</div>
                  <el-form :model="extInfo.usage" label-width="84px" class="ext-info-usage-form" @submit.prevent>
                    <el-form-item label="手术日期">
                      <el-date-picker
                        v-model="extInfo.usage.surgeryDate"
                        type="date"
                        value-format="YYYY-MM-DD"
                        placeholder="手术日期"
                        class="ext-info-field"
                      />
                    </el-form-item>
                    <el-form-item label="主刀医生">
                      <el-input v-model="extInfo.usage.surgeonName" clearable placeholder="主刀医生" class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="医生电话">
                      <el-input v-model="extInfo.usage.surgeonPhone" clearable placeholder="医生电话" class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="住院号">
                      <el-input v-model="extInfo.usage.patientNo" clearable placeholder="住院号" class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="病人姓名">
                      <el-input v-model="extInfo.usage.patientName" clearable placeholder="病人姓名" class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="床位号">
                      <el-input v-model="extInfo.usage.bedNo" clearable placeholder="床位号" class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="手术房间">
                      <el-input v-model="extInfo.usage.orRoom" clearable placeholder="手术房间" class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="台次号">
                      <el-input v-model="extInfo.usage.sessionNo" clearable placeholder="台次号" class="ext-info-field" />
                    </el-form-item>
                    <el-form-item label="备注" class="ext-info-span-2">
                      <el-input v-model="extInfo.usage.remark" clearable placeholder="备注" class="ext-info-field" />
                    </el-form-item>
                  </el-form>
                </div>
              </div>
              <template #footer>
                <div class="add-dialog-ft">
                  <el-button @click="extInfoVisible = false">取消</el-button>
                  <el-button type="primary" @click="confirmExtInfo">确定</el-button>
                </div>
              </template>
            </el-dialog>

            <div ref="billSplitRef" class="pack-cfg-body bill-detail-body bill-split-body">
              <div
                class="pack-cfg-tree-pane pack-cfg-tree-pane--bill"
                :class="{ 'pack-cfg-tree-pane--ext': isExtRecycle }"
                :style="billLeftPaneStyle"
              >
                <div class="add-dialog-table-wrap bill-pack-table-wrap">
                  <el-table
                    ref="billPackTableRef"
                    :data="billPackEntries"
                    border
                    height="100%"
                    class="detail-table add-draft-table"
                    empty-text="请输入包编码回车录入"
                    highlight-current-row
                    row-key="id"
                    @row-click="onBillPackRowClick"
                  >
                    <el-table-column width="48" align="center" header-align="center">
                      <template #default="{ row }">
                        <el-checkbox v-model="row.checked" class="bill-row-check" @click.stop />
                      </template>
                    </el-table-column>
                    <el-table-column label="加急" width="58" align="center" header-align="center">
                      <template #default="{ row }">
                        <el-checkbox
                          v-model="row.urgent"
                          class="add-flag-check"
                          :disabled="billViewOnly"
                          @click.stop
                          @change="onBillPackFlagChange"
                        />
                      </template>
                    </el-table-column>
                    <el-table-column label="感染" width="58" align="center" header-align="center">
                      <template #default="{ row }">
                        <el-checkbox
                          v-model="row.infect"
                          class="add-flag-check"
                          :disabled="billViewOnly"
                          @click.stop
                          @change="onBillPackFlagChange"
                        />
                      </template>
                    </el-table-column>
                    <el-table-column prop="code" label="包编码" min-width="100" show-overflow-tooltip />
                    <el-table-column prop="name" label="包名称" min-width="120" sortable show-overflow-tooltip />
                    <el-table-column label="包数量" width="70" align="center">
                      <template #default="{ row }">{{ packEntryQty(row) }}</template>
                    </el-table-column>
                    <el-table-column label="数量" width="70" align="center">
                      <template #default="{ row }">{{ calcDraftQty(row.items) }}</template>
                    </el-table-column>
                    <el-table-column prop="category" label="包类别" min-width="90" show-overflow-tooltip />
                    <el-table-column prop="dept" label="科室" min-width="90" show-overflow-tooltip />
                    <el-table-column v-if="isExtRecycle" label="详细信息" width="80" align="center">
                      <template #default="{ row }">
                        <span :class="isExtInfoFilled(row) ? 'is-filled' : 'is-empty'">{{ isExtInfoFilled(row) ? '已填写' : '未填写' }}</span>
                      </template>
                    </el-table-column>
                    <el-table-column v-if="!billViewOnly" label="操作" :width="isExtRecycle ? 100 : 70" align="center" fixed="right">
                      <template #default="{ row }">
                        <el-button
                          v-if="isExtRecycle"
                          type="primary"
                          link
                          size="small"
                          @click.stop="openExtInfoForPack(row.id)"
                        >详细</el-button>
                        <el-button
                          type="danger"
                          link
                          size="small"
                          @click.stop="removeBillPack(row.id)"
                        >删除</el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </div>
                <div class="bill-pack-image-box">
                  <div class="bill-pack-image-hd">
                    包图片
                    <span v-if="activeBillPack?.code" class="bill-pack-image-sub">{{ activeBillPack.code }} {{ activeBillPack.name }}</span>
                  </div>
                  <div class="bill-pack-image-stage">
                    <button
                      v-if="activePackImages.length > 1"
                      type="button"
                      class="bill-pack-image-nav bill-pack-image-nav--prev"
                      title="上一张"
                      @click="shiftBillPackImage(-1)"
                    >‹</button>
                    <img
                      v-if="activePackImages[billPackImageIndex]?.dataUrl"
                      :src="activePackImages[billPackImageIndex].dataUrl"
                      alt="包图片"
                      class="bill-pack-image-img"
                      title="双击放大预览"
                      @dblclick="previewActivePackImages"
                    />
                    <span v-else class="bill-pack-image-empty">{{ activeBillPack ? '暂无图片' : '请选择器械包' }}</span>
                    <button
                      v-if="activePackImages.length > 1"
                      type="button"
                      class="bill-pack-image-nav bill-pack-image-nav--next"
                      title="下一张"
                      @click="shiftBillPackImage(1)"
                    >›</button>
                    <div v-if="activePackImages.length > 1" class="bill-pack-image-count">
                      {{ billPackImageIndex + 1 }} / {{ activePackImages.length }}
                    </div>
                  </div>
                </div>
              </div>
              <div
                class="bill-split-handle"
                title="左右拖动调整宽度"
                @mousedown.prevent="onBillSplitDown"
              ></div>
              <div class="pack-cfg-main">
                <div class="add-dialog-table-wrap">
                  <el-table ref="billProductTableRef" :data="draftItems" border height="100%" class="detail-table add-draft-table">
                    <el-table-column type="index" label="序号" width="64" align="center" />
                    <el-table-column prop="instrumentCode" label="产品编码" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="instrumentName" label="产品名称" min-width="140" sortable show-overflow-tooltip />
                    <el-table-column prop="spec" label="规格" min-width="100" show-overflow-tooltip />
                    <el-table-column prop="model" label="型号" min-width="100" show-overflow-tooltip />
                    <el-table-column prop="unitName" label="单位" width="70" align="center" show-overflow-tooltip />
                    <el-table-column prop="qty" label="数量" width="80" align="center" />
                    <el-table-column label="单价" width="90" align="right" header-align="center" show-overflow-tooltip>
                      <template #default="{ row }">{{ formatPackCfgPrice(row.unitPrice ?? row.costPrice) }}</template>
                    </el-table-column>
                    <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="barcode" label="器械条码" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="registerNo" label="注册证号" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="materialName" label="材质" min-width="90" show-overflow-tooltip />
                    <el-table-column prop="packRequirement" label="包装要求" min-width="110" show-overflow-tooltip />
                    <el-table-column prop="washMethod" label="清洗方式" min-width="100" show-overflow-tooltip />
                    <el-table-column label="图片" width="80" align="center" header-align="center" fixed="right">
                      <template #default="{ row }">
                        <el-button link type="primary" @click="previewDraftInstrumentImages(row)">预览</el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </div>
              </div>
            </div>
          </div>
          <template #footer>
            <div class="add-dialog-ft">
              <template v-if="billViewOnly">
                <el-button :icon="Close" @click="addVisible = false">取消</el-button>
              </template>
              <template v-else>
                <el-button type="primary" plain :icon="Plus" @click="addDetailLine">添加明细</el-button>
                <el-button :icon="Close" @click="addVisible = false">取消</el-button>
                <el-button type="primary" :icon="Check" @click="saveBill">保存</el-button>
              </template>
            </div>
          </template>
        </el-dialog>

        <el-dialog
          v-model="instrumentPreviewVisible"
          :show-close="false"
          :append-to-body="false"
          :append-to="recyclePanelRef || 'body'"
          :close-on-click-modal="false"
          width="720px"
          modal-class="recycle-preview-modal"
          class="instrument-preview-dialog"
        >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">{{ instrumentPreviewTitle }}</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="instrumentPreviewVisible = false">关闭</button>
            </div>
          </template>
          <div v-if="instrumentPreviewImages.length" class="instrument-preview-stage">
            <button
              v-if="instrumentPreviewImages.length > 1"
              type="button"
              class="instrument-preview-nav instrument-preview-nav--prev"
              title="上一张"
              @click="shiftInstrumentPreview(-1)"
            >‹</button>
            <el-image
              :src="instrumentPreviewImages[instrumentPreviewIndex]?.dataUrl"
              fit="contain"
              class="instrument-preview-img"
            />
            <button
              v-if="instrumentPreviewImages.length > 1"
              type="button"
              class="instrument-preview-nav instrument-preview-nav--next"
              title="下一张"
              @click="shiftInstrumentPreview(1)"
            >›</button>
            <div v-if="instrumentPreviewImages.length > 1" class="instrument-preview-count">
              {{ instrumentPreviewIndex + 1 }} / {{ instrumentPreviewImages.length }}
            </div>
          </div>
          <el-empty v-else description="暂无图片" />
          <template #footer>
            <div class="add-dialog-ft">
              <el-button @click="instrumentPreviewVisible = false">关闭</el-button>
            </div>
          </template>
        </el-dialog>

        <!-- 包配置：按回收科室筛选器械包档案 -->
        <el-dialog
          v-model="packCfgVisible"
          destroy-on-close
          :show-close="false"
          :append-to-body="false"
          :append-to="recyclePanelRef || 'body'"
          :close-on-click-modal="false"
          modal-class="recycle-pack-cfg-modal"
          class="add-item-dialog pack-cfg-dialog"
          @opened="onPackCfgOpened"
          @closed="resetPackCfg"
        >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">{{ isExtRecycle ? '外器包配置' : '包配置' }} — {{ packCfgDeptName || '未选科室' }}</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="packCfgVisible = false">关闭</button>
            </div>
          </template>
          <div class="add-dialog-main">
            <div class="add-search-box">
              <el-form :inline="true" label-width="72px" class="add-form-grid" @submit.prevent="searchPackCfgPage">
                <el-form-item label="关键字">
                  <el-input
                    v-model="packCfgKeyword"
                    clearable
                    placeholder="包编码 / 名称 / 简码"
                    class="add-field-remark"
                    @keyup.enter="searchPackCfgPage"
                  />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" :icon="Search" @click="searchPackCfgPage">搜索</el-button>
                  <el-button :icon="Refresh" @click="resetPackCfgQuery">重置</el-button>
                </el-form-item>
              </el-form>
            </div>
            <div ref="packCfgSplitRef" class="pack-cfg-body pack-cfg-split-body">
              <div class="pack-cfg-tree-pane pack-cfg-tree-pane--wide" :style="packCfgLeftPaneStyle">
                <div class="add-dialog-table-wrap">
                  <el-table
                    ref="packCfgPackTableRef"
                    v-loading="packCfgLoading"
                    :data="packCfgTreeData"
                    border
                    height="100%"
                    class="detail-table add-draft-table"
                    empty-text="暂无器械包"
                    highlight-current-row
                    row-key="id"
                    @row-click="onPackCfgRowClick"
                    @selection-change="onPackCfgPackSelectionChange"
                  >
                    <el-table-column type="selection" width="48" align="center" header-align="center" reserve-selection />
                    <el-table-column prop="code" label="包编码" min-width="100" show-overflow-tooltip />
                    <el-table-column prop="name" label="包名称" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="category" label="包类别" min-width="90" show-overflow-tooltip />
                    <el-table-column prop="dept" label="科室" min-width="90" show-overflow-tooltip />
                  </el-table>
                </div>
              </div>
              <div
                class="bill-split-handle"
                title="左右拖动调整宽度"
                @mousedown.prevent="onPackCfgSplitDown"
              ></div>
              <div class="pack-cfg-main">
                <div class="add-dialog-table-wrap">
                  <el-table
                    ref="packCfgTableRef"
                    v-loading="packCfgItemLoading"
                    :data="packCfgPagedItems"
                    border
                    height="100%"
                    class="detail-table add-draft-table"
                    @selection-change="onPackCfgItemSelectionChange"
                  >
                    <el-table-column type="selection" width="48" align="center" header-align="center" />
                    <el-table-column type="index" label="序号" width="64" align="center" :index="packCfgItemIndex" />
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
                    :current-page="packCfgPage"
                    :page-size="packCfgPageSize"
                    :total="packCfgItemRows.length"
                    :page-sizes="[10, 20, 50]"
                    layout="total, sizes, prev, pager, next"
                    background
                    @current-change="onPackCfgPageChange"
                    @size-change="onPackCfgPageSizeChange"
                  />
                </div>
              </div>
            </div>
          </div>
          <template #footer>
            <div class="add-dialog-ft">
              <el-button @click="packCfgVisible = false">取消</el-button>
              <el-button type="primary" :disabled="!packCfgCheckedPacks.length && !packCfgSelectedPack" @click="confirmPackCfg">确定</el-button>
            </div>
          </template>
        </el-dialog>

        <div class="detail-box">
          <div class="detail-table-wrap">
            <el-table
              :data="pagedItems"
              border
              height="100%"
              class="detail-table"
              @selection-change="onSelectionChange"
              @sort-change="onRegisterSortChange"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
              <el-table-column type="index" label="序号" width="64" align="center" :index="itemIndex" fixed />
              <el-table-column prop="billNo" label="单号" min-width="160" sortable="custom" show-overflow-tooltip />
              <el-table-column prop="deptName" label="回收科室" min-width="120" sortable="custom" show-overflow-tooltip />
              <el-table-column prop="createdByName" label="制单人" min-width="100" show-overflow-tooltip />
              <el-table-column label="制单日期" min-width="160" show-overflow-tooltip>
                <template #default="{ row }">{{ formatCreatedAt(row.createdAt) }}</template>
              </el-table-column>
              <el-table-column prop="qty" label="数量" width="80" align="center" />
              <el-table-column label="金额" width="100" align="right" header-align="center" show-overflow-tooltip>
                <template #default="{ row }">{{ formatAmount(row.amount) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="96" align="center">
                <template #default="{ row }">
                  <el-tag :type="statusTagType(row.status)" size="small" effect="light">
                    {{ formatBillStatus(row.status) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="senderName" label="下收人" min-width="100" show-overflow-tooltip />
              <el-table-column prop="checkerName" label="核对人" min-width="100" show-overflow-tooltip />
              <el-table-column prop="receiverName" label="接受人" min-width="100" show-overflow-tooltip />
              <el-table-column prop="packType" label="类型" min-width="100" show-overflow-tooltip />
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
              <el-table-column label="操作" width="160" align="center" fixed="right">
                <template #default="{ row, $index }">
                  <!-- 已审核：仅查看；未提交/未审核：可修改删除；未审核另可查看 -->
                  <el-button
                    v-if="formatBillStatus(row.status) !== BILL_STATUS.DRAFT"
                    type="primary"
                    link
                    size="small"
                    @click="viewItem($index)"
                  >查看</el-button>
                  <template v-if="formatBillStatus(row.status) !== BILL_STATUS.APPROVED">
                    <el-button type="primary" link size="small" @click="editItem($index)">修改</el-button>
                    <el-button type="danger" link size="small" @click="removeItem($index)">删除</el-button>
                  </template>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="detail-pager">
            <el-pagination
              v-model:current-page="page"
              v-model:page-size="pageSize"
              :total="filteredItems.length"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
            />
          </div>
        </div>
      </div>
    </template>

    <!-- 回收审批：布局对齐常规回收 -->
    <template v-else-if="active === 'manage'">
      <div ref="managePanelRef" class="recycle-panel">
        <div class="search-box">
          <el-form :inline="true" class="search-form" @submit.prevent="searchManageList">
            <div class="search-row">
              <el-form-item label="单号">
                <el-input
                  v-model="manageQuery.billNo"
                  clearable
                  placeholder="单号"
                  class="search-ctl search-ctl--bill"
                  @keyup.enter="searchManageList"
                />
              </el-form-item>
              <el-form-item label="科室">
                <el-select v-model="manageQuery.deptId" clearable filterable placeholder="全部科室" class="search-ctl search-ctl--dept">
                  <el-option
                    v-for="d in depts"
                    :key="d.id"
                    :label="d.deptCode + ' ' + d.deptName"
                    :value="d.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :icon="Search" @click="searchManageList">搜索</el-button>
                <el-button :icon="Refresh" @click="resetManageQuery">重置</el-button>
              </el-form-item>
            </div>
            <div class="search-date-row">
              <el-form-item label="日期:">
                <el-date-picker
                  v-model="manageQuery.dateFrom"
                  type="date"
                  placeholder="开始日期"
                  value-format="YYYY-MM-DD"
                  class="search-ctl search-ctl--date"
                />
              </el-form-item>
              <el-form-item label="止:">
                <el-date-picker
                  v-model="manageQuery.dateTo"
                  type="date"
                  placeholder="结束日期"
                  value-format="YYYY-MM-DD"
                  class="search-ctl search-ctl--date"
                />
              </el-form-item>
              <el-form-item label="状态">
                <el-select v-model="manageQuery.status" clearable placeholder="全部" class="search-ctl search-ctl--date">
                  <el-option label="未审核" :value="BILL_STATUS.SUBMITTED" />
                  <el-option label="已审核" :value="BILL_STATUS.APPROVED" />
                </el-select>
              </el-form-item>
            </div>
          </el-form>
        </div>

        <div class="action-box">
          <el-button type="success" :disabled="!manageSelected.length" @click="approveSelected">审核</el-button>
          <el-button :icon="Refresh" @click="loadList">刷新</el-button>
        </div>

        <div class="detail-box">
          <div class="detail-table-wrap">
            <el-table
              v-loading="listLoading"
              :data="pagedManageList"
              border
              height="100%"
              class="detail-table"
              @selection-change="onManageSelectionChange"
              @sort-change="onManageSortChange"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
              <el-table-column type="index" label="序号" width="64" align="center" :index="manageItemIndex" fixed />
              <el-table-column prop="billNo" label="单号" min-width="160" sortable="custom" show-overflow-tooltip />
              <el-table-column prop="deptName" label="回收科室" min-width="120" sortable="custom" show-overflow-tooltip />
              <el-table-column prop="createdByName" label="制单人" min-width="100" show-overflow-tooltip />
              <el-table-column label="制单日期" min-width="160" show-overflow-tooltip>
                <template #default="{ row }">{{ formatCreatedAt(row.createdAt || row.recycAt) }}</template>
              </el-table-column>
              <el-table-column prop="qty" label="数量" width="80" align="center" />
              <el-table-column label="金额" width="100" align="right" header-align="center" show-overflow-tooltip>
                <template #default="{ row }">{{ formatAmount(row.amount) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="96" align="center">
                <template #default="{ row }">
                  <el-tag :type="statusTagType(row.billStatus)" size="small" effect="light">
                    {{ formatBillStatus(row.billStatus) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="senderName" label="下收人" min-width="100" show-overflow-tooltip />
              <el-table-column prop="checkerName" label="核对人" min-width="100" show-overflow-tooltip />
              <el-table-column prop="receiverName" label="接受人" min-width="100" show-overflow-tooltip />
              <el-table-column prop="packType" label="类型" min-width="100" show-overflow-tooltip />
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
              <el-table-column label="操作" width="140" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button type="primary" link size="small" @click="viewManageBill(row)">查看</el-button>
                  <el-button
                    v-if="formatBillStatus(row.billStatus) === BILL_STATUS.SUBMITTED"
                    type="success"
                    link
                    size="small"
                    @click="approveBill(row)"
                  >审核</el-button>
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

    <!-- 审批/查询共用：查看回收单（挂当前页内容区，不跑出工作区） -->
    <el-dialog
      v-model="manageViewVisible"
      destroy-on-close
      :show-close="false"
      :append-to-body="false"
      :append-to="manageViewAppendEl"
      :close-on-click-modal="false"
      modal-class="recycle-dialog-modal"
      class="add-item-dialog manage-view-dialog"
      @closed="resetManageView"
    >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">查看回收单</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="manageViewVisible = false">关闭</button>
            </div>
          </template>
          <div class="add-dialog-main" v-loading="manageViewLoading">
            <div class="add-search-box">
              <el-form :inline="true" label-width="84px" class="add-form-grid" @submit.prevent>
                <el-form-item label="单号">
                  <el-input :model-value="manageViewBill?.billNo || ''" disabled class="add-field" />
                </el-form-item>
                <el-form-item label="回收科室">
                  <el-input :model-value="manageViewBill?.deptName || ''" disabled class="add-field" />
                </el-form-item>
                <el-form-item label="回收人">
                  <el-input :model-value="manageViewBill?.recycStaffName || ''" disabled class="add-field" />
                </el-form-item>
                <el-form-item label="状态">
                  <el-input :model-value="formatBillStatus(manageViewBill?.billStatus)" disabled class="add-field" />
                </el-form-item>
                <el-form-item label="备注" class="add-form-remark">
                  <el-input :model-value="manageViewBill?.remark || ''" disabled class="add-field-remark" />
                </el-form-item>
                <el-form-item label="包编码">
                  <el-input :model-value="manageViewActivePack?.code || manageViewBill?.packCode || ''" disabled class="add-field add-field--sm" />
                </el-form-item>
                <el-form-item label="回收数量">
                  <el-input-number
                    :model-value="manageViewBill?.qty ?? 0"
                    :controls="false"
                    disabled
                    class="add-field add-field--qty"
                  />
                </el-form-item>
                <el-form-item label="加急">
                  <el-checkbox :model-value="!!manageViewBill?.urgentFlag" disabled>加急</el-checkbox>
                </el-form-item>
                <el-form-item label="感染">
                  <el-checkbox :model-value="!!manageViewBill?.infectFlag" disabled>感染</el-checkbox>
                </el-form-item>
              </el-form>
            </div>

            <div class="add-action-box">
              <span class="manage-view-hint">包明细</span>
            </div>

            <div class="pack-cfg-body bill-detail-body">
              <div class="pack-cfg-tree-pane pack-cfg-tree-pane--bill">
                <div class="pack-cfg-tree-hd pack-cfg-tree-hd--bill">
                  <span class="pack-cfg-tree-col pack-cfg-tree-col--check" />
                  <span class="pack-cfg-tree-col pack-cfg-tree-col--code">包编码</span>
                  <span class="pack-cfg-tree-col pack-cfg-tree-col--name">包名称</span>
                  <span class="pack-cfg-tree-col pack-cfg-tree-col--cat">包类别</span>
                  <span class="pack-cfg-tree-col pack-cfg-tree-col--dept">科室</span>
                  <span class="pack-cfg-tree-col pack-cfg-tree-col--op">操作</span>
                </div>
                <el-tree
                  ref="manageViewPackTreeRef"
                  class="pack-cfg-tree"
                  :data="manageViewPacks"
                  node-key="id"
                  highlight-current
                  :expand-on-click-node="false"
                  empty-text="暂无包明细"
                  @node-click="onManageViewPackClick"
                >
                  <template #default="{ data }">
                    <div class="pack-cfg-tree-leaf">
                      <span class="pack-cfg-tree-col pack-cfg-tree-col--check" @click.stop>
                        <el-checkbox :model-value="!!data.checked" disabled />
                      </span>
                      <span class="pack-cfg-tree-col pack-cfg-tree-col--code" :title="data.code">{{ data.code }}</span>
                      <span class="pack-cfg-tree-col pack-cfg-tree-col--name" :title="data.name">{{ data.name }}</span>
                      <span class="pack-cfg-tree-col pack-cfg-tree-col--cat" :title="data.category">{{ data.category }}</span>
                      <span class="pack-cfg-tree-col pack-cfg-tree-col--dept" :title="data.dept">{{ data.dept }}</span>
                      <span class="pack-cfg-tree-col pack-cfg-tree-col--op" />
                    </div>
                  </template>
                </el-tree>
              </div>
              <div class="pack-cfg-main">
                <div class="add-dialog-table-wrap">
                  <el-table :data="manageViewItems" border height="100%" class="detail-table add-draft-table">
                    <el-table-column type="index" label="序号" width="64" align="center" />
                    <el-table-column prop="instrumentCode" label="产品编码" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="instrumentName" label="产品名称" min-width="140" show-overflow-tooltip />
                    <el-table-column prop="spec" label="规格" min-width="100" show-overflow-tooltip />
                    <el-table-column prop="model" label="型号" min-width="100" show-overflow-tooltip />
                    <el-table-column prop="unitName" label="单位" width="70" align="center" show-overflow-tooltip />
                    <el-table-column prop="qty" label="数量" width="80" align="center" />
                    <el-table-column label="单价" width="90" align="right" header-align="center" show-overflow-tooltip>
                      <template #default="{ row }">{{ formatPackCfgPrice(row.unitPrice ?? row.costPrice) }}</template>
                    </el-table-column>
                    <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="barcode" label="器械条码" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="registerNo" label="注册证号" min-width="120" show-overflow-tooltip />
                    <el-table-column prop="materialName" label="材质" min-width="90" show-overflow-tooltip />
                    <el-table-column prop="packRequirement" label="包装要求" min-width="110" show-overflow-tooltip />
                    <el-table-column prop="washMethod" label="清洗方式" min-width="100" show-overflow-tooltip />
                  </el-table>
                </div>
              </div>
            </div>
          </div>
    </el-dialog>

    <!-- 回收查询：明细表 / 汇总表 -->
    <template v-if="active === 'ext-bill'">
      <div ref="queryPanelRef" class="recycle-panel">
        <div class="query-tob">
          <el-radio-group v-model="queryViewMode" size="default">
            <el-radio-button value="detail">明细表</el-radio-button>
            <el-radio-button value="summary">汇总表</el-radio-button>
          </el-radio-group>
        </div>

        <div class="search-box">
          <el-form :inline="true" class="search-form" @submit.prevent="searchQueryList">
            <div class="search-row">
              <el-form-item label="单号">
                <el-input
                  v-model="queryBill.billNo"
                  clearable
                  placeholder="单号"
                  class="search-ctl search-ctl--bill"
                  @keyup.enter="searchQueryList"
                />
              </el-form-item>
              <el-form-item label="科室">
                <el-select v-model="queryBill.deptId" clearable filterable placeholder="全部科室" class="search-ctl search-ctl--bill">
                  <el-option
                    v-for="d in depts"
                    :key="d.id"
                    :label="d.deptName"
                    :value="d.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :icon="Search" @click="searchQueryList">搜索</el-button>
                <el-button :icon="Refresh" @click="resetQueryBill">重置</el-button>
              </el-form-item>
            </div>
            <div class="search-date-row">
              <el-form-item label="日期:">
                <el-date-picker
                  v-model="queryBill.dateFrom"
                  type="date"
                  placeholder="开始日期"
                  value-format="YYYY-MM-DD"
                  class="search-ctl search-ctl--date"
                />
              </el-form-item>
              <el-form-item label="止:">
                <el-date-picker
                  v-model="queryBill.dateTo"
                  type="date"
                  placeholder="结束日期"
                  value-format="YYYY-MM-DD"
                  class="search-ctl search-ctl--date"
                />
              </el-form-item>
              <el-form-item label="状态">
                <el-select v-model="queryBill.status" clearable placeholder="已审核" class="search-ctl search-ctl--date" disabled>
                  <el-option label="已审核" :value="BILL_STATUS.APPROVED" />
                </el-select>
              </el-form-item>
            </div>
          </el-form>
        </div>

        <div class="action-box">
          <el-button :icon="Refresh" @click="loadQueryList">刷新</el-button>
        </div>

        <div class="detail-box">
          <div class="detail-table-wrap">
            <el-table
              v-if="queryViewMode === 'detail'"
              v-loading="queryLoading"
              :data="pagedQueryDetail"
              border
              height="100%"
              class="detail-table"
              row-key="_detailKey"
              @selection-change="onQueryDetailSelectionChange"
              @sort-change="onQueryDetailSortChange"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
              <el-table-column type="index" label="序号" width="64" align="center" :index="queryDetailIndex" fixed />
              <el-table-column prop="billNo" label="单号" min-width="160" sortable="custom" show-overflow-tooltip />
              <el-table-column prop="deptName" label="回收科室" min-width="120" sortable="custom" show-overflow-tooltip />
              <el-table-column prop="createdByName" label="制单人" min-width="100" show-overflow-tooltip />
              <el-table-column label="制单日期" min-width="160" show-overflow-tooltip>
                <template #default="{ row }">{{ formatCreatedAt(row.createdAt || row.recycAt) }}</template>
              </el-table-column>
              <el-table-column prop="qty" label="数量" width="80" align="center" />
              <el-table-column label="金额" width="100" align="right" header-align="center" show-overflow-tooltip>
                <template #default="{ row }">{{ formatAmount(row.amount) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="96" align="center">
                <template #default="{ row }">
                  <el-tag :type="statusTagType(row.billStatus)" size="small" effect="light">
                    {{ formatBillStatus(row.billStatus) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="packCode" label="包编码" min-width="120" show-overflow-tooltip />
              <el-table-column prop="packName" label="包名称" min-width="140" show-overflow-tooltip />
              <el-table-column prop="packType" label="类型" min-width="100" show-overflow-tooltip />
              <el-table-column prop="senderName" label="下收人" min-width="100" show-overflow-tooltip />
              <el-table-column prop="checkerName" label="核对人" min-width="100" show-overflow-tooltip />
              <el-table-column prop="receiverName" label="接受人" min-width="100" show-overflow-tooltip />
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
              <el-table-column label="操作" width="90" align="center" fixed="right">
                <template #default="{ row }">
                  <el-button type="primary" link size="small" @click="viewManageBill(row)">查看</el-button>
                </template>
              </el-table-column>
            </el-table>

            <el-table
              v-else
              v-loading="queryLoading"
              :data="pagedQuerySummary"
              border
              height="100%"
              class="detail-table"
              show-summary
              :summary-method="querySummaryMethod"
              @selection-change="onQuerySummarySelectionChange"
              @sort-change="onQuerySummarySortChange"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
              <el-table-column type="index" label="序号" width="64" align="center" :index="querySummaryIndex" fixed />
              <el-table-column prop="deptName" label="回收科室" min-width="140" sortable="custom" show-overflow-tooltip />
              <el-table-column prop="billCount" label="单据数" width="90" align="center" />
              <el-table-column prop="qty" label="数量合计" width="100" align="center" />
              <el-table-column label="金额合计" width="120" align="right" header-align="center">
                <template #default="{ row }">{{ formatAmount(row.amount) }}</template>
              </el-table-column>
              <el-table-column prop="submittedCount" label="未审核" width="90" align="center" />
              <el-table-column prop="approvedCount" label="已审核" width="90" align="center" />
              <el-table-column prop="urgentCount" label="加急单数" width="90" align="center" />
              <el-table-column prop="infectCount" label="感染单数" width="90" align="center" />
            </el-table>
          </div>
          <div class="detail-pager">
            <el-pagination
              v-if="queryViewMode === 'detail'"
              v-model:current-page="queryDetailPage"
              v-model:page-size="queryDetailPageSize"
              :total="filteredQueryDetail.length"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
            />
            <el-pagination
              v-else
              v-model:current-page="querySummaryPage"
              v-model:page-size="querySummaryPageSize"
              :total="filteredQuerySummary.length"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
            />
          </div>
        </div>
      </div>
    </template>

    <template v-if="active === 'return-reg'">
      <ReturnReg />
    </template>

    <!-- 其余二级菜单：占位，待业务落地 -->
    <template v-if="!isRegisterTab && active !== 'manage' && active !== 'ext-bill' && active !== 'return-reg'">
      <div class="recycle-panel">
        <div class="detail-box detail-box--empty">
          <el-empty :description="placeholderTitle + '（功能待开发）'" />
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, nextTick, onActivated, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Check, Close, Plus, Printer, Refresh, Search } from '@element-plus/icons-vue'
import http from '../api'
import { ElMessage, ElMessageBox } from 'element-plus'
import ReturnReg from './ReturnReg.vue'

const packCategoryOptions = [
  { value: 'cssd_set', label: '常规包' },
  { value: 'or_set', label: '手术室包' },
  { value: 'loan', label: '寄消包' },
  { value: 'external', label: '外来器械包' }
]
function formatPackCategory(v) {
  return packCategoryOptions.find((x) => x.value === v)?.label || v || ''
}

const route = useRoute()
const titles = {
  regular: '常规回收',
  manage: '回收审批',
  'ext-recycle': '外器回收',
  'ext-bill': '回收查询',
  'ext-manage': '外器管理',
  'return-reg': '退包登记',
  'return-manage': '退包管理'
}
/** keep-alive 下切到其他路由时 route.query 会变；仅在本页路径下同步 tab，避免关掉弹窗/丢状态 */
function isRecycleRoute() {
  return route.path === '/recycle' || route.path.endsWith('/recycle')
}
const active = ref(isRecycleRoute() ? (route.query.tab || 'regular') : 'regular')
watch(
  () => [route.path, route.query.tab],
  () => {
    if (!isRecycleRoute()) return
    const next = route.query.tab || 'regular'
    if (active.value !== next) active.value = next
  }
)
const placeholderTitle = computed(() => titles[active.value] || '回收')
/** 常规回收、外器回收共用登记页布局 */
const isRegisterTab = computed(() => active.value === 'regular' || active.value === 'ext-recycle')
const isExtRecycle = computed(() => active.value === 'ext-recycle')
function registerKindOf(tab = active.value) {
  return tab === 'ext-recycle' ? 'ext' : 'regular'
}

const depts = ref([])
const baskets = ref([])
const tpls = ref([])
const staffs = ref([])
const vendors = ref([])
const vendorsLoaded = ref(false)
const list = ref([])
const listLoading = ref(false)
const selected = ref([])
const page = ref(1)
const pageSize = ref(10)

const recyclePanelRef = ref(null)
const queryPanelRef = ref(null)
const deptId = ref('10000000-0000-7000-8000-000000000012')
const basketId = ref('80000000-0000-7000-8000-000000000001')
function formatLocalDate(d = new Date()) {
  const pad = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}
function defaultRegisterDateRange() {
  const to = new Date()
  const from = new Date()
  from.setDate(from.getDate() - 5)
  return { dateFrom: formatLocalDate(from), dateTo: formatLocalDate(to) }
}
function createQuery({ withDefaultDates = false } = {}) {
  const dates = withDefaultDates ? defaultRegisterDateRange() : { dateFrom: '', dateTo: '' }
  return {
    billNo: '',
    deptId: '',
    dateFrom: dates.dateFrom,
    dateTo: dates.dateTo,
    status: ''
  }
}
const query = ref(createQuery({ withDefaultDates: true }))
const appliedQuery = ref(createQuery({ withDefaultDates: true }))
const manageQuery = ref(createQuery())
const manageAppliedQuery = ref(createQuery())
const managePage = ref(1)
const managePageSize = ref(10)
const manageSelected = ref([])
const managePanelRef = ref(null)
const registerSortProp = ref('')
const registerSortOrder = ref('')
const manageSortProp = ref('')
const manageSortOrder = ref('')
const queryDetailSortProp = ref('')
const queryDetailSortOrder = ref('')
const querySummarySortProp = ref('')
const querySummarySortOrder = ref('')
/** 查看弹窗挂载到当前可见内容区，避免 append-to-body 跑出工作区 */
const manageViewAppendEl = computed(() => {
  if (active.value === 'manage' && managePanelRef.value) return managePanelRef.value
  if (active.value === 'ext-bill' && queryPanelRef.value) return queryPanelRef.value
  return managePanelRef.value || queryPanelRef.value || recyclePanelRef.value || 'body'
})

/** 回收查询 */
const queryViewMode = ref('detail')
const queryBill = ref(createQuery())
const queryApplied = ref(createQuery())
const queryList = ref([])
const queryLoading = ref(false)
const queryDetailPage = ref(1)
const queryDetailPageSize = ref(10)
const querySummaryPage = ref(1)
const querySummaryPageSize = ref(10)
const queryDetailSelected = ref([])
const querySummarySelected = ref([])
const manageViewVisible = ref(false)
const manageViewLoading = ref(false)
const manageViewBill = ref(null)
const manageViewPacks = ref([])
const manageViewActivePackId = ref('')
const manageViewPackTreeRef = ref(null)
const manageViewActivePack = computed(() =>
  manageViewPacks.value.find((x) => x.id === manageViewActivePackId.value) || null
)
const manageViewItems = computed(() => manageViewActivePack.value?.items || [])
const addVisible = ref(false)
const editingIndex = ref(-1)
/** 已提交单据只读查看 */
const billViewOnly = ref(false)
/** 当前打开单据状态（表单展示 / 控制按钮） */
const currentBillStatus = ref('未提交')
const addDialogTitle = computed(() => {
  if (billViewOnly.value) return '查看单据'
  if (editingIndex.value >= 0) return '修改单据'
  return isExtRecycle.value ? '新增外器单据' : '新增单据'
})
const form = ref(createAddForm())
const items = ref([])
const packCodeInputRef = ref(null)
const packCodeLoading = ref(false)
const lastAppliedPackCode = ref('')
/** 单据已录入的包（默认空，包编码回车 / 包配置确定后累加） */
const billPackEntries = ref([])
const activeBillPackId = ref('')
/** 左侧包名称排序：'' | asc | desc */
const billPackNameSort = ref('')
const billPackNameSortLabel = computed(() => {
  if (billPackNameSort.value === 'asc') return '↑'
  if (billPackNameSort.value === 'desc') return '↓'
  return '↕'
})
function toggleBillPackNameSort() {
  if (billPackNameSort.value === '') billPackNameSort.value = 'asc'
  else if (billPackNameSort.value === 'asc') billPackNameSort.value = 'desc'
  else billPackNameSort.value = ''
}
function isExtInfoFilled(pack) {
  const info = pack?.extInfo
  if (!info) return false
  const fee = info.fee || {}
  const usage = info.usage || {}
  const attrs = info.attrs || []
  const n = (v) => Number(v) || 0
  if (fee.senderName || fee.phone || fee.supplierName || fee.remark) return true
  if (n(fee.gunQty) > 0 || n(fee.subtotal) > 0 || fee.urgent || n(fee.urgentFee) > 0) return true
  if (
    usage.surgeryDate ||
    usage.surgeonName ||
    usage.surgeonPhone ||
    usage.patientNo ||
    usage.patientName ||
    usage.bedNo ||
    usage.orRoom ||
    usage.sessionNo ||
    usage.remark
  ) {
    return true
  }
  return attrs.some(
    (a) =>
      n(a.toolQty) + n(a.plateQty) + n(a.screwQty) + n(a.powerQty) + n(a.otherQty) > 0 ||
      n(a.weight) > 0 ||
      n(a.price) > 0 ||
      !!String(a.remark || '').trim()
  )
}
const draftItems = computed(() => {
  const pack = billPackEntries.value.find((x) => x.id === activeBillPackId.value)
  return pack?.items || []
})
const activeBillPack = computed(() =>
  billPackEntries.value.find((x) => x.id === activeBillPackId.value) || null
)
const billPackImageIndex = ref(0)
const instrumentPreviewVisible = ref(false)
const instrumentPreviewTitle = ref('产品图片预览')
const instrumentPreviewImages = ref([])
const instrumentPreviewIndex = ref(0)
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
const activePackImages = computed(() => toImageList(activeBillPack.value?.imageUrl))
function shiftBillPackImage(step) {
  const total = activePackImages.value.length
  if (total <= 1) return
  billPackImageIndex.value = (billPackImageIndex.value + step + total) % total
}
function shiftInstrumentPreview(step) {
  const total = instrumentPreviewImages.value.length
  if (total <= 1) return
  instrumentPreviewIndex.value = (instrumentPreviewIndex.value + step + total) % total
}
const BILL_STATUS = {
  DRAFT: '未提交',
  SUBMITTED: '未审核',
  APPROVED: '已审核'
}
function formatBillStatus(v) {
  const s = String(v || '').trim()
  if (s === BILL_STATUS.SUBMITTED || s === 'submitted' || s === '已提交' || s === '未审核') {
    return BILL_STATUS.SUBMITTED
  }
  if (s === BILL_STATUS.APPROVED || s === 'approved' || s === '已审核') {
    return BILL_STATUS.APPROVED
  }
  return BILL_STATUS.DRAFT
}
function statusTagType(v) {
  const s = formatBillStatus(v)
  if (s === BILL_STATUS.SUBMITTED) return 'warning'
  if (s === BILL_STATUS.APPROVED) return 'success'
  return 'info'
}
function createExtAttrRow(extra = {}) {
  const toolQty = Number(extra.toolQty) || 0
  const plateQty = Number(extra.plateQty) || 0
  const screwQty = Number(extra.screwQty) || 0
  const powerQty = Number(extra.powerQty) || 0
  const otherQty = Number(extra.otherQty) || 0
  return {
    id: extra.id || extra.packId || `attr-${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
    packId: extra.packId || extra.id || '',
    boxName: extra.boxName || '',
    toolQty,
    plateQty,
    screwQty,
    powerQty,
    otherQty,
    total: extra.total != null ? Number(extra.total) || 0 : toolQty + plateQty + screwQty + powerQty + otherQty,
    weight: extra.weight == null || extra.weight === '' ? null : Number(extra.weight),
    price: extra.price == null || extra.price === '' ? null : Number(extra.price),
    remark: extra.remark || ''
  }
}

function createExtFeeForm(extra = {}) {
  return {
    gunQty: Number(extra.gunQty) || 0,
    subtotal: extra.subtotal == null || extra.subtotal === '' ? 0 : Number(extra.subtotal) || 0,
    urgent: !!extra.urgent,
    urgentFee: extra.urgentFee == null || extra.urgentFee === '' ? 0 : Number(extra.urgentFee) || 0,
    totalPrice: extra.totalPrice == null || extra.totalPrice === '' ? 0 : Number(extra.totalPrice) || 0,
    senderName: extra.senderName || '',
    phone: extra.phone || '',
    supplierName: extra.supplierName || '',
    remark: extra.remark || ''
  }
}

function createExtUsageForm(extra = {}) {
  return {
    surgeryDate: extra.surgeryDate || '',
    surgeonName: extra.surgeonName || '',
    surgeonPhone: extra.surgeonPhone || '',
    patientNo: extra.patientNo || '',
    patientName: extra.patientName || '',
    bedNo: extra.bedNo || '',
    orRoom: extra.orRoom || '',
    sessionNo: extra.sessionNo || '',
    remark: extra.remark || ''
  }
}

function createExtInfoForm() {
  return {
    vendorId: '',
    vendorCode: '',
    vendorName: '',
    attrs: [],
    fee: createExtFeeForm(),
    usage: createExtUsageForm()
  }
}

function syncExtAttrTotal(row) {
  if (!row) return
  const n = (v) => Number(v) || 0
  row.total = n(row.toolQty) + n(row.plateQty) + n(row.screwQty) + n(row.powerQty) + n(row.otherQty)
}

function calcExtAttrsSubtotal(attrs = []) {
  return (attrs || []).reduce((sum, row) => {
    const price = Number(row?.price)
    return sum + (Number.isFinite(price) ? price : 0)
  }, 0)
}

function syncExtFeeTotal() {
  const fee = extInfo.value?.fee
  if (!fee) return
  const sub = Number(fee.subtotal) || 0
  const urgentFee = fee.urgent ? (Number(fee.urgentFee) || 0) : 0
  if (!fee.urgent) fee.urgentFee = 0
  fee.totalPrice = Number((sub + urgentFee).toFixed(2))
}

function onExtAttrChanged(row) {
  syncExtAttrTotal(row)
  if (extInfo.value?.fee) {
    extInfo.value.fee.subtotal = Number(calcExtAttrsSubtotal(extInfo.value.attrs).toFixed(2))
    syncExtFeeTotal()
  }
}

function buildExtAttrsFromPacks(prevAttrs = []) {
  const prevMap = new Map((prevAttrs || []).map((x) => [String(x.packId || x.id || ''), x]))
  const packs = billPackEntries.value || []
  if (!packs.length) {
    // 尚无包时保留手工行，或给一行空明细便于录入
    if (prevAttrs?.length) return prevAttrs.map((x) => createExtAttrRow(x))
    return [createExtAttrRow({ boxName: '' })]
  }
  return packs.map((p) => {
    const key = String(p.id || '')
    const prev = prevMap.get(key)
    return createExtAttrRow({
      ...(prev || {}),
      id: key || prev?.id,
      packId: key,
      boxName: p.name || p.code || prev?.boxName || ''
    })
  })
}

const extInfoVisible = ref(false)
const extInfo = ref(createExtInfoForm())
const extInfoDraft = ref(createExtInfoForm())
const extAttrSelected = ref([])
/** 当前外来器械信息弹窗聚焦的包（详细按钮 / 顶部按钮） */
const extInfoFocusPackId = ref('')
/** 至少勾选一个包，才可操作外来器械信息 */
const hasCheckedExtPack = computed(() =>
  (billPackEntries.value || []).some((p) => !!p.checked)
)
function firstCheckedExtPackId() {
  const hit = (billPackEntries.value || []).find((p) => !!p.checked)
  return hit?.id || ''
}
/** 基本信息区：包编码/包名称；详细打开时只显示当前包 */
const extInfoPackCode = computed(() => {
  if (extInfoFocusPackId.value) {
    const p = (billPackEntries.value || []).find((x) => x.id === extInfoFocusPackId.value)
    return p?.code || ''
  }
  const codes = (billPackEntries.value || []).map((p) => p.code).filter(Boolean)
  if (codes.length) return codes.join(',')
  return form.value?.packCode || ''
})
const extInfoPackName = computed(() => {
  if (extInfoFocusPackId.value) {
    const p = (billPackEntries.value || []).find((x) => x.id === extInfoFocusPackId.value)
    return p?.name || ''
  }
  const names = (billPackEntries.value || []).map((p) => p.name).filter(Boolean)
  if (names.length) return names.join(',')
  return form.value?.packName || ''
})
const packCfgVisible = ref(false)
const packCfgLoading = ref(false)
const packCfgItemLoading = ref(false)
const packCfgKeyword = ref('')
const packCfgAllRows = ref([])
const packCfgSelectedPack = ref(null)
const packCfgItemRows = ref([])
const packCfgItemSelected = ref([])
const packCfgCheckedPacks = ref([])
const packCfgCurrentPackId = ref('')
const packCfgPage = ref(1)
const packCfgPageSize = ref(10)
const packCfgPackTableRef = ref(null)
const packCfgSplitRef = ref(null)
const packCfgLeftWidth = ref(420)
const packCfgSplitDragging = ref(false)
const packCfgLeftPaneStyle = computed(() => ({
  width: `${packCfgLeftWidth.value}px`,
  flex: `0 0 ${packCfgLeftWidth.value}px`,
  maxWidth: 'none'
}))
const billPackTableRef = ref(null)
const billProductTableRef = ref(null)
const billSplitRef = ref(null)
const billLeftWidth = ref(642)
const billSplitDragging = ref(false)
const billLeftPaneStyle = computed(() => ({
  width: `${billLeftWidth.value}px`,
  flex: `0 0 ${billLeftWidth.value}px`,
  maxWidth: 'none'
}))
const packCfgTableRef = ref(null)
const packCfgDeptName = computed(() => findDept(form.value.deptId)?.deptName || '')
function matchRegisterPackCategory(packCategory) {
  const cat = String(packCategory || '').trim()
  if (isExtRecycle.value) return cat === 'external'
  return cat !== 'external'
}

const packCfgTreeSource = computed(() => {
  let rows = packCfgAllRows.value || []
  const dept = form.value.deptId
  if (dept) rows = rows.filter((r) => r.ownerDeptId === dept)
  rows = rows.filter((r) => matchRegisterPackCategory(r.packCategory))
  const kw = packCfgKeyword.value?.trim().toLowerCase()
  if (kw) {
    rows = rows.filter((r) => {
      const text = `${r.templateCode || ''} ${r.templateName || ''} ${r.shortCode || ''}`.toLowerCase()
      return text.includes(kw)
    })
  }
  return rows
})
function mapPackTreeNode(row) {
  return {
    id: row.id,
    code: row.templateCode || '',
    name: row.templateName || '',
    category: formatPackCategory(row.packCategory) || '',
    dept: row.ownerDeptName || findDept(row.ownerDeptId)?.deptName || '',
    raw: row
  }
}
/** 包配置弹窗左侧树：包编码 / 包名称 / 包类别 / 科室 */
const packCfgTreeData = computed(() => packCfgTreeSource.value.map(mapPackTreeNode))
/** 单据明细左侧：仅已录入的包（可按包名称排序） */
const billPackTreeData = computed(() => {
  const rows = [...(billPackEntries.value || [])]
  if (billPackNameSort.value === 'asc') {
    rows.sort((a, b) => String(a.name || '').localeCompare(String(b.name || ''), 'zh-CN'))
  } else if (billPackNameSort.value === 'desc') {
    rows.sort((a, b) => String(b.name || '').localeCompare(String(a.name || ''), 'zh-CN'))
  }
  return rows
})
const packCfgPagedItems = computed(() => {
  const start = (packCfgPage.value - 1) * packCfgPageSize.value
  return packCfgItemRows.value.slice(start, start + packCfgPageSize.value)
})
function formatPackCfgPrice(v) {
  if (v == null || v === '') return ''
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(4).replace(/\.?0+$/, '') : String(v)
}

function formatAmount(v) {
  if (v == null || v === '') return ''
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(2) : String(v)
}

function currentStaffName() {
  try {
    return JSON.parse(localStorage.getItem('cssd_staff') || '{}')?.staffName || ''
  } catch {
    return ''
  }
}

/** 常规/外器回收本地单据：按机构 + 业务类型分库，避免刷新/切页丢失 */
function currentOrgScopeKey() {
  try {
    const s = JSON.parse(localStorage.getItem('cssd_staff') || '{}')
    if (s?.orgId) return String(s.orgId)
    if (s?.orgCode) return String(s.orgCode)
    const m = String(s?.staffNo || '').match(/^cssd_(\d+)$/i)
    if (m) return m[1]
  } catch { /* ignore */ }
  return 'platform'
}

function registerBillsStorageKey(kind = registerKindOf()) {
  const scope = kind === 'ext' ? 'ext' : 'regular'
  return `cssd_recycle_${scope}_bills__${currentOrgScopeKey()}`
}

function loadRegisterBillsFromStorage(kind = registerKindOf()) {
  try {
    const raw = localStorage.getItem(registerBillsStorageKey(kind))
    if (!raw) return []
    const arr = JSON.parse(raw)
    return Array.isArray(arr) ? arr : []
  } catch {
    return []
  }
}

function persistRegisterBills(kind = registerKindOf(), rows = items.value) {
  try {
    const slim = (rows || []).map((row) => {
      const productItems = (row?.productItems || []).map((x) => {
        const copy = { ...x }
        delete copy.instrumentImages
        return copy
      })
      return { ...row, productItems }
    })
    localStorage.setItem(registerBillsStorageKey(kind), JSON.stringify(slim))
  } catch { /* ignore quota */ }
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

/** 常规 HSC-yyyyMMdd0001；外器 HSW-yyyyMMdd0001（前缀固定，流水前无横杠，按日自增） */
function currentBillNoPrefix() {
  return isExtRecycle.value ? 'HSW' : 'HSC'
}

function genBillNoLocal() {
  const d = new Date()
  const pad = (n, len = 2) => String(n).padStart(len, '0')
  const day = `${d.getFullYear()}${pad(d.getMonth() + 1)}${pad(d.getDate())}`
  const prefix = currentBillNoPrefix()
  const kind = registerKindOf()
  const key = `cssd_recycle_bill_seq_${prefix.toLowerCase()}__${kind}__${currentOrgScopeKey()}__${day}`
  let seq = 0
  try {
    seq = Number(localStorage.getItem(key) || 0) || 0
  } catch { /* ignore */ }
  // 与已有本地单据对齐，避免刷新后流水回退导致重复
  try {
    const re = new RegExp(`^${prefix}-(\\d{8})-?(\\d{4})$`)
    const maxLocal = (items.value || []).reduce((max, row) => {
      const no = String(row?.billNo || '')
      const m = no.match(re)
      if (!m || m[1] !== day) return max
      return Math.max(max, Number(m[2]) || 0)
    }, 0)
    seq = Math.max(seq, maxLocal)
  } catch { /* ignore */ }
  seq += 1
  try {
    localStorage.setItem(key, String(seq))
  } catch { /* ignore */ }
  return `${prefix}-${day}${String(seq).padStart(4, '0')}`
}

function genBillNo() {
  return genBillNoLocal()
}

async function allocBillNo() {
  // 外器单号固定 HSW- 前缀，与常规隔离；常规仍可走后端 HSC
  if (isExtRecycle.value) return genBillNoLocal()
  try {
    // silent：后端未重启时不弹「No static resource」红字
    const res = await http.get('/recycle/next-bill-no', { silent: true })
    const no = res?.data
    if (no && typeof no === 'string') return no
    if (no != null && typeof no !== 'object') return String(no)
  } catch { /* 后端无接口时走本地流水 */ }
  return genBillNoLocal()
}

async function searchItems() {
  await mergeServerRegisterBills(registerKindOf())
  appliedQuery.value = {
    billNo: query.value.billNo || '',
    deptId: query.value.deptId || '',
    dateFrom: query.value.dateFrom || '',
    dateTo: query.value.dateTo || '',
    status: query.value.status || ''
  }
  page.value = 1
}

function resetQuery() {
  query.value = createQuery({ withDefaultDates: true })
  appliedQuery.value = createQuery({ withDefaultDates: true })
  page.value = 1
}

function createAddForm() {
  return {
    billNo: '',
    deptId: query.value.deptId || deptId.value,
    senderId: '',
    receiverId: '',
    checkerId: '',
    remark: '',
    packCode: '',
    packName: '',
    packType: '',
    qty: 0,
    urgent: false,
    infect: false
  }
}

function staffName(id) {
  return staffs.value.find((s) => s.id === id)?.staffName || ''
}

function buildProductLine(extra = {}) {
  const dept = findDept(form.value.deptId)
  return {
    billNo: form.value.billNo || genBillNo(),
    barcode: extra.barcode || null,
    templateId: extra.templateId || null,
    instrumentId: extra.instrumentId || null,
    instrumentCode: extra.instrumentCode || '',
    instrumentName: extra.instrumentName || '',
    spec: extra.spec || '',
    model: extra.model || '',
    unitName: extra.unitName || '',
    qty: extra.qty ?? 1,
    unitPrice: extra.unitPrice ?? extra.costPrice ?? null,
    costPrice: extra.costPrice ?? extra.unitPrice ?? null,
    manufacturerName: extra.manufacturerName || '',
    registerNo: extra.registerNo || '',
    materialName: extra.materialName || '',
    packRequirement: extra.packRequirement || '',
    washMethod: extra.washMethod || '',
    packCode: extra.packCode || form.value.packCode || '',
    packName: extra.packName || form.value.packName || '',
    deptId: form.value.deptId,
    deptName: dept?.deptName || '-',
    packType: extra.packType || form.value.packType || '器械包',
    basketId: basketId.value,
    senderId: form.value.senderId,
    senderName: staffName(form.value.senderId),
    receiverId: form.value.receiverId,
    receiverName: staffName(form.value.receiverId),
    checkerId: form.value.checkerId,
    checkerName: staffName(form.value.checkerId),
    urgentFlag: (extra.urgentFlag != null ? extra.urgentFlag : form.value.urgent) ? 1 : 0,
    infectFlag: (extra.infectFlag != null ? extra.infectFlag : form.value.infect) ? 1 : 0,
    remark: form.value.remark || extra.remark || '',
    instrumentImages: extra.instrumentImages || ''
  }
}

function buildPackBillLine(extra = {}) {
  const dept = findDept(form.value.deptId)
  const qty = extra.qty ?? form.value.qty ?? 1
  return {
    billNo: form.value.billNo || genBillNo(),
    barcode: extra.barcode || null,
    templateId: extra.templateId || null,
    qty,
    amount: extra.amount ?? 0,
    packCode: extra.packCode || form.value.packCode || '',
    packName: extra.packName || form.value.packName || '',
    deptId: form.value.deptId,
    deptName: dept?.deptName || '-',
    packType: extra.packType || form.value.packType || '器械包',
    basketId: basketId.value,
    senderId: form.value.senderId,
    senderName: staffName(form.value.senderId),
    receiverId: form.value.receiverId,
    receiverName: staffName(form.value.receiverId),
    checkerId: form.value.checkerId,
    checkerName: staffName(form.value.checkerId),
    urgentFlag: (extra.urgentFlag != null ? extra.urgentFlag : form.value.urgent) ? 1 : 0,
    infectFlag: (extra.infectFlag != null ? extra.infectFlag : form.value.infect) ? 1 : 0,
    remark: form.value.remark || extra.remark || '',
    status: extra.status || BILL_STATUS.DRAFT,
    createdByName: extra.createdByName || currentStaffName() || '',
    createdAt: extra.createdAt || new Date().toISOString(),
    productItems: extra.productItems || []
  }
}

function calcDraftQty(productItems) {
  return (productItems || []).reduce((sum, item) => {
    const q = Number(item.qty ?? 0)
    return sum + (Number.isFinite(q) ? q : 0)
  }, 0)
}

function packEntryQty(row) {
  const n = Number(row?.packQty)
  return Number.isFinite(n) && n > 0 ? n : 1
}

function isInstrumentDraftLine(item) {
  return !!(item?.instrumentId || item?.instrumentCode)
}

function syncRecycleQtyFromDraft() {
  form.value.qty = billPackEntries.value.reduce((sum, pack) => sum + calcDraftQty(pack.items), 0)
}

function syncBillFlagsFromPacks() {
  const packs = billPackEntries.value || []
  form.value.urgent = packs.some((p) => !!p.urgent)
  form.value.infect = packs.some((p) => !!p.infect)
  for (const pack of packs) {
    const urgentFlag = pack.urgent ? 1 : 0
    const infectFlag = pack.infect ? 1 : 0
    for (const item of pack.items || []) {
      item.urgentFlag = urgentFlag
      item.infectFlag = infectFlag
    }
  }
}

function onBillPackFlagChange() {
  syncBillFlagsFromPacks()
}

function flattenBillPackItems() {
  return billPackEntries.value.flatMap((pack) =>
    (pack.items || []).map((x) => {
      const rest = { ...x }
      delete rest.instrumentImages
      return rest
    })
  )
}

function focusPackCodeInput() {
  nextTick(() => {
    packCodeInputRef.value?.focus?.()
  })
}

function selectBillPack(packId) {
  activeBillPackId.value = packId || ''
  billPackImageIndex.value = 0
  nextTick(() => {
    const pack = (billPackEntries.value || []).find((x) => x.id === packId) || null
    billPackTableRef.value?.setCurrentRow?.(pack)
  })
  if (packId) hydrateBillPackImages(packId)
}

const billPackImageHydrating = new Map()
async function hydrateBillPackImages(packId) {
  const packs = packId
    ? (billPackEntries.value || []).filter((p) => p.id === packId)
    : [...(billPackEntries.value || [])]
  await Promise.all(packs.map((pack) => hydrateOneBillPackImages(pack)))
}

async function fetchBillPackTemplateDetail(pack) {
  try {
    return await http.get(`/md/templates/${pack.id}`, { silent: true })
  } catch {
    const code = String(pack.code || '').trim()
    if (!code) throw new Error('missing pack code')
    const res = await http.get('/md/templates', { params: { page: 1, size: 20, keyword: code }, silent: true })
    const hit = (res?.data?.records || []).find(
      (r) => String(r.templateCode || '').trim().toLowerCase() === code.toLowerCase()
    )
    if (!hit?.id) throw new Error('pack template not found')
    return await http.get(`/md/templates/${hit.id}`, { silent: true })
  }
}

async function hydrateOneBillPackImages(pack) {
  if (!pack?.id) return
  if (pack.imageLoaded) return
  if (billPackImageHydrating.has(pack.id)) return billPackImageHydrating.get(pack.id)
  const task = (async () => {
    try {
      const res = await fetchBillPackTemplateDetail(pack)
      const tpl = res?.data?.template || {}
      pack.imageUrl = tpl.imageUrl || pack.imageUrl || ''
      const byInst = new Map(
        (res?.data?.items || []).map((x) => [String(x.instrumentId || ''), x.instrumentImages || ''])
      )
      for (const item of pack.items || []) {
        const key = String(item.instrumentId || '')
        if (key && byInst.has(key)) item.instrumentImages = byInst.get(key) || ''
      }
      await fillPackItemInstrumentImages(pack)
      pack.imageLoaded = true
      if (pack.id === activeBillPackId.value) billPackImageIndex.value = 0
    } catch {
      pack.imageLoaded = false
    } finally {
      billPackImageHydrating.delete(pack.id)
    }
  })()
  billPackImageHydrating.set(pack.id, task)
  return task
}

async function fillPackItemInstrumentImages(pack) {
  const missing = (pack?.items || []).filter((item) =>
    !toImageList(item?.instrumentImages).length && (item?.instrumentId || item?.instrumentCode)
  )
  await Promise.all(missing.map(async (item) => {
    item.instrumentImages = await fetchInstrumentImages(item)
  }))
}

async function fetchInstrumentImages(row) {
  const id = String(row?.instrumentId || '').trim()
  const code = String(row?.instrumentCode || '').trim()
  if (!id && !code) return ''
  try {
    const params = { page: 1, size: 50 }
    if (code) params.keyword = code
    const res = await http.get('/md/instruments', { params, silent: true })
    const records = res?.data?.records || []
    const hit = records.find((x) =>
      (id && String(x.id) === id) ||
      (code && String(x.instrumentCode || '').trim() === code)
    )
    return hit?.instrumentImages || ''
  } catch {
    return ''
  }
}

async function previewDraftInstrumentImages(row) {
  let list = toImageList(row?.instrumentImages)
  const pack = activeBillPack.value
  const hit = (pack?.items || []).find((x) =>
    (row?.instrumentId && x.instrumentId === row.instrumentId) ||
    (row?.instrumentCode && x.instrumentCode === row.instrumentCode)
  )
  if (!list.length) {
    if (pack && !pack.imageLoaded) await hydrateOneBillPackImages(pack)
    list = toImageList(hit?.instrumentImages || row?.instrumentImages)
  }
  if (!list.length) {
    const raw = await fetchInstrumentImages(row)
    if (row) row.instrumentImages = raw
    if (hit) hit.instrumentImages = raw
    list = toImageList(raw)
  }
  if (!list.length) {
    ElMessage.warning('该明细暂无图片')
    return
  }
  instrumentPreviewTitle.value = `产品图片预览 — ${row?.instrumentCode || ''} ${row?.instrumentName || ''}`.trim()
  instrumentPreviewImages.value = list
  instrumentPreviewIndex.value = 0
  instrumentPreviewVisible.value = true
}

function previewActivePackImages() {
  const pack = activeBillPack.value
  const list = activePackImages.value
  if (!list.length) {
    ElMessage.warning('该包暂无图片')
    return
  }
  instrumentPreviewTitle.value = `包图片预览 — ${pack?.code || ''} ${pack?.name || ''}`.trim()
  instrumentPreviewImages.value = list
  instrumentPreviewIndex.value = Math.min(billPackImageIndex.value, list.length - 1)
  instrumentPreviewVisible.value = true
}

function removeBillPack(packId) {
  const idx = billPackEntries.value.findIndex((x) => x.id === packId)
  if (idx < 0) return
  billPackEntries.value.splice(idx, 1)
  if (activeBillPackId.value === packId) {
    const next = billPackEntries.value[Math.min(idx, billPackEntries.value.length - 1)]
    selectBillPack(next?.id || '')
  }
  syncRecycleQtyFromDraft()
  syncBillFlagsFromPacks()
}

function rebuildBillPackEntriesFromProducts(productItems, meta = {}) {
  const groups = new Map()
  for (const item of productItems || []) {
    const key = item.templateId || item.packCode || `${item.instrumentCode || ''}-${item.instrumentName || ''}`
    if (!groups.has(key)) {
      groups.set(key, {
        id: item.templateId || key,
        code: item.packCode || meta.packCode || '',
        name: item.packName || meta.packName || '',
        category: item.packType || meta.packType || '',
        dept: item.deptName || findDept(item.deptId || meta.deptId)?.deptName || '',
        packType: item.packType || meta.packType || '',
        packQty: 0,
        checked: false,
        urgent: false,
        infect: false,
        items: []
      })
    }
    const g = groups.get(key)
    if (!g.code && (item.packCode || item.templateCode)) g.code = item.packCode || item.templateCode
    if (!g.name && (item.packName || item.templateName)) g.name = item.packName || item.templateName
    if (!g.category && item.packType) g.category = item.packType
    if (Number(item.urgentFlag) === 1) g.urgent = true
    if (Number(item.infectFlag || item.contaminationFlag) === 1) g.infect = true
    if (isInstrumentDraftLine(item)) {
      if (!g.packQty) g.packQty = 1
    } else {
      g.packQty += packEntryQty(item)
    }
    g.items.push({ ...item })
  }
  billPackEntries.value = [...groups.values()]
  if (meta.urgentFlag && !billPackEntries.value.some((p) => p.urgent)) {
    billPackEntries.value.forEach((p) => { p.urgent = true })
  }
  if (meta.infectFlag && !billPackEntries.value.some((p) => p.infect)) {
    billPackEntries.value.forEach((p) => { p.infect = true })
  }
  selectBillPack(billPackEntries.value[0]?.id || '')
  syncRecycleQtyFromDraft()
  syncBillFlagsFromPacks()
}

function calcPackAmount(productItems) {
  const amount = (productItems || []).reduce((sum, item) => {
    const price = Number(item.unitPrice ?? item.costPrice ?? 0)
    const q = Number(item.qty ?? 1)
    return sum + (Number.isFinite(price) ? price : 0) * (Number.isFinite(q) ? q : 1)
  }, 0)
  return Number(amount.toFixed(2))
}

function mapPackCfgItemRow(row) {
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
    registerNo: row?.registerNo || '',
    materialName: row?.materialName || '',
    packRequirement: row?.packRequirement || '',
    washMethod: row?.washMethod || '',
    instrumentImages: row?.instrumentImages || '',
    qty: row?.qty ?? 1
  }
}

function rowDateKey(row) {
  const raw = row?.createdAt || row?.recycAt || row?.billNo || ''
  if (!raw) return ''
  const s = String(raw)
  // ISO: 2026-12-15T... 按本地日期比较，避免时区把当天单据滤掉
  if (/^\d{4}-\d{2}-\d{2}T/.test(s)) {
    const d = new Date(s)
    if (!Number.isNaN(d.getTime())) return formatLocalDate(d)
  }
  if (/^\d{4}-\d{2}-\d{2}/.test(s)) return s.slice(0, 10)
  const m = s.match(/(\d{4})(\d{2})(\d{2})/)
  return m ? `${m[1]}-${m[2]}-${m[3]}` : ''
}

function compareTextAsc(a, b, prop) {
  return String(a?.[prop] ?? '').localeCompare(String(b?.[prop] ?? ''), 'zh-CN', { numeric: true, sensitivity: 'base' })
}

function sortRowsByProp(rows, prop, order, defaultSorter) {
  const list = [...(rows || [])]
  if (!prop || !order) {
    return defaultSorter ? defaultSorter(list) : list
  }
  const dir = order === 'ascending' ? 1 : -1
  list.sort((a, b) => {
    const cmp = compareTextAsc(a, b, prop)
    return cmp === 0 ? 0 : cmp * dir
  })
  return list
}

function onRegisterSortChange({ prop, order }) {
  registerSortProp.value = prop || ''
  registerSortOrder.value = order || ''
  page.value = 1
}

function onManageSortChange({ prop, order }) {
  manageSortProp.value = prop || ''
  manageSortOrder.value = order || ''
  managePage.value = 1
}

function onQueryDetailSortChange({ prop, order }) {
  queryDetailSortProp.value = prop || ''
  queryDetailSortOrder.value = order || ''
  queryDetailPage.value = 1
}

function onQuerySummarySortChange({ prop, order }) {
  querySummarySortProp.value = prop || ''
  querySummarySortOrder.value = order || ''
  querySummaryPage.value = 1
}

const filteredItems = computed(() => {
  let rows = items.value || []
  const q = appliedQuery.value || {}
  const billNo = String(q.billNo || '').trim().toLowerCase()
  if (billNo) {
    rows = rows.filter((r) => String(r.billNo || '').toLowerCase().includes(billNo))
  }
  if (q.deptId) {
    rows = rows.filter((r) => r.deptId === q.deptId)
  }
  const from = q.dateFrom || ''
  const to = q.dateTo || ''
  // 按单号精确查找时不受默认日期范围限制
  if (!billNo && (from || to)) {
    rows = rows.filter((r) => {
      const d = rowDateKey(r)
      if (!d) return false
      if (from && d < from) return false
      if (to && d > to) return false
      return true
    })
  }
  if (q.status) {
    rows = rows.filter((r) => formatBillStatus(r.status) === formatBillStatus(q.status))
  }
  return sortRowsByProp(rows, registerSortProp.value, registerSortOrder.value, (list) =>
    list.sort((a, b) => {
      const ta = Date.parse(a?.createdAt || '') || 0
      const tb = Date.parse(b?.createdAt || '') || 0
      if (tb !== ta) return tb - ta
      return String(b?.billNo || '').localeCompare(String(a?.billNo || ''))
    })
  )
})

const pagedItems = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredItems.value.slice(start, start + pageSize.value)
})

function itemIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}

function resolveItemIndex(pageIndex) {
  const row = pagedItems.value[pageIndex]
  return items.value.indexOf(row)
}

function onSelectionChange(rows) {
  selected.value = rows
}

function findDept(id) {
  return depts.value.find((d) => d.id === id) || null
}

function manageBillDateKey(row) {
  const raw = row?.recycAt || row?.createdAt || ''
  if (!raw) return ''
  if (/^\d{4}-\d{2}-\d{2}/.test(String(raw))) return String(raw).slice(0, 10)
  return ''
}

const filteredManageList = computed(() => {
  let rows = list.value || []
  const q = manageAppliedQuery.value || {}
  const billNo = String(q.billNo || '').trim().toLowerCase()
  if (billNo) {
    rows = rows.filter((r) => String(r.billNo || '').toLowerCase().includes(billNo))
  }
  if (q.deptId) {
    rows = rows.filter((r) => r.deptId === q.deptId)
  }
  const from = q.dateFrom || ''
  const to = q.dateTo || ''
  if (from || to) {
    rows = rows.filter((r) => {
      const d = manageBillDateKey(r)
      if (!d) return false
      if (from && d < from) return false
      if (to && d > to) return false
      return true
    })
  }
  if (q.status) {
    rows = rows.filter((r) => formatBillStatus(r.billStatus) === formatBillStatus(q.status))
  }
  return sortRowsByProp(rows, manageSortProp.value, manageSortOrder.value, (list) =>
    list.sort((a, b) => {
      const ta = Date.parse(a?.createdAt || a?.recycAt || '') || 0
      const tb = Date.parse(b?.createdAt || b?.recycAt || '') || 0
      if (tb !== ta) return tb - ta
      return String(b?.billNo || '').localeCompare(String(a?.billNo || ''))
    })
  )
})

const pagedManageList = computed(() => {
  const start = (managePage.value - 1) * managePageSize.value
  return filteredManageList.value.slice(start, start + managePageSize.value)
})

function manageItemIndex(i) {
  return (managePage.value - 1) * managePageSize.value + i + 1
}

function searchManageList() {
  manageAppliedQuery.value = {
    billNo: manageQuery.value.billNo || '',
    deptId: manageQuery.value.deptId || '',
    dateFrom: manageQuery.value.dateFrom || '',
    dateTo: manageQuery.value.dateTo || '',
    status: manageQuery.value.status || ''
  }
  managePage.value = 1
}

function resetManageQuery() {
  manageQuery.value = createQuery()
  manageAppliedQuery.value = createQuery()
  managePage.value = 1
}

function onManageSelectionChange(rows) {
  manageSelected.value = rows || []
}

/** 从本地草稿按单号补全下收人/核对人/接收人（历史单服务端尚未落库时） */
function mergeRecyclePartiesFromLocal(rows) {
  const byNo = new Map()
  for (const kind of ['regular', 'ext']) {
    for (const r of loadRegisterBillsFromStorage(kind)) {
      const no = String(r?.billNo || '').trim()
      if (!no) continue
      byNo.set(no, r)
    }
  }
  for (const bill of rows || []) {
    const no = String(bill?.billNo || '').trim()
    const local = no ? byNo.get(no) : null
    if (local) {
      bill.senderId = bill.senderId || local.senderId || ''
      bill.senderName = bill.senderName || local.senderName || staffName(local.senderId) || ''
      bill.checkerId = bill.checkerId || local.checkerId || ''
      bill.checkerName = bill.checkerName || local.checkerName || staffName(local.checkerId) || ''
      bill.receiverId = bill.receiverId || local.receiverId || ''
      bill.receiverName = bill.receiverName || local.receiverName || staffName(local.receiverId) || ''
    }
    bill.senderName = bill.senderName || staffName(bill.senderId) || ''
    bill.checkerName = bill.checkerName || staffName(bill.checkerId) || ''
    bill.receiverName = bill.receiverName || staffName(bill.receiverId) || ''
  }
}

async function enrichManageList(rows) {
  const listRows = rows || []
  mergeRecyclePartiesFromLocal(listRows)
  const tplCache = new Map()
  await Promise.all(
    listRows.map(async (bill) => {
      if (!bill?.id) return
      try {
        const items = (await http.get(`/recycle/${bill.id}/items`)).data || []
        const arr = Array.isArray(items) ? items : []
        bill.createdByName = bill.createdByName || bill.recycStaffName || ''
        bill.createdAt = bill.createdAt || bill.recycAt || ''
        bill.urgentFlag = arr.some((x) => Number(x.urgentFlag) === 1) ? 1 : 0
        bill.infectFlag = arr.some((x) => Number(x.contaminationFlag || x.infectFlag) === 1) ? 1 : 0
        bill.productItems = arr

        let qty = 0
        let amount = 0
        let packType = bill.packType || ''
        const packMap = new Map()
        for (const line of arr) {
          const templateId = line.templateId || ''
          const packKey = templateId || line.templateCode || `line-${line.id || packMap.size}`
          if (!templateId) {
            const lineQty = Number(line.qty) || 0
            qty += lineQty
            if (!packMap.has(packKey)) {
              packMap.set(packKey, {
                templateId: packKey,
                packCode: line.templateCode || '',
                packName: line.templateName || '',
                packType: '',
                qty: 0,
                amount: 0,
                urgentFlag: Number(line.urgentFlag) === 1 ? 1 : 0,
                infectFlag: Number(line.contaminationFlag || line.infectFlag) === 1 ? 1 : 0
              })
            }
            const p = packMap.get(packKey)
            p.qty += lineQty
            continue
          }
          if (!tplCache.has(templateId)) {
            try {
              const res = await http.get(`/md/templates/${templateId}`, { silent: true })
              tplCache.set(templateId, {
                tpl: res?.data?.template || {},
                items: (res?.data?.items || []).map(mapPackCfgItemRow)
              })
            } catch {
              tplCache.set(templateId, { tpl: {}, items: [] })
            }
          }
          const cached = tplCache.get(templateId)
          const linePackType = formatPackCategory(cached?.tpl?.packCategory) || ''
          if (!packType && linePackType) packType = linePackType
          if (!packMap.has(packKey)) {
            packMap.set(packKey, {
              templateId,
              packCode: cached?.tpl?.templateCode || line.templateCode || '',
              packName: cached?.tpl?.templateName || line.templateName || '',
              packType: linePackType,
              qty: 0,
              amount: 0,
              urgentFlag: Number(line.urgentFlag) === 1 ? 1 : 0,
              infectFlag: Number(line.contaminationFlag || line.infectFlag) === 1 ? 1 : 0
            })
          }
          const p = packMap.get(packKey)
          if (cached?.items?.length) {
            const pq = calcDraftQty(cached.items)
            const pa = calcPackAmount(cached.items)
            p.qty += pq
            p.amount += pa
            qty += pq
            amount += pa
          } else {
            const lineQty = Number(line.qty) || 0
            p.qty += lineQty
            qty += lineQty
          }
        }
        const packLines = [...packMap.values()].map((p) => ({
          ...p,
          amount: Number((Number(p.amount) || 0).toFixed(2))
        }))
        bill.packLines = packLines
        bill.packCode = packLines[0]?.packCode || bill.packCode || ''
        bill.packName = packLines[0]?.packName || bill.packName || ''
        bill.qty = qty
        bill.amount = Number(amount.toFixed(2))
        bill.packType = packType || packLines[0]?.packType || ''
      } catch {
        bill.packCode = bill.packCode || ''
        bill.packName = bill.packName || ''
        bill.qty = bill.qty ?? 0
        bill.amount = bill.amount ?? 0
        bill.packLines = bill.packLines || []
        bill.createdByName = bill.createdByName || bill.recycStaffName || ''
        bill.createdAt = bill.createdAt || bill.recycAt || ''
      }
    })
  )
  return listRows
}

/** 明细表：一单多包拆成多行 */
function expandQueryDetailRows(bills) {
  const out = []
  for (const bill of bills || []) {
    let packs = Array.isArray(bill.packLines) ? bill.packLines.filter(Boolean) : []
    if (!packs.length) {
      const codes = String(bill.packCode || '')
        .split(/[,，]/)
        .map((s) => s.trim())
        .filter(Boolean)
      const names = String(bill.packName || '')
        .split(/[,，]/)
        .map((s) => s.trim())
      if (codes.length > 1) {
        packs = codes.map((code, i) => ({
          templateId: code,
          packCode: code,
          packName: names[i] || names[0] || '',
          packType: bill.packType || '',
          qty: bill.qty ?? 0,
          amount: bill.amount ?? 0,
          urgentFlag: bill.urgentFlag,
          infectFlag: bill.infectFlag
        }))
      } else {
        packs = [{
          templateId: bill.templateId || bill.packCode || bill.id || '',
          packCode: bill.packCode || '',
          packName: bill.packName || '',
          packType: bill.packType || '',
          qty: bill.qty ?? 0,
          amount: bill.amount ?? 0,
          urgentFlag: bill.urgentFlag,
          infectFlag: bill.infectFlag
        }]
      }
    }
    for (const pack of packs) {
      out.push({
        ...bill,
        _detailKey: `${bill.id || bill.billNo || ''}:${pack.templateId || pack.packCode || out.length}`,
        packCode: pack.packCode || '',
        packName: pack.packName || '',
        packType: pack.packType || bill.packType || '',
        qty: pack.qty ?? 0,
        amount: Number((Number(pack.amount) || 0).toFixed(2)),
        urgentFlag: pack.urgentFlag ?? bill.urgentFlag,
        infectFlag: pack.infectFlag ?? bill.infectFlag
      })
    }
  }
  return out
}

async function loadList() {
  listLoading.value = true
  try {
    const rows = (await http.get('/recycle', { params: { page: 1, size: 200 } })).data.records || []
    await enrichManageList(rows)
    list.value = rows
  } catch {
    list.value = []
  } finally {
    listLoading.value = false
  }
}

async function loadQueryList() {
  queryLoading.value = true
  try {
    const rows = (await http.get('/recycle', { params: { page: 1, size: 500 } })).data.records || []
    await enrichManageList(rows)
    queryList.value = rows
  } catch {
    queryList.value = []
  } finally {
    queryLoading.value = false
  }
}

function searchQueryList() {
  queryApplied.value = {
    billNo: queryBill.value.billNo || '',
    deptId: queryBill.value.deptId || '',
    dateFrom: queryBill.value.dateFrom || '',
    dateTo: queryBill.value.dateTo || '',
    status: queryBill.value.status || ''
  }
  queryDetailPage.value = 1
  querySummaryPage.value = 1
  queryDetailSelected.value = []
  querySummarySelected.value = []
}

function resetQueryBill() {
  queryBill.value = createQuery()
  queryApplied.value = createQuery()
  queryDetailPage.value = 1
  querySummaryPage.value = 1
  queryDetailSelected.value = []
  querySummarySelected.value = []
}

function onQueryDetailSelectionChange(rows) {
  queryDetailSelected.value = rows || []
}

function onQuerySummarySelectionChange(rows) {
  querySummarySelected.value = rows || []
}

/** 查询条件过滤后的单据（汇总按单统计） */
const filteredQueryBills = computed(() => {
  let rows = queryList.value || []
  const q = queryApplied.value || {}
  const billNo = String(q.billNo || '').trim().toLowerCase()
  if (billNo) {
    rows = rows.filter((r) => String(r.billNo || '').toLowerCase().includes(billNo))
  }
  if (q.deptId) {
    rows = rows.filter((r) => r.deptId === q.deptId)
  }
  const from = q.dateFrom || ''
  const to = q.dateTo || ''
  if (from || to) {
    rows = rows.filter((r) => {
      const d = manageBillDateKey(r)
      if (!d) return false
      if (from && d < from) return false
      if (to && d > to) return false
      return true
    })
  }
  if (q.status) {
    rows = rows.filter((r) => formatBillStatus(r.billStatus) === formatBillStatus(q.status))
  }
  return [...rows].sort((a, b) => {
    const ta = Date.parse(a?.createdAt || a?.recycAt || '') || 0
    const tb = Date.parse(b?.createdAt || b?.recycAt || '') || 0
    if (tb !== ta) return tb - ta
    return String(b?.billNo || '').localeCompare(String(a?.billNo || ''))
  })
})

/** 明细表：仅已审核；按包展开（一单多包 → 多行） */
const filteredQueryDetail = computed(() => {
  const approvedBills = (filteredQueryBills.value || []).filter(
    (r) => formatBillStatus(r.billStatus) === BILL_STATUS.APPROVED
  )
  const expanded = expandQueryDetailRows(approvedBills)
  return sortRowsByProp(expanded, queryDetailSortProp.value, queryDetailSortOrder.value, (list) =>
    list.sort((a, b) => {
      const ta = Date.parse(a?.createdAt || a?.recycAt || '') || 0
      const tb = Date.parse(b?.createdAt || b?.recycAt || '') || 0
      if (tb !== ta) return tb - ta
      const bn = String(b?.billNo || '').localeCompare(String(a?.billNo || ''))
      if (bn) return bn
      return String(a?.packCode || '').localeCompare(String(b?.packCode || ''))
    })
  )
})

const pagedQueryDetail = computed(() => {
  const start = (queryDetailPage.value - 1) * queryDetailPageSize.value
  return filteredQueryDetail.value.slice(start, start + queryDetailPageSize.value)
})

function queryDetailIndex(i) {
  return (queryDetailPage.value - 1) * queryDetailPageSize.value + i + 1
}

const filteredQuerySummary = computed(() => {
  const map = new Map()
  for (const row of filteredQueryBills.value) {
    const key = row.deptId || row.deptName || '_'
    if (!map.has(key)) {
      map.set(key, {
        deptId: row.deptId || '',
        deptName: row.deptName || '未分科室',
        billCount: 0,
        qty: 0,
        amount: 0,
        submittedCount: 0,
        approvedCount: 0,
        urgentCount: 0,
        infectCount: 0
      })
    }
    const g = map.get(key)
    g.billCount += 1
    g.qty += Number(row.qty) || 0
    g.amount += Number(row.amount) || 0
    const st = formatBillStatus(row.billStatus)
    if (st === BILL_STATUS.SUBMITTED) g.submittedCount += 1
    if (st === BILL_STATUS.APPROVED) g.approvedCount += 1
    if (row.urgentFlag) g.urgentCount += 1
    if (row.infectFlag) g.infectCount += 1
  }
  const rows = [...map.values()].map((g) => ({ ...g, amount: Number(g.amount.toFixed(2)) }))
  return sortRowsByProp(rows, querySummarySortProp.value, querySummarySortOrder.value, (list) =>
    list.sort((a, b) => String(a.deptName || '').localeCompare(String(b.deptName || ''), 'zh-CN'))
  )
})

const pagedQuerySummary = computed(() => {
  const start = (querySummaryPage.value - 1) * querySummaryPageSize.value
  return filteredQuerySummary.value.slice(start, start + querySummaryPageSize.value)
})

function querySummaryIndex(i) {
  return (querySummaryPage.value - 1) * querySummaryPageSize.value + i + 1
}

function querySummaryMethod({ columns, data }) {
  const sums = []
  columns.forEach((col, index) => {
    if (index === 0) {
      sums[index] = '合计'
      return
    }
    const prop = col.property
    if (['billCount', 'qty', 'submittedCount', 'approvedCount', 'urgentCount', 'infectCount'].includes(prop)) {
      sums[index] = data.reduce((n, row) => n + (Number(row[prop]) || 0), 0)
      return
    }
    if (col.label === '金额合计') {
      const total = data.reduce((n, row) => n + (Number(row.amount) || 0), 0)
      sums[index] = formatAmount(total)
      return
    }
    sums[index] = ''
  })
  return sums
}

function resetManageView() {
  manageViewBill.value = null
  manageViewPacks.value = []
  manageViewActivePackId.value = ''
  manageViewLoading.value = false
}

function onManageViewPackClick(data) {
  if (!data?.id) return
  manageViewActivePackId.value = data.id
  nextTick(() => manageViewPackTreeRef.value?.setCurrentKey?.(data.id))
}

async function viewManageBill(row) {
  manageViewBill.value = {
    ...row,
    packType: row.packType || ''
  }
  manageViewPacks.value = []
  manageViewActivePackId.value = ''
  manageViewVisible.value = true
  manageViewLoading.value = true
  try {
    let recycleItems = row?.productItems
    if (!recycleItems?.length && row?.id) {
      recycleItems = (await http.get(`/recycle/${row.id}/items`)).data || []
    }
    recycleItems = Array.isArray(recycleItems) ? recycleItems : []
    const packs = []
    const tplCache = new Map()
    for (const line of recycleItems) {
      const templateId = line.templateId || line.templateCode || `line-${line.id || packs.length}`
      if (!line.templateId) {
        packs.push({
          id: templateId,
          code: line.templateCode || '',
          name: line.templateName || '',
          category: '',
          dept: manageViewBill.value?.deptName || '',
          checked: false,
          items: [{
            instrumentCode: line.templateCode || '',
            instrumentName: line.templateName || '',
            qty: line.qty ?? 1,
            barcode: line.barcode || ''
          }]
        })
        continue
      }
      if (!tplCache.has(templateId)) {
        try {
          const res = await http.get(`/md/templates/${templateId}`, { silent: true })
          const tpl = res?.data?.template || {}
          const items = (res?.data?.items || []).map(mapPackCfgItemRow)
          tplCache.set(templateId, { tpl, items })
        } catch {
          tplCache.set(templateId, { tpl: {}, items: [] })
        }
      }
      const cached = tplCache.get(templateId)
      const packType = formatPackCategory(cached?.tpl?.packCategory) || ''
      if (!manageViewBill.value.packType && packType) {
        manageViewBill.value.packType = packType
      }
      if (!manageViewBill.value.packCode) {
        manageViewBill.value.packCode = cached?.tpl?.templateCode || line.templateCode || ''
      }
      if (!manageViewBill.value.packName) {
        manageViewBill.value.packName = cached?.tpl?.templateName || line.templateName || ''
      }
      const detailItems = (cached?.items?.length
        ? cached.items.map((item) => ({
            ...item,
            templateId,
            packCode: cached?.tpl?.templateCode || line.templateCode || '',
            packName: cached?.tpl?.templateName || line.templateName || '',
            packType,
            qty: item.qty ?? 1
          }))
        : [{
            instrumentCode: line.templateCode || '',
            instrumentName: line.templateName || '',
            qty: line.qty ?? 1,
            barcode: line.barcode || '',
            templateId,
            packCode: line.templateCode || '',
            packName: line.templateName || '',
            packType
          }])
      packs.push({
        id: templateId,
        code: cached?.tpl?.templateCode || line.templateCode || '',
        name: cached?.tpl?.templateName || line.templateName || '',
        category: packType,
        dept: cached?.tpl?.ownerDeptName
          || findDept(cached?.tpl?.ownerDeptId)?.deptName
          || manageViewBill.value?.deptName
          || '',
        checked: false,
        items: detailItems
      })
    }
    manageViewPacks.value = packs
    manageViewActivePackId.value = packs[0]?.id || ''
    manageViewBill.value.qty = packs.reduce((sum, p) => sum + calcDraftQty(p.items), 0)
    await nextTick()
    if (manageViewActivePackId.value) {
      manageViewPackTreeRef.value?.setCurrentKey?.(manageViewActivePackId.value)
    }
  } catch (e) {
    manageViewPacks.value = []
    manageViewActivePackId.value = ''
    ElMessage.error(e?.message || '加载单据明细失败')
  } finally {
    manageViewLoading.value = false
  }
}

async function approveBill(row) {
  if (!row?.id) return
  if (formatBillStatus(row.billStatus) !== BILL_STATUS.SUBMITTED) {
    ElMessage.warning('仅未审核单据可审核')
    return
  }
  try {
    await ElMessageBox.confirm(`确认审核回收单「${row.billNo}」？`, '审核确认', {
      type: 'warning',
      confirmButtonText: '审核',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await http.post(`/recycle/${row.id}/approve`)
    row.billStatus = 'approved'
    await syncRegisterBillStatusFromServer()
    ElMessage.success('已审核')
  } catch (e) {
    ElMessage.error(e?.message || '审核失败')
  }
}

async function approveSelected() {
  const rows = (manageSelected.value || []).filter(
    (r) => formatBillStatus(r.billStatus) === BILL_STATUS.SUBMITTED
  )
  if (!rows.length) {
    ElMessage.warning('请先勾选未审核的单据')
    return
  }
  try {
    await ElMessageBox.confirm(`确认审核选中的 ${rows.length} 张回收单？`, '批量审核', {
      type: 'warning',
      confirmButtonText: '审核',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  let ok = 0
  for (const row of rows) {
    try {
      await http.post(`/recycle/${row.id}/approve`)
      row.billStatus = 'approved'
      ok += 1
    } catch {
      /* continue */
    }
  }
  await syncRegisterBillStatusFromServer()
  ElMessage.success(`已审核 ${ok} 张单据`)
  manageSelected.value = []
}

function restoreRegisterBillsIfNeeded() {
  if (!isRegisterTab.value) return
  const cached = loadRegisterBillsFromStorage(registerKindOf())
  if (!cached.length) return
  // 内存为空，或本地比内存更新（按单号数量）时恢复
  if (!items.value.length || cached.length > items.value.length) {
    items.value = cached
  }
}

function currentCampusId() {
  try {
    return JSON.parse(localStorage.getItem('cssd_staff') || '{}')?.orgId || ''
  } catch {
    return ''
  }
}

function billMatchesRegisterKind(bill, kind = registerKindOf()) {
  const no = String(bill?.billNo || '').trim().toUpperCase()
  const biz = String(bill?.bizKind || '').trim()
  const packType = String(bill?.packType || '').trim()
  const ext = no.startsWith('HSW') || biz === 'ext' || packType === '外来器械包' || packType === 'external'
  return kind === 'ext' ? ext : !ext
}

function mapServerBillToRegisterRow(bill, kind = registerKindOf()) {
  const mapped = mapServerBillStatus(bill?.billStatus || bill?.status)
  return {
    ...bill,
    status: mapped.status,
    billStatus: mapped.billStatus,
    serverId: bill?.id || bill?.serverId || '',
    createdAt: bill?.createdAt || bill?.recycAt || '',
    createdByName: bill?.createdByName || bill?.recycStaffName || '',
    qty: bill?.qty ?? 0,
    amount: bill?.amount ?? 0,
    bizKind: kind,
    productItems: bill?.productItems || []
  }
}

async function mergeServerRegisterBills(kind = registerKindOf()) {
  try {
    const res = await http.get('/recycle', { params: { page: 1, size: 500 }, silent: true })
    let records = res?.data?.records || []
    const campusId = currentCampusId()
    if (campusId) {
      records = records.filter((r) => !r.campusId || String(r.campusId) === String(campusId))
    }
    records = records.filter((r) => billMatchesRegisterKind(r, kind))
    const orgKey = currentOrgScopeKey()
    if (orgKey && orgKey !== 'platform') {
      records = records.filter((r) => !r.orgId || String(r.orgId) === String(orgKey) || String(r.orgCode || '') === String(orgKey))
    }
    const local = [...(items.value || [])]
    const byNo = new Map()
    for (const row of local) {
      const no = String(row?.billNo || '').trim()
      if (no) byNo.set(no, row)
    }
    const missing = []
    for (const bill of records) {
      const no = String(bill?.billNo || '').trim()
      if (!no) continue
      const mapped = mapServerBillStatus(bill.billStatus)
      const existed = byNo.get(no)
      if (existed) {
        existed.status = mapped.status
        existed.billStatus = mapped.billStatus
        existed.serverId = bill.id || existed.serverId || ''
        existed.deptId = existed.deptId || bill.deptId || ''
        existed.deptName = existed.deptName || bill.deptName || ''
        existed.senderName = existed.senderName || bill.senderName || ''
        existed.checkerName = existed.checkerName || bill.checkerName || ''
        existed.receiverName = existed.receiverName || bill.receiverName || ''
        existed.createdAt = existed.createdAt || bill.createdAt || bill.recycAt || ''
        existed.createdByName = existed.createdByName || bill.recycStaffName || ''
      } else {
        missing.push(bill)
      }
    }
    if (missing.length) {
      await enrichManageList(missing)
      for (const bill of missing) {
        const row = mapServerBillToRegisterRow(bill, kind)
        local.unshift(row)
        byNo.set(String(row.billNo || '').trim(), row)
      }
    }
    const serverNos = new Set(records.map((r) => String(r?.billNo || '').trim()).filter(Boolean))
    items.value = local.filter((row) => {
      const st = formatBillStatus(row?.status || row?.billStatus)
      if (st === BILL_STATUS.DRAFT) return true
      const no = String(row?.billNo || '').trim()
      return !no || serverNos.has(no)
    })
  } catch {
    /* 后端不可用时保持本地列表 */
  }
}

function mapServerBillStatus(raw) {
  const s = formatBillStatus(raw)
  if (s === BILL_STATUS.APPROVED) return { status: BILL_STATUS.APPROVED, billStatus: 'approved' }
  if (s === BILL_STATUS.SUBMITTED) return { status: BILL_STATUS.SUBMITTED, billStatus: 'submitted' }
  return { status: BILL_STATUS.DRAFT, billStatus: 'draft' }
}

/** 用服务端回收单状态回写本地列表（审批后本地仍显示未审核的问题） */
async function syncRegisterBillStatusFromServer() {
  try {
    const res = await http.get('/recycle', { params: { page: 1, size: 500 }, silent: true })
    const records = res?.data?.records || []
    if (!records.length) return
    const byNo = new Map()
    for (const r of records) {
      const no = String(r?.billNo || '').trim()
      if (!no) continue
      byNo.set(no, r)
    }
    const applyToRows = (rows) => {
      let changed = false
      for (const row of rows || []) {
        const no = String(row?.billNo || '').trim()
        const server = byNo.get(no)
        if (!server) continue
        const mapped = mapServerBillStatus(server.billStatus)
        if (formatBillStatus(row.status) !== mapped.status) {
          row.status = mapped.status
          row.billStatus = mapped.billStatus
          changed = true
        } else if (row.billStatus !== mapped.billStatus) {
          row.billStatus = mapped.billStatus
          changed = true
        }
        if (server.id && row.serverId !== server.id) {
          row.serverId = server.id
          changed = true
        }
      }
      return changed
    }

    for (const kind of ['regular', 'ext']) {
      if (isRegisterTab.value && registerKindOf() === kind) {
        if (applyToRows(items.value)) persistRegisterBills(kind, items.value)
      } else {
        const cached = loadRegisterBillsFromStorage(kind)
        if (applyToRows(cached)) persistRegisterBills(kind, cached)
      }
    }
  } catch {
    /* 后端不可用时保持本地状态 */
  }
}

function switchRegisterItems(kind) {
  items.value = loadRegisterBillsFromStorage(kind)
  selected.value = []
  page.value = 1
  query.value = createQuery({ withDefaultDates: true })
  appliedQuery.value = createQuery({ withDefaultDates: true })
  mergeServerRegisterBills(kind)
}

onMounted(async () => {
  restoreRegisterBillsIfNeeded()
  if (isRegisterTab.value) {
    await mergeServerRegisterBills(registerKindOf())
    await syncRegisterBillStatusFromServer()
  }
  try {
    depts.value = (await http.get('/md/depts', { params: { size: 100 } })).data.records || []
  } catch { depts.value = [] }
  try {
    baskets.value = (await http.get('/md/baskets', { params: { size: 100 } })).data.records || []
  } catch { baskets.value = [] }
  try {
    staffs.value = (await http.get('/md/staffs', { params: { size: 200 } })).data.records || []
  } catch { staffs.value = [] }
  if (active.value === 'manage') await loadList()
  else if (active.value === 'ext-bill') await loadQueryList()
})

onBeforeUnmount(() => {
  stopBillSplitDrag()
  stopPackCfgSplitDrag()
})

onActivated(() => {
  restoreRegisterBillsIfNeeded()
  if (isRegisterTab.value) {
    mergeServerRegisterBills(registerKindOf())
    syncRegisterBillStatusFromServer()
  }
  if (active.value === 'ext-bill') loadQueryList()
})

watch(
  items,
  () => {
    if (!isRegisterTab.value) return
    persistRegisterBills(registerKindOf())
  },
  { deep: true }
)

watch(active, (tab, prev) => {
  // 仅「回收」页内 tab 切换时关闭弹窗；顶部切到其他菜单不走进这里
  addVisible.value = false
  packCfgVisible.value = false
  extInfoVisible.value = false
  manageViewVisible.value = false
  const prevRegister = prev === 'regular' || prev === 'ext-recycle'
  const nextRegister = tab === 'regular' || tab === 'ext-recycle'
  if (prevRegister) {
    persistRegisterBills(registerKindOf(prev), items.value)
  }
  if (nextRegister && (!prevRegister || prev !== tab)) {
    switchRegisterItems(registerKindOf(tab))
  }
  if (tab === 'manage') loadList()
  if (tab === 'ext-bill') loadQueryList()
})

async function ensureVendorsLoaded() {
  if (vendorsLoaded.value && vendors.value.length) return
  try {
    const res = await http.get('/md/vendors', { params: { page: 1, size: 500 } })
    const all = res?.data?.records || []
    const extOnly = all.filter((v) => String(v.vendorTypes || '').includes('external_instrument'))
    vendors.value = extOnly.length ? extOnly : all
    vendorsLoaded.value = true
  } catch {
    vendors.value = []
  }
}

function openExtInfoForPack(packId) {
  if (!packId) {
    ElMessage.warning('请先选择器械包')
    return
  }
  const pack = (billPackEntries.value || []).find((x) => x.id === packId)
  // 点「详细」自动勾选该包，便于顶部「外来器械信息」同步可用
  if (pack) pack.checked = true
  selectBillPack(packId)
  openExtInfoDialog(packId)
}

function openExtInfoDialog(packId) {
  // 顶部按钮：必须已勾选；行内详细 / 只读查看：可直接打开
  const focusId =
    packId ||
    firstCheckedExtPackId() ||
    (billViewOnly.value ? (billPackEntries.value[0]?.id || '') : '') ||
    ''
  if (!focusId) {
    ElMessage.warning(billViewOnly.value ? '暂无器械包可查看' : '请先勾选器械包，再维护外来器械信息')
    return
  }
  if (!packId && !billViewOnly.value) {
    const focusPack = (billPackEntries.value || []).find((x) => x.id === focusId)
    if (!focusPack?.checked) {
      ElMessage.warning('请先勾选器械包，再维护外来器械信息')
      return
    }
  }
  extInfoFocusPackId.value = focusId
  selectBillPack(focusId)

  const pack = (billPackEntries.value || []).find((x) => x.id === focusId)
  // 外来器械信息按包隔离：只用本包已确认数据；未填则空白，禁止串用单据级草稿（避免别的包费用/使用信息带入）
  const packSaved = pack?.extInfo || null
  const draft = packSaved || createExtInfoForm()
  let attrs
  if (focusId && pack) {
    const prevAttr = (draft.attrs || []).find((a) => String(a.packId || a.id) === String(focusId))
    attrs = [
      createExtAttrRow({
        ...(prevAttr || {}),
        id: focusId,
        packId: focusId,
        boxName: pack.name || pack.code || prevAttr?.boxName || ''
      })
    ]
  } else {
    attrs = buildExtAttrsFromPacks(draft.attrs || [])
  }
  const fee = createExtFeeForm(packSaved?.fee || {})
  if (!packSaved?.fee || packSaved.fee.subtotal == null || packSaved.fee.subtotal === '') {
    fee.subtotal = Number(calcExtAttrsSubtotal(attrs).toFixed(2))
  }
  if (!fee.supplierName && draft.vendorName) fee.supplierName = draft.vendorName
  extInfo.value = {
    ...createExtInfoForm(),
    vendorId: draft.vendorId || '',
    vendorCode: draft.vendorCode || '',
    vendorName: draft.vendorName || '',
    attrs,
    fee,
    usage: createExtUsageForm(packSaved?.usage || {})
  }
  syncExtFeeTotal()
  // 与主表加急勾选联动一次
  if (form.value?.urgent && !extInfo.value.fee.urgent) {
    extInfo.value.fee.urgent = true
    syncExtFeeTotal()
  }
  extAttrSelected.value = []
  extInfoVisible.value = true
}

function onExtVendorChange(id) {
  const v = vendors.value.find((x) => x.id === id)
  if (!v) {
    extInfo.value.vendorCode = ''
    extInfo.value.vendorName = ''
    return
  }
  extInfo.value.vendorCode = v.vendorCode || ''
  extInfo.value.vendorName = v.vendorName || ''
  if (extInfo.value.fee) {
    extInfo.value.fee.supplierName = v.vendorName || ''
  }
}

function onExtAttrSelectionChange(rows) {
  extAttrSelected.value = rows || []
}

function confirmExtInfo() {
  const attrs = (extInfo.value.attrs || []).map((row) => {
    syncExtAttrTotal(row)
    return createExtAttrRow(row)
  })
  syncExtFeeTotal()
  const saved = {
    ...createExtInfoForm(),
    vendorId: extInfo.value.vendorId || '',
    vendorCode: extInfo.value.vendorCode || '',
    vendorName: extInfo.value.vendorName || '',
    attrs,
    fee: createExtFeeForm(extInfo.value.fee || {}),
    usage: createExtUsageForm(extInfo.value.usage || {})
  }
  const focusId = extInfoFocusPackId.value
  if (focusId) {
    const pack = (billPackEntries.value || []).find((x) => x.id === focusId)
    if (pack) pack.extInfo = saved
    // 合并到单据级草稿 attrs
    const draftAttrs = [...(extInfoDraft.value?.attrs || [])]
    const idx = draftAttrs.findIndex((a) => String(a.packId || a.id) === String(focusId))
    const row = attrs[0]
    if (row) {
      if (idx >= 0) draftAttrs.splice(idx, 1, row)
      else draftAttrs.push(row)
    }
    extInfoDraft.value = {
      ...saved,
      attrs: draftAttrs,
      fee: saved.fee,
      usage: saved.usage
    }
  } else {
    extInfoDraft.value = saved
  }
  // 使用信息中的加急回写到主表勾选
  if (saved.fee?.urgent) form.value.urgent = true
  extInfoVisible.value = false
  ElMessage.success('外来器械信息已确认')
}

async function openAddDialog() {
  editingIndex.value = -1
  billViewOnly.value = false
  currentBillStatus.value = BILL_STATUS.DRAFT
  form.value = createAddForm()
  form.value.deptId = query.value.deptId || deptId.value
  form.value.billNo = await allocBillNo()
  billPackEntries.value = []
  activeBillPackId.value = ''
  billPackImageIndex.value = 0
  lastAppliedPackCode.value = ''
  extInfoDraft.value = createExtInfoForm()
  extInfo.value = createExtInfoForm()
  extInfoFocusPackId.value = ''
  billLeftWidth.value = isExtRecycle.value ? 678 : 642
  addVisible.value = true
  focusPackCodeInput()
}

async function resetAddForm() {
  stopBillSplitDrag()
  editingIndex.value = -1
  billViewOnly.value = false
  currentBillStatus.value = BILL_STATUS.DRAFT
  form.value = createAddForm()
  form.value.billNo = await allocBillNo()
  billPackEntries.value = []
  activeBillPackId.value = ''
  billPackImageIndex.value = 0
  instrumentPreviewVisible.value = false
  lastAppliedPackCode.value = ''
  packCodeLoading.value = false
  extInfoDraft.value = createExtInfoForm()
  extInfo.value = createExtInfoForm()
  extInfoFocusPackId.value = ''
  extInfoVisible.value = false
  billLeftWidth.value = isExtRecycle.value ? 678 : 642
}

function onBillPackRowClick(row) {
  if (!row?.id) return
  selectBillPack(row.id)
}

function layoutBillTables() {
  nextTick(() => {
    billPackTableRef.value?.doLayout?.()
    billProductTableRef.value?.doLayout?.()
  })
}

let billSplitStartX = 0
let billSplitStartW = 572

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

function onPackCodeClear() {
  lastAppliedPackCode.value = ''
}

function onPackCodeEnter() {
  applyPackByCode(form.value.packCode)
}

async function applyPackByCode(rawCode) {
  const code = String(rawCode || '').trim()
  if (!code) return
  if (packCodeLoading.value) return
  const existed = billPackEntries.value.find(
    (x) => String(x.code || '').trim().toLowerCase() === code.toLowerCase()
  )
  if (existed) {
    selectBillPack(existed.id)
    form.value.packCode = ''
    lastAppliedPackCode.value = ''
    ElMessage.warning(`包编码「${code}」已在列表中`)
    focusPackCodeInput()
    return
  }
  packCodeLoading.value = true
  try {
    // 按包编码全局精确匹配，回收科室跟随包所属科室
    const res = await http.get('/md/templates', { params: { page: 1, size: 50, keyword: code } })
    const rows = res?.data?.records || []
    const codeLower = code.toLowerCase()
    const pack = rows.find((r) => String(r.templateCode || '').trim().toLowerCase() === codeLower)
    if (!pack?.id) {
      ElMessage.warning(`未找到包编码「${code}」`)
      return
    }
    if (!matchRegisterPackCategory(pack.packCategory)) {
      ElMessage.warning(
        isExtRecycle.value
          ? `包编码「${code}」不是外来器械包，请到常规回收录入`
          : `包编码「${code}」为外来器械包，请到外器回收录入`
      )
      return
    }
    await appendPackFromTemplate(pack)
  } catch (e) {
    ElMessage.error(e?.message || '按包编码加载明细失败')
  } finally {
    packCodeLoading.value = false
  }
}

function syncDeptFromPack(pack) {
  const ownerDeptId = pack?.ownerDeptId || ''
  if (!ownerDeptId) return
  form.value.deptId = ownerDeptId
  deptId.value = ownerDeptId
}

async function appendPackFromTemplate(pack, opts = {}) {
  if (!pack?.id) return false
  const existed = billPackEntries.value.find((x) => x.id === pack.id)
  if (existed) {
    selectBillPack(existed.id)
    form.value.packCode = ''
    lastAppliedPackCode.value = ''
    if (!opts.silent) ElMessage.warning(`「${existed.name || existed.code}」已在列表中`)
    if (!opts.skipFocus) focusPackCodeInput()
    return false
  }
  const res = await http.get(`/md/templates/${pack.id}`)
  const tpl = res?.data?.template || pack
  if (!matchRegisterPackCategory(tpl.packCategory ?? pack.packCategory)) {
    if (!opts.silent) {
      ElMessage.warning(
        isExtRecycle.value
          ? `「${tpl.templateName || tpl.templateCode}」不是外来器械包`
          : `「${tpl.templateName || tpl.templateCode}」为外来器械包，请到外器回收录入`
      )
    }
    return false
  }
  const detailItems = (res?.data?.items || []).map(mapPackCfgItemRow)
  if (!detailItems.length) {
    if (!opts.silent) ElMessage.warning(`器械包「${tpl.templateName || tpl.templateCode}」暂无明细`)
    return false
  }
  syncDeptFromPack(tpl)
  const packType = formatPackCategory(tpl.packCategory) || '器械包'
  const packId = tpl.id || pack.id
  const lines = detailItems.map((item) => buildProductLine({
    templateId: packId,
    packCode: tpl.templateCode || '',
    packName: tpl.templateName || '',
    packType,
    instrumentId: item.instrumentId,
    instrumentCode: item.instrumentCode,
    instrumentName: item.instrumentName,
    spec: item.spec,
    model: item.model,
    unitName: item.unitName,
    qty: item.qty ?? 1,
    unitPrice: item.unitPrice,
    costPrice: item.costPrice,
    manufacturerName: item.manufacturerName,
    barcode: item.barcode,
    registerNo: item.registerNo,
    materialName: item.materialName,
    packRequirement: item.packRequirement,
    washMethod: item.washMethod,
    instrumentImages: item.instrumentImages || '',
    urgentFlag: 0,
    infectFlag: 0
  }))
  billPackEntries.value.push({
    id: packId,
    code: tpl.templateCode || '',
    name: tpl.templateName || '',
    category: packType,
    dept: tpl.ownerDeptName || findDept(tpl.ownerDeptId)?.deptName || '',
    packType,
    packQty: 1,
    imageUrl: tpl.imageUrl || pack.imageUrl || '',
    imageLoaded: true,
    checked: false,
    urgent: false,
    infect: false,
    items: lines
  })
  await fillPackItemInstrumentImages(billPackEntries.value[billPackEntries.value.length - 1])
  selectBillPack(packId)
  form.value.packCode = ''
  form.value.packName = tpl.templateName || ''
  form.value.packType = packType
  lastAppliedPackCode.value = ''
  syncRecycleQtyFromDraft()
  if (!opts.silent) ElMessage.success(`已录入「${tpl.templateName || tpl.templateCode}」，共 ${lines.length} 条明细`)
  if (!opts.skipFocus) focusPackCodeInput()
  return true
}

function openBillDialog(row, realIndex, { viewOnly = false } = {}) {
  billViewOnly.value = !!viewOnly
  editingIndex.value = viewOnly ? -1 : realIndex
  currentBillStatus.value = formatBillStatus(row.status)
  form.value = {
    billNo: row.billNo || genBillNo(),
    deptId: row.deptId || query.value.deptId || deptId.value,
    senderId: row.senderId || '',
    receiverId: row.receiverId || '',
    checkerId: row.checkerId || '',
    remark: row.remark || '',
    packCode: '',
    packName: row.packName || '',
    packType: row.packType || '',
    qty: row.qty ?? 1,
    urgent: !!row.urgentFlag,
    infect: !!row.infectFlag
  }
  rebuildBillPackEntriesFromProducts((row.productItems || []).map((x) => ({ ...x })), {
    packCode: row.packCode || '',
    packName: row.packName || '',
    packType: row.packType || '',
    deptId: row.deptId || '',
    urgentFlag: !!row.urgentFlag,
    infectFlag: !!row.infectFlag
  })
  // 恢复各包外来器械信息
  const packInfos = row.packExtInfos || []
  if (packInfos.length) {
    const map = new Map(packInfos.map((x) => [String(x.packId), x.extInfo]))
    for (const pack of billPackEntries.value) {
      const info = map.get(String(pack.id))
      if (info) pack.extInfo = { ...createExtInfoForm(), ...info }
    }
  }
  lastAppliedPackCode.value = ''
  extInfoDraft.value = { ...createExtInfoForm(), ...(row.extInfo || {}) }
  extInfo.value = { ...extInfoDraft.value }
  extInfoFocusPackId.value = ''
  billLeftWidth.value = isExtRecycle.value ? 678 : 642
  addVisible.value = true
  hydrateBillPackImages()
  if (!viewOnly) focusPackCodeInput()
}

function editItem(pageIndex) {
  const realIndex = resolveItemIndex(pageIndex)
  const row = realIndex >= 0 ? items.value[realIndex] : null
  if (!row) return
  const st = formatBillStatus(row.status)
  if (st === BILL_STATUS.APPROVED) {
    ElMessage.warning('已审核单据不可修改')
    return
  }
  openBillDialog(row, realIndex, { viewOnly: false })
}

function viewItem(pageIndex) {
  const realIndex = resolveItemIndex(pageIndex)
  const row = realIndex >= 0 ? items.value[realIndex] : null
  if (!row) return
  openBillDialog(row, realIndex, { viewOnly: true })
}

function onPackConfig() {
  if (!form.value.deptId) {
    ElMessage.warning('请先选择回收科室')
    return
  }
  packCfgKeyword.value = ''
  packCfgPage.value = 1
  packCfgPageSize.value = 10
  packCfgSelectedPack.value = null
  packCfgAllRows.value = []
  packCfgItemRows.value = []
  packCfgItemSelected.value = []
  packCfgCheckedPacks.value = []
  packCfgCurrentPackId.value = ''
  packCfgLeftWidth.value = 420
  packCfgVisible.value = true
}

function resetPackCfg() {
  stopPackCfgSplitDrag()
  packCfgKeyword.value = ''
  packCfgAllRows.value = []
  packCfgSelectedPack.value = null
  packCfgItemRows.value = []
  packCfgItemSelected.value = []
  packCfgCheckedPacks.value = []
  packCfgCurrentPackId.value = ''
  packCfgPage.value = 1
  packCfgPageSize.value = 10
  packCfgLoading.value = false
  packCfgItemLoading.value = false
  packCfgLeftWidth.value = 420
}

function resetPackCfgQuery() {
  packCfgKeyword.value = ''
  packCfgPage.value = 1
  packCfgItemRows.value = []
  packCfgCurrentPackId.value = ''
  packCfgCheckedPacks.value = []
  packCfgPackTableRef.value?.clearSelection?.()
  loadPackCfgPage()
}

function searchPackCfgPage() {
  packCfgPage.value = 1
  packCfgItemRows.value = []
  packCfgCurrentPackId.value = ''
  packCfgCheckedPacks.value = []
  packCfgPackTableRef.value?.clearSelection?.()
  loadPackCfgPage()
}

function onPackCfgPageChange(p) {
  packCfgPage.value = Number(p) || 1
}

function onPackCfgPageSizeChange(size) {
  packCfgPageSize.value = Number(size) || 10
  packCfgPage.value = 1
}

function packCfgItemIndex(i) {
  return (packCfgPage.value - 1) * packCfgPageSize.value + i + 1
}

function onPackCfgItemSelectionChange(rows) {
  packCfgItemSelected.value = rows || []
}

function onPackCfgPackSelectionChange(rows) {
  packCfgCheckedPacks.value = rows || []
}

function layoutPackCfgTables() {
  nextTick(() => {
    packCfgPackTableRef.value?.doLayout?.()
    packCfgTableRef.value?.doLayout?.()
  })
}

function onPackCfgOpened() {
  loadPackCfgPage()
  layoutPackCfgTables()
}

async function selectPackCfgRow(data) {
  if (!data?.id || !data?.raw) {
    packCfgSelectedPack.value = null
    packCfgCurrentPackId.value = ''
    return
  }
  packCfgSelectedPack.value = data.raw
  packCfgCurrentPackId.value = data.id
  packCfgPackTableRef.value?.setCurrentRow?.(data)
  packCfgPage.value = 1
  await loadPackCfgItems(data.id)
}

async function onPackCfgRowClick(row, column) {
  if (column?.type === 'selection') return
  await selectPackCfgRow(row)
}

let packCfgSplitStartX = 0
let packCfgSplitStartW = 420

function stopPackCfgSplitDrag() {
  if (!packCfgSplitDragging.value) return
  packCfgSplitDragging.value = false
  document.removeEventListener('mousemove', onPackCfgSplitMove)
  document.removeEventListener('mouseup', stopPackCfgSplitDrag)
  document.body.style.cursor = ''
  document.body.style.userSelect = ''
  layoutPackCfgTables()
}

function onPackCfgSplitMove(e) {
  if (!packCfgSplitDragging.value) return
  const wrap = packCfgSplitRef.value
  if (!wrap) return
  const total = wrap.clientWidth
  const minL = 240
  const minR = 360
  const handle = 6
  const maxL = Math.max(minL, total - minR - handle)
  const next = Math.min(maxL, Math.max(minL, packCfgSplitStartW + (e.clientX - packCfgSplitStartX)))
  packCfgLeftWidth.value = next
  layoutPackCfgTables()
}

function onPackCfgSplitDown(e) {
  packCfgSplitDragging.value = true
  packCfgSplitStartX = e.clientX
  packCfgSplitStartW = packCfgLeftWidth.value
  document.addEventListener('mousemove', onPackCfgSplitMove)
  document.addEventListener('mouseup', stopPackCfgSplitDrag)
  document.body.style.cursor = 'col-resize'
  document.body.style.userSelect = 'none'
}

async function loadPackCfgItems(templateId) {
  packCfgItemRows.value = []
  packCfgItemSelected.value = []
  if (!templateId) return
  packCfgItemLoading.value = true
  try {
    const res = await http.get(`/md/templates/${templateId}`)
    const items = res?.data?.items || []
    packCfgItemRows.value = items.map(mapPackCfgItemRow)
  } catch (e) {
    packCfgItemRows.value = []
    ElMessage.error(e?.message || '器械包明细加载失败')
  } finally {
    packCfgItemLoading.value = false
  }
}

async function loadPackCfgPage() {
  if (!form.value.deptId) {
    packCfgAllRows.value = []
    return
  }
  packCfgLoading.value = true
  try {
    const params = {
      page: 1,
      size: 500,
      deptId: form.value.deptId
    }
    const kw = packCfgKeyword.value?.trim()
    if (kw) params.keyword = kw
    const res = await http.get('/md/templates', { params })
    let rows = res?.data?.records || []
    rows = rows.filter((r) => !form.value.deptId || r.ownerDeptId === form.value.deptId)
    rows = rows.filter((r) => matchRegisterPackCategory(r.packCategory))
    packCfgAllRows.value = rows
    packCfgCheckedPacks.value = []
    packCfgPackTableRef.value?.clearSelection?.()
    // 默认预览第一个包明细，勾选由用户多选
    const first = packCfgTreeData.value[0]
    if (first?.id) {
      await selectPackCfgRow(first)
      await Promise.resolve()
      packCfgPackTableRef.value?.setCurrentRow?.(first)
    } else {
      packCfgSelectedPack.value = null
      packCfgCurrentPackId.value = ''
      packCfgItemRows.value = []
    }
  } catch (e) {
    packCfgAllRows.value = []
    packCfgItemRows.value = []
    ElMessage.error(e?.message || '器械包列表加载失败')
  } finally {
    packCfgLoading.value = false
  }
}

async function confirmPackCfg() {
  const checked = (packCfgCheckedPacks.value || []).map((row) => row?.raw).filter((p) => p?.id)
  const packs = checked.length ? checked : (packCfgSelectedPack.value?.id ? [packCfgSelectedPack.value] : [])
  if (!packs.length) {
    ElMessage.warning('请先在左侧勾选器械包')
    return
  }
  try {
    let added = 0
    let skipped = 0
    for (const pack of packs) {
      const ok = await appendPackFromTemplate(pack, { silent: true, skipFocus: true })
      if (ok) added += 1
      else skipped += 1
    }
    if (added) {
      ElMessage.success(added === 1 ? '已录入 1 个器械包' : `已录入 ${added} 个器械包`)
      packCfgVisible.value = false
      focusPackCodeInput()
    } else if (skipped) {
      ElMessage.warning('所选器械包均未能录入')
    }
  } catch (e) {
    ElMessage.error(e?.message || '加载器械包明细失败')
  }
}

function addDetailLine() {
  onPackConfig()
}

function removeDraft(index) {
  const pack = billPackEntries.value.find((x) => x.id === activeBillPackId.value)
  if (!pack) return
  pack.items.splice(index, 1)
  syncRecycleQtyFromDraft()
}

function saveBill() {
  syncBillFlagsFromPacks()
  const allItems = flattenBillPackItems()
  if (!allItems.length) {
    ElMessage.warning('请先录入包明细')
    return
  }
  syncRecycleQtyFromDraft()
  const firstPack = billPackEntries.value[0] || {}
  const first = allItems[0] || {}
  const totalQty = form.value.qty ?? calcDraftQty(allItems)
  const packCodes = billPackEntries.value.map((p) => p.code).filter(Boolean)
  const packNames = billPackEntries.value.map((p) => p.name).filter(Boolean)
  const packRow = buildPackBillLine({
    templateId: firstPack.id || first.templateId || null,
    packCode: packCodes.join(',') || first.packCode || '',
    packName: packNames.join(',') || first.packName || '',
    packType: firstPack.packType || first.packType || (isExtRecycle.value ? '外来器械包' : '器械包'),
    qty: totalQty,
    amount: calcPackAmount(allItems),
    barcode: first.barcode || null,
    urgentFlag: form.value.urgent,
    infectFlag: form.value.infect,
    status: BILL_STATUS.DRAFT,
    productItems: allItems
  })
  packRow.bizKind = registerKindOf()
  if (isExtRecycle.value) {
    packRow.extInfo = { ...createExtInfoForm(), ...(extInfoDraft.value || {}) }
    packRow.packExtInfos = (billPackEntries.value || [])
      .filter((p) => p.extInfo)
      .map((p) => ({
        packId: p.id,
        packCode: p.code || '',
        packName: p.name || '',
        extInfo: p.extInfo
      }))
  }
  if (editingIndex.value >= 0) {
    const prev = items.value[editingIndex.value]
    const prevStatus = formatBillStatus(prev?.status)
    packRow.createdAt = prev?.createdAt || packRow.createdAt
    packRow.createdByName = prev?.createdByName || packRow.createdByName
    // 未审核单据再修改后回退为未提交，需重新提交回收
    packRow.status = BILL_STATUS.DRAFT
    packRow.billStatus = 'draft'
    packRow.bizKind = prev?.bizKind || packRow.bizKind
    if (isExtRecycle.value && !packRow.extInfo?.attrs?.length && prev?.extInfo) {
      packRow.extInfo = { ...createExtInfoForm(), ...prev.extInfo }
    }
    if (isExtRecycle.value && !packRow.packExtInfos?.length && prev?.packExtInfos?.length) {
      packRow.packExtInfos = prev.packExtInfos
    }
    items.value.splice(editingIndex.value, 1, packRow)
    if (form.value.deptId) deptId.value = form.value.deptId
    page.value = 1
    currentBillStatus.value = BILL_STATUS.DRAFT
    if (prevStatus === BILL_STATUS.SUBMITTED) {
      ElMessage.success('单据已保存，状态已改为未提交，请重新提交回收')
    } else {
      ElMessage.success('单据已保存')
    }
  } else {
    items.value.unshift(packRow)
    editingIndex.value = 0
    currentBillStatus.value = BILL_STATUS.DRAFT
    if (form.value.deptId) deptId.value = form.value.deptId
    page.value = 1
    ElMessage.success('单据已保存')
  }
}

function escHtml(v) {
  return String(v ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}

function currentOrgName() {
  try {
    const s = JSON.parse(localStorage.getItem('cssd_staff') || '{}')
    return s?.orgName || s?.campusName || '消毒供应中心'
  } catch {
    return '消毒供应中心'
  }
}

/** 外器回收：院内外来器械收货单（针式打印机版式） */
function printExtRecycleReceipt() {
  if (!isExtRecycle.value) return
  syncBillFlagsFromPacks()
  if (!form.value?.billNo) {
    ElMessage.warning('暂无单据可打印')
    return
  }
  const packs = billPackEntries.value || []
  if (!packs.length) {
    ElMessage.warning('请先录入器械包后再打印')
    return
  }
  const deptName = findDept(form.value.deptId)?.deptName || ''
  const firstExt =
    packs.find((p) => p.extInfo)?.extInfo ||
    extInfoDraft.value ||
    createExtInfoForm()
  const fee = firstExt.fee || {}
  const usage = firstExt.usage || {}
  const now = new Date()
  const printAt = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')} ${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`

  const packRows = packs
    .map((p, i) => {
      const info = p.extInfo || {}
      const attr = (info.attrs || [])[0] || {}
      const qty = calcDraftQty(p.items)
      return `<tr>
        <td class="c">${i + 1}</td>
        <td>${escHtml(p.code || '')}</td>
        <td>${escHtml(p.name || attr.boxName || '')}</td>
        <td class="c">${escHtml(qty)}</td>
        <td class="c">${escHtml(attr.toolQty ?? '')}</td>
        <td class="c">${escHtml(attr.plateQty ?? '')}</td>
        <td class="c">${escHtml(attr.screwQty ?? '')}</td>
        <td class="c">${escHtml(attr.powerQty ?? '')}</td>
        <td class="c">${escHtml(attr.otherQty ?? '')}</td>
        <td class="c">${escHtml(attr.weight ?? '')}</td>
        <td class="r">${escHtml(attr.price ?? fee.subtotal ?? '')}</td>
        <td>${escHtml(attr.remark || '')}</td>
      </tr>`
    })
    .join('')

  const html = `<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8" />
<title>院内外来器械收货单-${escHtml(form.value.billNo)}</title>
<style>
  @page { size: 241mm 140mm; margin: 6mm 8mm; }
  * { box-sizing: border-box; }
  body {
    margin: 0;
    padding: 0;
    color: #000;
    background: #fff;
    font-family: "SimSun", "宋体", "NSimSun", monospace;
    font-size: 12px;
    line-height: 1.35;
  }
  .sheet { width: 100%; }
  .title {
    text-align: center;
    font-size: 18px;
    font-weight: 700;
    letter-spacing: 2px;
    margin: 0 0 6px;
  }
  .sub {
    text-align: center;
    font-size: 12px;
    margin-bottom: 8px;
  }
  .meta {
    width: 100%;
    border-collapse: collapse;
    margin-bottom: 6px;
  }
  .meta td {
    padding: 2px 4px;
    vertical-align: top;
    white-space: nowrap;
  }
  .meta .lab { width: 4.5em; }
  .meta .val {
    min-width: 8em;
    border-bottom: 1px solid #000;
    white-space: normal;
    padding-right: 10px;
  }
  table.grid {
    width: 100%;
    border-collapse: collapse;
    table-layout: fixed;
    margin-top: 4px;
  }
  table.grid th, table.grid td {
    border: 1px solid #000;
    padding: 3px 2px;
    font-size: 11px;
    word-break: break-all;
  }
  table.grid th { font-weight: 700; text-align: center; }
  .c { text-align: center; }
  .r { text-align: right; }
  .sign {
    width: 100%;
    margin-top: 10px;
    border-collapse: collapse;
  }
  .sign td { padding: 8px 4px 2px; }
  .sign .line {
    display: inline-block;
    min-width: 7em;
    border-bottom: 1px solid #000;
    margin-left: 4px;
  }
  .foot {
    margin-top: 6px;
    font-size: 11px;
  }
  @media print {
    body { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
  }
</style>
</head>
<body>
  <div class="sheet">
    <div class="title">院内外来器械收货单</div>
    <div class="sub">${escHtml(currentOrgName())}</div>
    <table class="meta">
      <tr>
        <td class="lab">单号：</td><td class="val">${escHtml(form.value.billNo)}</td>
        <td class="lab">科室：</td><td class="val">${escHtml(deptName)}</td>
        <td class="lab">状态：</td><td class="val">${escHtml(formatBillStatus(currentBillStatus.value))}</td>
      </tr>
      <tr>
        <td class="lab">下收人：</td><td class="val">${escHtml(staffName(form.value.senderId))}</td>
        <td class="lab">接收人：</td><td class="val">${escHtml(staffName(form.value.receiverId))}</td>
        <td class="lab">核对人：</td><td class="val">${escHtml(staffName(form.value.checkerId))}</td>
      </tr>
      <tr>
        <td class="lab">供货商：</td><td class="val">${escHtml(fee.supplierName || firstExt.vendorName || '')}</td>
        <td class="lab">送包人：</td><td class="val">${escHtml(fee.senderName || '')}</td>
        <td class="lab">电话：</td><td class="val">${escHtml(fee.phone || '')}</td>
      </tr>
      <tr>
        <td class="lab">手术日期：</td><td class="val">${escHtml(usage.surgeryDate || '')}</td>
        <td class="lab">主刀医生：</td><td class="val">${escHtml(usage.surgeonName || '')}</td>
        <td class="lab">医生电话：</td><td class="val">${escHtml(usage.surgeonPhone || '')}</td>
      </tr>
      <tr>
        <td class="lab">住院号：</td><td class="val">${escHtml(usage.patientNo || '')}</td>
        <td class="lab">病人姓名：</td><td class="val">${escHtml(usage.patientName || '')}</td>
        <td class="lab">床位号：</td><td class="val">${escHtml(usage.bedNo || '')}</td>
      </tr>
      <tr>
        <td class="lab">手术房间：</td><td class="val">${escHtml(usage.orRoom || '')}</td>
        <td class="lab">台次号：</td><td class="val">${escHtml(usage.sessionNo || '')}</td>
        <td class="lab">加急：</td><td class="val">${form.value.urgent || fee.urgent ? '是' : '否'}</td>
      </tr>
      <tr>
        <td class="lab">备注：</td><td class="val" colspan="5">${escHtml(form.value.remark || fee.remark || usage.remark || '')}</td>
      </tr>
    </table>
    <table class="grid">
      <thead>
        <tr>
          <th style="width:28px">序</th>
          <th style="width:70px">包编码</th>
          <th>器械盒名称</th>
          <th style="width:36px">数量</th>
          <th style="width:36px">工具</th>
          <th style="width:36px">钢板</th>
          <th style="width:36px">钉子</th>
          <th style="width:36px">动力</th>
          <th style="width:36px">其他</th>
          <th style="width:40px">重量</th>
          <th style="width:48px">价格</th>
          <th style="width:70px">备注</th>
        </tr>
      </thead>
      <tbody>
        ${packRows}
      </tbody>
    </table>
    <table class="sign">
      <tr>
        <td>供货商确认：<span class="line"></span></td>
        <td>回收人签字：<span class="line"></span></td>
        <td>核对人签字：<span class="line"></span></td>
      </tr>
    </table>
    <div class="foot">打印时间：${escHtml(printAt)}　　总价：${escHtml(fee.totalPrice ?? '')} 元　　（针式打印机）</div>
  </div>
  <script>
    window.onload = function () {
      window.focus();
      window.print();
    };
  <\/script>
</body>
</html>`

  const win = window.open('', '_blank', 'width=900,height=700')
  if (!win) {
    ElMessage.warning('浏览器拦截了打印窗口，请允许弹窗后重试')
    return
  }
  win.document.write(html)
  win.document.close()
}

function removeItem(pageIndex) {
  const realIndex = resolveItemIndex(pageIndex)
  if (realIndex < 0) return
  const row = items.value[realIndex]
  if (row && formatBillStatus(row.status) === BILL_STATUS.APPROVED) {
    ElMessage.warning('已审核单据不可删除')
    return
  }
  items.value.splice(realIndex, 1)
  const maxPage = Math.max(1, Math.ceil(filteredItems.value.length / pageSize.value) || 1)
  if (page.value > maxPage) page.value = maxPage
}

/** 包实例条码（有码回收）；器械条码不算包条码 */
function hasPackBarcode(row) {
  return !!String(row?.packBarcode || '').trim()
}

function buildRecycleSubmitItems(bill) {
  const groups = new Map()
  const productItems = bill?.productItems || []
  for (const line of productItems) {
    const templateId = line.templateId || bill.templateId
    if (!templateId) continue
    if (!groups.has(templateId)) {
      groups.set(templateId, {
        barcode: String(bill.packBarcode || '').trim() || null,
        templateId,
        qty: 0,
        basketId: bill.basketId || null,
        urgentFlag: bill.urgentFlag ? 1 : 0,
        contaminationFlag: bill.infectFlag ? 1 : 0,
        remark: bill.remark || ''
      })
    }
    const g = groups.get(templateId)
    g.qty += Number(line.qty) || 0
  }
  if (!groups.size && bill?.templateId) {
    groups.set(bill.templateId, {
      barcode: String(bill.packBarcode || '').trim() || null,
      templateId: bill.templateId,
      qty: Number(bill.qty) || 1,
      basketId: bill.basketId || null,
      urgentFlag: bill.urgentFlag ? 1 : 0,
      contaminationFlag: bill.infectFlag ? 1 : 0,
      remark: bill.remark || ''
    })
  }
  // 多包无码时：每个包各自一条明细，不共用 bill.packBarcode
  if (!String(bill?.packBarcode || '').trim() && groups.size > 1) {
    for (const g of groups.values()) g.barcode = null
  }
  return [...groups.values()].map((g) => ({
    ...g,
    qty: g.qty > 0 ? g.qty : 1
  }))
}

async function submit() {
  const draftRows = items.value.filter((x) => formatBillStatus(x.status) === BILL_STATUS.DRAFT)
  if (!draftRows.length) {
    ElMessage.warning('没有可提交的未提交单据')
    return
  }
  for (const row of draftRows) {
    const submitItems = buildRecycleSubmitItems(row)
    if (!submitItems.length) {
      ElMessage.warning(`单据「${row.billNo || ''}」缺少包模板，无法提交`)
      return
    }
  }
  const noBarcodeRows = draftRows.filter((row) => !hasPackBarcode(row))
  if (noBarcodeRows.length) {
    try {
      await ElMessageBox.confirm(
        noBarcodeRows.length === draftRows.length
          ? '当前单据没有条码，是否继续无码提交？'
          : `有 ${noBarcodeRows.length} 张单据没有条码，是否继续无码提交？`,
        '无条码提示',
        {
          type: 'warning',
          confirmButtonText: '继续提交',
          cancelButtonText: '取消'
        }
      )
    } catch {
      return
    }
  }
  try {
    for (const row of draftRows) {
      const submitItems = buildRecycleSubmitItems(row)
      const clientBillNo = String(row.billNo || '').trim()
      const res = await http.post('/recycle/submit', {
        billNo: clientBillNo,
        deptId: row.deptId || deptId.value,
        remark: row.remark || '',
        senderId: row.senderId || '',
        senderName: row.senderName || staffName(row.senderId) || '',
        checkerId: row.checkerId || '',
        checkerName: row.checkerName || staffName(row.checkerId) || '',
        receiverId: row.receiverId || '',
        receiverName: row.receiverName || staffName(row.receiverId) || '',
        items: submitItems
      })
      const serverBillNo = String(res?.data?.billNo || '').trim()
      const serverId = res?.data?.id || ''
      // 制单号以常规回收为准；若后端仍落了旧 HS 流水，立刻纠正为 HSC 单号
      if (clientBillNo && serverBillNo && clientBillNo !== serverBillNo) {
        try {
          await http.post(
            '/recycle/align-bill-no',
            { id: serverId, billNo: clientBillNo, fromBillNo: serverBillNo },
            { silent: true }
          )
        } catch { /* 后端未重启时忽略，至少本地保持 HSC 单号 */ }
        row.billNo = clientBillNo
      } else if (serverBillNo) {
        row.billNo = serverBillNo
      }
      ;(row.productItems || []).forEach((x) => {
        x.billNo = row.billNo
      })
      row.status = BILL_STATUS.SUBMITTED
      row.billStatus = 'submitted'
    }
    persistRegisterBills(registerKindOf())
    ElMessage.success('已提交，可到回收审批查看（状态：未审核）')
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '提交失败')
  }
}
</script>

<style scoped>
.recycle-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
}
.recycle-panel {
  position: relative;
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-height: 0;
  overflow: hidden;
}
/* 弹窗仅遮罩本页内容区；遮罩透明，不给整窗上色 */
.recycle-panel :deep(.recycle-dialog-modal.el-overlay),
.recycle-panel :deep(.recycle-pack-cfg-modal.el-overlay),
.recycle-panel :deep(.recycle-ext-info-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 20 !important;
}
.recycle-panel :deep(.recycle-pack-cfg-modal.el-overlay) {
  z-index: 30 !important;
}
.recycle-panel :deep(.recycle-ext-info-modal.el-overlay) {
  z-index: 35 !important;
  background-color: rgba(15, 23, 42, 0.28) !important;
}
.recycle-panel :deep(.recycle-ext-info-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
  padding: 24px !important;
  box-sizing: border-box;
  overflow: auto;
}
.recycle-panel :deep(.ext-info-dialog.el-dialog) {
  width: min(980px, 96%) !important;
  max-width: 980px !important;
  height: auto !important;
  max-height: min(860px, 94%) !important;
  margin: 0 !important;
  padding: 0 !important;
  border-radius: 6px;
  overflow: hidden;
  display: flex !important;
  flex-direction: column !important;
}
.recycle-panel :deep(.ext-info-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  flex-shrink: 0;
  background: #d9e8fb;
}
.recycle-panel :deep(.ext-info-dialog .el-dialog__headerbtn) {
  display: none !important;
}
.recycle-panel :deep(.ext-info-dialog .add-dialog-hd) {
  margin: 0;
  border-radius: 0;
  width: 100%;
  box-sizing: border-box;
}
.recycle-panel :deep(.ext-info-dialog .el-dialog__body) {
  flex: 1;
  min-height: 0;
  padding: 3px !important;
  overflow: auto;
  display: flex;
  flex-direction: column;
}
.recycle-panel :deep(.ext-info-dialog .el-dialog__footer) {
  flex-shrink: 0;
  padding: 8px 12px !important;
  border-top: 1px solid #e6eaf0;
}
.ext-info-body {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.ext-info-section {
  flex-shrink: 0;
  margin: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 4px;
  padding: 6px 8px 2px;
  box-shadow: none;
}
.ext-info-section-title {
  font-size: 14px;
  font-weight: 700;
  color: #1f2a37;
  margin-bottom: 6px;
  padding-left: 2px;
}
.ext-info-basic-form {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr 1fr;
  gap: 0 8px;
}
.ext-info-fee-form,
.ext-info-usage-form {
  display: grid;
  grid-template-columns: 1fr 1fr 1fr;
  gap: 0 8px;
}
.ext-info-basic-form :deep(.el-form-item),
.ext-info-fee-form :deep(.el-form-item),
.ext-info-usage-form :deep(.el-form-item) {
  margin-bottom: 6px;
}
.ext-info-span-2 {
  grid-column: span 2;
}
.ext-info-field {
  width: 100%;
}
.ext-info-fee-form :deep(.el-date-editor),
.ext-info-usage-form :deep(.el-date-editor) {
  width: 100%;
}
/* 外来器械属性：固定矮明细框 */
.ext-info-detail-box {
  flex: 0 0 auto;
  height: 168px;
  margin: 0;
  padding: 0;
  overflow: hidden;
  border: 1px solid #e6eaf0;
  border-radius: 4px;
  background: #fff;
}
.ext-attr-num {
  width: 100%;
}
.ext-attr-num :deep(.el-input__inner) {
  text-align: center;
  padding-left: 4px;
  padding-right: 4px;
}
.recycle-panel :deep(.recycle-dialog-modal .el-overlay-dialog),
.recycle-panel :deep(.recycle-pack-cfg-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: stretch !important;
  justify-content: stretch !important;
  padding: 3px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.recycle-panel :deep(.add-item-dialog.el-dialog) {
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
.recycle-panel :deep(.add-item-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  flex-shrink: 0;
}
.recycle-panel :deep(.add-item-dialog .el-dialog__header.show-close) {
  padding-right: 0 !important;
}
.recycle-panel :deep(.add-item-dialog .el-dialog__body) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  padding: 3px !important;
  display: flex;
  flex-direction: column;
}
.recycle-panel :deep(.add-item-dialog .el-dialog__footer) {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 8px 16px !important;
  border-top: 1px solid #e6eaf0;
  box-sizing: border-box;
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
.add-action-label {
  font-size: 14px;
  color: #606266;
  white-space: nowrap;
}
.add-action-box :deep(.add-field--pack.el-input) { width: 128px; }
.add-form-grid {
  margin: 0;
  padding: 0;
}
.add-form-grid :deep(.el-form-item) {
  margin: 3px 8px 3px 0;
}
.add-form-grid--row {
  display: flex;
  flex-wrap: nowrap;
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
.add-form-status :deep(.el-form-item__content) {
  width: auto;
}
.add-field { width: 200px; }
.add-field--sm { width: 140px; }
.add-field--bill { width: 184px; }
.add-field--dept { width: 132px; }
.add-field--staff { width: 120px; }
.add-field--pack { width: 128px; }
.add-field--qty { width: 72px; }
.add-field-remark { width: 140px; }
.add-form-grid :deep(.add-field--bill.el-input),
.add-form-grid :deep(.add-field--bill.el-select) { width: 184px; }
.add-form-grid :deep(.add-field--dept.el-select) { width: 132px; }
.add-form-grid :deep(.add-field--staff.el-select) { width: 120px; }
.add-form-grid :deep(.add-field--pack.el-input) { width: 128px; }
.add-form-grid :deep(.add-field--qty.el-input-number) { width: 72px; }
.add-form-grid :deep(.add-field-remark.el-input) { width: 140px; }
.add-form-grid--row :deep(.add-field--emph .el-select__selected-item:not(.is-transparent)),
.add-form-grid--row :deep(.add-field--emph .el-select__placeholder:not(.is-transparent)),
.add-form-grid--row :deep(.add-field--emph .el-input__inner),
.add-form-grid--row :deep(.add-field--emph.el-input-number .el-input__inner),
.add-form-grid--row :deep(.add-field--emph.el-input-number.is-disabled .el-input__inner) {
  color: #f56c6c;
  -webkit-text-fill-color: #f56c6c;
}
.add-form-grid--row :deep(.add-field--emph .el-select__placeholder.is-transparent) {
  color: var(--el-text-color-placeholder);
  -webkit-text-fill-color: var(--el-text-color-placeholder);
}
.bill-status-tag {
  min-width: 64px;
  justify-content: center;
  height: 32px;
  line-height: 30px;
}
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
  min-height: 32px;
  padding: 0;
  margin: 0;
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
.pack-cfg-tree-pane--wide {
  width: 420px;
  max-width: none;
  height: auto;
  align-self: stretch;
  min-height: 0;
}
.pack-cfg-split-body {
  gap: 0;
  align-items: stretch;
}
.pack-cfg-split-body .add-dialog-table-wrap {
  flex: 1;
  min-height: 0;
}
.pack-cfg-split-body .add-dialog-table-wrap :deep(.el-table) {
  height: 100% !important;
}
.pack-cfg-split-body .add-draft-table :deep(.el-table__header .el-table__cell) {
  height: 40px;
  padding-top: 0;
  padding-bottom: 0;
}
.pack-cfg-split-body .add-draft-table :deep(.el-table__header-wrapper th) {
  height: 40px;
}
.pack-cfg-split-body .add-draft-table :deep(.el-table__body .el-table__cell) {
  height: 40px;
  padding-top: 8px;
  padding-bottom: 8px;
}
.pack-cfg-split-body .add-draft-table :deep(.el-table__body .cell) {
  line-height: 23px;
}
.pack-cfg-tree-pane--bill {
  /* 列宽 + 列间距，右侧明细贴左 */
  width: 642px;
  flex: 0 0 642px;
  max-width: none;
  height: auto;
  align-self: stretch;
  min-height: 0;
}
.pack-cfg-tree-pane--bill.pack-cfg-tree-pane--ext {
  width: 678px;
  flex: 0 0 678px;
}
.bill-pack-table-wrap {
  flex: 1;
  min-height: 0;
  border: 0;
  border-radius: 0;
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
.bill-pack-image-box {
  flex: 0 0 42%;
  width: 100%;
  min-height: 140px;
  max-height: 46%;
  display: flex;
  flex-direction: column;
  border: 0;
  border-top: 1px solid #e6eaf0;
  border-radius: 0;
  background: #fff;
  overflow: hidden;
  box-sizing: border-box;
}
.bill-pack-image-hd {
  flex-shrink: 0;
  height: 28px;
  padding: 0 10px;
  display: flex;
  align-items: center;
  gap: 8px;
  background: #eef4ff;
  color: #1f2a37;
  font-size: 12px;
  font-weight: 600;
  box-sizing: border-box;
}
.bill-pack-image-sub {
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  color: #64748b;
  font-weight: 500;
}
.bill-pack-image-stage {
  position: relative;
  flex: 1;
  min-height: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f7fbfc;
}
.bill-pack-image-img {
  max-width: calc(100% - 64px);
  max-height: calc(100% - 12px);
  object-fit: contain;
  object-position: center;
  cursor: zoom-in;
}
.bill-pack-image-empty {
  color: #94a3b8;
  font-size: 12px;
}
.bill-pack-image-nav {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 26px;
  height: 26px;
  border: 1px solid #d0d7dc;
  border-radius: 50%;
  background: #fff;
  color: #334155;
  font-size: 18px;
  line-height: 22px;
  cursor: pointer;
  z-index: 2;
}
.bill-pack-image-nav--prev { left: 8px; }
.bill-pack-image-nav--next { right: 8px; }
.bill-pack-image-nav:hover {
  border-color: #409eff;
  color: #409eff;
}
.bill-pack-image-count {
  position: absolute;
  left: 50%;
  bottom: 6px;
  transform: translateX(-50%);
  padding: 1px 8px;
  border-radius: 10px;
  background: rgba(15, 23, 42, 0.55);
  color: #fff;
  font-size: 12px;
}
.recycle-panel :deep(.recycle-preview-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
  padding: 16px !important;
  box-sizing: border-box;
}
.recycle-panel :deep(.instrument-preview-dialog.el-dialog) {
  width: 720px !important;
  max-width: calc(100% - 32px) !important;
  margin: 0 !important;
  height: auto !important;
}
.recycle-panel :deep(.instrument-preview-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
}
.recycle-panel :deep(.instrument-preview-dialog .el-dialog__body) {
  min-height: 520px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px !important;
}
.recycle-panel :deep(.instrument-preview-dialog .el-dialog__footer) {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 8px 16px !important;
  border-top: 1px solid #e6eaf0;
}
.instrument-preview-stage {
  position: relative;
  width: 100%;
  height: 500px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.instrument-preview-img {
  width: calc(100% - 88px);
  height: 480px;
  border: 1px solid #e5eef1;
  border-radius: 8px;
  background: #f7fbfc;
  overflow: hidden;
}
.instrument-preview-img :deep(.el-image__inner) {
  object-fit: contain;
  object-position: center;
}
.instrument-preview-nav {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 36px;
  height: 36px;
  border: 1px solid #d0d7dc;
  border-radius: 50%;
  background: #fff;
  color: #334155;
  font-size: 24px;
  line-height: 32px;
  cursor: pointer;
  z-index: 2;
}
.instrument-preview-nav--prev { left: 4px; }
.instrument-preview-nav--next { right: 4px; }
.instrument-preview-nav:hover {
  border-color: #409eff;
  color: #409eff;
}
.instrument-preview-count {
  position: absolute;
  left: 50%;
  bottom: 8px;
  transform: translateX(-50%);
  padding: 2px 8px;
  border-radius: 10px;
  background: rgba(15, 23, 42, 0.55);
  color: #fff;
  font-size: 12px;
}
.bill-detail-body {
  flex: 1;
  min-height: 0;
  align-items: stretch;
}
.bill-detail-body .pack-cfg-main {
  min-height: 0;
  align-self: stretch;
}
.bill-split-body {
  gap: 0;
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
.pack-cfg-tree-hd--bill {
  gap: 2px;
  height: 40px;
  min-height: 40px;
  max-height: 40px;
  padding: 0 8px;
  font-size: 13px;
  font-weight: 600;
  line-height: 40px;
  box-sizing: border-box;
}
/* 左右标题行同高对齐 */
.bill-detail-body .add-draft-table :deep(.el-table__header .el-table__cell) {
  height: 40px;
  padding-top: 0;
  padding-bottom: 0;
}
.bill-detail-body .add-draft-table :deep(.el-table__header-wrapper th) {
  height: 40px;
}
.bill-detail-body .add-draft-table :deep(.el-table__body tr) {
  height: 40px;
}
.bill-detail-body .add-draft-table :deep(.el-table__body .el-table__cell) {
  height: 40px;
  padding-top: 0;
  padding-bottom: 0;
}
.bill-detail-body .add-draft-table :deep(.el-table__body .cell) {
  line-height: 40px;
  height: 40px;
}
.bill-detail-body .add-draft-table :deep(.el-checkbox) {
  height: 22px;
  margin: 0;
}
.bill-detail-body .add-draft-table :deep(.el-checkbox__label) {
  display: none;
}
.bill-detail-body .add-draft-table :deep(.el-button.is-link) {
  height: 23px;
  padding: 0;
  line-height: 23px;
}
.bill-detail-body .is-filled {
  color: #16a34a;
  font-weight: 600;
}
.bill-detail-body .is-empty {
  color: #94a3b8;
  font-weight: 600;
}
.bill-detail-body .add-draft-table :deep(td.el-table-fixed-column--right) {
  background: #fff;
}
.bill-detail-body .add-draft-table :deep(th.el-table-fixed-column--right) {
  background: #d6e4ff !important;
}
.bill-detail-body .add-draft-table :deep(.el-table__body tr:hover > td.el-table-fixed-column--right),
.bill-detail-body .add-draft-table :deep(.el-table__body tr.hover-row > td.el-table-fixed-column--right),
.bill-detail-body .add-draft-table :deep(.el-table__body tr.current-row > td.el-table-fixed-column--right) {
  background: #d6eaff !important;
}
/* 仅加粗右侧明细底部横向滚动条，纵向保持当前宽度 */
.bill-detail-body .pack-cfg-main :deep(.el-scrollbar__bar.is-horizontal) {
  height: 14px !important;
  opacity: 1 !important;
}
.bill-detail-body .pack-cfg-main :deep(.el-scrollbar__bar.is-horizontal .el-scrollbar__thumb) {
  border-radius: 7px;
}
.bill-detail-body .pack-cfg-main :deep(.el-scrollbar__wrap)::-webkit-scrollbar,
.bill-detail-body .pack-cfg-main :deep(.el-table__body-wrapper)::-webkit-scrollbar {
  height: 14px;
}
.pack-cfg-tree-pane--bill :deep(.el-tree-node__expand-icon) {
  display: none;
  width: 0 !important;
  margin: 0 !important;
  padding: 0 !important;
}
.pack-cfg-tree-pane--bill :deep(.el-tree-node__content) {
  padding-left: 0 !important;
  padding-right: 0 !important;
}
.pack-cfg-tree {
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding: 6px 4px;
  background: #fafbfc;
}
.pack-cfg-tree-pane--bill .pack-cfg-tree {
  padding: 4px 8px;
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
.pack-cfg-tree-pane--bill .pack-cfg-tree-col--name {
  width: 88px;
  flex: 0 0 88px;
}
.pack-cfg-tree-col--qty {
  width: 44px;
  flex: 0 0 44px;
  text-align: center;
  color: #334155;
  font-weight: 600;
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
.pack-cfg-tree-col--extfill {
  width: 64px;
  flex: 0 0 64px;
  text-align: center;
  font-weight: 600;
}
.pack-cfg-tree-col--extfill.is-filled {
  color: #16a34a;
}
.pack-cfg-tree-col--extfill.is-empty {
  color: #94a3b8;
}
.pack-cfg-tree-col--sortable {
  cursor: pointer;
  user-select: none;
}
.pack-cfg-tree-col--sortable:hover {
  color: #2563eb;
}
.pack-sort-icon {
  margin-left: 2px;
  font-size: 11px;
  color: #64748b;
}
.pack-cfg-tree-col--check {
  width: 24px;
  flex: 0 0 24px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.pack-cfg-tree-col--flag {
  width: 40px;
  flex: 0 0 40px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  text-align: center;
}
.pack-cfg-tree-pane--bill :deep(.add-flag-check .el-checkbox__label) {
  display: none;
}
.pack-cfg-tree-pane--bill :deep(.add-flag-check.is-checked .el-checkbox__inner) {
  background-color: #f56c6c;
  border-color: #f56c6c;
}
.pack-cfg-tree-pane--bill :deep(.add-flag-check.is-checked .el-checkbox__input.is-checked .el-checkbox__inner::after) {
  border-color: #fff;
}
.pack-cfg-tree-col--op {
  width: 100px;
  flex: 0 0 100px;
  overflow: visible;
  text-align: center;
  white-space: nowrap;
}
.pack-cfg-tree-pane--bill .pack-cfg-tree-col--op {
  width: 48px;
  flex: 0 0 48px;
}
.pack-cfg-tree-pane--bill.pack-cfg-tree-pane--ext .pack-cfg-tree-col--op {
  width: 84px;
  flex: 0 0 84px;
}
.pack-cfg-tree-hd .pack-cfg-tree-col--op {
  text-align: center;
}
.pack-cfg-tree-col--op :deep(.el-button) {
  margin: 0;
  padding: 0 2px;
}
.pack-cfg-tree-col--op :deep(.el-button + .el-button) {
  margin-left: 2px;
}
/* 表头与明细同一套列宽/间距/左右内边距，保证对齐 */
.pack-cfg-tree-pane--bill .pack-cfg-tree-leaf,
.pack-cfg-tree-pane--bill .pack-cfg-tree-hd--bill {
  justify-content: flex-start;
  width: 100%;
  box-sizing: border-box;
  gap: 6px;
}
.pack-cfg-tree-pane--bill .pack-cfg-tree-col--flag,
.pack-cfg-tree-pane--bill .pack-cfg-tree-col--code,
.pack-cfg-tree-pane--bill .pack-cfg-tree-col--qty,
.pack-cfg-tree-pane--bill .pack-cfg-tree-col--cat,
.pack-cfg-tree-pane--bill .pack-cfg-tree-col--dept,
.pack-cfg-tree-pane--bill .pack-cfg-tree-col--op {
  padding: 0 2px;
  box-sizing: border-box;
}
.muted-op {
  color: #94a3b8;
}
.pack-cfg-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
  overflow: hidden;
  height: auto;
  align-self: stretch;
  min-height: 0;
}
.bill-detail-body .pack-cfg-main .add-dialog-table-wrap,
.bill-detail-body .bill-pack-table-wrap {
  flex: 1;
  min-height: 0;
}
.bill-detail-body .add-dialog-table-wrap :deep(.el-table) {
  height: 100% !important;
}
.pack-cfg-main .add-dialog-table-wrap {
  flex: 1;
  min-height: 0;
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
.query-tob {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  padding: 0 2px;
}
.query-tob :deep(.el-radio-button__inner) {
  min-width: 88px;
  font-weight: 600;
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
.detail-box--empty {
  align-items: center;
  justify-content: center;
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
.detail-table :deep(.el-table__body td.el-table__cell) {
  border-right: 1px solid #eef1f5;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell),
.detail-table :deep(.el-table__fixed-right .el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__fixed-right .el-table__body tr.hover-row > td.el-table__cell) {
  background: #d6eaff !important;
  color: #0b5f8a !important;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell .cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell .cell) {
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
</style>
