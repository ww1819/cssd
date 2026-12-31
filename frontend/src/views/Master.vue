<template>
  <div class="page md-page" :class="{ 'md-page--compact': active === 'org' || active === 'campuses' || active === 'warehouses' || active === 'templates' || active === 'devices' || active === 'staffs' || active === 'depts' || active === 'perms' || active === 'vendors' || active === 'manufacturers' || active === 'instruments' || active === 'units' || active === 'sys-config' }">
    <!-- 组织机构（布局对齐常规回收） -->
    <template v-if="active === 'org'">
      <div ref="orgPanelRef" class="org-panel tpl-panel">
        <div class="md-search-box">
          <el-form :inline="true" class="md-search-form" @submit.prevent="searchOrg">
            <el-form-item label="关键字">
              <el-input
                v-model="orgKeyword"
                clearable
                placeholder="搜索编码 / 名称 / 拼音"
                class="md-search-input"
                @keyup.enter="searchOrg"
                @clear="searchOrg"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchOrg">搜索</el-button>
              <el-button :icon="Refresh" @click="resetOrgQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="md-action-box">
          <el-button v-if="isPlatformAdmin" type="primary" :icon="Plus" @click="openOrgCreate">新增</el-button>
          <el-button :icon="Refresh" @click="loadOrg">刷新</el-button>
        </div>
        <div class="md-detail-box">
          <div class="md-table-wrap">
            <el-table
              ref="orgTableRef"
              v-loading="orgLoading"
              :data="orgRows"
              border
              height="100%"
              class="md-table detail-table"
              :row-class-name="orgRowClassName"
              @selection-change="onOrgSelectionChange"
              @row-dblclick="onOrgRowDblclick"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" />
              <el-table-column type="index" label="序号" width="64" align="center" header-align="center" :index="orgIndex" />
              <el-table-column prop="campusCode" label="机构编码" min-width="120" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="campusName" label="机构名称" min-width="160" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="orgCode" label="机构代码" min-width="120" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="socialCreditCode" label="社会统一信用代码" min-width="180" header-align="center" show-overflow-tooltip />
              <el-table-column prop="address" label="地址" min-width="180" header-align="center" show-overflow-tooltip />
              <el-table-column prop="contactName" label="联系人" min-width="100" header-align="center" />
              <el-table-column prop="contactPhone" label="联系电话" min-width="120" header-align="center" />
              <el-table-column prop="remark" label="备注" min-width="140" header-align="center" show-overflow-tooltip />
              <el-table-column label="操作" :width="isPlatformAdmin ? 330 : 90" fixed="right" align="center" header-align="center" class-name="org-ops-col">
                <template #default="{ row }">
                  <div class="org-ops">
                    <el-button class="org-ops-btn" type="primary" plain size="small" @click="openOrgView(row)">查看</el-button>
                    <template v-if="isPlatformAdmin">
                      <el-button class="org-ops-btn" type="success" plain size="small" @click="openOrgEdit(row)">修改</el-button>
                      <el-button class="org-ops-btn" type="danger" plain size="small" @click="deleteOrgRow(row)">删除</el-button>
                      <el-button class="org-ops-btn" type="warning" plain size="small" @click="openOrgAuth(row)">授权</el-button>
                      <el-button class="org-ops-btn" type="info" plain size="small" @click="initOrgRow(row)">初始化</el-button>
                    </template>
                  </div>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="md-pager detail-pager">
            <el-pagination
              v-model:current-page="orgPage"
              v-model:page-size="orgPageSize"
              :total="orgTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadOrg"
              @size-change="onOrgPageSizeChange"
            />
          </div>
        </div>
        <el-drawer
          v-model="orgDrawerVisible"
          direction="rtl"
          size="480px"
          :modal="true"
          :show-close="false"
          :append-to="orgPanelRef || 'body'"
          :lock-scroll="false"
          :close-on-click-modal="false"
          modal-class="org-drawer-modal"
          destroy-on-close
          @closed="resetOrgForm"
        >
          <template #header>
            <div class="org-drawer-header">
              <span class="org-drawer-title">{{ orgDialogTitle }}</span>
              <el-button type="danger" size="small" @click="orgDrawerVisible = false">关闭</el-button>
            </div>
          </template>
          <el-form ref="orgFormRef" :model="orgForm" :rules="orgRules" label-width="140px" :disabled="orgDialogMode === 'view'">
            <el-form-item label="机构编码" prop="campusCode">
              <el-input v-model="orgForm.campusCode" maxlength="32" placeholder="如 C02" />
            </el-form-item>
            <el-form-item label="机构名称" prop="campusName">
              <el-input v-model="orgForm.campusName" maxlength="64" placeholder="如 东院区" />
            </el-form-item>
            <el-form-item label="机构代码" prop="orgCode">
              <el-input v-model="orgForm.orgCode" maxlength="64" placeholder="选填" />
            </el-form-item>
            <el-form-item label="社会统一信用代码" prop="socialCreditCode">
              <el-input v-model="orgForm.socialCreditCode" maxlength="32" placeholder="选填" />
            </el-form-item>
            <el-form-item label="地址" prop="address">
              <el-input v-model="orgForm.address" maxlength="200" placeholder="选填" />
            </el-form-item>
            <el-form-item label="联系人" prop="contactName">
              <el-input v-model="orgForm.contactName" maxlength="64" placeholder="选填" />
            </el-form-item>
            <el-form-item label="联系电话" prop="contactPhone">
              <el-input v-model="orgForm.contactPhone" maxlength="32" placeholder="选填" />
            </el-form-item>
            <el-form-item label="是否启用" prop="isActive">
              <el-switch v-model="orgForm.isActive" :active-value="1" :inactive-value="0" />
            </el-form-item>
            <el-form-item label="备注" prop="remark">
              <el-input v-model="orgForm.remark" type="textarea" :rows="2" maxlength="500" placeholder="选填" />
            </el-form-item>
          </el-form>
          <template v-if="orgDialogMode !== 'view'" #footer>
            <div class="drawer-footer">
              <el-button @click="orgDrawerVisible = false">取消</el-button>
              <el-button type="primary" :loading="orgSaving" @click="submitOrgForm">确定</el-button>
            </div>
          </template>
        </el-drawer>
      </div>
    </template>

    <!-- 人员档案（布局对齐常规回收） -->
    <template v-else-if="active === 'staffs'">
      <div ref="staffPanelRef" class="org-panel tpl-panel staff-page">
        <aside class="staff-side">
          <el-tree
            ref="staffRoleTreeRef"
            class="dept-tree"
            :data="staffRoleTreeData"
            node-key="id"
            highlight-current
            default-expand-all
            :expand-on-click-node="false"
            :current-node-key="staffRoleFilter || 'root'"
            @node-click="onStaffRoleTreeClick"
          >
            <template #default="{ data }">
              <span class="sys-tree-node">
                <el-icon class="sys-tree-ico"><Folder v-if="data.id === 'root'" /><Document v-else /></el-icon>
                <span>{{ data.label }}</span>
              </span>
            </template>
          </el-tree>
        </aside>
        <div class="staff-main">
          <div class="md-search-box">
            <el-form :inline="true" class="md-search-form" @submit.prevent="searchStaff">
              <el-form-item label="关键字">
                <el-input
                  v-model="staffKeyword"
                  clearable
                  placeholder="搜索用户姓名"
                  class="md-search-input"
                  @keyup.enter="searchStaff"
                  @clear="searchStaff"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :icon="Search" @click="searchStaff">搜索</el-button>
                <el-button :icon="Refresh" @click="resetStaffQuery">重置</el-button>
              </el-form-item>
            </el-form>
          </div>
          <div class="md-action-box">
            <el-button type="primary" :icon="Plus" @click="openStaffCreate">新增</el-button>
            <el-button type="primary" plain :icon="Upload" @click="openStaffImport">导入</el-button>
            <el-button :icon="Refresh" @click="loadStaff">刷新</el-button>
          </div>
          <div class="md-detail-box">
            <div class="md-table-wrap">
              <el-table
                ref="staffTableRef"
                v-loading="staffLoading"
                :data="staffRows"
                border
                height="100%"
                class="md-table detail-table"
                :row-class-name="staffRowClassName"
                @selection-change="onStaffSelectionChange"
                @row-dblclick="onStaffRowDblclick"
              >
                <el-table-column type="selection" width="48" align="center" header-align="center" />
                <el-table-column type="index" label="序号" width="64" align="center" header-align="center" :index="staffIndex" />
                <el-table-column prop="staffNo" label="工号" min-width="120" sortable header-align="center" show-overflow-tooltip />
                <el-table-column prop="staffName" label="姓名" min-width="140" sortable header-align="center" show-overflow-tooltip />
                <el-table-column prop="staffRole" label="岗位" min-width="140" sortable header-align="center" show-overflow-tooltip>
                  <template #default="{ row }">{{ roleLabel(row.staffRole) }}</template>
                </el-table-column>
                <el-table-column prop="deptId" label="科室" min-width="140" sortable header-align="center" show-overflow-tooltip>
                  <template #default="{ row }">{{ staffDeptLabel(row.deptId) }}</template>
                </el-table-column>
                <el-table-column prop="contactName" label="联系人" min-width="100" header-align="center" show-overflow-tooltip />
                <el-table-column prop="contactPhone" label="联系电话" min-width="120" header-align="center" show-overflow-tooltip />
                <el-table-column prop="isActive" label="启用" width="80" align="center" header-align="center">
                  <template #default="{ row }">{{ row.isActive === 1 || row.isActive === true ? '是' : '否' }}</template>
                </el-table-column>
                <el-table-column prop="remark" label="备注" min-width="160" header-align="center" show-overflow-tooltip />
                <el-table-column label="操作" width="200" fixed="right" align="center" header-align="center">
                  <template #default="{ row }">
                    <div class="org-ops">
                      <el-button class="org-ops-btn" type="success" plain size="small" @click="openStaffEdit(row)">修改</el-button>
                      <el-button class="org-ops-btn" type="danger" plain size="small" @click="deleteStaffRow(row)">删除</el-button>
                      <el-button class="org-ops-btn" type="warning" plain size="small" @click="openStaffAuth(row)">授权</el-button>
                    </div>
                  </template>
                </el-table-column>
              </el-table>
            </div>
            <div class="md-pager detail-pager">
              <el-pagination
                v-model:current-page="staffPage"
                v-model:page-size="staffPageSize"
                :total="staffTotal"
                :page-sizes="[10, 20, 50]"
                layout="total, sizes, prev, pager, next"
                background
                @current-change="loadStaff"
                @size-change="onStaffPageSizeChange"
              />
            </div>
          </div>
        </div>
        <el-dialog
          v-model="staffImportVisible"
          title="人员导入"
          width="720px"
          class="org-auth-dialog staff-import-dialog"
          append-to-body
          destroy-on-close
          :show-close="false"
          :close-on-click-modal="false"
        >
          <div class="staff-import-toolbar">
            <el-button type="primary" :icon="Download" @click="downloadStaffImportTemplate">下载模板</el-button>
            <el-upload
              :auto-upload="false"
              :show-file-list="false"
              accept=".xls,.xlsx,.csv,text/csv,.txt,application/vnd.ms-excel"
              :on-change="onStaffImportFileChange"
            >
              <el-button type="primary" plain :icon="Document">选择文件</el-button>
            </el-upload>
            <el-button type="primary" plain :icon="Search" :disabled="!staffImportFile" @click="parseStaffImportFile">解析</el-button>
            <el-button type="success" :icon="Upload" :loading="staffImportSaving" :disabled="!staffImportRows.length || staffImportSaving" @click="submitStaffImport">导入</el-button>
            <span v-if="staffImportFileName" class="staff-import-file">{{ staffImportFileName }}</span>
          </div>
          <div v-if="staffImportSaving" class="staff-import-progress">
            <el-progress
              :percentage="staffImportProgress"
              :stroke-width="14"
              striped
              striped-flow
              status="success"
            />
            <div class="staff-import-progress-text">正在导入 {{ staffImportDone }}/{{ staffImportTotal }}…</div>
          </div>
          <el-table :data="staffImportRows" border height="320" class="md-table" empty-text="请先选择文件并点击解析">
            <el-table-column type="index" label="序号" width="56" />
            <el-table-column prop="staffNo" label="工号" min-width="100" show-overflow-tooltip />
            <el-table-column prop="staffName" label="姓名" min-width="100" show-overflow-tooltip />
            <el-table-column prop="roleName" label="岗位名称" min-width="100" show-overflow-tooltip />
            <el-table-column prop="password" label="密码" min-width="90" show-overflow-tooltip />
            <el-table-column prop="contactName" label="联系人" min-width="90" show-overflow-tooltip />
            <el-table-column prop="contactPhone" label="联系电话" min-width="110" show-overflow-tooltip />
            <el-table-column prop="deptName" label="科室名称" min-width="120" show-overflow-tooltip />
            <el-table-column label="校验" min-width="140" fixed="right" align="center" header-align="center" show-overflow-tooltip>
              <template #default="{ row }">
                <span :class="row.error ? 'staff-import-fail' : 'staff-import-ok'">
                  {{ row.error || '通过' }}
                </span>
              </template>
            </el-table-column>
          </el-table>
          <template #footer>
            <div class="auth-footer">
              <el-button :disabled="staffImportSaving" @click="staffImportVisible = false">关闭</el-button>
            </div>
          </template>
        </el-dialog>
        <el-drawer
          v-model="staffDrawerVisible"
          direction="rtl"
          size="640px"
          :modal="true"
          :show-close="false"
          :append-to="staffPanelRef || 'body'"
          :lock-scroll="false"
          :close-on-click-modal="false"
          modal-class="org-drawer-modal"
          destroy-on-close
          @closed="resetStaffForm"
        >
          <template #header>
            <div class="org-drawer-header">
              <span class="org-drawer-title">{{ staffDialogTitle }}</span>
              <el-button type="danger" size="small" @click="staffDrawerVisible = false">关闭</el-button>
            </div>
          </template>
          <el-tabs v-model="staffFormTab" class="staff-form-tabs">
            <el-tab-pane label="基础信息" name="basic" />
            <el-tab-pane label="资质信息" name="qualify" />
            <el-tab-pane label="培训记录" name="train" />
          </el-tabs>
          <el-form ref="staffFormRef" class="staff-form-grid" :model="staffForm" :rules="staffRules" label-width="108px">
            <el-row v-show="staffFormTab === 'basic'" :gutter="12">
              <el-col :span="12">
                <el-form-item label="组织机构" prop="orgId">
                  <el-select
                    v-model="staffForm.orgId"
                    :disabled="!isPlatformAdmin"
                    filterable
                    placeholder="请选择组织机构"
                    style="width: 100%"
                    @change="onStaffOrgChange"
                  >
                    <el-option
                      v-for="o in orgOptions"
                      :key="o.id"
                      :label="`${o.campusCode}|${o.campusName}`"
                      :value="o.id"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="用户类型" prop="userType">
                  <el-select
                    v-model="staffForm.userType"
                    :disabled="!canEditStaffUserType"
                    placeholder="请选择"
                    style="width: 100%"
                  >
                    <el-option
                      v-for="t in staffUserTypeOptions"
                      :key="t.code"
                      :label="t.name"
                      :value="t.code"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="工号" prop="staffNo">
                  <el-input v-model="staffForm.staffNo" maxlength="32" placeholder="如 ADMIN" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="姓名" prop="staffName">
                  <el-input v-model="staffForm.staffName" maxlength="64" placeholder="请输入姓名" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="岗位" prop="staffRole">
                  <el-select v-model="staffForm.staffRole" placeholder="请选择岗位" style="width: 100%">
                    <el-option
                      v-for="p in jobPostOptions"
                      :key="p.code"
                      :label="p.name"
                      :value="p.code"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="密码" prop="password">
                  <el-input v-model="staffForm.password" maxlength="64" placeholder="明文密码，默认同工号" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="联系人" prop="contactName">
                  <el-input v-model="staffForm.contactName" maxlength="64" placeholder="选填" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="联系电话" prop="contactPhone">
                  <el-input v-model="staffForm.contactPhone" maxlength="32" placeholder="选填" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="QQ" prop="qq">
                  <el-input v-model="staffForm.qq" maxlength="32" placeholder="选填" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="电子邮箱" prop="email">
                  <el-input v-model="staffForm.email" maxlength="128" placeholder="选填" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="科室" prop="deptId">
                  <el-select
                    v-model="staffForm.deptId"
                    clearable
                    filterable
                    placeholder="请选择科室"
                    style="width: 100%"
                  >
                    <el-option
                      v-for="d in staffDeptOptions"
                      :key="d.id"
                      :label="`${d.deptCode}|${d.deptName}`"
                      :value="d.id"
                    />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="是否启用" prop="isActive">
                  <el-switch v-model="staffForm.isActive" :active-value="1" :inactive-value="0" />
                </el-form-item>
              </el-col>
              <el-col :span="24">
                <el-form-item label="备注" prop="remark">
                  <el-input v-model="staffForm.remark" type="textarea" :rows="2" maxlength="500" placeholder="选填" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row v-show="staffFormTab === 'qualify'" :gutter="12">
              <el-col :span="12">
                <el-form-item label="年龄" prop="age">
                  <el-input-number
                    v-model="staffForm.age"
                    :min="1"
                    :max="120"
                    controls-position="right"
                    placeholder="选填"
                    style="width: 100%"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="学历" prop="education">
                  <el-input v-model="staffForm.education" maxlength="64" placeholder="选填" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="专业" prop="major">
                  <el-input v-model="staffForm.major" maxlength="64" placeholder="选填" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="职称" prop="jobTitle">
                  <el-input v-model="staffForm.jobTitle" maxlength="64" placeholder="选填" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="能级（层级）" prop="energyLevel">
                  <el-input v-model="staffForm.energyLevel" maxlength="64" placeholder="选填" />
                </el-form-item>
              </el-col>
            </el-row>
            <div v-show="staffFormTab === 'train'" class="staff-train-pane">
              <el-table :data="staffTrainRows" border size="small" empty-text="暂无培训记录" class="md-table">
                <el-table-column type="index" label="序号" width="56" />
                <el-table-column prop="trainName" label="培训名称" min-width="140" show-overflow-tooltip />
                <el-table-column prop="trainDate" label="培训日期" width="110" />
                <el-table-column prop="trainer" label="培训人" min-width="100" show-overflow-tooltip />
                <el-table-column prop="result" label="结果" width="90" />
                <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip />
              </el-table>
            </div>
          </el-form>
          <template #footer>
            <div class="drawer-footer">
              <el-button @click="staffDrawerVisible = false">取消</el-button>
              <el-button type="primary" :loading="staffSaving" @click="submitStaffForm">确定</el-button>
            </div>
          </template>
        </el-drawer>
      </div>
    </template>

    <!-- 岗位维护（布局对齐常规回收） -->
    <template v-else-if="active === 'perms'">
      <div ref="permPanelRef" class="org-panel tpl-panel">
        <div class="md-search-box">
          <el-form :inline="true" class="md-search-form" @submit.prevent="searchPerms">
            <el-form-item label="关键字">
              <el-input
                v-model="permKeyword"
                clearable
                placeholder="搜索岗位编码 / 名称"
                class="md-search-input"
                @keyup.enter="searchPerms"
                @clear="searchPerms"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchPerms">搜索</el-button>
              <el-button :icon="Refresh" @click="resetPermQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="md-action-box">
          <el-button type="primary" :icon="Plus" @click="openPermCreate">新增</el-button>
          <el-button :icon="Refresh" @click="loadPerms">刷新</el-button>
        </div>
        <div class="md-detail-box">
          <div class="md-table-wrap">
            <el-table
              ref="permTableRef"
              v-loading="permLoading"
              :data="permRows"
              border
              height="100%"
              class="md-table detail-table"
              :row-class-name="permRowClassName"
              @selection-change="onPermSelectionChange"
              @row-dblclick="onPermRowDblclick"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" />
              <el-table-column type="index" label="序号" width="64" align="center" header-align="center" :index="permIndex" />
              <el-table-column prop="role" label="岗位编码" min-width="120" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="roleName" label="岗位名称" min-width="140" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="menus" label="可见菜单" min-width="360" header-align="center" show-overflow-tooltip />
              <el-table-column label="操作" width="200" fixed="right" align="center" header-align="center">
                <template #default="{ row }">
                  <div class="org-ops">
                    <el-button class="org-ops-btn" type="success" plain size="small" @click="openPermEdit(row)">修改</el-button>
                    <el-button class="org-ops-btn" type="danger" plain size="small" @click="deletePermRow(row)">删除</el-button>
                    <el-button class="org-ops-btn" type="warning" plain size="small" @click="openPermAuth(row)">授权</el-button>
                  </div>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="md-pager detail-pager">
            <el-pagination
              v-model:current-page="permPage"
              v-model:page-size="permPageSize"
              :total="permTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadPerms"
              @size-change="onPermPageSizeChange"
            />
          </div>
        </div>
        <el-drawer
          v-model="permDrawerVisible"
          direction="rtl"
          size="480px"
          :modal="true"
          :show-close="false"
          :append-to="permPanelRef || 'body'"
          :lock-scroll="false"
          :close-on-click-modal="false"
          modal-class="org-drawer-modal"
          destroy-on-close
          @closed="resetPermForm"
        >
          <template #header>
            <div class="org-drawer-header">
              <span class="org-drawer-title">{{ permDialogTitle }}</span>
              <el-button type="danger" size="small" @click="permDrawerVisible = false">关闭</el-button>
            </div>
          </template>
          <el-form ref="permFormRef" :model="permForm" :rules="permRules" label-width="100px">
            <el-form-item label="岗位编码" prop="role">
              <el-input
                v-model="permForm.role"
                maxlength="64"
                placeholder="如 admin"
                :disabled="permDialogMode === 'edit'"
              />
            </el-form-item>
            <el-form-item label="岗位名称" prop="roleName">
              <el-input v-model="permForm.roleName" maxlength="64" placeholder="如 管理员" />
            </el-form-item>
          </el-form>
          <template #footer>
            <div class="drawer-footer">
              <el-button @click="permDrawerVisible = false">取消</el-button>
              <el-button type="primary" :loading="permSaving" @click="submitPermForm">确定</el-button>
            </div>
          </template>
        </el-drawer>
      </div>
    </template>

    <!-- 系统配置：左树 + 顶栏筛选 + 右表明细 -->
    <!-- 系统配置（布局对齐人员档案） -->
    <template v-else-if="active === 'sys-config'">
      <div ref="sysConfigPanelRef" class="org-panel tpl-panel staff-page">
        <aside class="staff-side">
          <el-tree
            ref="sysTreeRef"
            class="dept-tree"
            :data="sysConfigTree"
            node-key="id"
            highlight-current
            default-expand-all
            :expand-on-click-node="false"
            :current-node-key="sysCategoryId"
            @node-click="onSysCategoryClick"
          >
            <template #default="{ data }">
              <span class="sys-tree-node">
                <el-icon class="sys-tree-ico"><Folder v-if="data.children && data.children.length" /><Document v-else /></el-icon>
                <span>{{ data.label }}</span>
              </span>
            </template>
          </el-tree>
        </aside>
        <div class="staff-main">
          <div class="md-search-box">
            <el-form :inline="true" class="md-search-form" @submit.prevent="loadSysConfigRows">
              <el-form-item label="组织机构">
                <el-select
                  v-model="sysCampusId"
                  clearable
                  filterable
                  placeholder="请选择"
                  class="sys-config-campus"
                  @change="loadSysConfigRows"
                >
                  <el-option
                    v-for="c in sysCampusOptions"
                    :key="c.id"
                    :label="`${c.campusCode} ${c.campusName}`"
                    :value="c.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="名称">
                <el-input
                  v-model="sysNameKw"
                  clearable
                  placeholder="按名称搜索"
                  class="md-search-input"
                  @keyup.enter="loadSysConfigRows"
                  @clear="loadSysConfigRows"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :icon="Search" @click="loadSysConfigRows">搜索</el-button>
                <el-button :icon="Refresh" @click="resetSysConfigQuery">重置</el-button>
              </el-form-item>
            </el-form>
          </div>
          <div class="md-action-box">
            <el-button v-if="isDictLikeSysCategory" type="primary" :icon="Plus" @click="openSysConfigCreate">新增</el-button>
            <el-button :icon="Refresh" @click="initSysConfigCategory">初始化</el-button>
            <el-button :icon="Setting" @click="onSysConfigSettings">设置</el-button>
            <el-button :icon="Refresh" @click="loadSysConfigRows">刷新</el-button>
          </div>
          <div class="md-detail-box">
            <div class="md-table-wrap">
              <el-table
                v-loading="sysConfigLoading"
                :data="sysConfigRows"
                border
                height="100%"
                class="md-table detail-table sys-config-table"
              >
                <el-table-column label="操作" width="140" align="center" header-align="center" fixed="left">
                  <template #default="{ row }">
                    <div class="org-ops">
                      <el-button class="org-ops-btn" type="success" plain size="small" :disabled="!isDictLikeSysCategory && row.locked" @click="openSysConfigEdit(row)">修改</el-button>
                      <el-button v-if="isDictLikeSysCategory" class="org-ops-btn" type="danger" plain size="small" @click="deleteSysConfigRow(row)">删除</el-button>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column prop="code" :label="sysConfigCodeLabel" min-width="120" sortable header-align="center" show-overflow-tooltip />
                <el-table-column prop="name" :label="sysConfigNameLabel" min-width="160" sortable header-align="center" show-overflow-tooltip />
                <el-table-column v-if="!isDictLikeSysCategory" prop="value1" label="参数值" min-width="140" sortable header-align="center" show-overflow-tooltip />
                <el-table-column v-if="!isDictLikeSysCategory" prop="value2" label="备注" min-width="140" sortable header-align="center" show-overflow-tooltip />
              </el-table>
            </div>
          </div>
        </div>

        <el-drawer
          v-model="sysConfigDrawerVisible"
          direction="rtl"
          size="480px"
          :modal="true"
          :show-close="false"
          :append-to="sysConfigPanelRef || 'body'"
          :lock-scroll="false"
          :close-on-click-modal="false"
          modal-class="org-drawer-modal"
          destroy-on-close
          @closed="resetSysConfigForm"
        >
          <template #header>
            <div class="org-drawer-header">
              <span class="org-drawer-title">{{ sysConfigDialogTitle }}</span>
              <el-button type="danger" size="small" @click="sysConfigDrawerVisible = false">关闭</el-button>
            </div>
          </template>
          <el-form ref="sysConfigFormRef" :model="sysConfigForm" :rules="sysConfigRules" label-width="80px">
            <el-form-item :label="sysConfigCodeLabel" prop="code">
              <el-input
                v-model="sysConfigForm.code"
                maxlength="64"
                :disabled="!isDictLikeSysCategory"
                :placeholder="sysConfigCodePlaceholder"
              />
            </el-form-item>
            <el-form-item :label="sysConfigNameLabel" prop="name">
              <el-input
                v-model="sysConfigForm.name"
                maxlength="128"
                :disabled="!isDictLikeSysCategory"
                :placeholder="sysConfigNamePlaceholder"
              />
            </el-form-item>
            <el-form-item v-if="!isDictLikeSysCategory" label="参数值" prop="value1">
              <el-select v-if="sysConfigForm.code === 'basket.allow_remove'" v-model="sysConfigForm.value1" style="width: 100%">
                <el-option label="允许" value="1" />
                <el-option label="不允许" value="0" />
              </el-select>
              <el-input v-else v-model="sysConfigForm.value1" maxlength="256" placeholder="请输入参数值" />
            </el-form-item>
            <el-form-item v-if="!isDictLikeSysCategory" label="备注">
              <el-input v-model="sysConfigForm.value2" maxlength="256" disabled />
            </el-form-item>
          </el-form>
          <template #footer>
            <div class="drawer-footer">
              <el-button @click="sysConfigDrawerVisible = false">取消</el-button>
              <el-button type="primary" @click="submitSysConfigForm">确定</el-button>
            </div>
          </template>
        </el-drawer>

        <el-drawer
          v-model="sysSettingsVisible"
          direction="rtl"
          size="720px"
          :modal="true"
          :show-close="false"
          :append-to="sysConfigPanelRef || 'body'"
          :lock-scroll="false"
          :close-on-click-modal="false"
          modal-class="org-drawer-modal"
          destroy-on-close
        >
          <template #header>
            <div class="org-drawer-header">
              <span class="org-drawer-title">院内参数</span>
              <el-button type="danger" size="small" @click="sysSettingsVisible = false">关闭</el-button>
            </div>
          </template>
          <el-table v-loading="sysSettingsLoading" :data="sysSettingsRows" border class="md-table sys-config-table">
            <el-table-column label="操作" width="90" align="center" header-align="center">
              <template #default="{ row }">
                <el-button class="org-ops-btn" type="success" plain size="small" :disabled="row.locked" @click="openSysSettingEdit(row)">修改</el-button>
              </template>
            </el-table-column>
            <el-table-column prop="configKey" label="参数键" min-width="180" show-overflow-tooltip />
            <el-table-column prop="valueLabel" label="说明" min-width="140" show-overflow-tooltip />
            <el-table-column label="当前值" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ sysConfigDisplayValue(row) }}</template>
            </el-table-column>
            <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
          </el-table>
        </el-drawer>
      </div>
    </template>

    <!-- 院区维护（布局对齐常规回收） -->
    <template v-else-if="active === 'campuses'">
      <div ref="campusPanelRef" class="org-panel tpl-panel">
        <div class="md-search-box">
          <el-form :inline="true" class="md-search-form" @submit.prevent="searchCampusPage">
            <el-form-item label="关键字">
              <el-input
                v-model="campusKeyword"
                clearable
                placeholder="搜索院区编码 / 名称"
                class="md-search-input"
                @keyup.enter="searchCampusPage"
                @clear="searchCampusPage"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchCampusPage">搜索</el-button>
              <el-button :icon="Refresh" @click="resetCampusQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="md-action-box">
          <el-button type="primary" :icon="Plus" @click="openCampusCreate">新增</el-button>
          <el-button :icon="Refresh" @click="loadCampusPage">刷新</el-button>
        </div>
        <div class="md-detail-box">
          <div class="md-table-wrap">
            <el-table
              ref="campusTableRef"
              v-loading="campusLoading"
              :data="campusRows"
              border
              height="100%"
              class="md-table detail-table"
              :row-class-name="campusRowClassName"
              @selection-change="onCampusSelectionChange"
              @row-dblclick="onCampusRowDblclick"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" />
              <el-table-column type="index" label="序号" width="64" align="center" header-align="center" :index="campusIndex" />
              <el-table-column prop="orgLabel" label="组织机构" min-width="160" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="areaCode" label="院区编码" min-width="120" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="areaName" label="院区名称" min-width="160" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="isActive" label="是否启用" width="100" align="center" header-align="center">
                <template #default="{ row }">{{ row.isActive === 1 || row.isActive === true ? '是' : '否' }}</template>
              </el-table-column>
              <el-table-column prop="remark" label="备注" min-width="160" header-align="center" show-overflow-tooltip />
              <el-table-column label="操作" width="140" fixed="right" align="center" header-align="center">
                <template #default="{ row }">
                  <div class="org-ops">
                    <el-button class="org-ops-btn" type="success" plain size="small" @click="openCampusEdit(row)">修改</el-button>
                    <el-button class="org-ops-btn" type="danger" plain size="small" @click="deleteCampusRow(row)">删除</el-button>
                  </div>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="md-pager detail-pager">
            <el-pagination
              v-model:current-page="campusPage"
              v-model:page-size="campusPageSize"
              :total="campusTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadCampusPage"
              @size-change="onCampusPageSizeChange"
            />
          </div>
        </div>
        <el-drawer
          v-model="campusDrawerVisible"
          direction="rtl"
          size="480px"
          :modal="true"
          :show-close="false"
          :append-to="campusPanelRef || 'body'"
          :lock-scroll="false"
          :close-on-click-modal="false"
          modal-class="org-drawer-modal"
          destroy-on-close
          @closed="resetCampusForm"
        >
          <template #header>
            <div class="org-drawer-header">
              <span class="org-drawer-title">{{ campusDialogMode === 'edit' ? '修改院区信息' : '新增院区信息' }}</span>
              <el-button type="danger" size="small" @click="campusDrawerVisible = false">关闭</el-button>
            </div>
          </template>
          <el-form ref="campusFormRef" :model="campusForm" :rules="campusRules" label-width="100px">
            <el-form-item label="组织机构" prop="orgId">
              <el-select
                v-model="campusForm.orgId"
                filterable
                placeholder="请选择组织机构"
                style="width: 100%"
              >
                <el-option
                  v-for="o in orgOptions"
                  :key="o.id"
                  :label="`${o.campusCode} ${o.campusName}`"
                  :value="o.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="院区编码" prop="areaCode">
              <el-input v-model="campusForm.areaCode" maxlength="32" placeholder="如 A01" />
            </el-form-item>
            <el-form-item label="院区名称" prop="areaName">
              <el-input v-model="campusForm.areaName" maxlength="64" placeholder="请输入院区名称" />
            </el-form-item>
            <el-form-item label="是否启用" prop="isActive">
              <el-switch v-model="campusForm.isActive" :active-value="1" :inactive-value="0" />
            </el-form-item>
            <el-form-item label="备注" prop="remark">
              <el-input v-model="campusForm.remark" type="textarea" :rows="2" maxlength="500" placeholder="选填" />
            </el-form-item>
          </el-form>
          <template #footer>
            <div class="drawer-footer">
              <el-button @click="campusDrawerVisible = false">取消</el-button>
              <el-button type="primary" :loading="campusSaving" @click="submitCampusForm">确定</el-button>
            </div>
          </template>
        </el-drawer>
      </div>
    </template>

    <!-- 仓库维护（布局对齐常规回收） -->
    <template v-else-if="active === 'warehouses'">
      <div ref="whPanelRef" class="org-panel tpl-panel">
        <div class="md-search-box">
          <el-form :inline="true" class="md-search-form" @submit.prevent="searchWarehousePage">
            <el-form-item label="关键字">
              <el-input
                v-model="whKeyword"
                clearable
                placeholder="搜索仓库编码 / 名称"
                class="md-search-input"
                @keyup.enter="searchWarehousePage"
                @clear="searchWarehousePage"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchWarehousePage">搜索</el-button>
              <el-button :icon="Refresh" @click="resetWarehouseQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="md-action-box">
          <el-button type="primary" :icon="Plus" @click="openWhCreate">新增</el-button>
          <el-button :icon="Refresh" @click="loadWarehousePage">刷新</el-button>
        </div>
        <div class="md-detail-box">
          <div class="md-table-wrap">
            <el-table
              ref="whTableRef"
              v-loading="whLoading"
              :data="whRows"
              border
              height="100%"
              class="md-table detail-table"
              :row-class-name="whRowClassName"
              @selection-change="onWhSelectionChange"
              @row-dblclick="onWhRowDblclick"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" />
              <el-table-column type="index" label="序号" width="64" align="center" header-align="center" :index="whIndex" />
              <el-table-column prop="warehouseCode" label="仓库编码" min-width="120" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="warehouseName" label="仓库名称" min-width="160" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="campusName" label="所属院区" min-width="140" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="isActive" label="是否启用" width="100" align="center" header-align="center">
                <template #default="{ row }">{{ row.isActive === 1 || row.isActive === true ? '是' : '否' }}</template>
              </el-table-column>
              <el-table-column label="操作" width="140" fixed="right" align="center" header-align="center">
                <template #default="{ row }">
                  <div class="org-ops">
                    <el-button class="org-ops-btn" type="success" plain size="small" @click="openWhEdit(row)">修改</el-button>
                    <el-button class="org-ops-btn" type="danger" plain size="small" @click="deleteWhRow(row)">删除</el-button>
                  </div>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="md-pager detail-pager">
            <el-pagination
              v-model:current-page="whPage"
              v-model:page-size="whPageSize"
              :total="whTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadWarehousePage"
              @size-change="onWhPageSizeChange"
            />
          </div>
        </div>
        <el-drawer
          v-model="whDrawerVisible"
          direction="rtl"
          size="480px"
          :modal="true"
          :show-close="false"
          :append-to="whPanelRef || 'body'"
          :lock-scroll="false"
          :close-on-click-modal="false"
          modal-class="org-drawer-modal"
          destroy-on-close
          @closed="resetWhForm"
        >
          <template #header>
            <div class="org-drawer-header">
              <span class="org-drawer-title">{{ whDialogMode === 'edit' ? '修改仓库信息' : '新增仓库信息' }}</span>
              <el-button type="danger" size="small" @click="whDrawerVisible = false">关闭</el-button>
            </div>
          </template>
          <el-form ref="whFormRef" :model="whForm" :rules="whRules" label-width="100px">
            <el-form-item label="仓库编码" prop="warehouseCode">
              <el-input v-model="whForm.warehouseCode" maxlength="32" placeholder="如 WH01" />
            </el-form-item>
            <el-form-item label="仓库名称" prop="warehouseName">
              <el-input v-model="whForm.warehouseName" maxlength="64" placeholder="请输入仓库名称" />
            </el-form-item>
            <el-form-item label="所属院区" prop="campusId">
              <el-select v-model="whForm.campusId" clearable filterable placeholder="请选择院区" style="width: 100%">
                <el-option
                  v-for="c in mdCampusOptions"
                  :key="c.id"
                  :label="`${c.campusCode} ${c.campusName}`"
                  :value="c.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="是否启用" prop="isActive">
              <el-switch v-model="whForm.isActive" :active-value="1" :inactive-value="0" />
            </el-form-item>
          </el-form>
          <template #footer>
            <div class="drawer-footer">
              <el-button @click="whDrawerVisible = false">取消</el-button>
              <el-button type="primary" :loading="whSaving" @click="submitWhForm">确定</el-button>
            </div>
          </template>
        </el-drawer>
      </div>
    </template>

    <!-- 科室维护（布局对齐人员档案） -->
    <template v-else-if="active === 'depts'">
      <div ref="deptPanelRef" class="org-panel tpl-panel staff-page">
        <aside class="staff-side">
          <el-tree
            ref="deptTreeRef"
            class="dept-tree"
            :data="deptTreeData"
            node-key="id"
            highlight-current
            default-expand-all
            :expand-on-click-node="false"
            :current-node-key="deptTreeFilterId || 'root'"
            @node-click="onDeptTreeClick"
          >
            <template #default="{ data }">
              <span class="sys-tree-node">
                <el-icon class="sys-tree-ico"><Folder v-if="data.id === 'root'" /><Document v-else /></el-icon>
                <span>{{ data.label }}</span>
              </span>
            </template>
          </el-tree>
        </aside>
        <div class="staff-main">
          <div class="md-search-box">
            <el-form :inline="true" class="md-search-form" @submit.prevent="searchDeptPage">
              <el-form-item label="关键字">
                <el-input
                  v-model="deptKeyword"
                  clearable
                  placeholder="搜索科室编码 / 名称"
                  class="md-search-input"
                  @keyup.enter="searchDeptPage"
                  @clear="searchDeptPage"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" :icon="Search" @click="searchDeptPage">搜索</el-button>
                <el-button :icon="Refresh" @click="resetDeptQuery">重置</el-button>
              </el-form-item>
            </el-form>
          </div>
          <div class="md-action-box">
            <el-button type="primary" :icon="Plus" @click="openDeptCreate">新增</el-button>
            <el-button :icon="Refresh" @click="refreshDeptPage">刷新</el-button>
          </div>
          <div class="md-detail-box">
            <div class="md-table-wrap">
              <el-table
                ref="deptTableRef"
                v-loading="deptLoading"
                :data="deptRows"
                border
                height="100%"
                class="md-table detail-table"
                :row-class-name="deptRowClassName"
                @selection-change="onDeptSelectionChange"
                @row-dblclick="onDeptRowDblclick"
              >
                <el-table-column type="selection" width="48" align="center" header-align="center" />
                <el-table-column type="index" label="序号" width="64" align="center" header-align="center" :index="deptIndex" />
                <el-table-column prop="deptCode" label="科室编码" min-width="110" sortable header-align="center" show-overflow-tooltip />
                <el-table-column prop="deptName" label="科室名称" min-width="140" sortable header-align="center" show-overflow-tooltip />
                <el-table-column prop="parentName" label="上级科室" min-width="140" sortable header-align="center" show-overflow-tooltip />
                <el-table-column prop="campusName" label="所属院区" min-width="140" sortable header-align="center" show-overflow-tooltip />
                <el-table-column prop="location" label="位置" min-width="120" sortable header-align="center" show-overflow-tooltip />
                <el-table-column prop="contactName" label="责任人" min-width="100" sortable header-align="center" />
                <el-table-column prop="contactPhone" label="责任人电话" min-width="120" sortable header-align="center" />
                <el-table-column prop="deptPhone" label="科室电话" min-width="120" sortable header-align="center" />
                <el-table-column prop="isActive" label="是否启用" width="100" align="center" header-align="center">
                  <template #default="{ row }">{{ row.isActive === 1 || row.isActive === true ? '是' : '否' }}</template>
                </el-table-column>
                <el-table-column label="操作" width="140" fixed="right" align="center" header-align="center">
                  <template #default="{ row }">
                    <div class="org-ops">
                      <el-button class="org-ops-btn" type="success" plain size="small" @click="openDeptEdit(row)">修改</el-button>
                      <el-button class="org-ops-btn" type="danger" plain size="small" @click="deleteDeptRow(row)">删除</el-button>
                    </div>
                  </template>
                </el-table-column>
              </el-table>
            </div>
            <div class="md-pager detail-pager">
              <el-pagination
                v-model:current-page="deptPage"
                v-model:page-size="deptPageSize"
                :total="deptTotal"
                :page-sizes="[10, 20, 50]"
                layout="total, sizes, prev, pager, next"
                background
                @current-change="loadDeptPage"
                @size-change="onDeptPageSizeChange"
              />
            </div>
          </div>
        </div>
        <el-drawer
          v-model="deptDrawerVisible"
          direction="rtl"
          size="560px"
          :modal="true"
          :show-close="false"
          :append-to="deptPanelRef || 'body'"
          :lock-scroll="false"
          :close-on-click-modal="false"
          modal-class="org-drawer-modal"
          destroy-on-close
          @closed="resetDeptForm"
        >
          <template #header>
            <div class="org-drawer-header">
              <span class="org-drawer-title">{{ deptDialogMode === 'edit' ? '修改科室信息' : '新增科室信息' }}</span>
              <el-button type="danger" size="small" @click="deptDrawerVisible = false">关闭</el-button>
            </div>
          </template>
          <el-form ref="deptFormRef" :model="deptForm" :rules="deptRules" label-width="110px">
            <el-form-item label="科室编码" prop="deptCode">
              <el-input v-model="deptForm.deptCode" maxlength="32" placeholder="如 OR01" />
            </el-form-item>
            <el-form-item label="科室名称" prop="deptName">
              <el-input v-model="deptForm.deptName" maxlength="64" placeholder="请输入科室名称" />
            </el-form-item>
            <el-form-item label="上级科室" prop="parentId">
              <el-select v-model="deptForm.parentId" clearable filterable placeholder="无则留空" style="width: 100%">
                <el-option
                  v-for="d in deptParentOptions"
                  :key="d.id"
                  :label="`${d.deptCode}|${d.deptName}`"
                  :value="d.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="所属院区" prop="campusId">
              <el-select v-model="deptForm.campusId" clearable filterable placeholder="请选择院区" style="width: 100%">
                <el-option
                  v-for="c in mdCampusOptions"
                  :key="c.id"
                  :label="`${c.campusCode} ${c.campusName}`"
                  :value="c.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="位置" prop="location">
              <el-input v-model="deptForm.location" maxlength="200" placeholder="选填" />
            </el-form-item>
            <el-form-item label="责任人" prop="contactName">
              <el-input v-model="deptForm.contactName" maxlength="64" placeholder="选填" />
            </el-form-item>
            <el-form-item label="责任人电话" prop="contactPhone">
              <el-input v-model="deptForm.contactPhone" maxlength="32" placeholder="选填" />
            </el-form-item>
            <el-form-item label="科室电话" prop="deptPhone">
              <el-input v-model="deptForm.deptPhone" maxlength="32" placeholder="选填" />
            </el-form-item>
            <el-form-item label="是否启用" prop="isActive">
              <el-switch v-model="deptForm.isActive" :active-value="1" :inactive-value="0" />
            </el-form-item>
            <el-form-item label="备注" prop="remark">
              <el-input v-model="deptForm.remark" type="textarea" :rows="2" maxlength="500" placeholder="选填" />
            </el-form-item>
          </el-form>
          <template #footer>
            <div class="drawer-footer">
              <el-button @click="deptDrawerVisible = false">取消</el-button>
              <el-button type="primary" :loading="deptSaving" @click="submitDeptForm">确定</el-button>
            </div>
          </template>
        </el-drawer>
      </div>
    </template>

    <!-- 供应商维护（布局对齐常规回收） -->
    <template v-else-if="active === 'vendors'">
      <div ref="vendorPanelRef" class="org-panel tpl-panel">
        <div class="md-search-box">
          <el-form :inline="true" class="md-search-form" @submit.prevent="searchVendorPage">
            <el-form-item label="关键字">
              <el-input
                v-model="vendorKeyword"
                clearable
                placeholder="搜索供应商编码 / 名称 / 简码"
                class="md-search-input"
                @keyup.enter="searchVendorPage"
                @clear="searchVendorPage"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchVendorPage">搜索</el-button>
              <el-button :icon="Refresh" @click="resetVendorQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="md-action-box">
          <el-button type="primary" :icon="Plus" @click="openVendorCreate">新增</el-button>
          <el-button :icon="Refresh" @click="loadVendorPage">刷新</el-button>
        </div>
        <div class="md-detail-box">
          <div class="md-table-wrap">
            <el-table
              ref="vendorTableRef"
              v-loading="vendorLoading"
              :data="vendorRows"
              border
              height="100%"
              class="md-table detail-table"
              :row-class-name="vendorRowClassName"
              @selection-change="onVendorSelectionChange"
              @row-dblclick="onVendorRowDblclick"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" />
              <el-table-column type="index" label="序号" width="64" align="center" header-align="center" :index="vendorIndex" />
              <el-table-column prop="vendorCode" label="供应商编码" min-width="120" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="vendorName" label="供应商名称" min-width="140" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="shortCode" label="简码" min-width="90" header-align="center" show-overflow-tooltip />
              <el-table-column prop="socialCreditCode" label="统一社会信用代码" min-width="160" header-align="center" show-overflow-tooltip />
              <el-table-column prop="legalPerson" label="法人" min-width="90" header-align="center" show-overflow-tooltip />
              <el-table-column prop="salesman" label="业务员" min-width="90" header-align="center" show-overflow-tooltip />
              <el-table-column prop="contactPhone" label="联系电话" min-width="120" header-align="center" show-overflow-tooltip />
              <el-table-column prop="companyAddress" label="公司地址" min-width="160" header-align="center" show-overflow-tooltip />
              <el-table-column prop="email" label="邮箱" min-width="140" header-align="center" show-overflow-tooltip />
              <el-table-column label="供应商类型" min-width="200" header-align="center" show-overflow-tooltip>
                <template #default="{ row }">{{ formatVendorTypes(row.vendorTypes) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="140" fixed="right" align="center" header-align="center">
                <template #default="{ row }">
                  <div class="org-ops">
                    <el-button class="org-ops-btn" type="success" plain size="small" @click="openVendorEdit(row)">修改</el-button>
                    <el-button class="org-ops-btn" type="danger" plain size="small" @click="deleteVendorRow(row)">删除</el-button>
                  </div>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="md-pager detail-pager">
            <el-pagination
              v-model:current-page="vendorPage"
              v-model:page-size="vendorPageSize"
              :total="vendorTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadVendorPage"
              @size-change="onVendorPageSizeChange"
            />
          </div>
        </div>
        <el-drawer
          v-model="vendorDrawerVisible"
          direction="rtl"
          size="520px"
          :modal="true"
          :show-close="false"
          :append-to="vendorPanelRef || 'body'"
          :lock-scroll="false"
          :close-on-click-modal="false"
          modal-class="org-drawer-modal"
          destroy-on-close
          @closed="resetVendorForm"
        >
          <template #header>
            <div class="org-drawer-header">
              <span class="org-drawer-title">{{ vendorDialogMode === 'edit' ? '修改供应商信息' : '新增供应商信息' }}</span>
              <el-button type="danger" size="small" @click="vendorDrawerVisible = false">关闭</el-button>
            </div>
          </template>
          <el-tabs v-model="vendorFormTab" class="staff-form-tabs">
            <el-tab-pane label="基础信息" name="basic" />
            <el-tab-pane label="证件信息" name="cert" />
          </el-tabs>
          <el-form ref="vendorFormRef" class="staff-form-grid" :model="vendorForm" :rules="vendorRules" label-width="108px">
            <div v-show="vendorFormTab === 'basic'" class="vendor-form-grid">
              <el-form-item v-if="isPlatformAdmin" class="vendor-form-span-2" label="组织机构" prop="orgId">
                <el-select v-model="vendorForm.orgId" filterable placeholder="请选择组织机构" style="width: 100%">
                  <el-option v-for="o in orgOptions" :key="o.id" :label="`${o.campusCode}|${o.campusName}`" :value="o.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="供应商编码" prop="vendorCode">
                <el-input
                  v-model="vendorForm.vendorCode"
                  maxlength="64"
                  :disabled="vendorDialogMode === 'edit'"
                  :placeholder="vendorDialogMode === 'edit' ? '' : '新增留空则自动生成 G000001'"
                />
              </el-form-item>
              <el-form-item label="供应商名称" prop="vendorName">
                <el-input v-model="vendorForm.vendorName" maxlength="200" placeholder="请输入供应商名称" @input="onVendorNameInput" />
              </el-form-item>
              <el-form-item label="简码" prop="shortCode">
                <el-input v-model="vendorForm.shortCode" maxlength="64" placeholder="根据名称自动生成" />
              </el-form-item>
              <el-form-item label="注册资金" prop="registeredCapital">
                <el-input v-model="vendorForm.registeredCapital" maxlength="64" placeholder="选填" />
              </el-form-item>
              <el-form-item label="公司负责人" prop="companyPrincipal">
                <el-input v-model="vendorForm.companyPrincipal" maxlength="64" placeholder="选填" />
              </el-form-item>
              <el-form-item label="业务员" prop="salesman">
                <el-input v-model="vendorForm.salesman" maxlength="64" placeholder="选填" />
              </el-form-item>
              <el-form-item label="联系电话" prop="contactPhone">
                <el-input v-model="vendorForm.contactPhone" maxlength="32" placeholder="选填" />
              </el-form-item>
              <el-form-item label="传真" prop="fax">
                <el-input v-model="vendorForm.fax" maxlength="64" placeholder="选填" />
              </el-form-item>
              <el-form-item label="邮箱" prop="email">
                <el-input v-model="vendorForm.email" maxlength="128" placeholder="选填" />
              </el-form-item>
              <el-form-item label="网址" prop="website">
                <el-input v-model="vendorForm.website" maxlength="255" placeholder="选填" />
              </el-form-item>
              <el-form-item class="vendor-form-span-2" label="公司地址" prop="companyAddress">
                <el-input v-model="vendorForm.companyAddress" maxlength="255" placeholder="选填" />
              </el-form-item>
              <el-form-item class="vendor-form-span-2" label="经营范围" prop="businessScope">
                <el-input v-model="vendorForm.businessScope" type="textarea" :rows="2" maxlength="500" placeholder="选填" />
              </el-form-item>
              <el-form-item label="启用" prop="isActive">
                <el-switch v-model="vendorForm.isActive" :active-value="1" :inactive-value="0" />
              </el-form-item>
              <el-form-item class="vendor-form-span-2" label="备注" prop="remark">
                <el-input v-model="vendorForm.remark" type="textarea" :rows="2" maxlength="500" placeholder="选填" />
              </el-form-item>
              <el-form-item class="vendor-form-span-2" label="供应商类型" prop="vendorTypes">
                <div class="vendor-type-lights">
                  <button
                    v-for="t in vendorTypeOptions"
                    :key="t.value"
                    type="button"
                    class="vendor-type-light"
                    :class="{ 'is-on': vendorForm.vendorTypes.includes(t.value) }"
                    @click="toggleVendorType(t.value)"
                  >
                    {{ t.label }}
                  </button>
                  <span v-if="!vendorTypeOptions.length" class="hint">请先在系统配置「供应商类型维护」中维护类型</span>
                </div>
              </el-form-item>
            </div>
            <div v-show="vendorFormTab === 'cert'">
              <el-form-item label="统一社会信用代码" prop="socialCreditCode">
                <el-input v-model="vendorForm.socialCreditCode" maxlength="64" placeholder="选填" />
              </el-form-item>
              <el-form-item label="法人" prop="legalPerson">
                <el-input v-model="vendorForm.legalPerson" maxlength="64" placeholder="选填" />
              </el-form-item>
            </div>
          </el-form>
          <template #footer>
            <div class="drawer-footer">
              <el-button @click="vendorDrawerVisible = false">取消</el-button>
              <el-button type="primary" :loading="vendorSaving" @click="submitVendorForm">确定</el-button>
            </div>
          </template>
        </el-drawer>
      </div>
    </template>

    <!-- 器械包档案（布局对齐常规回收） -->
    <template v-else-if="active === 'templates'">
      <div ref="tplPanelRef" class="org-panel tpl-panel">
        <div class="md-search-box">
          <el-form :inline="true" class="md-search-form" @submit.prevent="searchTplPage">
            <el-form-item label="关键字">
              <el-input
                v-model="tplKeyword"
                clearable
                placeholder="搜索包编码 / 名称 / 简码"
                class="md-search-input"
                @keyup.enter="searchTplPage"
                @clear="searchTplPage"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchTplPage">搜索</el-button>
              <el-button :icon="Refresh" @click="resetTplQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="md-action-box">
          <el-button type="primary" :icon="Plus" @click="openTplCreate">新增</el-button>
          <el-button :icon="Refresh" @click="loadTplPage">刷新</el-button>
        </div>
        <div class="md-detail-box">
          <div class="md-table-wrap">
            <el-table
              ref="tplTableRef"
              v-loading="tplLoading"
              :data="tplRows"
              border
              height="100%"
              class="md-table detail-table"
              :row-class-name="tplRowClassName"
              @selection-change="onTplSelectionChange"
              @row-dblclick="onTplRowDblclick"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" />
              <el-table-column type="index" label="序号" width="64" align="center" header-align="center" :index="tplIndex" />
              <el-table-column prop="ownerDeptName" label="科室" min-width="120" header-align="center" show-overflow-tooltip />
              <el-table-column prop="templateCode" label="包编码" min-width="120" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="templateName" label="包名称" min-width="140" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="shortCode" label="简码" min-width="90" header-align="center" show-overflow-tooltip />
              <el-table-column label="包类别" min-width="110" header-align="center" show-overflow-tooltip>
                <template #default="{ row }">{{ formatPackCategory(row.packCategory) }}</template>
              </el-table-column>
              <el-table-column prop="shelfLifeDays" label="有效期(天)" width="100" align="center" header-align="center" />
              <el-table-column prop="basketLoadQty" label="一篮装量" width="90" align="center" header-align="center" />
              <el-table-column label="需入库" width="80" align="center" header-align="center">
                <template #default="{ row }">{{ row.needStore === 0 ? '否' : '是' }}</template>
              </el-table-column>
              <el-table-column label="图片" width="80" align="center" header-align="center">
                <template #default="{ row }">
                  <el-button link type="primary" @click="previewTplPackImages(row)">预览</el-button>
                </template>
              </el-table-column>
              <el-table-column label="启用" width="80" align="center" header-align="center">
                <template #default="{ row }">
                  <el-icon v-if="row.isActive !== 0" class="tpl-enable-icon is-yes" title="是"><CircleCheck /></el-icon>
                  <el-icon v-else class="tpl-enable-icon is-no" title="否"><CircleClose /></el-icon>
                </template>
              </el-table-column>
              <el-table-column prop="remark" label="备注" min-width="140" header-align="center" show-overflow-tooltip />
              <el-table-column label="操作" width="210" fixed="right" align="center" header-align="center">
                <template #default="{ row }">
                  <div class="org-ops">
                    <el-button class="org-ops-btn" type="success" plain size="small" @click="openTplEdit(row)">修改</el-button>
                    <el-button class="org-ops-btn" type="danger" plain size="small" @click="deleteTplRow(row)">删除</el-button>
                    <el-button class="org-ops-btn" type="primary" plain size="small" @click="openTplBarcode(row)">打码</el-button>
                  </div>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="md-pager detail-pager">
            <el-pagination
              v-model:current-page="tplPage"
              v-model:page-size="tplPageSize"
              :total="tplTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadTplPage"
              @size-change="onTplPageSizeChange"
            />
          </div>
        </div>
        <el-dialog
          v-model="tplDrawerVisible"
          destroy-on-close
          :show-close="false"
          :append-to-body="false"
          :append-to="tplPanelRef || 'body'"
          :close-on-click-modal="false"
          modal-class="tpl-dialog-modal"
          class="tpl-item-dialog"
          @closed="resetTplForm"
        >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">{{ tplDialogMode === 'edit' ? '修改器械包信息' : '新增器械包信息' }}</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="tplDrawerVisible = false">关闭</button>
            </div>
          </template>
          <div class="add-dialog-main">
            <div class="add-search-box">
              <el-form
                ref="tplFormRef"
                :inline="true"
                :model="tplForm"
                :rules="tplRules"
                label-width="84px"
                class="add-form-grid"
                @submit.prevent
              >
                <el-form-item label="包编码" prop="templateCode">
                  <el-input
                    v-model="tplForm.templateCode"
                    maxlength="64"
                    class="add-field"
                    :disabled="tplDialogMode === 'edit'"
                    :placeholder="tplDialogMode === 'edit' ? '' : '留空自动生成'"
                  />
                </el-form-item>
                <el-form-item label="包名称" prop="templateName">
                  <el-input
                    v-model="tplForm.templateName"
                    maxlength="200"
                    class="add-field"
                    placeholder="请输入包名称"
                    @input="onTplNameInput"
                  />
                </el-form-item>
                <el-form-item label="科室" prop="ownerDeptId">
                  <el-select
                    v-model="tplForm.ownerDeptId"
                    filterable
                    clearable
                    placeholder="请选择科室"
                    class="add-field"
                  >
                    <el-option
                      v-for="d in tplDeptOptions"
                      :key="d.id"
                      :label="d.deptName"
                      :value="d.id"
                    />
                  </el-select>
                </el-form-item>
                <el-form-item label="简码" prop="shortCode">
                  <el-input v-model="tplForm.shortCode" maxlength="64" class="add-field" placeholder="根据名称自动生成" />
                </el-form-item>
                <el-form-item label="包类别" prop="packCategory">
                  <el-select v-model="tplForm.packCategory" placeholder="请选择包类别" class="add-field">
                    <el-option v-for="c in packCategoryOptions" :key="c.value" :label="c.label" :value="c.value" />
                  </el-select>
                </el-form-item>
                <el-form-item label="有效期" prop="shelfLifeDays">
                  <el-input-number v-model="tplForm.shelfLifeDays" :min="0" :max="9999" controls-position="right" class="add-field-num" />
                </el-form-item>
                <el-form-item label="一篮装量" prop="basketLoadQty">
                  <el-input-number v-model="tplForm.basketLoadQty" :min="0" :max="9999" controls-position="right" class="add-field-num" />
                </el-form-item>
                <el-form-item label="安全库存" prop="safetyStockQty">
                  <el-input-number v-model="tplForm.safetyStockQty" :min="0" :max="9999" controls-position="right" class="add-field-num" />
                </el-form-item>
                <el-form-item label="灭菌方式" prop="sterMethod">
                  <el-select v-model="tplForm.sterMethod" placeholder="请选择" class="add-field">
                    <el-option label="常温" value="normal" />
                    <el-option label="高温" value="high" />
                    <el-option label="低温" value="low" />
                  </el-select>
                </el-form-item>
                <el-form-item label="是否启用" prop="isActive">
                  <el-switch v-model="tplForm.isActive" :active-value="1" :inactive-value="0" />
                </el-form-item>
                <el-form-item label="备注" prop="remark" class="add-form-remark">
                  <el-input v-model="tplForm.remark" clearable maxlength="500" placeholder="备注" class="add-field-remark" />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" plain :icon="Upload" @click="openTplPackImages">上传</el-button>
                </el-form-item>
              </el-form>
            </div>

            <div class="add-action-box">
              <el-button type="primary" :icon="Plus" @click="openTplPickInstruments">新增</el-button>
              <el-form :inline="true" label-width="72px" class="add-form-grid tpl-flow-form" @submit.prevent>
                <el-form-item label="需清洗">
                  <el-switch v-model="tplForm.needWash" :active-value="1" :inactive-value="0" />
                </el-form-item>
                <el-form-item label="清洗方式">
                  <el-select v-model="tplForm.washMode" class="add-field">
                    <el-option label="打散" value="scatter" />
                    <el-option label="整篮" value="whole_basket" />
                  </el-select>
                </el-form-item>
                <el-form-item label="需包装">
                  <el-switch v-model="tplForm.needPack" :active-value="1" :inactive-value="0" />
                </el-form-item>
                <el-form-item label="需入库">
                  <el-switch v-model="tplForm.needStore" :active-value="1" :inactive-value="0" />
                </el-form-item>
                <el-form-item label="需回收">
                  <el-switch v-model="tplForm.needRecycle" :active-value="1" :inactive-value="0" />
                </el-form-item>
                <el-form-item label="植入物">
                  <el-switch v-model="tplForm.isImplant" :active-value="1" :inactive-value="0" />
                </el-form-item>
              </el-form>
            </div>

            <div class="add-dialog-table-wrap">
              <el-table
                :data="tplDraftItems"
                border
                height="100%"
                class="detail-table tpl-draft-table"
                @selection-change="onTplDraftSelectionChange"
              >
                <el-table-column type="selection" width="48" align="center" header-align="center" />
                <el-table-column type="index" label="序号" width="64" align="center" />
                <el-table-column prop="instrumentCode" label="产品编码" min-width="120" show-overflow-tooltip />
                <el-table-column prop="instrumentName" label="产品名称" min-width="140" show-overflow-tooltip />
                <el-table-column prop="spec" label="规格" min-width="100" show-overflow-tooltip />
                <el-table-column prop="model" label="型号" min-width="100" show-overflow-tooltip />
                <el-table-column prop="unitName" label="单位" width="80" align="center" show-overflow-tooltip />
                <el-table-column label="数量" width="110" align="center">
                  <template #default="{ row }">
                    <el-input-number
                      v-model="row.qty"
                      :min="1"
                      :max="9999"
                      :controls="true"
                      controls-position="right"
                      size="small"
                      style="width: 96px"
                    />
                  </template>
                </el-table-column>
                <el-table-column label="单价" width="90" align="right" header-align="center" show-overflow-tooltip>
                  <template #default="{ row }">{{ formatInstrumentCostPrice(row.unitPrice ?? row.costPrice) }}</template>
                </el-table-column>
                <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" show-overflow-tooltip />
                <el-table-column prop="barcode" label="器械条码" min-width="120" show-overflow-tooltip />
                <el-table-column label="图片" width="80" align="center" header-align="center">
                  <template #default="{ row }">
                    <el-button link type="primary" @click="previewInstrumentImages(row)">预览</el-button>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="90" align="center" header-align="center" fixed="right">
                  <template #default="{ $index }">
                    <el-button type="danger" link size="small" @click="removeTplDraftItem($index)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </div>
          <template #footer>
            <div class="add-dialog-ft">
              <el-button @click="tplDrawerVisible = false">取消</el-button>
              <el-button type="primary" :loading="tplSaving" @click="submitTplForm">保存</el-button>
            </div>
          </template>
        </el-dialog>

        <el-dialog
          v-model="tplPackImageVisible"
          destroy-on-close
          :show-close="false"
          :append-to-body="false"
          :append-to="tplPanelRef || 'body'"
          :close-on-click-modal="false"
          modal-class="tpl-dialog-modal"
          class="tpl-item-dialog tpl-pack-image-dialog"
        >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">上传包图片{{ tplForm.templateName ? ` — ${tplForm.templateName}` : '' }}</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="tplPackImageVisible = false">关闭</button>
            </div>
          </template>
          <div class="tpl-pack-image-main">
            <div class="device-ext-toolbar">
              <el-upload
                :auto-upload="false"
                :show-file-list="false"
                accept=".jpg,.jpeg,.png,.webp,.gif"
                :on-change="onTplPackImageChange"
              >
                <el-button type="primary" plain>上传图片</el-button>
              </el-upload>
              <span class="hint">支持 jpg/png，单张不超过 3MB</span>
            </div>
            <div v-if="tplPackImageList.length" class="device-image-grid">
              <div v-for="(img, idx) in tplPackImageList" :key="`${img.name}-${idx}`" class="device-image-item">
                <img :src="img.dataUrl" :alt="img.name" />
                <div class="device-image-meta">
                  <span :title="img.name">{{ img.name }}</span>
                  <el-button link type="danger" @click="removeTplPackImage(idx)">删除</el-button>
                </div>
              </div>
            </div>
            <el-empty v-else description="暂无包图片" :image-size="72" />
          </div>
          <template #footer>
            <div class="add-dialog-ft">
              <el-button type="primary" @click="tplPackImageVisible = false">确定</el-button>
            </div>
          </template>
        </el-dialog>

        <!-- 包编码一维码预览 -->
        <el-dialog
          v-model="tplBarcodeVisible"
          width="420px"
          destroy-on-close
          :show-close="false"
          :append-to-body="false"
          :append-to="tplPanelRef || 'body'"
          :close-on-click-modal="false"
          modal-class="tpl-barcode-dialog-modal"
          class="tpl-barcode-dialog"
          @opened="renderTplBarcode"
          @closed="resetTplBarcode"
        >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">打码预览</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="tplBarcodeVisible = false">关闭</button>
            </div>
          </template>
          <div class="tpl-barcode-body">
            <div class="tpl-barcode-meta">
              <div><span class="tpl-barcode-label">包编码</span>{{ tplBarcodeRow?.templateCode || '-' }}</div>
              <div><span class="tpl-barcode-label">包名称</span>{{ tplBarcodeRow?.templateName || '-' }}</div>
            </div>
            <div class="tpl-barcode-canvas-wrap">
              <svg ref="tplBarcodeSvgRef" class="tpl-barcode-svg" />
            </div>
            <div v-if="tplBarcodeError" class="tpl-barcode-error">{{ tplBarcodeError }}</div>
          </div>
          <template #footer>
            <div class="add-dialog-ft">
              <el-button @click="tplBarcodeVisible = false">关闭</el-button>
              <el-button type="primary" :disabled="!!tplBarcodeError" @click="printTplBarcode">打印</el-button>
            </div>
          </template>
        </el-dialog>

        <!-- 从器械基础档案选择产品加入明细 -->
        <el-dialog
          v-model="tplPickVisible"
          destroy-on-close
          :show-close="false"
          :append-to-body="false"
          :append-to="tplPanelRef || 'body'"
          :close-on-click-modal="false"
          modal-class="tpl-pick-dialog-modal"
          class="tpl-item-dialog tpl-pick-dialog"
          @opened="onTplPickOpened"
          @closed="resetTplPick"
        >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">选择器械产品</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="tplPickVisible = false">关闭</button>
            </div>
          </template>
          <div class="add-dialog-main">
            <div class="add-search-box">
              <el-form :inline="true" label-width="84px" class="add-form-grid" @submit.prevent="searchTplPickPage">
                <el-form-item label="产品名称">
                  <el-input
                    v-model="tplPickQuery.instrumentName"
                    clearable
                    placeholder="产品名称"
                    class="add-field"
                    @keyup.enter="searchTplPickPage"
                  />
                </el-form-item>
                <el-form-item label="生产厂家">
                  <el-input
                    v-model="tplPickQuery.manufacturerName"
                    clearable
                    placeholder="生产厂家"
                    class="add-field"
                    @keyup.enter="searchTplPickPage"
                  />
                </el-form-item>
                <el-form-item label="器械条码">
                  <el-input
                    v-model="tplPickQuery.barcode"
                    clearable
                    placeholder="器械条码"
                    class="add-field"
                    @keyup.enter="searchTplPickPage"
                  />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" :icon="Search" @click="searchTplPickPage">搜索</el-button>
                  <el-button :icon="Refresh" @click="resetTplPickQuery">重置</el-button>
                </el-form-item>
              </el-form>
            </div>
            <div class="add-dialog-table-wrap">
              <el-table
                ref="tplPickTableRef"
                v-loading="tplPickLoading"
                :data="tplPickRows"
                border
                height="100%"
                class="detail-table"
                @selection-change="onTplPickSelectionChange"
              >
                <el-table-column type="selection" width="48" align="center" header-align="center" />
                <el-table-column type="index" label="序号" width="64" align="center" :index="tplPickIndex" />
                <el-table-column prop="instrumentCode" label="产品编码" min-width="120" show-overflow-tooltip />
                <el-table-column prop="instrumentName" label="产品名称" min-width="140" show-overflow-tooltip />
                <el-table-column prop="spec" label="规格" min-width="100" show-overflow-tooltip />
                <el-table-column prop="model" label="型号" min-width="100" show-overflow-tooltip />
                <el-table-column prop="unitName" label="单位" width="80" align="center" show-overflow-tooltip />
                <el-table-column label="单价" width="90" align="right" header-align="center" show-overflow-tooltip>
                  <template #default="{ row }">{{ formatInstrumentCostPrice(row.costPrice) }}</template>
                </el-table-column>
                <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" show-overflow-tooltip />
                <el-table-column prop="barcode" label="器械条码" min-width="120" show-overflow-tooltip />
              </el-table>
            </div>
            <div class="tpl-pick-pager">
              <el-pagination
                :current-page="tplPickPage"
                :page-size="tplPickPageSize"
                :total="tplPickTotal"
                :page-sizes="[10, 20, 50]"
                layout="total, sizes, prev, pager, next"
                background
                @current-change="onTplPickPageChange"
                @size-change="onTplPickPageSizeChange"
              />
            </div>
          </div>
          <template #footer>
            <div class="add-dialog-ft">
              <el-button @click="tplPickVisible = false">取消</el-button>
              <el-button type="primary" :disabled="!tplPickSelected.length" @click="confirmTplPick">确定</el-button>
            </div>
          </template>
        </el-dialog>
      </div>
    </template>

    <!-- 器械基础档案（布局对齐常规回收） -->
    <template v-else-if="active === 'instruments'">
      <div ref="instrumentPanelRef" class="org-panel tpl-panel">
        <div class="md-search-box">
          <el-form :inline="true" class="md-search-form" @submit.prevent="searchInstrumentPage">
            <el-form-item label="关键字">
              <el-input
                v-model="instrumentKeyword"
                clearable
                placeholder="搜索产品编码 / 名称 / 简码"
                class="md-search-input"
                @keyup.enter="searchInstrumentPage"
                @clear="searchInstrumentPage"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchInstrumentPage">搜索</el-button>
              <el-button :icon="Refresh" @click="resetInstrumentQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="md-action-box">
          <el-button type="primary" :icon="Plus" @click="openInstrumentCreate">新增</el-button>
          <el-button type="primary" plain :icon="Upload" @click="openInstrumentImport">导入</el-button>
          <el-button :icon="Refresh" @click="loadInstrumentPage">刷新</el-button>
        </div>
        <el-dialog
          v-model="instrumentImportVisible"
          title="器械导入"
          width="920px"
          class="org-auth-dialog staff-import-dialog"
          append-to-body
          destroy-on-close
          :show-close="false"
          :close-on-click-modal="false"
        >
          <div class="staff-import-toolbar">
            <el-button type="primary" :icon="Download" @click="downloadInstrumentImportTemplate">下载模板</el-button>
            <el-upload
              :auto-upload="false"
              :show-file-list="false"
              accept=".xls,.xlsx,.csv,text/csv,.txt,application/vnd.ms-excel"
              :on-change="onInstrumentImportFileChange"
            >
              <el-button type="primary" plain :icon="Document">选择文件</el-button>
            </el-upload>
            <el-button type="primary" plain :icon="Search" :disabled="!instrumentImportFile" @click="parseInstrumentImportFile">解析</el-button>
            <el-button type="success" :icon="Upload" :loading="instrumentImportSaving" :disabled="!instrumentImportRows.length || instrumentImportSaving" @click="submitInstrumentImport">导入</el-button>
            <span v-if="instrumentImportFileName" class="staff-import-file">{{ instrumentImportFileName }}</span>
          </div>
          <div v-if="instrumentImportSaving" class="staff-import-progress">
            <el-progress
              :percentage="instrumentImportProgress"
              :stroke-width="14"
              striped
              striped-flow
              status="success"
            />
            <div class="staff-import-progress-text">正在导入 {{ instrumentImportDone }}/{{ instrumentImportTotal }}…</div>
          </div>
          <el-table :data="instrumentImportRows" border height="360" class="md-table" empty-text="请先选择文件并点击解析">
            <el-table-column type="index" label="序号" width="56" />
            <el-table-column prop="instrumentCode" label="产品编码" min-width="100" show-overflow-tooltip />
            <el-table-column prop="instrumentName" label="产品名称" min-width="110" show-overflow-tooltip />
            <el-table-column prop="aliasName" label="通用名称" min-width="90" show-overflow-tooltip />
            <el-table-column prop="englishName" label="英文名称" min-width="110" show-overflow-tooltip />
            <el-table-column prop="brandName" label="品牌" min-width="90" show-overflow-tooltip />
            <el-table-column prop="spec" label="规格" min-width="80" show-overflow-tooltip />
            <el-table-column prop="model" label="型号" min-width="80" show-overflow-tooltip />
            <el-table-column prop="udi" label="UDI" min-width="110" show-overflow-tooltip />
            <el-table-column prop="manufacturerName" label="生产厂家" min-width="110" show-overflow-tooltip />
            <el-table-column prop="vendorName" label="供应商" min-width="110" show-overflow-tooltip />
            <el-table-column prop="registerNo" label="注册证号" min-width="110" show-overflow-tooltip />
            <el-table-column prop="registerValidUntil" label="注册证有效期" min-width="120" show-overflow-tooltip />
            <el-table-column prop="packRequirement" label="包装要求" min-width="110" show-overflow-tooltip />
            <el-table-column label="校验" min-width="150" fixed="right" align="center" header-align="center" show-overflow-tooltip>
              <template #default="{ row }">
                <span :class="row.error ? 'staff-import-fail' : 'staff-import-ok'">
                  {{ row.error || '通过' }}
                </span>
              </template>
            </el-table-column>
          </el-table>
          <template #footer>
            <div class="auth-footer">
              <el-button :disabled="instrumentImportSaving" @click="instrumentImportVisible = false">关闭</el-button>
            </div>
          </template>
        </el-dialog>
        <div class="md-detail-box">
          <div class="md-table-wrap">
            <el-table
              ref="instrumentTableRef"
              v-loading="instrumentLoading"
              :data="instrumentRows"
              border
              height="100%"
              class="md-table detail-table"
              :row-class-name="instrumentRowClassName"
              @selection-change="onInstrumentSelectionChange"
              @row-dblclick="onInstrumentRowDblclick"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" />
              <el-table-column label="预览" width="72" align="center" header-align="center" fixed="left">
                <template #default="{ row }">
                  <el-button link type="primary" @click="previewInstrumentImages(row)">预览</el-button>
                </template>
              </el-table-column>
              <el-table-column type="index" label="序号" width="64" align="center" header-align="center" :index="instrumentIndex" />
              <el-table-column prop="instrumentCode" label="产品编码" min-width="120" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="instrumentName" label="产品名称" min-width="140" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="shortCode" label="简码" min-width="90" header-align="center" show-overflow-tooltip />
              <el-table-column prop="spec" label="规格" min-width="100" header-align="center" show-overflow-tooltip />
              <el-table-column prop="model" label="型号" min-width="100" header-align="center" show-overflow-tooltip />
              <el-table-column prop="unitName" label="单位" min-width="80" header-align="center" show-overflow-tooltip />
              <el-table-column label="单价" min-width="90" align="right" header-align="center" show-overflow-tooltip>
                <template #default="{ row }">{{ formatInstrumentCostPrice(row.costPrice) }}</template>
              </el-table-column>
              <el-table-column prop="registerNo" label="注册证号" min-width="140" header-align="center" show-overflow-tooltip />
              <el-table-column label="注册证有效期" min-width="120" header-align="center" show-overflow-tooltip>
                <template #default="{ row }">{{ formatInstrumentDate(row.registerValidUntil) }}</template>
              </el-table-column>
              <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" header-align="center" show-overflow-tooltip />
              <el-table-column prop="vendorName" label="供应商" min-width="120" header-align="center" show-overflow-tooltip />
              <el-table-column prop="currentStatus" label="当前状态" min-width="90" header-align="center" show-overflow-tooltip />
              <el-table-column prop="barcode" label="器械条码" min-width="120" header-align="center" show-overflow-tooltip />
              <el-table-column label="启用" width="80" align="center" header-align="center">
                <template #default="{ row }">{{ row.isActive === 0 ? '停用' : '启用' }}</template>
              </el-table-column>
              <el-table-column prop="remark" label="备注" min-width="140" header-align="center" show-overflow-tooltip />
              <el-table-column label="操作" width="200" fixed="right" align="center" header-align="center">
                <template #default="{ row }">
                  <div class="org-ops">
                    <el-button class="org-ops-btn" type="primary" plain size="small" @click="openInstrumentCopy(row)">复制</el-button>
                    <el-button class="org-ops-btn" type="success" plain size="small" @click="openInstrumentEdit(row)">修改</el-button>
                    <el-button class="org-ops-btn" type="danger" plain size="small" @click="deleteInstrumentRow(row)">删除</el-button>
                  </div>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="md-pager detail-pager">
            <el-pagination
              v-model:current-page="instrumentPage"
              v-model:page-size="instrumentPageSize"
              :total="instrumentTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadInstrumentPage"
              @size-change="onInstrumentPageSizeChange"
            />
          </div>
        </div>
        <el-dialog
          v-model="instrumentDrawerVisible"
          width="100%"
          class="org-auth-dialog instrument-dialog"
          :append-to-body="false"
          destroy-on-close
          :show-close="false"
          :lock-scroll="false"
          :close-on-click-modal="false"
          :align-center="false"
          top="0"
          modal-class="org-drawer-modal instrument-dialog-modal"
          @closed="resetInstrumentForm"
        >
          <template #header>
            <div class="org-drawer-header">
              <span class="org-drawer-title">{{ instrumentDialogMode === 'edit' ? '修改器械信息' : '新增器械信息' }}</span>
              <el-button type="danger" size="small" @click="instrumentDrawerVisible = false">关闭</el-button>
            </div>
          </template>
          <div class="instrument-dialog-body">
            <el-tabs v-model="instrumentFormTab" class="staff-form-tabs instrument-dialog-tabs">
              <el-tab-pane label="基础信息" name="basic" />
              <el-tab-pane label="图片" name="images" />
              <el-tab-pane label="附件" name="attachments" />
            </el-tabs>
            <div class="instrument-dialog-scroll">
              <el-form ref="instrumentFormRef" class="staff-form-grid instrument-dialog-form" :model="instrumentForm" :rules="instrumentRules" label-width="96px">
                <div v-show="instrumentFormTab === 'basic'" class="instrument-form-grid">
                  <el-form-item v-if="isPlatformAdmin" class="instrument-form-span-5" label="组织机构" prop="orgId">
                    <el-select
                      v-model="instrumentForm.orgId"
                      filterable
                      placeholder="请选择组织机构"
                      style="width: 100%"
                      @change="onInstrumentOrgChange"
                    >
                      <el-option v-for="o in orgOptions" :key="o.id" :label="`${o.campusCode}|${o.campusName}`" :value="o.id" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="产品编码" prop="instrumentCode">
                    <el-input
                      v-model="instrumentForm.instrumentCode"
                      maxlength="64"
                      :disabled="instrumentDialogMode === 'edit'"
                      :placeholder="instrumentDialogMode === 'edit' ? '' : '请输入产品编码'"
                    />
                  </el-form-item>
                  <el-form-item label="产品名称" prop="instrumentName">
                    <el-input v-model="instrumentForm.instrumentName" maxlength="200" placeholder="请输入产品名称" @input="onInstrumentNameInput" />
                  </el-form-item>
                  <el-form-item label="简码" prop="shortCode">
                    <el-input v-model="instrumentForm.shortCode" maxlength="64" placeholder="自动生成" />
                  </el-form-item>
                  <el-form-item label="通用名称" prop="aliasName">
                    <el-input v-model="instrumentForm.aliasName" maxlength="200" placeholder="选填" />
                  </el-form-item>
                  <el-form-item label="英文名称" prop="englishName">
                    <el-input v-model="instrumentForm.englishName" maxlength="200" placeholder="选填" />
                  </el-form-item>
                  <el-form-item label="单价" prop="costPrice">
                    <el-input-number
                      v-model="instrumentForm.costPrice"
                      :min="0"
                      :precision="4"
                      :controls="false"
                      placeholder="选填"
                      style="width: 100%"
                    />
                  </el-form-item>
                  <el-form-item label="单位" prop="unitId">
                    <el-select v-model="instrumentForm.unitId" filterable clearable placeholder="请选择" style="width: 100%">
                      <el-option v-for="u in instrumentUnitOptions" :key="u.id" :label="u.unitName" :value="u.id" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="规格" prop="spec">
                    <el-input v-model="instrumentForm.spec" maxlength="128" placeholder="选填" />
                  </el-form-item>
                  <el-form-item label="型号" prop="model">
                    <el-input v-model="instrumentForm.model" maxlength="128" placeholder="选填" />
                  </el-form-item>
                  <el-form-item label="UDI" prop="udi">
                    <el-input v-model="instrumentForm.udi" maxlength="128" placeholder="唯一器械标识" />
                  </el-form-item>
                  <el-form-item label="生产厂家" prop="manufacturerId">
                    <el-select v-model="instrumentForm.manufacturerId" filterable clearable placeholder="请选择" style="width: 100%">
                      <el-option v-for="m in instrumentMfrOptions" :key="m.id" :label="m.mfrName" :value="m.id" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="供应商" prop="vendorId">
                    <el-select v-model="instrumentForm.vendorId" filterable clearable placeholder="请选择" style="width: 100%">
                      <el-option v-for="v in instrumentVendorOptions" :key="v.id" :label="v.vendorName" :value="v.id" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="注册证号" prop="registerNo">
                    <el-input v-model="instrumentForm.registerNo" maxlength="128" placeholder="选填" />
                  </el-form-item>
                  <el-form-item label="注册证有效期" prop="registerValidUntil" label-width="108px">
                    <el-date-picker
                      v-model="instrumentForm.registerValidUntil"
                      type="date"
                      value-format="YYYY-MM-DD"
                      placeholder="选填"
                      style="width: 100%"
                    />
                  </el-form-item>
                  <el-form-item label="品牌" prop="brandName">
                    <el-input v-model="instrumentForm.brandName" maxlength="128" placeholder="选填" />
                  </el-form-item>
                  <el-form-item label="材质" prop="materialName">
                    <el-input v-model="instrumentForm.materialName" maxlength="128" placeholder="如 不锈钢" />
                  </el-form-item>
                  <el-form-item label="器械条码" prop="barcode">
                    <el-input v-model="instrumentForm.barcode" maxlength="64" placeholder="选填" />
                  </el-form-item>
                  <el-form-item label="器械分类" prop="instrumentCategory">
                    <el-select v-model="instrumentForm.instrumentCategory" clearable filterable allow-create placeholder="请选择或输入" style="width: 100%">
                      <el-option v-for="o in instrumentCategoryOptions" :key="o" :label="o" :value="o" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="器械类型" prop="instrumentType">
                    <el-select v-model="instrumentForm.instrumentType" clearable filterable allow-create placeholder="请选择或输入" style="width: 100%">
                      <el-option v-for="o in instrumentTypeOptions" :key="o" :label="o" :value="o" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="灭菌方式" prop="sterMethod">
                    <el-select v-model="instrumentForm.sterMethod" clearable placeholder="请选择" style="width: 100%">
                      <el-option v-for="o in instrumentSterMethodOptions" :key="o.value" :label="o.label" :value="o.value" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="清洗方式" prop="washMethod">
                    <el-select v-model="instrumentForm.washMethod" clearable filterable allow-create placeholder="请选择或输入" style="width: 100%">
                      <el-option v-for="o in instrumentWashMethodOptions" :key="o" :label="o" :value="o" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="包装要求" prop="packRequirement">
                    <el-input v-model="instrumentForm.packRequirement" maxlength="255" placeholder="选填" />
                  </el-form-item>
                  <el-form-item label="存放属性" prop="storageAttr">
                    <el-select v-model="instrumentForm.storageAttr" clearable filterable allow-create placeholder="请选择或输入" style="width: 100%">
                      <el-option v-for="o in instrumentStorageAttrOptions" :key="o" :label="o" :value="o" />
                    </el-select>
                  </el-form-item>
                  <el-form-item label="当前状态" prop="currentStatus">
                    <el-select v-model="instrumentForm.currentStatus" placeholder="请选择" style="width: 100%">
                      <el-option v-for="o in instrumentStatusOptions" :key="o" :label="o" :value="o" />
                    </el-select>
                  </el-form-item>
                  <div class="instrument-form-span-5 instrument-switch-row">
                    <el-form-item label="启用" prop="isActive">
                      <el-switch v-model="instrumentForm.isActive" :active-value="1" :inactive-value="0" />
                    </el-form-item>
                    <el-form-item label="高值器械" prop="isHighValue">
                      <el-switch v-model="instrumentForm.isHighValue" :active-value="1" :inactive-value="0" />
                    </el-form-item>
                    <el-form-item label="重点监控器械" prop="isKeyMonitor" label-width="108px">
                      <el-switch v-model="instrumentForm.isKeyMonitor" :active-value="1" :inactive-value="0" />
                    </el-form-item>
                  </div>
                  <el-form-item class="instrument-form-span-5" label="备注" prop="remark">
                    <el-input
                      v-model="instrumentForm.remark"
                      type="textarea"
                      :rows="3"
                      maxlength="500"
                      placeholder="特殊注意事项（如禁止超声清洗、轻拿轻放）"
                    />
                  </el-form-item>
                </div>
                <div v-show="instrumentFormTab === 'images'" class="device-ext-pane">
                  <div class="device-ext-toolbar">
                    <el-upload
                      :auto-upload="false"
                      :show-file-list="false"
                      accept=".jpg,.jpeg,.png,.webp,.gif"
                      :on-change="onInstrumentImageChange"
                    >
                      <el-button type="primary" plain>上传图片</el-button>
                    </el-upload>
                    <span class="hint">支持 jpg/png，单张不超过 3MB</span>
                  </div>
                  <div v-if="instrumentImageList.length" class="device-image-grid">
                    <div v-for="(img, idx) in instrumentImageList" :key="`${img.name}-${idx}`" class="device-image-item">
                      <img :src="img.dataUrl" :alt="img.name" />
                      <div class="device-image-meta">
                        <span :title="img.name">{{ img.name }}</span>
                        <el-button link type="danger" @click="removeInstrumentImage(idx)">删除</el-button>
                      </div>
                    </div>
                  </div>
                  <el-empty v-else description="暂无器械图片" :image-size="72" />
                </div>
                <div v-show="instrumentFormTab === 'attachments'" class="device-ext-pane">
                  <div class="device-ext-toolbar">
                    <el-upload
                      :auto-upload="false"
                      :show-file-list="false"
                      :on-change="onInstrumentAttachmentChange"
                    >
                      <el-button type="primary" plain>上传附件</el-button>
                    </el-upload>
                    <span class="hint">单文件不超过 5MB</span>
                  </div>
                  <el-table v-if="instrumentAttachmentList.length" :data="instrumentAttachmentList" border size="small" class="md-table">
                    <el-table-column prop="name" label="文件名" min-width="180" show-overflow-tooltip />
                    <el-table-column label="操作" width="140" align="center">
                      <template #default="{ row, $index }">
                        <el-button link type="primary" @click="previewInstrumentAttachment(row)">查看</el-button>
                        <el-button link type="danger" @click="removeInstrumentAttachment($index)">删除</el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                  <el-empty v-else description="暂无附件" :image-size="72" />
                </div>
              </el-form>
            </div>
          </div>
          <template #footer>
            <div class="drawer-footer instrument-dialog-footer">
              <el-button @click="instrumentDrawerVisible = false">取消</el-button>
              <el-button type="primary" :loading="instrumentSaving" @click="submitInstrumentForm">确定</el-button>
            </div>
          </template>
        </el-dialog>
      </div>
    </template>

    <!-- 生产厂家维护（布局对齐常规回收） -->
    <template v-else-if="active === 'manufacturers'">
      <div ref="mfrPanelRef" class="org-panel tpl-panel">
        <div class="md-search-box">
          <el-form :inline="true" class="md-search-form" @submit.prevent="searchMfrPage">
            <el-form-item label="关键字">
              <el-input
                v-model="mfrKeyword"
                clearable
                placeholder="搜索生产厂家编码 / 名称 / 简码"
                class="md-search-input"
                @keyup.enter="searchMfrPage"
                @clear="searchMfrPage"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchMfrPage">搜索</el-button>
              <el-button :icon="Refresh" @click="resetMfrQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="md-action-box">
          <el-button type="primary" :icon="Plus" @click="openMfrCreate">新增</el-button>
          <el-button :icon="Refresh" @click="loadMfrPage">刷新</el-button>
        </div>
        <div class="md-detail-box">
          <div class="md-table-wrap">
            <el-table
              ref="mfrTableRef"
              v-loading="mfrLoading"
              :data="mfrRows"
              border
              height="100%"
              class="md-table detail-table"
              :row-class-name="mfrRowClassName"
              @selection-change="onMfrSelectionChange"
              @row-dblclick="onMfrRowDblclick"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" />
              <el-table-column type="index" label="序号" width="64" align="center" header-align="center" :index="mfrIndex" />
              <el-table-column prop="mfrCode" label="生产厂家编码" min-width="120" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="mfrName" label="生产厂家名称" min-width="140" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="shortCode" label="简码" min-width="90" header-align="center" show-overflow-tooltip />
              <el-table-column prop="socialCreditCode" label="统一社会信用代码" min-width="160" header-align="center" show-overflow-tooltip />
              <el-table-column prop="legalPerson" label="法人" min-width="90" header-align="center" show-overflow-tooltip />
              <el-table-column prop="salesman" label="业务员" min-width="90" header-align="center" show-overflow-tooltip />
              <el-table-column prop="contactPhone" label="联系电话" min-width="120" header-align="center" show-overflow-tooltip />
              <el-table-column prop="companyAddress" label="公司地址" min-width="160" header-align="center" show-overflow-tooltip />
              <el-table-column prop="email" label="邮箱" min-width="140" header-align="center" show-overflow-tooltip />
              <el-table-column label="操作" width="140" fixed="right" align="center" header-align="center">
                <template #default="{ row }">
                  <div class="org-ops">
                    <el-button class="org-ops-btn" type="success" plain size="small" @click="openMfrEdit(row)">修改</el-button>
                    <el-button class="org-ops-btn" type="danger" plain size="small" @click="deleteMfrRow(row)">删除</el-button>
                  </div>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="md-pager detail-pager">
            <el-pagination
              v-model:current-page="mfrPage"
              v-model:page-size="mfrPageSize"
              :total="mfrTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadMfrPage"
              @size-change="onMfrPageSizeChange"
            />
          </div>
        </div>
        <el-drawer
          v-model="mfrDrawerVisible"
          direction="rtl"
          size="520px"
          :modal="true"
          :show-close="false"
          :append-to="mfrPanelRef || 'body'"
          :lock-scroll="false"
          :close-on-click-modal="false"
          modal-class="org-drawer-modal"
          destroy-on-close
          @closed="resetMfrForm"
        >
          <template #header>
            <div class="org-drawer-header">
              <span class="org-drawer-title">{{ mfrDialogMode === 'edit' ? '修改生产厂家信息' : '新增生产厂家信息' }}</span>
              <el-button type="danger" size="small" @click="mfrDrawerVisible = false">关闭</el-button>
            </div>
          </template>
          <el-tabs v-model="mfrFormTab" class="staff-form-tabs">
            <el-tab-pane label="基础信息" name="basic" />
            <el-tab-pane label="证件信息" name="cert" />
          </el-tabs>
          <el-form ref="mfrFormRef" class="staff-form-grid" :model="mfrForm" :rules="mfrRules" label-width="128px">
            <div v-show="mfrFormTab === 'basic'">
              <el-form-item v-if="isPlatformAdmin" label="组织机构" prop="orgId">
                <el-select v-model="mfrForm.orgId" filterable placeholder="请选择组织机构" style="width: 100%">
                  <el-option v-for="o in orgOptions" :key="o.id" :label="`${o.campusCode}|${o.campusName}`" :value="o.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="生产厂家编码" prop="mfrCode">
                <el-input
                  v-model="mfrForm.mfrCode"
                  maxlength="64"
                  :disabled="mfrDialogMode === 'edit'"
                  :placeholder="mfrDialogMode === 'edit' ? '' : '新增留空则自动生成 S000001'"
                />
              </el-form-item>
              <el-form-item label="生产厂家名称" prop="mfrName">
                <el-input v-model="mfrForm.mfrName" maxlength="200" placeholder="请输入生产厂家名称" @input="onMfrNameInput" />
              </el-form-item>
              <el-form-item label="简码" prop="shortCode">
                <el-input v-model="mfrForm.shortCode" maxlength="64" placeholder="根据名称自动生成" />
              </el-form-item>
              <el-form-item label="业务员" prop="salesman">
                <el-input v-model="mfrForm.salesman" maxlength="64" placeholder="选填" />
              </el-form-item>
              <el-form-item label="联系电话" prop="contactPhone">
                <el-input v-model="mfrForm.contactPhone" maxlength="32" placeholder="选填" />
              </el-form-item>
              <el-form-item label="公司地址" prop="companyAddress">
                <el-input v-model="mfrForm.companyAddress" maxlength="255" placeholder="选填" />
              </el-form-item>
              <el-form-item label="邮箱" prop="email">
                <el-input v-model="mfrForm.email" maxlength="128" placeholder="选填" />
              </el-form-item>
              <el-form-item label="是否启用" prop="isActive">
                <el-switch v-model="mfrForm.isActive" :active-value="1" :inactive-value="0" />
              </el-form-item>
              <el-form-item label="备注" prop="remark">
                <el-input v-model="mfrForm.remark" type="textarea" :rows="2" maxlength="500" placeholder="选填" />
              </el-form-item>
            </div>
            <div v-show="mfrFormTab === 'cert'">
              <el-form-item label="统一社会信用代码" prop="socialCreditCode">
                <el-input v-model="mfrForm.socialCreditCode" maxlength="64" placeholder="选填" />
              </el-form-item>
              <el-form-item label="法人" prop="legalPerson">
                <el-input v-model="mfrForm.legalPerson" maxlength="64" placeholder="选填" />
              </el-form-item>
            </div>
          </el-form>
          <template #footer>
            <div class="drawer-footer">
              <el-button @click="mfrDrawerVisible = false">取消</el-button>
              <el-button type="primary" :loading="mfrSaving" @click="submitMfrForm">确定</el-button>
            </div>
          </template>
        </el-drawer>
      </div>
    </template>

    <!-- 设备台账：布局对齐常规回收 -->
    <template v-else-if="active === 'devices'">
      <div ref="devicePanelRef" class="org-panel tpl-panel device-ledger">
        <div class="md-search-box">
          <el-form :inline="true" class="md-search-form" @submit.prevent="searchDevicePage">
            <el-form-item label="关键字">
              <el-input
                v-model="deviceKeyword"
                clearable
                placeholder="设备编码 / 名称 / 厂家 / 供应商"
                class="md-search-input"
                @keyup.enter="searchDevicePage"
                @clear="searchDevicePage"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchDevicePage">搜索</el-button>
              <el-button :icon="Refresh" @click="resetDeviceQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="md-action-box">
          <el-button type="primary" @click="openDeviceCreate">新增</el-button>
        </div>
        <div class="md-detail-box">
          <div class="md-table-wrap">
            <el-table
              ref="deviceTableRef"
              v-loading="deviceLoading"
              :data="deviceRows"
              border
              height="100%"
              class="md-table detail-table"
              :row-class-name="deviceRowClassName"
              @selection-change="onDeviceSelectionChange"
              @row-dblclick="onDeviceRowDblclick"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" fixed />
              <el-table-column type="index" label="序号" width="64" align="center" header-align="center" :index="deviceIndex" fixed />
              <el-table-column prop="deviceCode" label="设备编码" min-width="110" sortable show-overflow-tooltip />
              <el-table-column prop="deviceName" label="设备名称" min-width="120" sortable show-overflow-tooltip />
              <el-table-column prop="spec" label="规格" min-width="90" show-overflow-tooltip />
              <el-table-column prop="model" label="型号" min-width="90" show-overflow-tooltip />
              <el-table-column prop="unit" label="单位" width="70" align="center" />
              <el-table-column prop="originalValue" label="原值(元)" width="100" align="right" header-align="center" />
              <el-table-column prop="serialNo" label="序列号(SN)" min-width="110" show-overflow-tooltip />
              <el-table-column prop="deviceType" label="设备类型" min-width="100" show-overflow-tooltip />
              <el-table-column prop="installLocation" label="安装位置" min-width="110" show-overflow-tooltip />
              <el-table-column prop="areaName" label="所在区域" min-width="110" show-overflow-tooltip />
              <el-table-column prop="capabilityParams" label="设备能力参数" min-width="130" show-overflow-tooltip />
              <el-table-column prop="enabledDate" label="启用日期" width="110" align="center" />
              <el-table-column prop="deviceStatus" label="设备状态" width="90" align="center" />
              <el-table-column prop="manufacturerName" label="生产厂家" min-width="120" show-overflow-tooltip />
              <el-table-column prop="vendorName" label="供应商" min-width="120" show-overflow-tooltip />
              <el-table-column prop="brandName" label="品牌" min-width="100" show-overflow-tooltip />
              <el-table-column prop="countryName" label="国别" width="90" show-overflow-tooltip />
              <el-table-column prop="deviceRegNo" label="医疗器械注册证号" min-width="140" show-overflow-tooltip />
              <el-table-column prop="productionDate" label="生产日期" width="110" align="center" />
              <el-table-column prop="operatorName" label="设备操作责任人" min-width="120" show-overflow-tooltip />
              <el-table-column label="操作" width="140" fixed="right" align="center" header-align="center">
                <template #default="{ row }">
                  <el-button type="primary" link size="small" @click="openDeviceEdit(row)">修改</el-button>
                  <el-button type="danger" link size="small" @click="deleteDeviceRow(row)">删除</el-button>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="md-pager detail-pager">
            <el-pagination
              v-model:current-page="devicePage"
              v-model:page-size="devicePageSize"
              :total="deviceTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadDevicePage"
              @size-change="onDevicePageSizeChange"
            />
          </div>
        </div>
        <el-dialog
          v-model="deviceDrawerVisible"
          destroy-on-close
          :show-close="false"
          :append-to-body="false"
          :append-to="devicePanelRef || 'body'"
          :close-on-click-modal="false"
          modal-class="tpl-dialog-modal"
          class="tpl-item-dialog device-item-dialog"
          @closed="resetDeviceForm"
        >
          <template #header>
            <div class="add-dialog-hd">
              <span class="add-dialog-title">{{ deviceDialogMode === 'edit' ? '修改设备信息' : '新增设备信息' }}</span>
              <button type="button" class="add-dialog-close" title="关闭" @click="deviceDrawerVisible = false">关闭</button>
            </div>
          </template>
          <div class="add-dialog-main device-dialog-main">
          <el-tabs v-model="deviceFormTab" class="staff-form-tabs device-dialog-tabs">
            <el-tab-pane label="基础信息" name="basic" />
            <el-tab-pane label="设备卡片" name="card" />
            <el-tab-pane label="设备图片" name="images" />
            <el-tab-pane label="保养记录" name="maintainLog" />
            <el-tab-pane label="不良事件" name="adverse" />
            <el-tab-pane label="维保信息" name="maintain" />
            <el-tab-pane label="资质证件" name="cert" />
          </el-tabs>
          <el-form ref="deviceFormRef" class="staff-form-grid device-dialog-form" :model="deviceForm" :rules="deviceRules" label-width="108px">
            <div v-show="deviceFormTab === 'basic'" class="device-form-grid">
              <el-form-item label="设备编码" prop="deviceCode">
                <el-input
                  v-model="deviceForm.deviceCode"
                  maxlength="64"
                  :disabled="deviceDialogMode === 'edit'"
                  :placeholder="deviceDialogMode === 'edit' ? '' : '留空自动生成 D000001'"
                />
              </el-form-item>
              <el-form-item label="设备名称" prop="deviceName">
                <el-input v-model="deviceForm.deviceName" maxlength="200" placeholder="请输入设备名称" />
              </el-form-item>
              <el-form-item label="规格" prop="spec">
                <el-input v-model="deviceForm.spec" maxlength="128" placeholder="选填" />
              </el-form-item>
              <el-form-item label="型号" prop="model">
                <el-input v-model="deviceForm.model" maxlength="64" placeholder="选填" />
              </el-form-item>
              <el-form-item label="单位" prop="unit">
                <el-select
                  v-model="deviceForm.unit"
                  filterable
                  clearable
                  placeholder="请选择单位"
                  style="width: 100%"
                >
                  <el-option
                    v-for="u in deviceUnitOptions"
                    :key="u.id"
                    :label="u.unitName"
                    :value="u.unitName"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="原值(元)" prop="originalValue">
                <el-input-number
                  v-model="deviceForm.originalValue"
                  :min="0"
                  :precision="2"
                  :controls="false"
                  placeholder="选填"
                  style="width: 100%"
                />
              </el-form-item>
              <el-form-item label="序列号(SN)" prop="serialNo">
                <el-input v-model="deviceForm.serialNo" maxlength="64" placeholder="选填" />
              </el-form-item>
              <el-form-item label="设备类型" prop="deviceType">
                <el-select
                  v-model="deviceForm.deviceType"
                  filterable
                  allow-create
                  default-first-option
                  clearable
                  placeholder="请选择设备类型"
                  style="width: 100%"
                >
                  <el-option v-for="t in deviceTypeOptions" :key="t" :label="t" :value="t" />
                </el-select>
              </el-form-item>
              <el-form-item label="清洗程序" prop="washProgramName">
                <el-select
                  v-model="deviceForm.washProgramName"
                  placeholder="请选择清洗程序"
                  style="width: 100%"
                >
                  <el-option v-for="p in washProgramOptions" :key="p" :label="p" :value="p" />
                </el-select>
              </el-form-item>
              <el-form-item label="安装位置" prop="installLocation">
                <el-input v-model="deviceForm.installLocation" maxlength="128" placeholder="选填" />
              </el-form-item>
              <el-form-item label="所在区域" prop="areaName">
                <el-input v-model="deviceForm.areaName" maxlength="128" placeholder="选填" />
              </el-form-item>
              <el-form-item label="启用日期" prop="enabledDate">
                <el-date-picker v-model="deviceForm.enabledDate" type="date" value-format="YYYY-MM-DD" placeholder="选填" style="width: 100%" />
              </el-form-item>
              <el-form-item label="设备状态" prop="deviceStatus">
                <el-select v-model="deviceForm.deviceStatus" placeholder="请选择" style="width: 100%">
                  <el-option v-for="s in deviceStatusOptions" :key="s" :label="s" :value="s" />
                </el-select>
              </el-form-item>
              <el-form-item label="操作责任人" prop="operatorId">
                <el-select
                  v-model="deviceForm.operatorId"
                  filterable
                  clearable
                  placeholder="请选择人员"
                  style="width: 100%"
                >
                  <el-option
                    v-for="s in deviceStaffOptions"
                    :key="s.id"
                    :label="s.staffName"
                    :value="s.id"
                  >
                    <span>{{ s.staffName }}</span>
                    <span style="float: right; color: #909399; font-size: 12px">{{ s.staffNo }}</span>
                  </el-option>
                </el-select>
              </el-form-item>
              <el-form-item label="生产厂家" prop="manufacturerId">
                <el-select
                  v-model="deviceForm.manufacturerId"
                  filterable
                  clearable
                  placeholder="请选择生产厂家"
                  style="width: 100%"
                >
                  <el-option
                    v-for="m in deviceMfrOptions"
                    :key="m.id"
                    :label="m.mfrName"
                    :value="m.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="供应商" prop="vendorId">
                <el-select
                  v-model="deviceForm.vendorId"
                  filterable
                  clearable
                  placeholder="请选择供应商"
                  style="width: 100%"
                >
                  <el-option
                    v-for="v in deviceVendorOptions"
                    :key="v.id"
                    :label="v.vendorName"
                    :value="v.id"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="品牌" prop="brandName">
                <el-input v-model="deviceForm.brandName" maxlength="128" placeholder="选填" />
              </el-form-item>
              <el-form-item label="国别" prop="countryName">
                <el-input v-model="deviceForm.countryName" maxlength="64" placeholder="选填" />
              </el-form-item>
              <el-form-item label="生产日期" prop="productionDate">
                <el-date-picker v-model="deviceForm.productionDate" type="date" value-format="YYYY-MM-DD" placeholder="选填" style="width: 100%" />
              </el-form-item>
              <el-form-item label="启用" prop="isActive">
                <el-switch v-model="deviceForm.isActive" :active-value="1" :inactive-value="0" />
              </el-form-item>
              <el-form-item label="使用科室" prop="useDeptId">
                <el-select v-model="deviceForm.useDeptId" filterable clearable placeholder="请选择科室" style="width: 100%">
                  <el-option v-for="d in deviceDeptOptions" :key="d.id" :label="d.deptName" :value="d.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="管理科室" prop="manageDeptId">
                <el-select v-model="deviceForm.manageDeptId" filterable clearable placeholder="请选择科室" style="width: 100%">
                  <el-option v-for="d in deviceDeptOptions" :key="d.id" :label="d.deptName" :value="d.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="院区" prop="campusId">
                <el-select v-model="deviceForm.campusId" filterable clearable placeholder="请选择院区" style="width: 100%">
                  <el-option v-for="a in deviceCampusOptions" :key="a.id" :label="a.areaName" :value="a.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="区域" prop="regionName">
                <el-input v-model="deviceForm.regionName" maxlength="128" placeholder="选填" />
              </el-form-item>
              <el-form-item label="设备管理员" prop="deviceAdminId">
                <el-select v-model="deviceForm.deviceAdminId" filterable clearable placeholder="请选择人员" style="width: 100%">
                  <el-option v-for="s in deviceStaffOptions" :key="s.id" :label="s.staffName" :value="s.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="日常负责人" prop="dailyOwnerId">
                <el-select v-model="deviceForm.dailyOwnerId" filterable clearable placeholder="请选择人员" style="width: 100%">
                  <el-option v-for="s in deviceStaffOptions" :key="s.id" :label="s.staffName" :value="s.id" />
                </el-select>
              </el-form-item>
              <el-form-item label="注册证号" prop="deviceRegNo">
                <el-input v-model="deviceForm.deviceRegNo" maxlength="128" placeholder="选填" />
              </el-form-item>
              <el-form-item label="合格证编号" prop="qualifiedCertNo">
                <el-input v-model="deviceForm.qualifiedCertNo" maxlength="128" placeholder="选填" />
              </el-form-item>
              <el-form-item label="创建人" prop="createdByName">
                <el-input v-model="deviceForm.createdByName" disabled />
              </el-form-item>
              <el-form-item label="创建日期" prop="createdAt">
                <el-input :model-value="formatDeviceCreatedAt(deviceForm.createdAt)" disabled />
              </el-form-item>
              <el-form-item class="device-form-span-2" label="设备能力参数" prop="capabilityParams">
                <el-input v-model="deviceForm.capabilityParams" type="textarea" :rows="2" maxlength="500" placeholder="选填" />
              </el-form-item>
              <el-form-item class="device-form-span-3" label="备注" prop="remark">
                <el-input v-model="deviceForm.remark" type="textarea" :rows="2" maxlength="500" placeholder="选填" />
              </el-form-item>
            </div>
            <div v-show="deviceFormTab === 'card'" class="device-asset-card-wrap">
              <div class="device-ext-toolbar">
                <el-button type="primary" plain :icon="Printer" @click="printDeviceAssetCard">打印</el-button>
              </div>
              <div ref="deviceAssetCardRef" class="device-asset-card-print">
                <table class="device-asset-card">
                  <thead>
                    <tr>
                      <th colspan="3" class="device-asset-card__title">{{ deviceAssetCardTitle }}</th>
                    </tr>
                  </thead>
                  <tbody>
                    <tr>
                      <td class="device-asset-card__label">资产名称</td>
                      <td class="device-asset-card__value" colspan="2">{{ deviceForm.deviceName || '—' }}</td>
                    </tr>
                    <tr>
                      <td class="device-asset-card__label">卡片编号</td>
                      <td class="device-asset-card__value" colspan="2">{{ deviceForm.deviceCode || '—' }}</td>
                    </tr>
                    <tr>
                      <td class="device-asset-card__label">原值(元)</td>
                      <td class="device-asset-card__value" colspan="2">{{ deviceCardOriginalValueText }}</td>
                    </tr>
                    <tr>
                      <td class="device-asset-card__label">规格型号</td>
                      <td class="device-asset-card__value">{{ deviceCardSpecModel || '—' }}</td>
                      <td class="device-asset-card__qr" rowspan="2">
                        <img v-if="deviceCardQrUrl" :src="deviceCardQrUrl" alt="设备二维码" />
                        <span v-else class="device-asset-card__qr-empty">保存后生成</span>
                      </td>
                    </tr>
                    <tr>
                      <td class="device-asset-card__label">存放地点</td>
                      <td class="device-asset-card__value">{{ deviceForm.installLocation || deviceForm.areaName || '—' }}</td>
                    </tr>
                  </tbody>
                </table>
              </div>
              <p class="device-asset-card__hint">卡片字段均取自基础信息，此处仅展示；可打印资产卡片。</p>
            </div>
            <div v-show="deviceFormTab === 'images'" class="device-ext-pane">
              <div class="device-ext-toolbar">
                <el-upload
                  :auto-upload="false"
                  :show-file-list="false"
                  accept=".jpg,.jpeg,.png,.webp,.gif"
                  :on-change="onDeviceImageChange"
                >
                  <el-button type="primary" plain>上传图片</el-button>
                </el-upload>
                <span class="hint">支持 jpg/png，单张不超过 3MB</span>
              </div>
              <div v-if="deviceImageList.length" class="device-image-grid">
                <div v-for="(img, idx) in deviceImageList" :key="`${img.name}-${idx}`" class="device-image-item">
                  <img :src="img.dataUrl" :alt="img.name" />
                  <div class="device-image-meta">
                    <span :title="img.name">{{ img.name }}</span>
                    <el-button link type="danger" @click="removeDeviceImage(idx)">删除</el-button>
                  </div>
                </div>
              </div>
              <el-empty v-else description="暂无设备图片" :image-size="72" />
            </div>
            <div v-show="deviceFormTab === 'maintainLog'" class="device-ext-pane">
              <div class="device-ext-toolbar">
                <el-button type="primary" plain @click="addDeviceMaintainLog">新增保养记录</el-button>
              </div>
              <el-table :data="deviceMaintainLogList" border size="small" class="md-table">
                <el-table-column label="保养日期" width="160">
                  <template #default="{ row }">
                    <el-date-picker v-model="row.maintainAt" type="date" value-format="YYYY-MM-DD" placeholder="选填" style="width: 100%" />
                  </template>
                </el-table-column>
                <el-table-column label="保养内容" min-width="180">
                  <template #default="{ row }">
                    <el-input v-model="row.content" maxlength="500" placeholder="选填" />
                  </template>
                </el-table-column>
                <el-table-column label="操作人" width="120">
                  <template #default="{ row }">
                    <el-input v-model="row.operator" maxlength="64" placeholder="选填" />
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="80" align="center">
                  <template #default="{ $index }">
                    <el-button link type="danger" @click="removeDeviceMaintainLog($index)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
            <div v-show="deviceFormTab === 'adverse'" class="device-ext-pane">
              <div class="device-ext-toolbar">
                <el-button type="primary" plain @click="addDeviceAdverseEvent">新增不良事件</el-button>
              </div>
              <el-table :data="deviceAdverseList" border size="small" class="md-table">
                <el-table-column label="发生日期" width="160">
                  <template #default="{ row }">
                    <el-date-picker v-model="row.eventAt" type="date" value-format="YYYY-MM-DD" placeholder="选填" style="width: 100%" />
                  </template>
                </el-table-column>
                <el-table-column label="事件标题" min-width="140">
                  <template #default="{ row }">
                    <el-input v-model="row.title" maxlength="128" placeholder="选填" />
                  </template>
                </el-table-column>
                <el-table-column label="事件描述" min-width="180">
                  <template #default="{ row }">
                    <el-input v-model="row.content" maxlength="500" placeholder="选填" />
                  </template>
                </el-table-column>
                <el-table-column label="等级" width="110">
                  <template #default="{ row }">
                    <el-select v-model="row.level" placeholder="选填" clearable style="width: 100%">
                      <el-option label="一般" value="一般" />
                      <el-option label="严重" value="严重" />
                      <el-option label="重大" value="重大" />
                    </el-select>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="80" align="center">
                  <template #default="{ $index }">
                    <el-button link type="danger" @click="removeDeviceAdverseEvent($index)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
            </div>
            <div v-show="deviceFormTab === 'maintain'" class="device-form-grid">
              <el-form-item label="维保周期" prop="maintainCycle">
                <el-input v-model="deviceForm.maintainCycle" maxlength="64" placeholder="如 30天 / 每季度" />
              </el-form-item>
              <el-form-item label="维保到期预警" prop="maintainExpireWarn">
                <el-input v-model="deviceForm.maintainExpireWarn" maxlength="64" placeholder="如 提前7天" />
              </el-form-item>
              <el-form-item label="上次维保时间" prop="lastMaintainAt">
                <el-date-picker v-model="deviceForm.lastMaintainAt" type="date" value-format="YYYY-MM-DD" placeholder="选填" style="width: 100%" />
              </el-form-item>
              <el-form-item class="device-form-span-2" label="维保计划" prop="maintainPlan">
                <el-input v-model="deviceForm.maintainPlan" type="textarea" :rows="3" maxlength="500" placeholder="选填" />
              </el-form-item>
            </div>
            <div v-show="deviceFormTab === 'cert'" class="device-form-grid">
              <el-form-item label="检定证书编号" prop="inspectCertNo">
                <el-input v-model="deviceForm.inspectCertNo" maxlength="64" placeholder="选填" />
              </el-form-item>
              <el-form-item label="检定有效期" prop="inspectValidUntil">
                <el-date-picker v-model="deviceForm.inspectValidUntil" type="date" value-format="YYYY-MM-DD" placeholder="计量强检设备" style="width: 100%" />
              </el-form-item>
              <el-form-item class="device-form-span-2" label="证书附件" prop="certAttachment">
                <div class="device-cert-upload">
                  <el-upload
                    :auto-upload="false"
                    :show-file-list="false"
                    accept=".pdf,.jpg,.jpeg,.png,.doc,.docx"
                    :on-change="onDeviceCertFileChange"
                  >
                    <el-button type="primary" plain>选择附件</el-button>
                  </el-upload>
                  <span v-if="deviceForm.certAttachment" class="device-cert-name">{{ deviceForm.certAttachment }}</span>
                  <el-button v-if="deviceForm.certAttachment" link type="danger" @click="clearDeviceCert">清除</el-button>
                </div>
              </el-form-item>
            </div>
          </el-form>
          </div>
          <template #footer>
            <div class="add-dialog-ft">
              <el-button @click="deviceDrawerVisible = false">取消</el-button>
              <el-button type="primary" :loading="deviceSaving" @click="submitDeviceForm">确定</el-button>
            </div>
          </template>
        </el-dialog>
      </div>
    </template>

    <!-- 单位维护（布局对齐常规回收） -->
    <template v-else-if="active === 'units'">
      <div ref="unitPanelRef" class="org-panel tpl-panel">
        <div class="md-search-box">
          <el-form :inline="true" class="md-search-form" @submit.prevent="searchUnitPage">
            <el-form-item label="关键字">
              <el-input
                v-model="unitKeyword"
                clearable
                placeholder="搜索单位编码 / 名称"
                class="md-search-input"
                @keyup.enter="searchUnitPage"
                @clear="searchUnitPage"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :icon="Search" @click="searchUnitPage">搜索</el-button>
              <el-button :icon="Refresh" @click="resetUnitQuery">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
        <div class="md-action-box">
          <el-button type="primary" :icon="Plus" @click="openUnitCreate">新增</el-button>
          <el-button :icon="Refresh" @click="loadUnitPage">刷新</el-button>
        </div>
        <div class="md-detail-box">
          <div class="md-table-wrap">
            <el-table
              ref="unitTableRef"
              v-loading="unitLoading"
              :data="unitRows"
              border
              height="100%"
              class="md-table detail-table"
              :row-class-name="unitRowClassName"
              @selection-change="onUnitSelectionChange"
              @row-dblclick="onUnitRowDblclick"
            >
              <el-table-column type="selection" width="48" align="center" header-align="center" />
              <el-table-column type="index" label="序号" width="64" align="center" header-align="center" :index="unitIndex" />
              <el-table-column prop="orgLabel" label="组织机构" min-width="160" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="unitCode" label="单位编码" min-width="120" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="unitName" label="单位名称" min-width="160" sortable header-align="center" show-overflow-tooltip />
              <el-table-column prop="isActive" label="是否启用" width="100" align="center" header-align="center">
                <template #default="{ row }">{{ row.isActive === 1 || row.isActive === true ? '是' : '否' }}</template>
              </el-table-column>
              <el-table-column prop="remark" label="备注" min-width="160" header-align="center" show-overflow-tooltip />
              <el-table-column label="操作" width="140" fixed="right" align="center" header-align="center">
                <template #default="{ row }">
                  <div class="org-ops">
                    <el-button class="org-ops-btn" type="success" plain size="small" @click="openUnitEdit(row)">修改</el-button>
                    <el-button class="org-ops-btn" type="danger" plain size="small" @click="deleteUnitRow(row)">删除</el-button>
                  </div>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <div class="md-pager detail-pager">
            <el-pagination
              v-model:current-page="unitPage"
              v-model:page-size="unitPageSize"
              :total="unitTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              background
              @current-change="loadUnitPage"
              @size-change="onUnitPageSizeChange"
            />
          </div>
        </div>
        <el-drawer
          v-model="unitDrawerVisible"
          direction="rtl"
          size="480px"
          :modal="true"
          :show-close="false"
          :append-to="unitPanelRef || 'body'"
          :lock-scroll="false"
          :close-on-click-modal="false"
          modal-class="org-drawer-modal"
          destroy-on-close
          @closed="resetUnitForm"
        >
          <template #header>
            <div class="org-drawer-header">
              <span class="org-drawer-title">{{ unitDialogMode === 'edit' ? '修改单位信息' : '新增单位信息' }}</span>
              <el-button type="danger" size="small" @click="unitDrawerVisible = false">关闭</el-button>
            </div>
          </template>
          <el-form ref="unitFormRef" :model="unitForm" :rules="unitRules" label-width="100px">
            <el-form-item label="组织机构" prop="orgId">
              <el-select
                v-model="unitForm.orgId"
                filterable
                placeholder="请选择组织机构"
                style="width: 100%"
                :disabled="!isPlatformAdmin"
              >
                <el-option
                  v-for="o in orgOptions"
                  :key="o.id"
                  :label="`${o.campusCode} ${o.campusName}`"
                  :value="o.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="单位编码" prop="unitCode">
              <el-input
                v-model="unitForm.unitCode"
                maxlength="32"
                :disabled="unitDialogMode === 'edit'"
                :placeholder="unitDialogMode === 'edit' ? '' : '留空自动生成 D000001'"
              />
            </el-form-item>
            <el-form-item label="单位名称" prop="unitName">
              <el-input v-model="unitForm.unitName" maxlength="64" placeholder="请输入单位名称" />
            </el-form-item>
            <el-form-item label="是否启用" prop="isActive">
              <el-switch v-model="unitForm.isActive" :active-value="1" :inactive-value="0" />
            </el-form-item>
            <el-form-item label="备注" prop="remark">
              <el-input v-model="unitForm.remark" type="textarea" :rows="2" maxlength="500" placeholder="选填" />
            </el-form-item>
          </el-form>
          <template #footer>
            <div class="drawer-footer">
              <el-button @click="unitDrawerVisible = false">取消</el-button>
              <el-button type="primary" :loading="unitSaving" @click="submitUnitForm">确定</el-button>
            </div>
          </template>
        </el-drawer>
      </div>
    </template>

    <el-dialog
      v-model="authDialogVisible"
      :title="authDialogTitle"
      width="560px"
      class="org-auth-dialog"
      append-to-body
      destroy-on-close
      :show-close="false"
      :close-on-click-modal="false"
      @opened="onAuthDialogOpened"
    >
      <el-tabs v-if="authShowScopeTabs" v-model="authTab" class="auth-tabs">
        <el-tab-pane label="菜单权限" name="menu" />
        <el-tab-pane label="科室权限" name="dept" />
        <el-tab-pane label="仓库权限" name="warehouse" />
      </el-tabs>
      <div class="auth-toolbar">
        <el-button type="primary" :icon="Select" @click="authSelectAll">全选</el-button>
        <el-button type="primary" :icon="Close" @click="authClearAll">取消</el-button>
      </div>
      <div v-show="!authShowScopeTabs || authTab === 'menu'" class="auth-tree-wrap">
        <el-tree
          ref="authTreeRef"
          :data="authDialogTree"
          show-checkbox
          node-key="id"
          default-expand-all
          :props="{ label: 'label', children: 'children', disabled: 'disabled' }"
          @check-change="onAuthTreeCheckChange"
        >
          <template #default="{ node }">
            <span class="auth-tree-node">
              <el-icon class="auth-tree-ico"><Rank /></el-icon>
              <span>{{ node.label }}</span>
              <span v-if="node.data?.id === 'station'" class="auth-default-tag">默认</span>
            </span>
          </template>
        </el-tree>
      </div>
      <div v-show="authShowScopeTabs && authTab === 'dept'" class="auth-tree-wrap">
        <el-tree
          ref="authDeptTreeRef"
          :data="authDeptTreeData"
          show-checkbox
          node-key="id"
          default-expand-all
          :props="{ label: 'label', children: 'children' }"
        >
          <template #default="{ data }">
            <span class="auth-tree-node">
              <el-icon class="auth-tree-ico"><Folder v-if="data.id === 'root'" /><Document v-else /></el-icon>
              <span>{{ data.label }}</span>
            </span>
          </template>
        </el-tree>
      </div>
      <div v-show="authShowScopeTabs && authTab === 'warehouse'" class="auth-tree-wrap">
        <el-tree
          ref="authWarehouseTreeRef"
          :data="authWarehouseTreeData"
          show-checkbox
          node-key="id"
          default-expand-all
          :props="{ label: 'label', children: 'children' }"
        >
          <template #default="{ data }">
            <span class="auth-tree-node">
              <el-icon class="auth-tree-ico"><Folder v-if="data.id === 'root'" /><Document v-else /></el-icon>
              <span>{{ data.label }}</span>
            </span>
          </template>
        </el-tree>
      </div>
      <template #footer>
        <div class="auth-footer">
          <el-button type="primary" @click="submitMenuAuth">确定</el-button>
          <el-button @click="authDialogVisible = false">关闭</el-button>
        </div>
      </template>
    </el-dialog>
    <el-dialog
      v-model="instrumentPreviewVisible"
      :title="instrumentPreviewTitle"
      width="720px"
      class="org-auth-dialog instrument-preview-dialog"
      append-to-body
      destroy-on-close
    >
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
        <div class="auth-footer">
          <el-button @click="instrumentPreviewVisible = false">关闭</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>
<script setup>
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Refresh, Select, Close, Rank, Document, Setting, Folder, Upload, Download, Printer, CircleCheck, CircleClose } from '@element-plus/icons-vue'
import * as XLSX from 'xlsx'
import JsBarcode from 'jsbarcode'
import http from '../api'
import {
  effectiveOrgId,
  initOrgContext,
  orgOptions,
  selectedOrgId
} from '../orgContext'

const route = useRoute()
/** keep-alive 下切走其他路由时不跟丢 tab，回到本页时仍停留原菜单 */
function isMasterRoute() {
  return route.path === '/md' || route.path.endsWith('/md')
}
const active = ref(isMasterRoute() ? (route.query.tab || 'org') : 'org')
watch(
  () => [route.path, route.query.tab],
  () => {
    if (!isMasterRoute()) return
    const next = route.query.tab || 'org'
    if (active.value !== next) active.value = next
  }
)
/** 当前登录机构范围：平台账号无 org；机构账号有 orgId 或 orgCode（含 cssd_01→01） */
function readStaffOrgScope() {
  try {
    const s = JSON.parse(localStorage.getItem('cssd_staff') || 'null')
    if (!s) return { orgId: null, orgCode: null, isPlatform: true }
    // 平台 admin：忽略本地残留 orgId/orgCode（机构账号登录后残留会导致院区列表被滤空）
    if (String(s.staffNo || '').toLowerCase() === 'admin') {
      if (s.orgId || s.orgCode) {
        delete s.orgId
        delete s.orgCode
        try { localStorage.setItem('cssd_staff', JSON.stringify(s)) } catch { /* ignore */ }
      }
      return { orgId: null, orgCode: null, isPlatform: true }
    }
    let orgId = s.orgId || null
    let orgCode = s.orgCode || null
    if (!orgId && !orgCode && s.staffNo) {
      const m = String(s.staffNo).match(/^cssd_(\d+)$/i)
      if (m) orgCode = m[1]
    }
    return { orgId, orgCode, isPlatform: !orgId && !orgCode }
  } catch {
    return { orgId: null, orgCode: null, isPlatform: true }
  }
}
function persistStaffOrgScope(orgId, orgCode) {
  try {
    const s = JSON.parse(localStorage.getItem('cssd_staff') || '{}')
    if (orgId) s.orgId = orgId
    if (orgCode) s.orgCode = orgCode
    localStorage.setItem('cssd_staff', JSON.stringify(s))
  } catch { /* ignore */ }
}
/** 解析并缓存本机构 id（仅有编码时用组织列表反查） */
async function resolveStaffOrgScope() {
  const scope = readStaffOrgScope()
  if (scope.isPlatform || scope.orgId) return scope
  if (!scope.orgCode) return scope
  try {
    const res = await http.get('/md/campuses', { params: { page: 1, size: 200 } })
    const hit = (res.data.records || []).find((r) => String(r.campusCode) === String(scope.orgCode))
    if (hit?.id) {
      persistStaffOrgScope(hit.id, hit.campusCode)
      return { orgId: hit.id, orgCode: hit.campusCode, isPlatform: false }
    }
  } catch { /* ignore */ }
  return scope
}
function orgScopedStorageKey(base) {
  const s = readStaffOrgScope()
  if (s.isPlatform) return base
  return `${base}__${s.orgId || s.orgCode || 'org'}`
}
function rowBelongsToOrg(row, scope) {
  if (!scope || scope.isPlatform) return true
  if (scope.orgId && (row.orgId === scope.orgId || row.id === scope.orgId || row.remark === `ORG:${scope.orgId}`)) {
    return true
  }
  if (scope.orgCode) {
    if (String(row.orgCode) === String(scope.orgCode)) return true
    if (String(row.campusCode) === String(scope.orgCode)) return true
    if (String(row.staffNo || '').toLowerCase() === `cssd_${scope.orgCode}`.toLowerCase()) return true
  }
  return false
}
/** 平台管理员可维护全部机构；机构账号仅见本机构 */
const isPlatformAdmin = computed(() => readStaffOrgScope().isPlatform)
const orgLoading = ref(false)
const orgRows = ref([])
const orgSelected = ref([])
const orgTableRef = ref(null)
const orgPanelRef = ref(null)
const orgKeyword = ref('')
const orgPage = ref(1)
const orgPageSize = ref(10)
const orgTotal = ref(0)
const orgDrawerVisible = ref(false)
const authDialogVisible = ref(false)
const authTreeRef = ref(null)
const authDeptTreeRef = ref(null)
const authWarehouseTreeRef = ref(null)
const authTab = ref('menu')
const authPendingDeptKeys = ref([])
const authPendingWarehouseKeys = ref([])
const authDeptTreeData = ref([{ id: 'root', label: '科室', children: [] }])
const authWarehouseTreeData = ref([{ id: 'root', label: '仓库', children: [] }])
const authDialogTitle = computed(() => '授权')
const authShowScopeTabs = computed(() => authTarget.value?.kind === 'staff')
/** { kind: 'campus'|'staff', id, label } */
const authTarget = ref(null)
const staffLoading = ref(false)
const staffRows = ref([])
const staffSelected = ref([])
const staffTableRef = ref(null)
const staffPanelRef = ref(null)
const staffKeyword = ref('')
const staffPage = ref(1)
const staffPageSize = ref(10)
const staffTotal = ref(0)
const staffDrawerVisible = ref(false)
const staffDialogMode = ref('create') // create | edit
const staffSaving = ref(false)
const staffFormTab = ref('basic') // basic | qualify | train
const staffTrainRows = ref([])
const staffFormRef = ref(null)
const staffForm = reactive({
  id: '',
  staffNo: '',
  staffName: '',
  staffRole: '',
  password: '',
  age: null,
  education: '',
  major: '',
  jobTitle: '',
  energyLevel: '',
  contactName: '',
  contactPhone: '',
  qq: '',
  email: '',
  deptId: '',
  userType: 'normal',
  orgId: '',
  isActive: 1,
  remark: ''
})
const staffDeptOptions = ref([])
/** 列表展示科室名称用 */
const staffDeptLookup = ref([])
function staffDeptLabel(deptId) {
  if (!deptId) return '—'
  const hit = staffDeptLookup.value.find((d) => d.id === deptId)
    || staffDeptOptions.value.find((d) => d.id === deptId)
  if (!hit) return '—'
  return hit.deptCode && hit.deptName ? `${hit.deptCode}|${hit.deptName}` : (hit.deptName || hit.deptCode || '—')
}
const staffUserTypeOptions = [
  { code: 'normal', name: '普通用户' },
  { code: 'admin', name: '管理员' }
]
/** 仅平台 admin，或当前登录用户类型为管理员，可改他人用户类型 */
const canEditStaffUserType = computed(() => {
  try {
    const s = JSON.parse(localStorage.getItem('cssd_staff') || 'null')
    if (!s) return false
    const no = String(s.staffNo || '')
    if (no.toLowerCase() === 'admin') return true
    if (String(s.userType || '').toLowerCase() === 'admin') return true
    // 兼容尚未回填 userType 的机构初始化账号 cssd_01…
    if (/^cssd_\d+$/i.test(no)) return true
    return false
  } catch {
    return false
  }
})
const staffRules = {
  staffNo: [{ required: true, message: '请输入工号', trigger: 'blur' }],
  staffName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  staffRole: [{ required: true, message: '请选择岗位', trigger: 'change' }],
  orgId: [{ required: true, message: '请选择组织机构', trigger: 'change' }],
  userType: [{ required: true, message: '请选择用户类型', trigger: 'change' }]
}
const staffDialogTitle = computed(() =>
  staffDialogMode.value === 'edit' ? '修改人员档案信息' : '新增人员档案信息'
)
/** 岗位选项：取自系统配置「基础参数 → 岗位维护」 */
const JOB_POST_CATEGORY = 'job-post'
const JOB_POST_STORAGE = 'cssd_job_posts'
/** 供应商类型：取自系统配置「岗位维护」后的「供应商类型维护」 */
const VENDOR_TYPE_CATEGORY = 'vendor-type'
const VENDOR_TYPE_STORAGE = 'cssd_vendor_types'
/** 设备状态：取自系统配置「设备状态」 */
const DEVICE_STATUS_CATEGORY = 'device-status'
const DEVICE_STATUS_STORAGE = 'cssd_device_statuses'
const jobPostSeed = [
  { code: 'admin', name: '管理员', value1: '', value2: '' },
  { code: 'nurse_lead', name: '护士长', value1: '', value2: '' },
  { code: 'operator', name: '操作员', value1: '', value2: '' },
  { code: 'qc', name: '质检员', value1: '', value2: '' },
  { code: 'delivery', name: '下送', value1: '', value2: '' },
  { code: 'clinical', name: '临床', value1: '', value2: '' },
  { code: 'surgeon', name: '术者', value1: '', value2: '' }
]
const vendorTypeSeed = [
  { code: 'external_instrument', name: '外来器械供应商', value1: '', value2: '' },
  { code: 'implant', name: '植入物供应商', value1: '', value2: '' },
  { code: 'reusable_owned', name: '自有复用器械供应商', value1: '', value2: '' },
  { code: 'cssd_consumable', name: 'CSSD 耗材供应商', value1: '', value2: '' },
  { code: 'device_maintain', name: '设备维保服务商', value1: '', value2: '' }
]
const deviceStatusSeed = [
  { code: 'in_use', name: '在用', value1: '', value2: '' },
  { code: 'standby', name: '备用', value1: '', value2: '' },
  { code: 'repairing', name: '维修中', value1: '', value2: '' },
  { code: 'disabled', name: '停用', value1: '', value2: '' },
  { code: 'scrapped', name: '报废', value1: '', value2: '' }
]
const jobPostOptions = ref([])
const vendorTypeOptions = ref([])
const deviceStatusRows = ref([])
function readJobPosts() {
  try {
    const raw = localStorage.getItem(orgScopedStorageKey(JOB_POST_STORAGE))
    if (raw) {
      const list = JSON.parse(raw)
      if (Array.isArray(list) && list.length) return list
    }
  } catch { /* ignore */ }
  return jobPostSeed.map((r, i) => ({
    id: `job_${r.code}_${i}`,
    code: r.code,
    name: r.name,
    value1: r.value1,
    value2: r.value2
  }))
}
function writeJobPosts(rows) {
  localStorage.setItem(orgScopedStorageKey(JOB_POST_STORAGE), JSON.stringify(rows))
  jobPostOptions.value = rows
}
function refreshJobPostOptions() {
  jobPostOptions.value = readJobPosts()
  buildStaffRoleTree()
}
function readVendorTypes() {
  try {
    const raw = localStorage.getItem(orgScopedStorageKey(VENDOR_TYPE_STORAGE))
    if (raw) {
      const list = JSON.parse(raw)
      if (Array.isArray(list) && list.length) return list
    }
  } catch { /* ignore */ }
  return vendorTypeSeed.map((r, i) => ({
    id: `vtype_${r.code}_${i}`,
    code: r.code,
    name: r.name,
    value1: r.value1,
    value2: r.value2
  }))
}
function writeVendorTypes(rows) {
  localStorage.setItem(orgScopedStorageKey(VENDOR_TYPE_STORAGE), JSON.stringify(rows))
  vendorTypeOptions.value = rows.map((r) => ({ value: r.code, label: r.name }))
}
function refreshVendorTypeOptions() {
  vendorTypeOptions.value = readVendorTypes().map((r) => ({ value: r.code, label: r.name }))
}
function readDeviceStatuses() {
  try {
    const raw = localStorage.getItem(orgScopedStorageKey(DEVICE_STATUS_STORAGE))
    if (raw) {
      const list = JSON.parse(raw)
      if (Array.isArray(list) && list.length) return list
    }
  } catch { /* ignore */ }
  return deviceStatusSeed.map((r, i) => ({
    id: `dstat_${r.code}_${i}`,
    code: r.code,
    name: r.name,
    value1: r.value1,
    value2: r.value2
  }))
}
function writeDeviceStatuses(rows) {
  localStorage.setItem(orgScopedStorageKey(DEVICE_STATUS_STORAGE), JSON.stringify(rows))
  deviceStatusRows.value = rows
}
function refreshDeviceStatusOptions() {
  deviceStatusRows.value = readDeviceStatuses()
}
function defaultDeviceStatus() {
  return deviceStatusRows.value[0]?.name || readDeviceStatuses()[0]?.name || '在用'
}
function roleLabel(role) {
  const hit = jobPostOptions.value.find((p) => p.code === role)
    || readJobPosts().find((p) => p.code === role)
  return hit?.name || role || '—'
}
function defaultStaffRole() {
  if (staffRoleFilter.value) return staffRoleFilter.value
  return jobPostOptions.value[0]?.code || readJobPosts()[0]?.code || ''
}
const staffRoleTreeRef = ref(null)
/** 左侧岗位树当前选中编码；空=全部岗位 */
const staffRoleFilter = ref('')
const staffRoleTreeData = ref([{ id: 'root', label: '岗位', children: [] }])
function buildStaffRoleTree() {
  const posts = jobPostOptions.value.length ? jobPostOptions.value : readJobPosts()
  staffRoleTreeData.value = [{
    id: 'root',
    label: '岗位',
    children: posts.map((p) => ({
      id: p.code,
      label: `${p.code}|${p.name}`
    }))
  }]
  nextTick(() => {
    staffRoleTreeRef.value?.setCurrentKey?.(staffRoleFilter.value || 'root')
  })
}
function onStaffRoleTreeClick(data) {
  staffRoleFilter.value = data?.id === 'root' ? '' : data?.id || ''
  staffPage.value = 1
  loadStaff()
}
const AUTH_DEFAULT_MENUS = ['station']
/** 与侧栏菜单对应的完整授权树（组织机构授权用） */
const authMenuTreeFull = [
  { id: 'station', label: '首页', disabled: true },
  {
    id: 'supply',
    label: '供应中心',
    children: [
      {
        id: 'recycle',
        label: '回收管理',
        children: [
          { id: 'recycle-regular', label: '常规回收' },
          { id: 'recycle-manage', label: '回收管理' },
          { id: 'recycle-ext-recycle', label: '外器回收' },
          { id: 'recycle-ext-bill', label: '回收查询' },
          { id: 'recycle-return-reg', label: '退包登记' }
        ]
      },
      {
        id: 'wash',
        label: '清洗管理',
        children: [
          { id: 'wash-register', label: '清洗登记' },
          { id: 'wash-manage', label: '清洗检查' }
        ]
      },
      { id: 'pack', label: '包装登记' },
      { id: 'pack-qc', label: '包装质控' },
      {
        id: 'ster-mgmt',
        label: '灭菌管理',
        children: [
          { id: 'ster-workbench', label: '灭菌登记' },
          { id: 'ster-review', label: '监测复核' }
        ]
      },
      {
        id: 'warehouse-mgmt',
        label: '库房管理',
        children: [
          { id: 'ster-store', label: '复核入库' },
          { id: 'bypass', label: '库存查询' },
          { id: 'return-approve', label: '退库审批' },
          { id: 'ster-count', label: '库存盘点' }
        ]
      },
      {
        id: 'ster-dist',
        label: '发放管理',
        children: [
          { id: 'ster', label: '发放登记' },
          { id: 'dept-replenish', label: '科室补货申请' }
        ]
      }
    ]
  },
  {
    id: 'dept-mgmt',
    label: '科室管理',
    children: [
      {
        id: 'dept-recv',
        label: '科室领用',
        children: [
          { id: 'clinical', label: '物品申请' },
          { id: 'dept-apply-query', label: '领用查询' }
        ]
      },
      {
        id: 'dept-wh',
        label: '二级库',
        children: [
          { id: 'dept-receive', label: '签收确认' },
          { id: 'dept-stock', label: '库存查询' },
          { id: 'dept-return', label: '退库申请' }
        ]
      },
      {
        id: 'dept-count-mgmt',
        label: '盘点管理',
        children: [
          { id: 'dept-count', label: '科室盘点' },
          { id: 'dept-count-query', label: '盘点查询' }
        ]
      },
      {
        id: 'dept-use',
        label: '科室使用',
        children: [
          { id: 'dept-use-sign', label: '使用登记' },
          { id: 'dept-use-trace', label: '使用追溯' }
        ]
      },
      {
        id: 'dept-use-report',
        label: '科室使用报表',
        children: [
          { id: 'dept-use-stat-report', label: '进销存报表' },
          { id: 'dept-recv-report', label: '月结存报表' },
          { id: 'dept-use-qty-report', label: '使用统计' },
          { id: 'dept-implant-reg', label: '植入物登记' }
        ]
      }
    ]
  },
  {
    id: 'device-mgmt',
    label: '设备管理',
    children: [
      { id: 'md-devices', label: '设备台账' }
    ]
  },
  {
    id: 'adverse',
    label: '不良事件处理',
    children: [
      { id: 'adverse-register', label: '不良事件登记' },
      { id: 'adverse-approve', label: '质控审批' },
      { id: 'adverse-ledger', label: '不良事件台账' }
    ]
  },
  {
    id: 'cost',
    label: '成本核算管理',
    children: [
      { id: 'cost-pack', label: '包成本测算' },
      { id: 'cost-charge', label: '科室计费明细' },
      { id: 'cost-workload', label: '工作量统计' },
      { id: 'cost-report', label: '成本核算报表' },
      { id: 'cost-ledger', label: '核算台账' }
    ]
  },
  {
    id: 'report',
    label: '报表统计管理',
    children: [
      {
        id: 'report-infection',
        label: '院感质量类',
        children: [
          { id: 'report-quality-monitor', label: '质量监测汇总报表' },
          { id: 'report-adverse-summary', label: '不良事件汇总报表' },
          { id: 'report-implant-trace', label: '植入物汇总追溯报表' },
          { id: 'report-sterile-sample', label: '无菌物品质量抽查汇总表' }
        ]
      },
      {
        id: 'report-perf',
        label: '绩效工作量类',
        children: [
          { id: 'report-staff-workload', label: '人员工作量汇总报表' },
          { id: 'report-dept-consume', label: '科室领用消耗汇总报表' },
          { id: 'report-ster-load', label: '灭菌负荷汇总报表' }
        ]
      },
      {
        id: 'report-cost-bill',
        label: '成本-计费类',
        children: [
          { id: 'report-dept-charge-summary', label: '科室计费汇总报表' },
          { id: 'report-cost-compose', label: '成本构成汇总分析报表' },
          { id: 'report-cost-diff', label: '成本差异分析报表' }
        ]
      },
      {
        id: 'report-ops',
        label: '全院汇总运营类',
        children: [
          { id: 'report-reuse-flow', label: '全院复用器械流转汇总报表' },
          { id: 'report-sterile-stock-warn', label: '无菌库存预警汇总报表' },
          { id: 'report-external-summary', label: '外来器械汇总报表' }
        ]
      }
    ]
  },
  { id: 'trace', label: '追溯查询' },
  { id: 'alerts', label: '告警与召回' },
  {
    id: 'md',
    label: '系统管理',
    children: [
      { id: 'md-org', label: '组织机构维护' },
      { id: 'md-campuses', label: '院区维护' },
      { id: 'md-warehouses', label: '仓库维护' },
      { id: 'md-depts', label: '科室维护' },
      { id: 'md-staffs', label: '人员档案' },
      { id: 'md-perms', label: '岗位维护' },
      { id: 'md-vendors', label: '供应商维护' },
      { id: 'md-manufacturers', label: '生产厂家维护' },
      { id: 'md-instruments', label: '器械基础档案' },
      { id: 'md-templates', label: '器械包档案' },
      { id: 'md-units', label: '单位维护' },
      { id: 'md-sys-config', label: '系统配置' }
    ]
  }
]
/** 弹窗实际展示的授权树：人员/角色授权时按机构已授权菜单裁剪 */
const authDialogTree = ref(authMenuTreeFull.map((n) => ({ ...n })))
function collectAuthKeys(nodes, out = []) {
  for (const n of nodes || []) {
    out.push(n.id)
    if (n.children?.length) collectAuthKeys(n.children, out)
  }
  return out
}
/** 按允许的菜单键裁剪授权树；始终保留首页 */
function filterAuthMenuTree(nodes, allowedKeys) {
  if (!allowedKeys || !allowedKeys.length) {
    return authMenuTreeFull.filter((n) => AUTH_DEFAULT_MENUS.includes(n.id))
  }
  const allowed = new Set(allowedKeys)
  AUTH_DEFAULT_MENUS.forEach((k) => allowed.add(k))
  if (allowed.has('pack')) allowed.add('pack-qc')
  if (allowed.has('pack') || allowed.has('ster') || allowed.has('ster-mgmt')) allowed.add('ster-workbench')
  if (allowed.has('ster-workbench') || allowed.has('ster-mgmt')) allowed.add('ster-review')
  if (allowed.has('bypass') || allowed.has('ster-store') || allowed.has('return-approve') || allowed.has('ster-count')) allowed.add('warehouse-mgmt')
  if (allowed.has('bypass') || allowed.has('warehouse-mgmt')) allowed.add('ster-store')
  if (allowed.has('bypass') || allowed.has('warehouse-mgmt')) allowed.add('return-approve')
  if (allowed.has('bypass') || allowed.has('warehouse-mgmt')) allowed.add('ster-count')
  if (allowed.has('ster')) allowed.add('dept-replenish')
  if (allowed.has('adverse')) {
    allowed.add('adverse-register')
    allowed.add('adverse-approve')
    allowed.add('adverse-ledger')
  }
  if (allowed.has('cost') || allowed.has('cost-pack') || allowed.has('cost-charge')) {
    allowed.add('cost-pack')
    allowed.add('cost-charge')
    allowed.add('cost-workload')
    allowed.add('cost-report')
    allowed.add('cost-ledger')
  }
  if (allowed.has('report') || allowed.has('report-infection') || allowed.has('report-perf') || allowed.has('report-cost-bill') || allowed.has('report-ops')) {
    allowed.add('report')
    allowed.add('report-infection')
    allowed.add('report-quality-monitor')
    allowed.add('report-adverse-summary')
    allowed.add('report-implant-trace')
    allowed.add('report-sterile-sample')
    allowed.add('report-perf')
    allowed.add('report-staff-workload')
    allowed.add('report-dept-consume')
    allowed.add('report-ster-load')
    allowed.add('report-cost-bill')
    allowed.add('report-dept-charge-summary')
    allowed.add('report-cost-compose')
    allowed.add('report-cost-diff')
    allowed.add('report-ops')
    allowed.add('report-reuse-flow')
    allowed.add('report-sterile-stock-warn')
    allowed.add('report-external-summary')
  }
  if (allowed.has('ster') || allowed.has('dept-replenish')) allowed.add('ster-dist')
  const hasDeptMenu = allowed.has('dept-mgmt') || allowed.has('dept-recv') || allowed.has('clinical')
    || allowed.has('dept-apply-query')
    || allowed.has('dept-item-apply')
  if (hasDeptMenu) {
    allowed.add('dept-mgmt')
    allowed.add('dept-recv')
    allowed.add('dept-wh')
    allowed.add('dept-receive')
    allowed.add('dept-stock')
    allowed.add('dept-return')
    allowed.add('dept-count-mgmt')
    allowed.add('dept-count')
    allowed.add('dept-count-query')
    allowed.add('dept-use')
    allowed.add('dept-use-sign')
    allowed.add('dept-use-trace')
    allowed.add('dept-use-report')
    allowed.add('dept-use-stat-report')
    allowed.add('dept-recv-report')
    allowed.add('dept-use-qty-report')
    allowed.add('dept-implant-reg')
  }
  const walk = (list) => {
    const out = []
    for (const n of list || []) {
      if (n.children?.length) {
        const kids = walk(n.children)
        if (kids.length || allowed.has(n.id)) {
          out.push({ ...n, children: kids.length ? kids : undefined })
        }
      } else if (allowed.has(n.id)) {
        out.push({ ...n })
      }
    }
    return out
  }
  return walk(nodes)
}
function readCurrentUserMenuAuth() {
  try {
    const list = JSON.parse(localStorage.getItem('cssd_menu_auth') || 'null')
    return Array.isArray(list) ? list : null
  } catch {
    return null
  }
}
function intersectMenuKeys(a, b) {
  if (!a) return b || []
  if (!b) return a || []
  const setB = new Set(b)
  return a.filter((k) => setB.has(k))
}
function applyAuthDialogTree(allowedKeys) {
  // null = 全量（仅组织机构授权）
  if (allowedKeys == null) {
    authDialogTree.value = authMenuTreeFull
  } else {
    authDialogTree.value = filterAuthMenuTree(authMenuTreeFull, allowedKeys)
  }
}
function authStorageKey(kind, id) {
  return `cssd_${kind}_menu_auth_${id}`
}
const orgDialogMode = ref('create') // create | edit | view
const orgSaving = ref(false)
const orgFormRef = ref(null)
const orgForm = reactive({
  id: '',
  campusCode: '',
  campusName: '',
  orgCode: '',
  socialCreditCode: '',
  address: '',
  contactName: '',
  contactPhone: '',
  isActive: 1,
  remark: ''
})
const orgRules = {
  campusCode: [{ required: true, message: '请输入机构编码', trigger: 'blur' }],
  campusName: [{ required: true, message: '请输入机构名称', trigger: 'blur' }]
}
const orgDialogTitle = computed(() => {
  if (orgDialogMode.value === 'edit') return '修改组织机构信息'
  if (orgDialogMode.value === 'view') return '查看组织机构信息'
  return '新增组织机构信息'
})

function orgIndex(i) {
  return (orgPage.value - 1) * orgPageSize.value + i + 1
}
function searchOrg() {
  orgPage.value = 1
  loadOrg()
}
function resetOrgQuery() {
  orgKeyword.value = ''
  searchOrg()
}
function onOrgPageSizeChange() {
  orgPage.value = 1
  loadOrg()
}
function onOrgSelectionChange(rows) {
  orgSelected.value = rows
}
function onOrgRowDblclick(row) {
  const selected = orgSelected.value.some((r) => r.id === row.id)
  orgTableRef.value?.toggleRowSelection(row, !selected)
}
function orgRowClassName({ row }) {
  return orgSelected.value.some((r) => r.id === row.id) ? 'org-row-selected' : ''
}

function fillOrgForm(row) {
  orgForm.id = row?.id || ''
  orgForm.campusCode = row?.campusCode || ''
  orgForm.campusName = row?.campusName || ''
  orgForm.orgCode = row?.orgCode || ''
  orgForm.socialCreditCode = row?.socialCreditCode || ''
  orgForm.address = row?.address || ''
  orgForm.contactName = row?.contactName || ''
  orgForm.contactPhone = row?.contactPhone || ''
  orgForm.isActive = row?.isActive ?? 1
  orgForm.remark = row?.remark || ''
}
function openOrgCreate() {
  if (!isPlatformAdmin.value) {
    ElMessage.warning('仅超级管理员可维护组织机构')
    return
  }
  orgDialogMode.value = 'create'
  resetOrgForm()
  orgDrawerVisible.value = true
}
function openOrgEdit(row) {
  if (!isPlatformAdmin.value) {
    openOrgView(row)
    return
  }
  orgDialogMode.value = 'edit'
  fillOrgForm(row)
  orgDrawerVisible.value = true
}
function openOrgView(row) {
  orgDialogMode.value = 'view'
  fillOrgForm(row)
  orgDrawerVisible.value = true
}
/** 待回显到授权树的 keys（弹窗 @opened 时应用） */
const authPendingKeys = ref([])
function mergeDefaultAuthKeys(keys) {
  const set = new Set(AUTH_DEFAULT_MENUS)
  ;(Array.isArray(keys) ? keys : []).forEach((k) => {
    if (k) set.add(k)
  })
  return [...set]
}
function parseMenuAuthField(raw) {
  if (Array.isArray(raw)) return raw
  if (typeof raw === 'string' && raw.trim()) {
    try {
      const v = JSON.parse(raw)
      return Array.isArray(v) ? v : []
    } catch {
      return []
    }
  }
  return []
}
function applyAuthTreeChecks() {
  const keys = mergeDefaultAuthKeys(authPendingKeys.value)
  nextTick(() => {
    // leafOnly=true：避免父节点 key（如 md）把未授权子菜单一并勾上
    authTreeRef.value?.setCheckedKeys(keys, true)
    authDeptTreeRef.value?.setCheckedKeys(authPendingDeptKeys.value || [], true)
    authWarehouseTreeRef.value?.setCheckedKeys(authPendingWarehouseKeys.value || [], true)
  })
}
function onAuthDialogOpened() {
  applyAuthTreeChecks()
}
function onAuthTreeCheckChange(data, checked) {
  // 首页默认授权，禁止取消
  if (data?.id === 'station' && !checked) {
    nextTick(() => {
      authTreeRef.value?.setChecked('station', true, false)
    })
  }
}
function buildAuthDeptTree(rows) {
  const list = Array.isArray(rows) ? rows : []
  const map = new Map()
  list.forEach((r) => {
    map.set(r.id, { id: r.id, label: `${r.deptCode}|${r.deptName}`, children: [] })
  })
  const roots = []
  list.forEach((r) => {
    const node = map.get(r.id)
    if (r.parentId && map.has(r.parentId)) map.get(r.parentId).children.push(node)
    else roots.push(node)
  })
  authDeptTreeData.value = [{ id: 'root', label: '科室', children: roots }]
}
function buildAuthWarehouseTree(rows) {
  const list = Array.isArray(rows) ? rows : []
  authWarehouseTreeData.value = [{
    id: 'root',
    label: '仓库',
    children: list.map((r) => ({
      id: r.id,
      label: `${r.warehouseCode || ''}|${r.warehouseName || ''}`.replace(/^\|/, '').replace(/\|$/, '') || r.id
    }))
  }]
}
async function loadAuthScopeTrees(orgId) {
  const oid = orgId || effectiveOrgId()
  try {
    const deptParams = { page: 1, size: 500 }
    if (oid) deptParams.orgId = oid
    const deptRes = await http.get('/md/depts', { params: deptParams })
    buildAuthDeptTree(deptRes.data.records || [])
  } catch {
    buildAuthDeptTree([])
  }
  try {
    const whParams = { page: 1, size: 500 }
    if (oid) whParams.orgId = oid
    const whRes = await http.get('/md/warehouses', { params: whParams })
    buildAuthWarehouseTree(whRes.data.records || [])
  } catch {
    buildAuthWarehouseTree([])
  }
}
function openMenuAuth(kind, row, label, presetKeys, allowedKeys, scopeAuth) {
  authTarget.value = { kind, id: row.id, label, row }
  authTab.value = 'menu'
  applyAuthDialogTree(allowedKeys === undefined ? null : allowedKeys)
  let keys = []
  // 显式传入数组（含空数组）时以接口结果为准，勿回退到可能过期的 localStorage
  if (Array.isArray(presetKeys)) {
    keys = presetKeys
  } else {
    try {
      keys = JSON.parse(localStorage.getItem(authStorageKey(kind, row.id)) || '[]')
    } catch {
      keys = []
    }
  }
  // 人员/角色授权：勾选结果限制在可见树内
  if (allowedKeys != null) {
    const visible = new Set(collectAuthKeys(authDialogTree.value))
    keys = keys.filter((k) => visible.has(k))
  }
  authPendingKeys.value = mergeDefaultAuthKeys(keys)
  authPendingDeptKeys.value = parseMenuAuthField(scopeAuth?.deptAuth)
  authPendingWarehouseKeys.value = parseMenuAuthField(scopeAuth?.warehouseAuth)
  authDialogVisible.value = true
}
async function openOrgAuth(row) {
  if (!isPlatformAdmin.value) {
    ElMessage.warning('仅超级管理员可维护组织机构')
    return
  }
  let keys = parseMenuAuthField(row.menuAuth)
  if (!keys.length) {
    try {
      keys = JSON.parse(localStorage.getItem(authStorageKey('campus', row.id)) || '[]')
    } catch {
      keys = []
    }
  }
  // 若库中无授权但账号已初始化，尝试从接口再取一次最新机构
  if (!keys.length) {
    try {
      const res = await http.get('/md/campuses', { params: { page: 1, size: 200, keyword: row.campusCode } })
      const hit = (res.data.records || []).find((r) => r.id === row.id)
      keys = parseMenuAuthField(hit?.menuAuth)
    } catch { /* ignore */ }
  }
  // 组织机构授权：展示完整菜单树
  openMenuAuth('campus', row, row.campusName || row.campusCode, keys, null)
}
async function openStaffAuth(row) {
  let keys = []
  let orgMenuAuth = []
  let deptAuth = []
  let warehouseAuth = []
  // 机构已授权菜单：始终单独拉取，作为人员授权树上限
  const org = orgRows.value.find((o) => o.id === row.orgId)
    || (await loadOrgForAuth(row.orgId))
  orgMenuAuth = parseMenuAuthField(org?.menuAuth)
  try {
    const res = await http.get(`/md/staffs/${row.id}/menu-auth`)
    keys = parseMenuAuthField(res.data?.menuAuth)
    deptAuth = parseMenuAuthField(res.data?.deptAuth)
    warehouseAuth = parseMenuAuthField(res.data?.warehouseAuth)
    const fromApi = parseMenuAuthField(res.data?.orgMenuAuth)
    if (fromApi.length) orgMenuAuth = fromApi
  } catch {
    try {
      keys = JSON.parse(localStorage.getItem(authStorageKey('staff', row.id)) || '[]')
    } catch {
      keys = []
    }
  }
  // 人员授权树 = 机构已授权 ∩（机构账号再与自身菜单取交集）；禁止展示未授权菜单
  let allowed = orgMenuAuth
  if (!isPlatformAdmin.value) {
    const mine = readCurrentUserMenuAuth() || []
    allowed = orgMenuAuth.length
      ? intersectMenuKeys(orgMenuAuth, mine)
      : mine
  }
  if (!allowed?.length) allowed = [...AUTH_DEFAULT_MENUS]
  await loadAuthScopeTrees(row.orgId || effectiveOrgId())
  openMenuAuth('staff', row, row.staffName || row.staffNo, keys, allowed, {
    deptAuth,
    warehouseAuth
  })
}
async function loadOrgForAuth(orgId) {
  if (!orgId) return null
  const hit = orgRows.value.find((o) => o.id === orgId)
  if (hit) return hit
  try {
    const res = await http.get('/md/campuses', { params: { page: 1, size: 200 } })
    const rows = res.data.records || []
    return rows.find((r) => r.id === orgId) || null
  } catch {
    return null
  }
}
function openPermAuth(row) {
  // 角色授权同样限制在当前登录账号可见菜单内（机构管理员不可授机构未授权项）
  const mine = readCurrentUserMenuAuth()
  const allowed = isPlatformAdmin.value ? null : (mine || [])
  openMenuAuth('role', { id: row.role }, row.roleName || row.role, undefined, allowed)
}
function authSelectAll() {
  if (!authShowScopeTabs.value || authTab.value === 'menu') {
    authTreeRef.value?.setCheckedKeys(collectAuthKeys(authDialogTree.value), false)
  } else if (authTab.value === 'dept') {
    authDeptTreeRef.value?.setCheckedKeys(collectAuthLeafKeys(authDeptTreeData.value), true)
  } else if (authTab.value === 'warehouse') {
    authWarehouseTreeRef.value?.setCheckedKeys(collectAuthLeafKeys(authWarehouseTreeData.value), true)
  }
}
function authClearAll() {
  if (!authShowScopeTabs.value || authTab.value === 'menu') {
    // 取消时仍保留默认「首页」
    authTreeRef.value?.setCheckedKeys([...AUTH_DEFAULT_MENUS], false)
  } else if (authTab.value === 'dept') {
    authDeptTreeRef.value?.setCheckedKeys([], true)
  } else if (authTab.value === 'warehouse') {
    authWarehouseTreeRef.value?.setCheckedKeys([], true)
  }
}
/** 收集授权树叶子节点 id（保存/回显只用叶子，避免父节点半选导致全勾） */
function collectAuthLeafKeys(nodes, out = []) {
  for (const n of nodes || []) {
    if (n.children?.length) collectAuthLeafKeys(n.children, out)
    else if (n.id && n.id !== 'root') out.push(n.id)
  }
  return out
}
async function submitMenuAuth() {
  const target = authTarget.value
  if (!target) return
  // 只取叶子勾选；不要合并 half-checked 父节点（否则下次 setCheckedKeys 会勾上全部子项）
  const checkedLeaves = authTreeRef.value?.getCheckedKeys?.(true) || []
  let keys = mergeDefaultAuthKeys(checkedLeaves)
  // 人员授权不得超出弹窗可见范围（机构已授权菜单）
  if (target.kind === 'staff' || target.kind === 'role') {
    const visibleLeaves = new Set(collectAuthLeafKeys(authDialogTree.value))
    keys = keys.filter((k) => visibleLeaves.has(k) || AUTH_DEFAULT_MENUS.includes(k))
    keys = mergeDefaultAuthKeys(keys)
  } else if (target.kind === 'campus') {
    // 机构授权同样只存叶子，父级由侧栏按子项推导
    const visibleLeaves = new Set(collectAuthLeafKeys(authDialogTree.value))
    keys = keys.filter((k) => visibleLeaves.has(k) || AUTH_DEFAULT_MENUS.includes(k))
    keys = mergeDefaultAuthKeys(keys)
  }
  const deptIds = (authDeptTreeRef.value?.getCheckedKeys?.(true) || [])
    .filter((id) => id && id !== 'root')
  const warehouseIds = (authWarehouseTreeRef.value?.getCheckedKeys?.(true) || [])
    .filter((id) => id && id !== 'root')
  localStorage.setItem(authStorageKey(target.kind, target.id), JSON.stringify(keys))
  if (target.kind === 'campus') {
    try {
      await http.put(`/md/campuses/${target.id}/menu-auth`, { menuKeys: keys })
      const row = orgRows.value.find((r) => r.id === target.id)
      if (row) row.menuAuth = JSON.stringify(keys)
    } catch (e) {
      ElMessage.error(e?.message || '保存机构授权失败')
      return
    }
  } else if (target.kind === 'staff') {
    try {
      const res = await http.put(`/md/staffs/${target.id}/menu-auth`, {
        menuKeys: keys,
        deptIds,
        warehouseIds
      })
      const saved = parseMenuAuthField(res.data?.menuAuth)
      keys = saved.length ? saved : keys
      localStorage.setItem(authStorageKey('staff', target.id), JSON.stringify(keys))
    } catch (e) {
      ElMessage.error(e?.message || '保存人员授权失败')
      return
    }
  }
  ElMessage.success(`已保存「${target.label}」授权`)
  authDialogVisible.value = false
  if (target.kind === 'role') loadPerms()
}
function resetOrgForm() {
  fillOrgForm(null)
  orgFormRef.value?.clearValidate?.()
}
async function submitOrgForm() {
  if (orgDialogMode.value === 'view') return
  if (!isPlatformAdmin.value) {
    ElMessage.warning('仅超级管理员可维护组织机构')
    return
  }
  const form = orgFormRef.value
  if (!form) return
  await form.validate(async (ok) => {
    if (!ok) return
    orgSaving.value = true
    try {
      const payload = {
        campusCode: orgForm.campusCode.trim(),
        campusName: orgForm.campusName.trim(),
        orgCode: orgForm.orgCode?.trim() || null,
        socialCreditCode: orgForm.socialCreditCode?.trim() || null,
        address: orgForm.address?.trim() || null,
        contactName: orgForm.contactName?.trim() || null,
        contactPhone: orgForm.contactPhone?.trim() || null,
        isActive: orgForm.isActive,
        remark: orgForm.remark?.trim() || null
      }
      if (orgDialogMode.value === 'edit') payload.id = orgForm.id
      await http.post('/md/campuses', payload)
      ElMessage.success(orgDialogMode.value === 'edit' ? '组织机构已修改' : '组织机构已新增')
      orgDrawerVisible.value = false
      await loadOrg()
    } finally {
      orgSaving.value = false
    }
  })
}
async function deleteOrgRow(row) {
  if (!isPlatformAdmin.value) {
    ElMessage.warning('仅超级管理员可维护组织机构')
    return
  }
  try {
    await ElMessageBox.confirm(`确认删除组织机构「${row.campusCode} ${row.campusName}」？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await http.delete(`/md/campuses/${row.id}`)
  ElMessage.success('已删除')
  await loadOrg()
}
async function initOrgRow(row) {
  if (!isPlatformAdmin.value) {
    ElMessage.warning('仅超级管理员可维护组织机构')
    return
  }
  let authKeys = mergeDefaultAuthKeys(parseMenuAuthField(row.menuAuth))
  if (authKeys.length <= AUTH_DEFAULT_MENUS.length) {
    try {
      authKeys = mergeDefaultAuthKeys(
        JSON.parse(localStorage.getItem(authStorageKey('campus', row.id)) || '[]')
      )
    } catch {
      authKeys = [...AUTH_DEFAULT_MENUS]
    }
  }
  if (authKeys.length <= AUTH_DEFAULT_MENUS.length) {
    ElMessage.warning('请先对该组织机构完成菜单授权（首页为默认），再执行初始化')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确认初始化组织机构「${row.campusCode} ${row.campusName}」？首次将生成管理员账号（cssd_01 / cssd_02…），密码与账号相同；已初始化过则不会重复建号。`,
      '初始化确认',
      {
        type: 'warning',
        confirmButtonText: '初始化',
        cancelButtonText: '取消'
      }
    )
  } catch {
    return
  }
  try {
    const res = await http.post(`/md/campuses/${row.id}/init-admin`, { menuKeys: authKeys })
    const data = res.data || {}
    const staffNo = data.staffNo || ''
    const staffId = data.staffId || ''
    if (staffId) {
      localStorage.setItem(authStorageKey('staff', staffId), JSON.stringify(data.menuAuth || authKeys))
    }
    if (data.alreadyInitialized) {
      await ElMessageBox.alert(
        `该机构已初始化，不再重复创建账号\n账号：${staffNo}\n姓名：${data.staffName || ''}`,
        '已初始化',
        { confirmButtonText: '知道了', type: 'info' }
      )
      return
    }
    await ElMessageBox.alert(
      `管理员账号已生成（仅保留已授权菜单，含默认首页）\n账号：${staffNo}\n密码：${data.password || staffNo}\n姓名：${data.staffName || ''}`,
      '初始化成功',
      { confirmButtonText: '知道了', type: 'success' }
    )
  } catch (e) {
    ElMessage.error(e?.response?.data?.message || e?.message || '初始化失败')
  }
}
function staffIndex(i) {
  return (staffPage.value - 1) * staffPageSize.value + i + 1
}
function searchStaff() {
  staffPage.value = 1
  loadStaff()
}
function resetStaffQuery() {
  staffKeyword.value = ''
  searchStaff()
}
function onStaffPageSizeChange() {
  staffPage.value = 1
  loadStaff()
}
function onStaffSelectionChange(rows) {
  staffSelected.value = rows
}
function onStaffRowDblclick(row) {
  const selected = staffSelected.value.some((r) => r.id === row.id)
  staffTableRef.value?.toggleRowSelection(row, !selected)
}
function staffRowClassName({ row }) {
  return staffSelected.value.some((r) => r.id === row.id) ? 'org-row-selected' : ''
}
async function loadStaffDeptLookup() {
  try {
    const oid = effectiveOrgId()
    const params = { page: 1, size: 500 }
    if (oid) params.orgId = oid
    const res = await http.get('/md/depts', { params })
    staffDeptLookup.value = res.data.records || []
  } catch {
    staffDeptLookup.value = []
  }
}
async function loadStaff() {
  refreshJobPostOptions()
  staffLoading.value = true
  try {
    await loadStaffDeptLookup()
    const scope = await resolveStaffOrgScope()
    const kw = staffKeyword.value?.trim() || undefined
    const params = {
      page: staffPage.value,
      size: staffPageSize.value,
      keyword: kw
    }
    if (staffRoleFilter.value) params.staffRole = staffRoleFilter.value
    const res = await http.get('/md/staffs', { params })
    let rows = res.data.records || []
    // 服务端已按机构/岗位/关键字分页；前端仅做归属兜底，禁止再 slice，否则 total 变成当前页条数、第 2 页会空
    const oid = listOrgId(scope)
    if (oid) {
      const filterScope = { ...scope, orgId: oid, isPlatform: false }
      rows = rows.filter((r) => rowBelongsToOrg(r, filterScope))
    }
    staffTotal.value = Number(res.data.total || 0)
    staffRows.value = rows
    staffSelected.value = []
    staffTableRef.value?.clearSelection?.()
  } finally {
    staffLoading.value = false
  }
}
function fillStaffForm(row) {
  staffForm.id = row?.id || ''
  staffForm.staffNo = row?.staffNo || ''
  staffForm.staffName = row?.staffName || ''
  staffForm.staffRole = row?.staffRole || defaultStaffRole()
  staffForm.password = row?.password || row?.staffNo || ''
  staffForm.age = row?.age ?? null
  staffForm.education = row?.education || ''
  staffForm.major = row?.major || ''
  staffForm.jobTitle = row?.jobTitle || ''
  staffForm.energyLevel = row?.energyLevel || ''
  staffForm.contactName = row?.contactName || ''
  staffForm.contactPhone = row?.contactPhone || ''
  staffForm.qq = row?.qq || ''
  staffForm.email = row?.email || ''
  staffForm.deptId = row?.deptId || ''
  staffForm.userType = normalizeStaffUserType(row)
  staffForm.orgId = row?.orgId || effectiveOrgId() || ''
  staffForm.isActive = row?.isActive ?? 1
  staffForm.remark = row?.remark || ''
}
/** 新增默认普通用户；cssd_* / 平台 admin 默认管理员 */
function normalizeStaffUserType(row) {
  if (!row) return 'normal'
  const raw = String(row.userType || '').toLowerCase()
  if (raw === 'admin') return 'admin'
  if (raw === 'normal') return 'normal'
  const no = String(row.staffNo || '')
  if (no.toLowerCase() === 'admin' || /^cssd_\d+$/i.test(no)) return 'admin'
  return 'normal'
}
function resetStaffForm() {
  fillStaffForm(null)
  staffFormTab.value = 'basic'
  staffTrainRows.value = []
  staffFormRef.value?.clearValidate?.()
}
async function loadStaffDeptOptions(orgId) {
  const oid = orgId || staffForm.orgId || effectiveOrgId()
  if (!oid) {
    staffDeptOptions.value = []
    return
  }
  try {
    const params = { page: 1, size: 500, orgId: oid }
    const res = await http.get('/md/depts', { params })
    staffDeptOptions.value = res.data.records || []
  } catch {
    staffDeptOptions.value = []
  }
}
async function onStaffOrgChange() {
  staffForm.deptId = ''
  await loadStaffDeptOptions(staffForm.orgId)
}
async function openStaffCreate() {
  refreshJobPostOptions()
  await loadOrgOptions()
  staffDialogMode.value = 'create'
  resetStaffForm()
  staffFormTab.value = 'basic'
  staffForm.password = ''
  if (!isPlatformAdmin.value) {
    const scope = await resolveStaffOrgScope()
    staffForm.orgId = scope.orgId || effectiveOrgId() || ''
  } else if (!staffForm.orgId) {
    staffForm.orgId = effectiveOrgId() || orgOptions.value[0]?.id || ''
  }
  await loadStaffDeptOptions(staffForm.orgId)
  staffDrawerVisible.value = true
}

/** 导入列（逻辑名，不含 *）；用户类型不进模板，导入固定为普通用户 */
const STAFF_IMPORT_HEADERS = [
  '工号', '姓名', '岗位名称', '密码', '年龄', '学历', '专业', '职称', '能级',
  '联系人', '联系电话', 'QQ', '电子邮箱', '科室名称', '是否启用', '备注'
]
const STAFF_IMPORT_REQUIRED = new Set(['工号', '姓名'])
const staffImportVisible = ref(false)
const staffImportFile = ref(null)
const staffImportFileName = ref('')
const staffImportRows = ref([])
const staffImportSaving = ref(false)
const staffImportDone = ref(0)
const staffImportTotal = ref(0)
const staffImportProgress = computed(() => {
  const total = staffImportTotal.value
  if (!total) return 0
  return Math.min(100, Math.round((staffImportDone.value / total) * 100))
})
function openStaffImport() {
  staffImportFile.value = null
  staffImportFileName.value = ''
  staffImportRows.value = []
  staffImportSaving.value = false
  staffImportDone.value = 0
  staffImportTotal.value = 0
  staffImportVisible.value = true
}
function downloadStaffImportTemplate() {
  refreshJobPostOptions()
  const escapeHtml = (s) => String(s ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
  const colCount = STAFF_IMPORT_HEADERS.length
  const cellStyle = "font-family:'等线',DengXian,sans-serif;font-size:12pt;border:0.5pt solid #000;text-align:center;vertical-align:middle;mso-number-format:'\\@';"
  const titleStyle = "font-family:'等线',DengXian,sans-serif;font-size:16pt;font-weight:bold;text-align:center;vertical-align:middle;border:none;"
  const headerCells = STAFF_IMPORT_HEADERS.map((h) => {
    const label = STAFF_IMPORT_REQUIRED.has(h) ? `${h}*` : h
    const color = STAFF_IMPORT_REQUIRED.has(h) ? 'color:#FF0000;font-weight:bold;' : 'font-weight:bold;'
    return `<td style="${cellStyle}${color}">${escapeHtml(label)}</td>`
  }).join('')
  const sampleRole = (jobPostOptions.value.find((p) => p.code === 'admin') || jobPostOptions.value[0] || { name: '管理员' }).name
  const sampleVals = ['10283', '张三', sampleRole, '10283', '30', '本科', '护理', '护师', 'N1', '张三', '13800000000', '', '', '', '1', '']
  const dataCells = sampleVals.map((v) => `<td style="${cellStyle}">${escapeHtml(v)}</td>`).join('')
  const html = `<html xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:x="urn:schemas-microsoft-com:office:excel" xmlns="http://www.w3.org/TR/REC-html40">
<head><meta charset="UTF-8">
<!--[if gte mso 9]><xml><x:ExcelWorkbook><x:ExcelWorksheets><x:ExcelWorksheet>
<x:Name>人员档案导入</x:Name>
<x:WorksheetOptions><x:DisplayGridlines/></x:WorksheetOptions>
</x:ExcelWorksheet></x:ExcelWorksheets></x:ExcelWorkbook></xml><![endif]-->
</head>
<body>
<table border="0" cellspacing="0" cellpadding="4">
<tr><td colspan="${colCount}" style="${titleStyle}">人员档案导入</td></tr>
<tr>${headerCells}</tr>
<tr>${dataCells}</tr>
</table>
</body></html>`
  const blob = new Blob(['\ufeff' + html], { type: 'application/vnd.ms-excel;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = '人员档案导入模板.xls'
  a.click()
  URL.revokeObjectURL(url)
  ElMessage.success('模板已下载（.xls，可用 Excel 打开编辑）')
}
function onStaffImportFileChange(file) {
  staffImportFile.value = file?.raw || null
  staffImportFileName.value = file?.name || ''
  staffImportRows.value = []
  if (staffImportFile.value) {
    nextTick(() => parseStaffImportFile())
  }
}
function normalizeImportHeader(h) {
  return String(h || '')
    .replace(/^\ufeff/, '')
    .replace(/[\u200B-\u200D\uFEFF]/g, '')
    .replace(/^["'\s]+|["'\s]+$/g, '')
    .replace(/\s+/g, '')
    .trim()
}
function detectCsvDelimiter(headerLine) {
  const candidates = [',', '\t', ';', '，']
  let best = ','
  let bestCount = -1
  for (const d of candidates) {
    const count = splitCsvLine(headerLine, d).filter(Boolean).length
    if (count > bestCount) {
      bestCount = count
      best = d
    }
  }
  return best
}
function splitCsvLine(line, delimiter = ',') {
  const out = []
  let cur = ''
  let inQ = false
  for (let i = 0; i < line.length; i++) {
    const ch = line[i]
    if (ch === '"') {
      if (inQ && line[i + 1] === '"') { cur += '"'; i++ }
      else inQ = !inQ
    } else if (ch === delimiter && !inQ) {
      out.push(cur)
      cur = ''
    } else cur += ch
  }
  out.push(cur)
  return out.map((s) => String(s || '').replace(/^\ufeff/, '').replace(/[\u200B-\u200D\uFEFF]/g, '').trim())
}
function decodeImportBuffer(buf) {
  const encodings = ['utf-8', 'gb18030', 'gbk']
  let fallback = ''
  for (const enc of encodings) {
    try {
      const text = new TextDecoder(enc, { fatal: false }).decode(buf)
      if (!fallback) fallback = text
      if (/工号/.test(text) && /姓名/.test(text)) return text
      if (!text.includes('\uFFFD') && /工号/.test(text)) return text
    } catch { /* try next */ }
  }
  return fallback || new TextDecoder('utf-8').decode(buf)
}
function parseHtmlTableRows(html) {
  const doc = new DOMParser().parseFromString(html, 'text/html')
  const table = doc.querySelector('table')
  if (!table) return null
  const rows = []
  table.querySelectorAll('tr').forEach((tr) => {
    const cells = [...tr.querySelectorAll('th,td')].map((td) => String(td.textContent || '').replace(/^\ufeff/, '').replace(/[\u200B-\u200D\uFEFF]/g, '').trim())
    if (cells.some((c) => c)) rows.push(cells)
  })
  return rows.length ? rows : null
}
function resolveHeaderIndex(headers) {
  const aliases = {
    工号: ['工号', '工号*', '员工号', '用户名', '账号'],
    姓名: ['姓名', '姓名*', '名称', '员工姓名'],
    岗位名称: ['岗位名称', '岗位', '岗位编码', '角色编码', 'staffRole'],
    密码: ['密码', '口令', 'password'],
    年龄: ['年龄'],
    学历: ['学历'],
    专业: ['专业'],
    职称: ['职称'],
    能级: ['能级', '能级（层级）', '层级'],
    联系人: ['联系人'],
    联系电话: ['联系电话', '电话', '手机'],
    QQ: ['QQ', 'qq'],
    电子邮箱: ['电子邮箱', '邮箱', 'email', 'Email'],
    科室名称: ['科室名称', '科室', '科室编码', '部门编码', '部门名称'],
    是否启用: ['是否启用', '启用'],
    备注: ['备注']
  }
  const map = {}
  Object.keys(aliases).forEach((key) => {
    const i = headers.findIndex((h) => {
      const nh = normalizeImportHeader(h).replace(/\*+$/, '')
      return aliases[key].some((a) => {
        const na = normalizeImportHeader(a).replace(/\*+$/, '')
        return nh === na || nh.includes(na) || na.includes(nh)
      })
    })
    map[key] = i
  })
  return map
}
function pickHeaderRow(matrix) {
  const scan = Math.min(matrix.length, 8)
  for (let i = 0; i < scan; i++) {
    const headers = (matrix[i] || []).map(normalizeImportHeader)
    const col = resolveHeaderIndex(headers)
    if (col['工号'] >= 0 && col['姓名'] >= 0) {
      return { headerIndex: i, headers, col }
    }
    // 模板固定列序兜底（跳过标题行）
    const first = headers[0] || ''
    if (headers.length >= 2 && (first === '工号' || first === '工号*' || first.includes('工号'))) {
      const fixed = {}
      STAFF_IMPORT_HEADERS.forEach((h, idx) => { fixed[h] = idx })
      return { headerIndex: i, headers, col: fixed }
    }
  }
  return null
}
function matchStaffRoleByLabel(raw) {
  const posts = jobPostOptions.value.length ? jobPostOptions.value : readJobPosts()
  const v = String(raw || '').trim()
  if (!v) return { code: defaultStaffRole(), name: roleLabel(defaultStaffRole()), ok: true }
  const nv = normalizeImportHeader(v)
  const byName = posts.find((p) => String(p.name) === v || normalizeImportHeader(p.name) === nv)
  if (byName) return { code: byName.code, name: byName.name, ok: true }
  // 兼容旧模板误填编码
  const byCode = posts.find((p) => String(p.code) === v || normalizeImportHeader(p.code) === nv)
  if (byCode) return { code: byCode.code, name: byCode.name, ok: true }
  return { code: '', name: v, ok: false }
}
function matchDeptByLabel(raw) {
  const v = String(raw || '').trim()
  if (!v) return { hit: null, ok: true }
  const nv = normalizeImportHeader(v)
  const hit = staffDeptLookup.value.find((d) => {
    const name = String(d.deptName || '')
    const code = String(d.deptCode || '')
    return name === v || normalizeImportHeader(name) === nv
      || code === v || normalizeImportHeader(code) === nv
  })
  return { hit: hit || null, ok: !!hit }
}
/** 拉取本机构已有工号，供导入解析时查重 */
async function loadExistingStaffNoSet() {
  const set = new Set()
  const size = 500
  try {
    const first = await http.get('/md/staffs', { params: { page: 1, size } })
    for (const r of (first.data.records || [])) {
      const no = String(r.staffNo || '').trim()
      if (no) set.add(no)
    }
    const total = Number(first.data.total || 0)
    const pages = Math.min(Math.ceil(total / size) || 1, 40)
    for (let page = 2; page <= pages; page++) {
      const res = await http.get('/md/staffs', { params: { page, size } })
      for (const r of (res.data.records || [])) {
        const no = String(r.staffNo || '').trim()
        if (no) set.add(no)
      }
    }
  } catch { /* 查重失败时仍允许解析，导入时由后端兜底 */ }
  return set
}
async function parseStaffImportFile() {
  if (!staffImportFile.value) {
    ElMessage.warning('请先选择文件')
    return
  }
  refreshJobPostOptions()
  await loadStaffDeptLookup()
  const existingStaffNos = await loadExistingStaffNoSet()
  const buf = await staffImportFile.value.arrayBuffer()
  const text = decodeImportBuffer(buf)
  const candidates = []
  if (/<table[\s>]/i.test(text)) {
    const htmlMatrix = parseHtmlTableRows(text)
    if (htmlMatrix?.length) candidates.push(htmlMatrix)
  }
  {
    const lines = text.replace(/^\ufeff/, '').split(/\r?\n/).filter((l) => l.trim())
    if (lines.length) {
      const delimiter = detectCsvDelimiter(lines[0])
      candidates.push(lines.map((l) => splitCsvLine(l, delimiter)))
      for (const d of [',', '\t', ';', '，']) {
        if (d === delimiter) continue
        candidates.push(lines.map((l) => splitCsvLine(l, d)))
      }
    }
  }
  let picked = null
  let matrix = null
  for (const m of candidates) {
    const hit = pickHeaderRow(m)
    if (hit) {
      matrix = m
      picked = hit
      break
    }
  }
  if (!picked || !matrix) {
    const preview = (candidates[0]?.[0] || []).map(normalizeImportHeader).filter(Boolean).slice(0, 8).join('、')
    ElMessage.error(preview
      ? `模板表头不正确（识别到：${preview}），请重新点击「下载模板」后再选择该文件解析`
      : '未能识别文件内容，请重新下载模板')
    staffImportRows.value = []
    return
  }
  const { headerIndex, col } = picked
  const getFrom = (cols, key) => {
    const i = col[key]
    return i >= 0 ? String(cols[i] ?? '').trim() : ''
  }
  const rows = []
  const seenInFile = new Set()
  for (let li = headerIndex + 1; li < matrix.length; li++) {
    const cols = matrix[li]
    const staffNo = getFrom(cols, '工号')
    const staffName = getFrom(cols, '姓名')
    if (!staffNo && !staffName) continue
    // 跳过仍是表头/标题的误解析行
    if (normalizeImportHeader(staffNo).includes('工号') || staffName === '人员档案导入') continue
    const roleHit = matchStaffRoleByLabel(getFrom(cols, '岗位名称'))
    const deptRaw = getFrom(cols, '科室名称')
    const deptHit = matchDeptByLabel(deptRaw)
    const activeRaw = getFrom(cols, '是否启用')
    const isActive = activeRaw === '0' || activeRaw === '否' || activeRaw.toLowerCase() === 'false' ? 0 : 1
    const ageRaw = getFrom(cols, '年龄')
    const errors = []
    if (!staffNo) errors.push('缺工号')
    if (!staffName) errors.push('缺姓名')
    if (!roleHit.ok) errors.push('岗位名称无效')
    if (deptRaw && !deptHit.ok) errors.push('科室名称无效')
    if (staffNo && existingStaffNos.has(staffNo)) {
      errors.push('系统已存在，请勿重复导入')
    } else if (staffNo && seenInFile.has(staffNo)) {
      errors.push('文件内工号重复')
    }
    if (staffNo) seenInFile.add(staffNo)
    rows.push({
      staffNo,
      staffName,
      staffRole: roleHit.code || defaultStaffRole(),
      roleName: roleHit.name || roleLabel(roleHit.code),
      password: getFrom(cols, '密码') || staffNo,
      age: ageRaw ? Number(ageRaw) : null,
      education: getFrom(cols, '学历') || null,
      major: getFrom(cols, '专业') || null,
      jobTitle: getFrom(cols, '职称') || null,
      energyLevel: getFrom(cols, '能级') || null,
      contactName: getFrom(cols, '联系人') || null,
      contactPhone: getFrom(cols, '联系电话') || null,
      qq: getFrom(cols, 'QQ') || null,
      email: getFrom(cols, '电子邮箱') || null,
      deptName: deptHit.hit?.deptName || deptRaw || '',
      deptId: deptHit.hit?.id || null,
      userType: 'normal',
      isActive,
      remark: getFrom(cols, '备注') || null,
      error: errors.join('；')
    })
  }
  staffImportRows.value = rows
  if (!rows.length) ElMessage.warning('未解析到数据行，请在模板中填写后再解析')
  else {
    const dup = rows.filter((r) => r.error && String(r.error).includes('系统已存在')).length
    const tip = dup ? `，其中 ${dup} 条工号系统已存在` : ''
    ElMessage.success(`已解析 ${rows.length} 行${tip}`)
  }
}
async function submitStaffImport() {
  if (!staffImportRows.value.length) {
    ElMessage.warning('请先解析出数据后再导入')
    return
  }
  if (staffImportRows.value.some((r) => r.error)) {
    ElMessage.warning('有校验未通过的请核对！')
    return
  }
  const rows = staffImportRows.value
  staffImportSaving.value = true
  staffImportDone.value = 0
  staffImportTotal.value = rows.length
  let ok = 0
  let fail = 0
  try {
    const orgId = effectiveOrgId() || orgOptions.value[0]?.id || null
    const orgHit = orgOptions.value.find((o) => o.id === orgId)
    for (const r of rows) {
      try {
        await http.post('/md/staffs', {
          staffNo: r.staffNo,
          staffName: r.staffName,
          staffRole: r.staffRole,
          password: r.password,
          age: Number.isFinite(r.age) ? r.age : null,
          education: r.education,
          major: r.major,
          jobTitle: r.jobTitle,
          energyLevel: r.energyLevel,
          contactName: r.contactName,
          contactPhone: r.contactPhone,
          qq: r.qq,
          email: r.email,
          deptId: r.deptId,
          userType: 'normal',
          orgId,
          orgCode: orgHit?.campusCode || null,
          isActive: r.isActive,
          remark: r.remark
        })
        ok++
      } catch {
        fail++
      } finally {
        staffImportDone.value += 1
      }
    }
    ElMessage.success(`导入完成：成功 ${ok} 条${fail ? `，失败 ${fail} 条` : ''}`)
    if (ok) {
      staffImportVisible.value = false
      await loadStaff()
    }
  } finally {
    staffImportSaving.value = false
  }
}
/** 新增时：密码为空则跟随工号作为默认明文 */
watch(
  () => staffForm.staffNo,
  (no) => {
    if (staffDialogMode.value !== 'create') return
    if (!staffForm.password?.trim()) {
      staffForm.password = (no || '').trim()
    }
  }
)
async function openStaffEdit(row) {
  refreshJobPostOptions()
  await loadOrgOptions()
  staffDialogMode.value = 'edit'
  staffFormTab.value = 'basic'
  staffTrainRows.value = []
  fillStaffForm(row)
  if (!isPlatformAdmin.value) {
    const scope = await resolveStaffOrgScope()
    staffForm.orgId = scope.orgId || staffForm.orgId || effectiveOrgId() || ''
  }
  await loadStaffDeptOptions(staffForm.orgId)
  staffDrawerVisible.value = true
}
async function submitStaffForm() {
  const form = staffFormRef.value
  if (!form) return
  await form.validate(async (ok) => {
    if (!ok) return
    staffSaving.value = true
    try {
      const orgHit = orgOptions.value.find((o) => o.id === staffForm.orgId)
      const payload = {
        staffNo: staffForm.staffNo.trim(),
        staffName: staffForm.staffName.trim(),
        staffRole: staffForm.staffRole,
        password: staffForm.password?.trim() || staffForm.staffNo.trim(),
        age: staffForm.age == null || staffForm.age === '' ? null : Number(staffForm.age),
        education: staffForm.education?.trim() || null,
        major: staffForm.major?.trim() || null,
        jobTitle: staffForm.jobTitle?.trim() || null,
        energyLevel: staffForm.energyLevel?.trim() || null,
        contactName: staffForm.contactName?.trim() || null,
        contactPhone: staffForm.contactPhone?.trim() || null,
        qq: staffForm.qq?.trim() || null,
        email: staffForm.email?.trim() || null,
        deptId: staffForm.deptId || null,
        userType: canEditStaffUserType.value ? (staffForm.userType || 'normal') : staffForm.userType || 'normal',
        orgId: staffForm.orgId || null,
        orgCode: orgHit?.campusCode || null,
        isActive: staffForm.isActive,
        remark: staffForm.remark?.trim() || null
      }
      if (staffDialogMode.value === 'edit') payload.id = staffForm.id
      await http.post('/md/staffs', payload)
      ElMessage.success(staffDialogMode.value === 'edit' ? '人员档案已修改' : '人员档案已新增')
      staffDrawerVisible.value = false
      await loadStaff()
    } finally {
      staffSaving.value = false
    }
  })
}
async function deleteStaffRow(row) {
  try {
    await ElMessageBox.confirm(`确认删除人员「${row.staffNo} ${row.staffName}」？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await http.delete(`/md/staffs/${row.id}`)
  localStorage.removeItem(authStorageKey('staff', row.id))
  ElMessage.success('已删除')
  await loadStaff()
}

/** 系统配置：岗位/供应商类型/设备状态仍本地维护；院内参数读写 cssd_sys_config */
const sysCampusOptions = ref([])
const sysCampusId = ref('')
const sysNameKw = ref('')
const sysCategoryId = ref('basic')
const sysTreeRef = ref(null)
const sysConfigPanelRef = ref(null)
const sysConfigLoading = ref(false)
const sysConfigRows = ref([])
const sysConfigDrawerVisible = ref(false)
const sysConfigDialogMode = ref('create')
const sysConfigFormRef = ref(null)
const sysConfigForm = reactive({
  id: '',
  code: '',
  name: '',
  value1: '',
  value2: ''
})
const sysConfigRules = {
  code: [{ required: true, message: '请输入编号', trigger: 'blur' }],
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }]
}
const isDictLikeSysCategory = computed(() =>
  sysCategoryId.value === JOB_POST_CATEGORY
  || sysCategoryId.value === VENDOR_TYPE_CATEGORY
  || sysCategoryId.value === DEVICE_STATUS_CATEGORY
)
const sysConfigDialogTitle = computed(() => {
  const cat = sysCategoryId.value
  if (sysConfigDialogMode.value === 'edit') {
    if (cat === JOB_POST_CATEGORY) return '修改岗位'
    if (cat === VENDOR_TYPE_CATEGORY) return '修改供应商类型'
    if (cat === DEVICE_STATUS_CATEGORY) return '修改设备状态'
    return '修改系统参数'
  }
  if (cat === JOB_POST_CATEGORY) return '新增岗位'
  if (cat === VENDOR_TYPE_CATEGORY) return '新增供应商类型'
  if (cat === DEVICE_STATUS_CATEGORY) return '新增设备状态'
  return '新增系统参数'
})
const sysConfigCodeLabel = computed(() => {
  if (sysCategoryId.value === JOB_POST_CATEGORY) return '岗位编码'
  if (sysCategoryId.value === VENDOR_TYPE_CATEGORY) return '类型编码'
  if (sysCategoryId.value === DEVICE_STATUS_CATEGORY) return '状态编码'
  return '参数键'
})
const sysConfigNameLabel = computed(() => {
  if (sysCategoryId.value === JOB_POST_CATEGORY) return '岗位名称'
  if (sysCategoryId.value === VENDOR_TYPE_CATEGORY) return '类型名称'
  if (sysCategoryId.value === DEVICE_STATUS_CATEGORY) return '状态名称'
  return '说明'
})
const sysConfigCodePlaceholder = computed(() => {
  if (sysCategoryId.value === JOB_POST_CATEGORY) return '如 admin'
  if (sysCategoryId.value === VENDOR_TYPE_CATEGORY) return '如 implant'
  if (sysCategoryId.value === DEVICE_STATUS_CATEGORY) return '如 in_use'
  return '参数键'
})
const sysConfigNamePlaceholder = computed(() => {
  if (sysCategoryId.value === JOB_POST_CATEGORY) return '如 管理员'
  if (sysCategoryId.value === VENDOR_TYPE_CATEGORY) return '如 植入物供应商'
  if (sysCategoryId.value === DEVICE_STATUS_CATEGORY) return '如 在用'
  return '参数说明'
})
const sysSettingsVisible = ref(false)
const sysSettingsLoading = ref(false)
const sysSettingsRows = ref([])
const SYS_CONFIG_DEFAULTS = {
  'hospital.name': '演示医院',
  'his.base-url': 'mock://his',
  'expire.warn.days': '7',
  'recycle.overdue.days': '3',
  'ster.release.wait_bio': '1',
  'basket.allow_remove': '1',
  'pack.safety.stock': '2',
  'material.default.shelf_days': '14'
}
const sysConfigTree = [
  {
    id: 'root',
    label: '系统参数',
    children: [
      { id: 'basic', label: '基础参数|01' },
      { id: JOB_POST_CATEGORY, label: '岗位维护' },
      { id: VENDOR_TYPE_CATEGORY, label: '供应商类型维护' },
      { id: DEVICE_STATUS_CATEGORY, label: '设备状态' },
      { id: 'expire', label: '效期提醒|05' },
      { id: 'recycle', label: '回收参数|10' },
      { id: 'wash', label: '清洗参数|15' },
      { id: 'pack', label: '包装参数|20' },
      { id: 'ster', label: '灭菌参数|25' },
      { id: 'dist', label: '发放参数|30' },
      { id: 'print', label: '打印参数|35' },
      { id: 'trace', label: '追溯参数|40' },
      { id: 'api', label: '接口参数|45' }
    ]
  }
]
const sysConfigSeed = {
  basic: [
    { code: '01', name: '默认院区编码', value1: '', value2: '' },
    { code: '02', name: '系统标题', value1: '消毒供应追溯系统软件', value2: '' }
  ],
  expire: [
    { code: '01', name: '近效期天数', value1: '7', value2: '天' },
    { code: '02', name: '过期预警', value1: '1', value2: '启用' }
  ],
  recycle: [{ code: '01', name: '回收超时(分钟)', value1: '120', value2: '' }],
  wash: [{ code: '01', name: '清洗默认程序', value1: '标准', value2: '' }],
  pack: [{ code: '01', name: '包装核对双人', value1: '1', value2: '是' }],
  ster: [{ code: '01', name: '灭菌温级默认', value1: '高温', value2: '' }],
  dist: [{ code: '01', name: '发放签收必填', value1: '1', value2: '是' }],
  print: [{ code: '01', name: '标签打印机', value1: '', value2: '' }],
  trace: [{ code: '01', name: '追溯保留月数', value1: '36', value2: '' }],
  api: [{ code: '01', name: 'HIS 同步开关', value1: '0', value2: '关闭' }]
}
function sysConfigStorageKey(campusId, categoryId) {
  return `cssd_sys_config_${campusId || 'default'}_${categoryId || 'basic'}`
}
function readSysConfigStore(campusId, categoryId) {
  if (categoryId === JOB_POST_CATEGORY) return readJobPosts()
  if (categoryId === VENDOR_TYPE_CATEGORY) return readVendorTypes()
  if (categoryId === DEVICE_STATUS_CATEGORY) return readDeviceStatuses()
  try {
    const raw = localStorage.getItem(sysConfigStorageKey(campusId, categoryId))
    if (raw) {
      const list = JSON.parse(raw)
      if (Array.isArray(list)) return list
    }
  } catch { /* ignore */ }
  const seed = sysConfigSeed[categoryId] || []
  return seed.map((r, i) => ({
    id: `${categoryId}_${r.code}_${i}`,
    code: r.code,
    name: r.name,
    value1: r.value1,
    value2: r.value2
  }))
}
function writeSysConfigStore(campusId, categoryId, rows) {
  if (categoryId === JOB_POST_CATEGORY) {
    writeJobPosts(rows)
    return
  }
  if (categoryId === VENDOR_TYPE_CATEGORY) {
    writeVendorTypes(rows)
    return
  }
  if (categoryId === DEVICE_STATUS_CATEGORY) {
    writeDeviceStatuses(rows)
    return
  }
  localStorage.setItem(sysConfigStorageKey(campusId, categoryId), JSON.stringify(rows))
}
async function loadSysConfigPage() {
  refreshJobPostOptions()
  refreshVendorTypeOptions()
  refreshDeviceStatusOptions()
  try {
    const res = await http.get('/md/campuses', { params: { size: 200 } })
    sysCampusOptions.value = res.data.records || []
    if (!sysCampusId.value && sysCampusOptions.value.length) {
      sysCampusId.value = sysCampusOptions.value[0].id
    }
  } catch {
    sysCampusOptions.value = []
  }
  nextTick(() => {
    sysTreeRef.value?.setCurrentKey?.(sysCategoryId.value)
  })
  loadSysConfigRows()
}
function sysConfigDisplayValue(row) {
  const key = row?.configKey || row?.code
  const value = row?.configValue ?? row?.value1
  if (key === 'ster.release.wait_bio') return value === '1' ? '是' : '否'
  if (key === 'basket.allow_remove') return value === '1' ? '允许' : '不允许'
  return value || ''
}
function mapSysConfigItem(item) {
  return {
    id: item.id || item.configKey,
    code: item.configKey,
    name: item.valueLabel,
    value1: sysConfigDisplayValue(item),
    value2: item.remark || '',
    locked: !!item.locked,
    category: item.category,
    configKey: item.configKey,
    configValue: item.configValue,
    valueLabel: item.valueLabel,
    remark: item.remark || ''
  }
}
async function fetchSysConfigItems() {
  const res = await http.get('/sys/config-items')
  return Array.isArray(res.data) ? res.data : []
}
async function loadSysConfigRows() {
  sysConfigLoading.value = true
  try {
    if (isDictLikeSysCategory.value) {
      let rows = readSysConfigStore(sysCampusId.value, sysCategoryId.value)
      const kw = sysNameKw.value?.trim()
      if (kw) {
        rows = rows.filter((r) => (r.name || '').includes(kw) || (r.code || '').includes(kw))
      }
      sysConfigRows.value = rows
      return
    }
    const items = await fetchSysConfigItems()
    const category = sysCategoryId.value
    let rows = items
      .filter((item) => !category || category === 'root' || item.category === category || (category === 'basic' && item.category === 'api'))
      .map(mapSysConfigItem)
    const kw = sysNameKw.value?.trim()
    if (kw) {
      rows = rows.filter((r) => (r.name || '').includes(kw) || (r.code || '').includes(kw) || (r.value1 || '').includes(kw))
    }
    sysConfigRows.value = rows
  } catch {
    if (!isDictLikeSysCategory.value) sysConfigRows.value = []
  } finally {
    sysConfigLoading.value = false
  }
}
function resetSysConfigQuery() {
  sysNameKw.value = ''
  loadSysConfigRows()
}
function onSysCategoryClick(data) {
  if (!data || data.id === 'root') return
  // 分组节点若无自身参数表，优先进入其下第一个子项（如基础参数 → 岗位维护可手动点选）
  sysCategoryId.value = data.id
  loadSysConfigRows()
}
function fillSysConfigForm(row) {
  sysConfigForm.id = row?.id || ''
  sysConfigForm.code = row?.code || ''
  sysConfigForm.name = row?.name || ''
  sysConfigForm.value1 = row?.configValue ?? row?.value1 ?? ''
  sysConfigForm.value2 = row?.value2 || ''
}
function resetSysConfigForm() {
  fillSysConfigForm(null)
  sysConfigFormRef.value?.clearValidate?.()
}
function openSysConfigCreate() {
  if (!isDictLikeSysCategory.value) {
    ElMessage.warning('院内参数由系统预置，请修改现有参数')
    return
  }
  if (!sysCategoryId.value || sysCategoryId.value === 'root') {
    ElMessage.warning('请先选择左侧参数分类')
    return
  }
  sysConfigDialogMode.value = 'create'
  resetSysConfigForm()
  sysConfigDrawerVisible.value = true
}
function openSysConfigEdit(row) {
  if (!isDictLikeSysCategory.value && row?.locked) {
    ElMessage.warning(row.code === 'his.base-url' ? '一期 HIS 保持 Mock，不能改地址' : '放行须等生物保持开启，放宽须另提需求')
    return
  }
  sysConfigDialogMode.value = 'edit'
  fillSysConfigForm(row)
  sysConfigDrawerVisible.value = true
}
async function submitSysConfigForm() {
  const form = sysConfigFormRef.value
  if (!form) return
  await form.validate(async (ok) => {
    if (!ok) return
    if (!isDictLikeSysCategory.value) {
      await http.put('/sys/configs', {
        configKey: sysConfigForm.code.trim(),
        configValue: (sysConfigForm.value1 || '').trim()
      })
      sysConfigDrawerVisible.value = false
      ElMessage.success('参数已修改')
      await loadSysConfigRows()
      if (sysSettingsVisible.value) await loadSysSettingsRows()
      return
    }
    const rows = readSysConfigStore(sysCampusId.value, sysCategoryId.value)
    if (sysConfigDialogMode.value === 'edit') {
      const idx = rows.findIndex((r) => r.id === sysConfigForm.id)
      if (idx >= 0) {
        rows[idx] = {
          ...rows[idx],
          code: sysConfigForm.code.trim(),
          name: sysConfigForm.name.trim(),
          value1: sysConfigForm.value1?.trim() || '',
          value2: sysConfigForm.value2?.trim() || ''
        }
      }
    } else {
      rows.push({
        id: `${Date.now()}_${Math.random().toString(36).slice(2, 8)}`,
        code: sysConfigForm.code.trim(),
        name: sysConfigForm.name.trim(),
        value1: sysConfigForm.value1?.trim() || '',
        value2: sysConfigForm.value2?.trim() || ''
      })
    }
    writeSysConfigStore(sysCampusId.value, sysCategoryId.value, rows)
    sysConfigDrawerVisible.value = false
    ElMessage.success(sysConfigDialogMode.value === 'edit' ? '参数已修改' : '参数已新增')
    loadSysConfigRows()
  })
}
async function deleteSysConfigRow(row) {
  if (!isDictLikeSysCategory.value) {
    ElMessage.warning('院内参数不能删除')
    return
  }
  try {
    await ElMessageBox.confirm(`确认删除参数「${row.code} ${row.name}」？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  const rows = readSysConfigStore(sysCampusId.value, sysCategoryId.value).filter((r) => r.id !== row.id)
  writeSysConfigStore(sysCampusId.value, sysCategoryId.value, rows)
  ElMessage.success('已删除')
  loadSysConfigRows()
}
async function initSysConfigCategory() {
  if (!sysCategoryId.value || sysCategoryId.value === 'root') {
    ElMessage.warning('请先选择左侧参数分类')
    return
  }
  try {
    await ElMessageBox.confirm('确认将该分类参数恢复为初始默认值？', '初始化确认', {
      type: 'warning',
      confirmButtonText: '初始化',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  if (sysCategoryId.value === JOB_POST_CATEGORY) {
    localStorage.removeItem(orgScopedStorageKey(JOB_POST_STORAGE))
    refreshJobPostOptions()
  } else if (sysCategoryId.value === VENDOR_TYPE_CATEGORY) {
    localStorage.removeItem(orgScopedStorageKey(VENDOR_TYPE_STORAGE))
    refreshVendorTypeOptions()
  } else if (sysCategoryId.value === DEVICE_STATUS_CATEGORY) {
    localStorage.removeItem(orgScopedStorageKey(DEVICE_STATUS_STORAGE))
    refreshDeviceStatusOptions()
  } else {
    const items = await fetchSysConfigItems()
    const category = sysCategoryId.value
    const targets = items.filter((item) => item.category === category || (category === 'basic' && item.category === 'api'))
    for (const item of targets) {
      if (item.locked) continue
      const def = SYS_CONFIG_DEFAULTS[item.configKey]
      if (def == null || def === item.configValue) continue
      await http.put('/sys/configs', { configKey: item.configKey, configValue: def })
    }
  }
  ElMessage.success('已初始化')
  await loadSysConfigRows()
}
async function loadSysSettingsRows() {
  sysSettingsLoading.value = true
  try {
    sysSettingsRows.value = await fetchSysConfigItems()
  } catch {
    sysSettingsRows.value = []
  } finally {
    sysSettingsLoading.value = false
  }
}
async function onSysConfigSettings() {
  sysSettingsVisible.value = true
  await loadSysSettingsRows()
}
function openSysSettingEdit(row) {
  if (row?.locked) {
    ElMessage.warning(row.configKey === 'his.base-url' ? '一期 HIS 保持 Mock，不能改地址' : '放行须等生物保持开启，放宽须另提需求')
    return
  }
  sysCategoryId.value = row.category === 'api' ? 'basic' : (row.category || sysCategoryId.value)
  openSysConfigEdit(mapSysConfigItem(row))
}
const mdCampusOptions = ref([])
async function loadMdCampusOptions() {
  try {
    const scope = await resolveStaffOrgScope()
    const oid = listOrgId(scope)
    const res = await http.get('/md/areas', {
      params: { size: 200, ...(oid ? { orgId: oid } : {}) }
    })
    const list = res.data.records || []
    mdCampusOptions.value = list.map((a) => ({
      id: a.id,
      campusCode: a.areaCode,
      campusName: a.areaName
    }))
  } catch {
    mdCampusOptions.value = []
  }
}
function campusNameById(id) {
  const hit = mdCampusOptions.value.find((c) => c.id === id)
  return hit ? `${hit.campusCode} ${hit.campusName}` : ''
}

/** 院区维护 */
const campusLoading = ref(false)
const campusRows = ref([])
const campusSelected = ref([])
const campusTableRef = ref(null)
const campusPanelRef = ref(null)
const campusKeyword = ref('')
const campusPage = ref(1)
const campusPageSize = ref(10)
const campusTotal = ref(0)
const campusDrawerVisible = ref(false)
const campusDialogMode = ref('create')
const campusSaving = ref(false)
const campusFormRef = ref(null)
const campusForm = reactive({
  id: '',
  orgId: '',
  areaCode: '',
  areaName: '',
  isActive: 1,
  remark: ''
})
const campusRules = {
  orgId: [{ required: true, message: '请选择组织机构', trigger: 'change' }],
  areaCode: [{ required: true, message: '请输入院区编码', trigger: 'blur' }],
  areaName: [{ required: true, message: '请输入院区名称', trigger: 'blur' }]
}
function campusIndex(i) {
  return (campusPage.value - 1) * campusPageSize.value + i + 1
}
function searchCampusPage() {
  campusPage.value = 1
  loadCampusPage()
}
function resetCampusQuery() {
  campusKeyword.value = ''
  searchCampusPage()
}
function onCampusPageSizeChange() {
  campusPage.value = 1
  loadCampusPage()
}
function onCampusSelectionChange(rows) { campusSelected.value = rows }
function onCampusRowDblclick(row) {
  campusTableRef.value?.toggleRowSelection(row, !campusSelected.value.some((r) => r.id === row.id))
}
function campusRowClassName({ row }) {
  return campusSelected.value.some((r) => r.id === row.id) ? 'org-row-selected' : ''
}
async function loadOrgOptions() {
  await initOrgContext()
}
function orgLabelById(id) {
  const hit = orgOptions.value.find((o) => o.id === id)
  return hit ? `${hit.campusCode} ${hit.campusName}` : ''
}
/** 列表查询机构：机构账号固定本机构；平台用顶栏选择（空=全部） */
function listOrgId(scope) {
  if (!scope.isPlatform && scope.orgId) return scope.orgId
  return effectiveOrgId() || undefined
}
async function loadCampusPage() {
  campusLoading.value = true
  try {
    const scope = await resolveStaffOrgScope()
    await loadOrgOptions()
    const kw = campusKeyword.value?.trim() || undefined
    const params = { page: Number(campusPage.value) || 1, size: Number(campusPageSize.value) || 10 }
    if (kw) params.keyword = kw
    const oid = listOrgId(scope)
    if (oid) params.orgId = oid
    const res = await http.get('/md/areas', { params })
    const records = res?.data?.records
    const rows = (Array.isArray(records) ? records : []).map((r) => ({
      ...r,
      orgLabel: orgLabelById(r.orgId) || ''
    }))
    campusTotal.value = Number(res?.data?.total || rows.length || 0)
    campusRows.value = rows
    campusSelected.value = []
  } catch (e) {
    console.error('loadCampusPage failed', e)
    ElMessage.error(e?.message || '院区列表加载失败')
  } finally {
    campusLoading.value = false
  }
}
function fillCampusForm(row) {
  campusForm.id = row?.id || ''
  campusForm.orgId = row?.orgId || ''
  campusForm.areaCode = row?.areaCode || ''
  campusForm.areaName = row?.areaName || ''
  campusForm.isActive = row?.isActive ?? 1
  campusForm.remark = row?.remark || ''
}
function resetCampusForm() {
  fillCampusForm(null)
  campusFormRef.value?.clearValidate?.()
}
async function openCampusCreate() {
  await loadCampusPage()
  campusDialogMode.value = 'create'
  resetCampusForm()
  const scope = await resolveStaffOrgScope()
  const oid = listOrgId(scope)
  if (oid) campusForm.orgId = oid
  campusDrawerVisible.value = true
}
function openCampusEdit(row) {
  loadOrgOptions()
  campusDialogMode.value = 'edit'
  fillCampusForm(row)
  campusDrawerVisible.value = true
}
async function submitCampusForm() {
  const form = campusFormRef.value
  if (!form) return
  await form.validate(async (ok) => {
    if (!ok) return
    campusSaving.value = true
    try {
      const payload = {
        orgId: campusForm.orgId,
        areaCode: campusForm.areaCode.trim(),
        areaName: campusForm.areaName.trim(),
        isActive: campusForm.isActive,
        remark: campusForm.remark?.trim() || null
      }
      if (campusDialogMode.value === 'edit') payload.id = campusForm.id
      await http.post('/md/areas', payload)
      ElMessage.success(campusDialogMode.value === 'edit' ? '院区已修改' : '院区已新增')
      campusDrawerVisible.value = false
      await loadCampusPage()
      await loadMdCampusOptions()
    } catch {
      // 如编码重复：刷新列表，避免「库里有、页面空」的错觉
      await loadCampusPage()
    } finally {
      campusSaving.value = false
    }
  })
}
async function deleteCampusRow(row) {
  try {
    await ElMessageBox.confirm(`确认删除院区「${row.areaCode} ${row.areaName}」？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await http.delete(`/md/areas/${row.id}`)
  } catch {
    return
  }
  ElMessage.success('已删除')
  await loadCampusPage()
  await loadMdCampusOptions()
}

/** 仓库维护：后端按 org_id 隔离；admin 全量，cssd_01 仅本机构 */
const whLoading = ref(false)
const whRows = ref([])
const whSelected = ref([])
const whTableRef = ref(null)
const whPanelRef = ref(null)
const whKeyword = ref('')
const whPage = ref(1)
const whPageSize = ref(10)
const whTotal = ref(0)
const whDrawerVisible = ref(false)
const whDialogMode = ref('create')
const whSaving = ref(false)
const whFormRef = ref(null)
const whForm = reactive({
  id: '', warehouseCode: '', warehouseName: '', campusId: '', isActive: 1
})
const whRules = {
  warehouseCode: [{ required: true, message: '请输入仓库编码', trigger: 'blur' }],
  warehouseName: [{ required: true, message: '请输入仓库名称', trigger: 'blur' }],
  campusId: [{ required: true, message: '请选择所属院区', trigger: 'change' }]
}
function onWhSelectionChange(rows) { whSelected.value = rows }
function onWhRowDblclick(row) {
  whTableRef.value?.toggleRowSelection(row, !whSelected.value.some((r) => r.id === row.id))
}
function whRowClassName({ row }) {
  return whSelected.value.some((r) => r.id === row.id) ? 'org-row-selected' : ''
}
function whIndex(i) {
  return (whPage.value - 1) * whPageSize.value + i + 1
}
function searchWarehousePage() {
  whPage.value = 1
  loadWarehousePage()
}
function resetWarehouseQuery() {
  whKeyword.value = ''
  searchWarehousePage()
}
function onWhPageSizeChange() {
  whPage.value = 1
  loadWarehousePage()
}
async function loadWarehousePage() {
  whLoading.value = true
  try {
    const scope = await resolveStaffOrgScope()
    await loadMdCampusOptions()
    const kw = whKeyword.value?.trim() || undefined
    const params = {
      page: Number(whPage.value) || 1,
      size: Number(whPageSize.value) || 10
    }
    if (kw) params.keyword = kw
    const oid = listOrgId(scope)
    if (oid) params.orgId = oid
    const res = await http.get('/md/warehouses', { params })
    const records = Array.isArray(res?.data?.records) ? res.data.records : []
    whRows.value = records.map((r) => ({
      ...r,
      campusName: campusNameById(r.campusId) || ''
    }))
    whTotal.value = Number(res?.data?.total || records.length || 0)
    whSelected.value = []
  } catch (e) {
    console.error('loadWarehousePage failed', e)
    ElMessage.error(e?.message || '仓库列表加载失败')
  } finally {
    whLoading.value = false
  }
}
function fillWhForm(row) {
  whForm.id = row?.id || ''
  whForm.warehouseCode = row?.warehouseCode || ''
  whForm.warehouseName = row?.warehouseName || ''
  whForm.campusId = row?.campusId || ''
  whForm.isActive = row?.isActive ?? 1
}
function resetWhForm() {
  fillWhForm(null)
  whFormRef.value?.clearValidate?.()
}
async function openWhCreate() {
  await loadMdCampusOptions()
  whDialogMode.value = 'create'
  resetWhForm()
  // 机构账号若只有一个院区，默认选中
  if (mdCampusOptions.value.length === 1) {
    whForm.campusId = mdCampusOptions.value[0].id
  }
  whDrawerVisible.value = true
}
async function openWhEdit(row) {
  await loadMdCampusOptions()
  whDialogMode.value = 'edit'
  fillWhForm(row)
  whDrawerVisible.value = true
}
async function submitWhForm() {
  const form = whFormRef.value
  if (!form) return
  await form.validate(async (ok) => {
    if (!ok) return
    whSaving.value = true
    try {
      const scope = await resolveStaffOrgScope()
      const payload = {
        warehouseCode: whForm.warehouseCode.trim(),
        warehouseName: whForm.warehouseName.trim(),
        campusId: whForm.campusId || null,
        isActive: whForm.isActive
      }
      if (!scope.isPlatform && scope.orgId) payload.orgId = scope.orgId
      if (whDialogMode.value === 'edit') payload.id = whForm.id
      await http.post('/md/warehouses', payload)
      whDrawerVisible.value = false
      ElMessage.success(whDialogMode.value === 'edit' ? '仓库已修改' : '仓库已新增')
      await loadWarehousePage()
    } catch {
      await loadWarehousePage()
    } finally {
      whSaving.value = false
    }
  })
}
async function deleteWhRow(row) {
  try {
    await ElMessageBox.confirm(`确认删除仓库「${row.warehouseCode} ${row.warehouseName}」？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  try {
    await http.delete(`/md/warehouses/${row.id}`)
  } catch {
    return
  }
  ElMessage.success('已删除')
  await loadWarehousePage()
}

/** 科室维护 */
const deptLoading = ref(false)
const deptRows = ref([])
const deptSelected = ref([])
const deptTableRef = ref(null)
const deptPanelRef = ref(null)
const deptTreeRef = ref(null)
const deptKeyword = ref('')
const deptPage = ref(1)
const deptPageSize = ref(10)
const deptTotal = ref(0)
const deptTreeFilterId = ref('')
const deptAllRows = ref([])
const deptTreeData = ref([{ id: 'root', label: '科室', children: [] }])
const deptDrawerVisible = ref(false)
const deptDialogMode = ref('create')
const deptSaving = ref(false)
const deptFormRef = ref(null)
const deptForm = reactive({
  id: '',
  deptCode: '',
  deptName: '',
  parentId: '',
  campusId: '',
  location: '',
  contactName: '',
  contactPhone: '',
  deptPhone: '',
  isActive: 1,
  remark: ''
})
const deptRules = {
  deptCode: [{ required: true, message: '请输入科室编码', trigger: 'blur' }],
  deptName: [{ required: true, message: '请输入科室名称', trigger: 'blur' }]
}
const deptParentOptions = computed(() =>
  deptAllRows.value.filter((d) => d.id && d.id !== deptForm.id)
)
function deptIndex(i) {
  return (deptPage.value - 1) * deptPageSize.value + i + 1
}
function searchDeptPage() {
  deptPage.value = 1
  loadDeptPage()
}
function resetDeptQuery() {
  deptKeyword.value = ''
  searchDeptPage()
}
function onDeptPageSizeChange() {
  deptPage.value = 1
  loadDeptPage()
}
function refreshDeptPage() {
  loadDeptTree()
  loadDeptPage()
}
function onDeptSelectionChange(rows) { deptSelected.value = rows }
function onDeptRowDblclick(row) {
  deptTableRef.value?.toggleRowSelection(row, !deptSelected.value.some((r) => r.id === row.id))
}
function deptRowClassName({ row }) {
  return deptSelected.value.some((r) => r.id === row.id) ? 'org-row-selected' : ''
}
function buildDeptTree(rows) {
  const map = new Map()
  rows.forEach((r) => {
    map.set(r.id, {
      id: r.id,
      label: `${r.deptCode || ''}|${r.deptName || ''}`,
      children: []
    })
  })
  const roots = []
  rows.forEach((r) => {
    const node = map.get(r.id)
    if (r.parentId && map.has(r.parentId)) map.get(r.parentId).children.push(node)
    else roots.push(node)
  })
  deptTreeData.value = [{ id: 'root', label: '科室', children: roots }]
}
async function loadDeptTree() {
  try {
    await loadOrgOptions()
    const params = { page: 1, size: 500 }
    const scope = await resolveStaffOrgScope()
    const oid = listOrgId(scope)
    if (oid) params.orgId = oid
    const res = await http.get('/md/depts', { params })
    deptAllRows.value = res.data.records || []
    buildDeptTree(deptAllRows.value)
    await nextTick()
    deptTreeRef.value?.setCurrentKey?.(deptTreeFilterId.value || 'root')
  } catch {
    deptAllRows.value = []
    deptTreeData.value = [{ id: 'root', label: '科室', children: [] }]
  }
}
function onDeptTreeClick(data) {
  deptTreeFilterId.value = data?.id === 'root' ? '' : data?.id || ''
  deptPage.value = 1
  loadDeptPage()
}
function parentNameById(id) {
  if (!id) return ''
  const hit = deptAllRows.value.find((d) => d.id === id)
  return hit ? `${hit.deptCode}|${hit.deptName}` : ''
}
async function loadDeptPage() {
  deptLoading.value = true
  try {
    await loadMdCampusOptions()
    if (!deptAllRows.value.length) await loadDeptTree()
    const kw = deptKeyword.value?.trim() || undefined
    const params = {
      page: deptPage.value,
      size: deptPageSize.value,
      keyword: kw
    }
    const scope = await resolveStaffOrgScope()
    const oid = listOrgId(scope)
    if (oid) params.orgId = oid
    if (deptTreeFilterId.value) params.deptId = deptTreeFilterId.value
    const res = await http.get('/md/depts', { params })
    deptRows.value = (res.data.records || []).map((r) => ({
      ...r,
      campusName: campusNameById(r.campusId) || r.campusName || '',
      parentName: parentNameById(r.parentId)
    }))
    deptTotal.value = Number(res.data.total || 0)
    deptSelected.value = []
    deptTableRef.value?.clearSelection?.()
  } finally {
    deptLoading.value = false
  }
}
function fillDeptForm(row) {
  deptForm.id = row?.id || ''
  deptForm.deptCode = row?.deptCode || ''
  deptForm.deptName = row?.deptName || ''
  deptForm.parentId = row?.parentId || ''
  deptForm.campusId = row?.campusId || ''
  deptForm.location = row?.location || ''
  deptForm.contactName = row?.contactName || ''
  deptForm.contactPhone = row?.contactPhone || ''
  deptForm.deptPhone = row?.deptPhone || ''
  deptForm.isActive = row?.isActive ?? 1
  deptForm.remark = row?.remark || ''
}
function resetDeptForm() {
  fillDeptForm(null)
  deptFormRef.value?.clearValidate?.()
}
function openDeptCreate() {
  loadMdCampusOptions()
  loadDeptTree()
  deptDialogMode.value = 'create'
  resetDeptForm()
  if (deptTreeFilterId.value) deptForm.parentId = deptTreeFilterId.value
  deptDrawerVisible.value = true
}
function openDeptEdit(row) {
  loadMdCampusOptions()
  loadDeptTree()
  deptDialogMode.value = 'edit'
  fillDeptForm(row)
  deptDrawerVisible.value = true
}
async function submitDeptForm() {
  const form = deptFormRef.value
  if (!form) return
  await form.validate(async (ok) => {
    if (!ok) return
    deptSaving.value = true
    try {
      const payload = {
        deptCode: deptForm.deptCode.trim(),
        deptName: deptForm.deptName.trim(),
        parentId: deptForm.parentId || null,
        campusId: deptForm.campusId || null,
        location: deptForm.location?.trim() || null,
        contactName: deptForm.contactName?.trim() || null,
        contactPhone: deptForm.contactPhone?.trim() || null,
        deptPhone: deptForm.deptPhone?.trim() || null,
        deptKind: 'clinical',
        isActive: deptForm.isActive,
        remark: deptForm.remark?.trim() || null
      }
      if (deptDialogMode.value === 'edit') payload.id = deptForm.id
      await http.post('/md/depts', payload)
      ElMessage.success(deptDialogMode.value === 'edit' ? '科室已修改' : '科室已新增')
      deptDrawerVisible.value = false
      await loadDeptTree()
      await loadDeptPage()
    } finally {
      deptSaving.value = false
    }
  })
}
async function deleteDeptRow(row) {
  try {
    await ElMessageBox.confirm(`确认删除科室「${row.deptCode} ${row.deptName}」？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await http.delete(`/md/depts/${row.id}`)
  ElMessage.success('已删除')
  await loadDeptTree()
  await loadDeptPage()
}

const permLoading = ref(false)
const permRows = ref([])
const permSelected = ref([])
const permTableRef = ref(null)
const permPanelRef = ref(null)
const permKeyword = ref('')
const permPage = ref(1)
const permPageSize = ref(10)
const permTotal = ref(0)
const permDrawerVisible = ref(false)
const permDialogMode = ref('create')
const permSaving = ref(false)
const permFormRef = ref(null)
const permForm = reactive({
  id: '',
  role: '',
  roleName: ''
})
const permRules = {
  role: [{ required: true, message: '请输入岗位编码', trigger: 'blur' }],
  roleName: [{ required: true, message: '请输入岗位名称', trigger: 'blur' }]
}
const permDialogTitle = computed(() =>
  permDialogMode.value === 'edit' ? '修改岗位权限' : '新增岗位权限'
)
const permDefaultMenus = {
  admin: '系统管理、工位大厅、科室申领、追溯、召回、监测、报表、系统参数',
  nurse_lead: '系统管理、工位大厅、科室申领、追溯、召回、监测、报表、系统参数',
  operator: '工位大厅、追溯查询',
  qc: '监测、召回、追溯、报表',
  delivery: '发放工位、追溯查询',
  clinical: '物品申请、追溯查询',
  surgeon: '物品申请、追溯查询'
}
function collectMenuLabels(nodes, keySet, out = []) {
  for (const n of nodes || []) {
    if (keySet.has(n.id)) out.push(n.label)
    if (n.children?.length) collectMenuLabels(n.children, keySet, out)
  }
  return out
}
function readRoleMenuText(roleCode) {
  let keys = []
  try {
    keys = JSON.parse(localStorage.getItem(authStorageKey('role', roleCode)) || '[]')
  } catch {
    keys = []
  }
  if (Array.isArray(keys) && keys.length) {
    const labels = collectMenuLabels(authMenuTreeFull, new Set(keys))
    if (labels.length) return labels.join('、')
  }
  return permDefaultMenus[roleCode] || '—'
}
function permIndex(i) {
  return (permPage.value - 1) * permPageSize.value + i + 1
}
function searchPerms() {
  permPage.value = 1
  loadPerms()
}
function resetPermQuery() {
  permKeyword.value = ''
  searchPerms()
}
function onPermPageSizeChange() {
  permPage.value = 1
  loadPerms()
}
function onPermSelectionChange(rows) {
  permSelected.value = rows
}
function onPermRowDblclick(row) {
  const selected = permSelected.value.some((r) => r.role === row.role)
  permTableRef.value?.toggleRowSelection(row, !selected)
}
function permRowClassName({ row }) {
  return permSelected.value.some((r) => r.role === row.role) ? 'org-row-selected' : ''
}
function loadPerms() {
  permLoading.value = true
  try {
    refreshJobPostOptions()
    const kw = permKeyword.value?.trim()
    let rows = readJobPosts().map((p) => ({
      id: p.id,
      role: p.code,
      roleName: p.name,
      menus: readRoleMenuText(p.code)
    }))
    if (kw) {
      rows = rows.filter(
        (r) => (r.role || '').includes(kw) || (r.roleName || '').includes(kw)
      )
    }
    permTotal.value = rows.length
    const start = (permPage.value - 1) * permPageSize.value
    permRows.value = rows.slice(start, start + permPageSize.value)
    permSelected.value = []
    permTableRef.value?.clearSelection?.()
  } finally {
    permLoading.value = false
  }
}
function fillPermForm(row) {
  permForm.id = row?.id || ''
  permForm.role = row?.role || ''
  permForm.roleName = row?.roleName || ''
}
function resetPermForm() {
  fillPermForm(null)
  permFormRef.value?.clearValidate?.()
}
function openPermCreate() {
  refreshJobPostOptions()
  permDialogMode.value = 'create'
  resetPermForm()
  permDrawerVisible.value = true
}
function openPermEdit(row) {
  refreshJobPostOptions()
  permDialogMode.value = 'edit'
  fillPermForm(row)
  permDrawerVisible.value = true
}
async function submitPermForm() {
  const form = permFormRef.value
  if (!form) return
  await form.validate((ok) => {
    if (!ok) return
    permSaving.value = true
    try {
      const code = permForm.role.trim()
      const name = permForm.roleName.trim()
      const posts = readJobPosts()
      if (permDialogMode.value === 'edit') {
        const idx = posts.findIndex((p) => p.id === permForm.id || p.code === code)
        if (idx < 0) {
          ElMessage.error('未找到该岗位')
          return
        }
        posts[idx] = { ...posts[idx], code, name: name }
      } else {
        if (posts.some((p) => p.code === code)) {
          ElMessage.warning('岗位编码已存在')
          return
        }
        posts.push({
          id: `job_${code}_${Date.now()}`,
          code,
          name,
          value1: '',
          value2: ''
        })
      }
      writeJobPosts(posts)
      permDrawerVisible.value = false
      ElMessage.success(permDialogMode.value === 'edit' ? '岗位已修改' : '岗位已新增')
      loadPerms()
    } finally {
      permSaving.value = false
    }
  })
}
async function deletePermRow(row) {
  try {
    await ElMessageBox.confirm(`确认删除岗位「${row.role} ${row.roleName}」？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  const posts = readJobPosts().filter((p) => p.code !== row.role)
  writeJobPosts(posts)
  localStorage.removeItem(authStorageKey('role', row.role))
  ElMessage.success('已删除')
  loadPerms()
}

async function loadOrg() {
  orgLoading.value = true
  try {
    const kw = orgKeyword.value?.trim() || undefined
    const scope = readStaffOrgScope()
    const res = await http.get('/md/campuses', {
      params: { page: orgPage.value, size: orgPageSize.value, keyword: kw }
    })
    let rows = res.data.records || []
    // 机构账号 / 平台顶栏选中机构：前端按机构过滤
    if (!scope.isPlatform) {
      rows = rows.filter(
        (r) =>
          (scope.orgId && r.id === scope.orgId) ||
          (scope.orgCode && String(r.campusCode) === String(scope.orgCode))
      )
      orgTotal.value = rows.length
    } else if (selectedOrgId.value) {
      rows = rows.filter((r) => r.id === selectedOrgId.value)
      orgTotal.value = rows.length
    } else {
      orgTotal.value = Number(res.data.total || 0)
    }
    orgRows.value = rows
    orgSelected.value = []
    orgTableRef.value?.clearSelection?.()
  } finally {
    orgLoading.value = false
  }
}

/** 器械包档案 */
const packCategoryOptions = [
  { value: 'cssd_set', label: '常规包' },
  { value: 'or_set', label: '手术室包' },
  { value: 'loan', label: '寄消包' },
  { value: 'external', label: '外来器械包' }
]
function formatPackCategory(v) {
  return packCategoryOptions.find((x) => x.value === v)?.label || v || ''
}
const tplLoading = ref(false)
const tplRows = ref([])
const tplSelected = ref([])
const tplTableRef = ref(null)
const tplPanelRef = ref(null)
const tplKeyword = ref('')
const tplPage = ref(1)
const tplPageSize = ref(10)
const tplTotal = ref(0)
const tplDrawerVisible = ref(false)
const tplDialogMode = ref('create')
const tplSaving = ref(false)
const tplFormTab = ref('basic')
const tplFormRef = ref(null)
const tplDraftItems = ref([])
const tplDraftSelected = ref([])
const tplPickVisible = ref(false)
const tplBarcodeVisible = ref(false)
const tplBarcodeRow = ref(null)
const tplBarcodeSvgRef = ref(null)
const tplBarcodeError = ref('')
const tplPickLoading = ref(false)
const tplPickQuery = reactive({
  instrumentName: '',
  manufacturerName: '',
  barcode: ''
})
const tplPickRows = ref([])
const tplPickSelected = ref([])
const tplPickTableRef = ref(null)
const tplPickPage = ref(1)
const tplPickPageSize = ref(10)
const tplPickTotal = ref(0)
let tplNameInitialsTimer = null
const tplDeptOptions = ref([])
const tplForm = reactive({
  id: '',
  orgId: '',
  templateCode: '',
  templateName: '',
  shortCode: '',
  ownerDeptId: '',
  packCategory: 'cssd_set',
  shelfLifeDays: null,
  basketLoadQty: null,
  safetyStockQty: null,
  sterMethod: 'normal',
  needWash: 1,
  washMode: 'scatter',
  needPack: 1,
  needStore: 1,
  needRecycle: 1,
  isImplant: 0,
  isActive: 1,
  remark: '',
  imageUrl: ''
})
const tplPackImageVisible = ref(false)
const tplPackImageList = ref([])
const tplRules = {
  templateName: [{ required: true, message: '请输入包名称', trigger: 'blur' }],
  ownerDeptId: [{ required: true, message: '请选择科室', trigger: 'change' }],
  packCategory: [{ required: true, message: '请选择包类别', trigger: 'change' }]
}
async function loadTplDeptOptions(orgId) {
  try {
    const scope = await resolveStaffOrgScope()
    const params = { page: 1, size: 500 }
    const oid = orgId || listOrgId(scope) || tplForm.orgId || undefined
    if (oid) params.orgId = oid
    const res = await http.get('/md/depts', { params })
    tplDeptOptions.value = (res?.data?.records || []).filter((d) => d.isActive !== 0)
  } catch {
    tplDeptOptions.value = []
  }
}
function onTplDraftSelectionChange(rows) {
  tplDraftSelected.value = rows || []
}
function removeTplDraftItem(index) {
  if (index < 0 || index >= tplDraftItems.value.length) return
  tplDraftItems.value.splice(index, 1)
  tplDraftSelected.value = []
}
function mapTplDraftItem(row) {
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
    instrumentImages: row?.instrumentImages || '',
    qty: row?.qty ?? 1,
    lineNo: row?.lineNo ?? 0
  }
}
async function enrichTplDraftItemsFromInstruments(items) {
  const list = (items || []).map(mapTplDraftItem)
  const needIds = [...new Set(list
    .filter((x) => x.instrumentId && (!x.unitName || x.unitPrice == null || !x.manufacturerName || !x.barcode || !x.instrumentImages))
    .map((x) => x.instrumentId))]
  if (!needIds.length) return list
  try {
    const scope = await resolveStaffOrgScope()
    const params = { page: 1, size: 500 }
    const oid = listOrgId(scope) || tplForm.orgId || undefined
    if (oid) params.orgId = oid
    const res = await http.get('/md/instruments', { params })
    const byId = Object.fromEntries((res?.data?.records || []).map((r) => [r.id, r]))
    return list.map((item) => {
      const inst = byId[item.instrumentId]
      if (!inst) return item
      return {
        ...item,
        unitName: item.unitName || inst.unitName || '',
        unitPrice: item.unitPrice ?? item.costPrice ?? inst.costPrice ?? null,
        costPrice: item.costPrice ?? item.unitPrice ?? inst.costPrice ?? null,
        manufacturerName: item.manufacturerName || inst.manufacturerName || '',
        barcode: item.barcode || inst.barcode || '',
        instrumentImages: item.instrumentImages || inst.instrumentImages || '',
        spec: item.spec || inst.spec || '',
        model: item.model || inst.model || ''
      }
    })
  } catch {
    return list
  }
}
async function loadTplDraftItems(templateId) {
  tplDraftItems.value = []
  tplDraftSelected.value = []
  if (!templateId) return
  try {
    const res = await http.get(`/md/templates/${templateId}`)
    const items = res?.data?.items || []
    tplDraftItems.value = await enrichTplDraftItemsFromInstruments(items)
  } catch (e) {
    ElMessage.error(e?.message || '器械包明细加载失败')
  }
}
function tplPickIndex(i) {
  return (tplPickPage.value - 1) * tplPickPageSize.value + i + 1
}
function onTplPickSelectionChange(rows) {
  tplPickSelected.value = rows || []
}
let tplPickLoadSeq = 0
function resetTplPick() {
  tplPickQuery.instrumentName = ''
  tplPickQuery.manufacturerName = ''
  tplPickQuery.barcode = ''
  tplPickRows.value = []
  tplPickSelected.value = []
  tplPickPage.value = 1
  tplPickPageSize.value = 10
  tplPickTotal.value = 0
  tplPickLoading.value = false
}
function resetTplPickQuery() {
  tplPickQuery.instrumentName = ''
  tplPickQuery.manufacturerName = ''
  tplPickQuery.barcode = ''
  searchTplPickPage()
}
function searchTplPickPage() {
  tplPickPage.value = 1
  loadTplPickPage()
}
function onTplPickPageChange(page) {
  tplPickPage.value = Number(page) || 1
  loadTplPickPage()
}
function onTplPickPageSizeChange(size) {
  tplPickPageSize.value = Number(size) || 10
  tplPickPage.value = 1
  loadTplPickPage()
}
function onTplPickOpened() {
  loadTplPickPage()
}
async function loadTplPickPage() {
  const seq = ++tplPickLoadSeq
  tplPickLoading.value = true
  try {
    const scope = await resolveStaffOrgScope()
    const params = {
      page: Number(tplPickPage.value) || 1,
      size: Number(tplPickPageSize.value) || 10
    }
    const name = String(tplPickQuery.instrumentName || '').trim()
    const mfr = String(tplPickQuery.manufacturerName || '').trim()
    const barcode = String(tplPickQuery.barcode || '').trim()
    if (name) params.instrumentName = name
    if (mfr) params.manufacturerName = mfr
    if (barcode) params.barcode = barcode
    // 与器械基础档案列表一致：机构账号固定本机构；平台账号跟随顶栏（空=全部）
    const oid = listOrgId(scope)
    if (oid) params.orgId = oid
    const res = await http.get('/md/instruments', { params })
    if (seq !== tplPickLoadSeq) return
    tplPickRows.value = res?.data?.records || []
    tplPickTotal.value = Number(res?.data?.total || 0)
    tplPickSelected.value = []
  } catch (e) {
    if (seq !== tplPickLoadSeq) return
    tplPickRows.value = []
    tplPickTotal.value = 0
    ElMessage.error(e?.message || '器械产品列表加载失败')
  } finally {
    if (seq === tplPickLoadSeq) tplPickLoading.value = false
  }
}
function openTplPickInstruments() {
  tplPickQuery.instrumentName = ''
  tplPickQuery.manufacturerName = ''
  tplPickQuery.barcode = ''
  tplPickPage.value = 1
  tplPickPageSize.value = 10
  tplPickSelected.value = []
  tplPickRows.value = []
  tplPickTotal.value = 0
  tplPickVisible.value = true
}
function confirmTplPick() {
  const selected = tplPickSelected.value || []
  if (!selected.length) {
    ElMessage.warning('请先选择器械产品')
    return
  }
  const existIds = new Set(tplDraftItems.value.map((x) => x.instrumentId).filter(Boolean))
  let added = 0
  for (const row of selected) {
    if (!row?.id || existIds.has(row.id)) continue
    existIds.add(row.id)
    tplDraftItems.value.push(mapTplDraftItem({
      instrumentId: row.id,
      instrumentCode: row.instrumentCode,
      instrumentName: row.instrumentName,
      spec: row.spec,
      model: row.model,
      unitName: row.unitName,
      unitPrice: row.costPrice,
      costPrice: row.costPrice,
      manufacturerName: row.manufacturerName,
      barcode: row.barcode,
      instrumentImages: row.instrumentImages,
      qty: 1,
      lineNo: tplDraftItems.value.length + 1
    }))
    added += 1
  }
  if (!added) {
    ElMessage.warning('所选产品已在明细中')
    return
  }
  ElMessage.success(`已加入 ${added} 条明细`)
  tplPickVisible.value = false
}
function tplIndex(i) {
  return (tplPage.value - 1) * tplPageSize.value + i + 1
}
function searchTplPage() {
  tplPage.value = 1
  loadTplPage()
}
function resetTplQuery() {
  tplKeyword.value = ''
  searchTplPage()
}
function onTplPageSizeChange() {
  tplPage.value = 1
  loadTplPage()
}
function onTplSelectionChange(rows) { tplSelected.value = rows }
function onTplRowDblclick(row) {
  tplTableRef.value?.toggleRowSelection(row, !tplSelected.value.some((r) => r.id === row.id))
}
function tplRowClassName({ row }) {
  return tplSelected.value.some((r) => r.id === row.id) ? 'org-row-selected' : ''
}
async function loadTplPage() {
  tplLoading.value = true
  try {
    const scope = await resolveStaffOrgScope()
    await loadOrgOptions()
    const kw = tplKeyword.value?.trim() || undefined
    const params = { page: Number(tplPage.value) || 1, size: Number(tplPageSize.value) || 10 }
    if (kw) params.keyword = kw
    const oid = listOrgId(scope)
    if (oid) params.orgId = oid
    const res = await http.get('/md/templates', { params })
    tplRows.value = res?.data?.records || []
    tplTotal.value = Number(res?.data?.total || 0)
    tplSelected.value = []
  } catch (e) {
    ElMessage.error(e?.message || '器械包列表加载失败')
  } finally {
    tplLoading.value = false
  }
}
function fillTplForm(row) {
  tplForm.id = row?.id || ''
  tplForm.orgId = row?.orgId || ''
  tplForm.templateCode = row?.templateCode || ''
  tplForm.templateName = row?.templateName || ''
  tplForm.shortCode = row?.shortCode || ''
  tplForm.ownerDeptId = row?.ownerDeptId || ''
  tplForm.packCategory = row?.packCategory || 'cssd_set'
  tplForm.shelfLifeDays = row?.shelfLifeDays ?? null
  tplForm.basketLoadQty = row?.basketLoadQty ?? null
  tplForm.safetyStockQty = row?.safetyStockQty ?? null
  tplForm.sterMethod = row?.sterMethod || 'normal'
  tplForm.needWash = row?.needWash ?? 1
  tplForm.washMode = row?.washMode || 'scatter'
  tplForm.needPack = row?.needPack ?? 1
  tplForm.needStore = row?.needStore ?? 1
  tplForm.needRecycle = row?.needRecycle ?? 1
  tplForm.isImplant = row?.isImplant ?? 0
  tplForm.isActive = row?.isActive ?? 1
  tplForm.remark = row?.remark || ''
  tplForm.imageUrl = row?.imageUrl || ''
  tplPackImageList.value = parseInstrumentJsonList(row?.imageUrl).map((x) => ({
    name: x?.name || 'image',
    dataUrl: x?.dataUrl || ''
  })).filter((x) => x.dataUrl)
}
function resetTplForm() {
  fillTplForm(null)
  tplFormTab.value = 'basic'
  tplDraftItems.value = []
  tplDraftSelected.value = []
  tplPackImageVisible.value = false
  tplFormRef.value?.clearValidate?.()
}
function openTplPackImages() {
  tplPackImageVisible.value = true
}
function onTplPackImageChange(file) {
  const raw = file?.raw
  if (!raw) return
  if (raw.size > 3 * 1024 * 1024) {
    ElMessage.warning('单张图片请控制在 3MB 以内')
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    tplPackImageList.value.push({ name: raw.name, dataUrl: String(reader.result || '') })
  }
  reader.readAsDataURL(raw)
}
function removeTplPackImage(idx) {
  tplPackImageList.value.splice(idx, 1)
}
function onTplNameInput() {
  clearTimeout(tplNameInitialsTimer)
  tplNameInitialsTimer = setTimeout(async () => {
    tplForm.shortCode = await fetchNameInitials(tplForm.templateName)
  }, 200)
}
async function openTplCreate() {
  await loadOrgOptions()
  tplDialogMode.value = 'create'
  resetTplForm()
  const scope = await resolveStaffOrgScope()
  const oid = listOrgId(scope)
  if (oid) tplForm.orgId = oid
  else if (isPlatformAdmin.value) tplForm.orgId = effectiveOrgId() || orgOptions.value[0]?.id || ''
  await loadTplDeptOptions(tplForm.orgId)
  tplDrawerVisible.value = true
}
async function openTplEdit(row) {
  await loadOrgOptions()
  tplDialogMode.value = 'edit'
  tplFormTab.value = 'basic'
  fillTplForm(row)
  await Promise.all([loadTplDeptOptions(row?.orgId || tplForm.orgId), loadTplDraftItems(row?.id)])
  tplDrawerVisible.value = true
}
async function submitTplForm() {
  const form = tplFormRef.value
  if (!form) return
  await form.validate(async (ok) => {
    if (!ok) return
    tplSaving.value = true
    try {
      const scope = await resolveStaffOrgScope()
      const oid = listOrgId(scope) || tplForm.orgId
      const ownerDept = tplDeptOptions.value.find((d) => d.id === tplForm.ownerDeptId)
      const payload = {
        orgId: oid,
        templateCode: tplForm.templateCode?.trim() || null,
        templateName: tplForm.templateName.trim(),
        shortCode: (tplForm.shortCode?.trim() || '').toUpperCase() || null,
        ownerDeptId: tplForm.ownerDeptId,
        ownerDeptCode: ownerDept?.deptCode || null,
        ownerDeptName: ownerDept?.deptName || null,
        packCategory: tplForm.packCategory,
        shelfLifeDays: tplForm.shelfLifeDays,
        basketLoadQty: tplForm.basketLoadQty,
        safetyStockQty: tplForm.safetyStockQty,
        sterMethod: tplForm.sterMethod || 'normal',
        needWash: tplForm.needWash,
        washMode: tplForm.washMode || 'scatter',
        needPack: tplForm.needPack,
        needStore: tplForm.needStore,
        needRecycle: tplForm.needRecycle,
        isImplant: tplForm.isImplant,
        isActive: tplForm.isActive,
        remark: tplForm.remark?.trim() || null,
        imageUrl: JSON.stringify(tplPackImageList.value.filter((x) => x?.dataUrl))
      }
      if (tplDialogMode.value === 'edit') payload.id = tplForm.id
      const saved = await http.post('/md/templates', payload)
      const templateId = saved?.data?.id || tplForm.id
      if (templateId && tplDraftItems.value.length) {
        let lineNo = 1
        for (const item of tplDraftItems.value) {
          const body = {
            instrumentId: item.instrumentId,
            instrumentCode: item.instrumentCode,
            instrumentName: item.instrumentName,
            spec: item.spec || null,
            model: item.model || null,
            qty: item.qty ?? 1,
            lineNo: lineNo++
          }
          if (item.id) body.id = item.id
          await http.post(`/md/templates/${templateId}/items`, body)
        }
      }
      ElMessage.success(tplDialogMode.value === 'edit' ? '器械包已修改' : '器械包已新增')
      tplDrawerVisible.value = false
      await loadTplPage()
    } finally {
      tplSaving.value = false
    }
  })
}
async function deleteTplRow(row) {
  try {
    await ElMessageBox.confirm(`确认删除器械包「${row.templateCode} ${row.templateName}」？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await http.delete(`/md/templates/${row.id}`)
  ElMessage.success('已删除')
  await loadTplPage()
}

function openTplBarcode(row) {
  const code = String(row?.templateCode || '').trim()
  if (!code) {
    ElMessage.warning('该器械包缺少包编码，无法打码')
    return
  }
  tplBarcodeRow.value = row
  tplBarcodeError.value = ''
  tplBarcodeVisible.value = true
}

function resetTplBarcode() {
  tplBarcodeRow.value = null
  tplBarcodeError.value = ''
  const svg = tplBarcodeSvgRef.value
  if (svg) svg.innerHTML = ''
}

function renderTplBarcode() {
  nextTick(() => {
    const code = String(tplBarcodeRow.value?.templateCode || '').trim()
    const svg = tplBarcodeSvgRef.value
    if (!svg) return
    svg.innerHTML = ''
    if (!code) {
      tplBarcodeError.value = '包编码为空，无法生成条码'
      return
    }
    try {
      JsBarcode(svg, code, {
        format: 'CODE128',
        lineColor: '#111827',
        width: 2,
        height: 72,
        displayValue: true,
        fontSize: 14,
        margin: 10,
        background: '#ffffff'
      })
      tplBarcodeError.value = ''
    } catch (e) {
      tplBarcodeError.value = e?.message || '条码生成失败'
    }
  })
}

function printTplBarcode() {
  const code = String(tplBarcodeRow.value?.templateCode || '').trim()
  const name = String(tplBarcodeRow.value?.templateName || '').trim()
  const svg = tplBarcodeSvgRef.value
  if (!code || !svg || tplBarcodeError.value) {
    ElMessage.warning('暂无可打印的条码')
    return
  }
  const svgHtml = svg.outerHTML
  const win = window.open('', '_blank', 'width=480,height=360')
  if (!win) {
    ElMessage.warning('浏览器拦截了打印窗口，请允许弹窗后重试')
    return
  }
  win.document.write(`<!doctype html><html><head><title>打码-${code}</title>
<style>
  body{margin:0;padding:24px;font-family:Microsoft YaHei,sans-serif;color:#111;}
  .meta{margin-bottom:12px;font-size:13px;line-height:1.6;}
  .meta div{margin:2px 0;}
  .barcode{display:flex;justify-content:center;}
  svg{max-width:100%;height:auto;}
</style></head><body>
  <div class="meta"><div>包编码：${code}</div><div>包名称：${name || '-'}</div></div>
  <div class="barcode">${svgHtml}</div>
  <script>window.onload=function(){window.focus();window.print();}<\u002fscript>
</body></html>`)
  win.document.close()
}

/** 器械基础档案 */
const instrumentLoading = ref(false)
const instrumentRows = ref([])
const instrumentSelected = ref([])
const instrumentTableRef = ref(null)
const instrumentPanelRef = ref(null)
const instrumentKeyword = ref('')
const instrumentPage = ref(1)
const instrumentPageSize = ref(10)
const instrumentTotal = ref(0)
const instrumentDrawerVisible = ref(false)
const instrumentDialogMode = ref('create')
const instrumentSaving = ref(false)
const instrumentFormTab = ref('basic')
const instrumentFormRef = ref(null)
const instrumentImageList = ref([])
const instrumentAttachmentList = ref([])
const instrumentMfrOptions = ref([])
const instrumentVendorOptions = ref([])
const instrumentUnitOptions = ref([])
const instrumentCategoryOptions = ['手术器械', '诊疗器械', '植入器械', '外来器械', '其他']
const instrumentTypeOptions = ['锐器', '钝器', '腔镜', '动力器械', '管路', '其他']
const instrumentSterMethodOptions = [
  { value: 'high', label: '高温蒸汽' },
  { value: 'low', label: '低温' },
  { value: 'eo', label: '环氧乙烷' },
  { value: 'plasma', label: '过氧化氢等离子' }
]
const instrumentWashMethodOptions = ['手工清洗', '超声清洗', '机洗', '禁止超声清洗']
const instrumentStorageAttrOptions = ['常温干燥', '恒温', '避光', '专柜存放']
const instrumentStatusOptions = ['在用', '停用', '维修', '借出', '报废']
let instrumentNameInitialsTimer = null
const instrumentForm = reactive({
  id: '',
  orgId: '',
  instrumentCode: '',
  instrumentName: '',
  shortCode: '',
  aliasName: '',
  englishName: '',
  brandName: '',
  spec: '',
  model: '',
  udi: '',
  registerNo: '',
  registerValidUntil: '',
  barcode: '',
  materialName: '',
  instrumentCategory: '',
  instrumentType: '',
  sterMethod: '',
  washMethod: '',
  packRequirement: '',
  costPrice: null,
  unitId: '',
  manufacturerId: '',
  vendorId: '',
  storageAttr: '',
  isHighValue: 0,
  isKeyMonitor: 0,
  currentStatus: '在用',
  isActive: 1,
  remark: ''
})
const instrumentRules = {
  orgId: [{ required: true, message: '请选择组织机构', trigger: 'change' }],
  instrumentCode: [{ required: true, message: '请输入产品编码', trigger: 'blur' }],
  instrumentName: [{ required: true, message: '请输入产品名称', trigger: 'blur' }],
  costPrice: [{ required: true, message: '请输入单价', trigger: 'change' }],
  unitId: [{ required: true, message: '请选择单位', trigger: 'change' }],
  spec: [{ required: true, message: '请输入规格', trigger: 'blur' }],
  model: [{ required: true, message: '请输入型号', trigger: 'blur' }],
  manufacturerId: [{ required: true, message: '请选择生产厂家', trigger: 'change' }],
  vendorId: [{ required: true, message: '请选择供应商', trigger: 'change' }]
}
const instrumentPreviewVisible = ref(false)
const instrumentPreviewTitle = ref('产品图片预览')
const instrumentPreviewImages = ref([])
const instrumentPreviewIndex = ref(0)
function instrumentIndex(i) {
  return (instrumentPage.value - 1) * instrumentPageSize.value + i + 1
}
async function previewInstrumentImages(row) {
  let raw = row?.instrumentImages
  if (!raw && row?.instrumentId) {
    try {
      const scope = await resolveStaffOrgScope()
      const params = { page: 1, size: 500 }
      const oid = listOrgId(scope) || tplForm.orgId || undefined
      if (oid) params.orgId = oid
      const res = await http.get('/md/instruments', { params })
      const inst = (res?.data?.records || []).find((x) => x.id === row.instrumentId)
      raw = inst?.instrumentImages || ''
      if (inst) row.instrumentImages = raw
    } catch (e) {
      ElMessage.error(e?.message || '图片加载失败')
      return
    }
  }
  const list = parseInstrumentJsonList(raw)
    .map((x) => ({ name: x?.name || 'image', dataUrl: x?.dataUrl || '' }))
    .filter((x) => x.dataUrl)
  if (!list.length) {
    ElMessage.warning('该产品暂无图片')
    return
  }
  instrumentPreviewTitle.value = `产品图片预览 — ${row?.instrumentCode || ''} ${row?.instrumentName || ''}`.trim()
  instrumentPreviewImages.value = list
  instrumentPreviewIndex.value = 0
  instrumentPreviewVisible.value = true
}
function shiftInstrumentPreview(step) {
  const total = instrumentPreviewImages.value.length
  if (total <= 1) return
  instrumentPreviewIndex.value = (instrumentPreviewIndex.value + step + total) % total
}
function previewTplPackImages(row) {
  const list = parseInstrumentJsonList(row?.imageUrl)
    .map((x) => ({ name: x?.name || 'image', dataUrl: x?.dataUrl || '' }))
    .filter((x) => x.dataUrl)
  if (!list.length) {
    ElMessage.warning('该包暂无图片')
    return
  }
  instrumentPreviewTitle.value = `包图片预览 — ${row?.templateCode || ''} ${row?.templateName || ''}`.trim()
  instrumentPreviewImages.value = list
  instrumentPreviewIndex.value = 0
  instrumentPreviewVisible.value = true
}
function searchInstrumentPage() {
  instrumentPage.value = 1
  loadInstrumentPage()
}
function resetInstrumentQuery() {
  instrumentKeyword.value = ''
  searchInstrumentPage()
}
function onInstrumentPageSizeChange() {
  instrumentPage.value = 1
  loadInstrumentPage()
}
function onInstrumentSelectionChange(rows) { instrumentSelected.value = rows }
function onInstrumentRowDblclick(row) {
  instrumentTableRef.value?.toggleRowSelection(row, !instrumentSelected.value.some((r) => r.id === row.id))
}
function instrumentRowClassName({ row }) {
  return instrumentSelected.value.some((r) => r.id === row.id) ? 'org-row-selected' : ''
}
async function loadInstrumentPage() {
  instrumentLoading.value = true
  try {
    const scope = await resolveStaffOrgScope()
    await loadOrgOptions()
    const kw = instrumentKeyword.value?.trim() || undefined
    const params = { page: Number(instrumentPage.value) || 1, size: Number(instrumentPageSize.value) || 10 }
    if (kw) params.keyword = kw
    const oid = listOrgId(scope)
    if (oid) params.orgId = oid
    const res = await http.get('/md/instruments', { params })
    instrumentRows.value = res?.data?.records || []
    instrumentTotal.value = Number(res?.data?.total || 0)
    instrumentSelected.value = []
  } catch (e) {
    ElMessage.error(e?.message || '器械列表加载失败')
  } finally {
    instrumentLoading.value = false
  }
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
function fillInstrumentForm(row) {
  instrumentForm.id = row?.id || ''
  instrumentForm.orgId = row?.orgId || ''
  instrumentForm.instrumentCode = row?.instrumentCode || ''
  instrumentForm.instrumentName = row?.instrumentName || ''
  instrumentForm.shortCode = row?.shortCode || ''
  instrumentForm.aliasName = row?.aliasName || ''
  instrumentForm.englishName = row?.englishName || ''
  instrumentForm.brandName = row?.brandName || ''
  instrumentForm.spec = row?.spec || ''
  instrumentForm.model = row?.model || ''
  instrumentForm.udi = row?.udi || ''
  instrumentForm.registerNo = row?.registerNo || ''
  instrumentForm.registerValidUntil = row?.registerValidUntil || ''
  instrumentForm.barcode = row?.barcode || ''
  instrumentForm.materialName = row?.materialName || ''
  instrumentForm.instrumentCategory = row?.instrumentCategory || ''
  instrumentForm.instrumentType = row?.instrumentType || ''
  instrumentForm.sterMethod = row?.sterMethod || ''
  instrumentForm.washMethod = row?.washMethod || ''
  instrumentForm.packRequirement = row?.packRequirement || ''
  instrumentForm.costPrice = row?.costPrice != null && row?.costPrice !== '' ? Number(row.costPrice) : null
  instrumentForm.unitId = row?.unitId || ''
  instrumentForm.manufacturerId = row?.manufacturerId || ''
  instrumentForm.vendorId = row?.vendorId || ''
  instrumentForm.storageAttr = row?.storageAttr || ''
  instrumentForm.isHighValue = row?.isHighValue ?? 0
  instrumentForm.isKeyMonitor = row?.isKeyMonitor ?? 0
  instrumentForm.currentStatus = row?.currentStatus || '在用'
  instrumentForm.isActive = row?.isActive ?? 1
  instrumentForm.remark = row?.remark || ''
  instrumentImageList.value = parseInstrumentJsonList(row?.instrumentImages).map((x) => ({
    name: x?.name || 'image',
    dataUrl: x?.dataUrl || ''
  })).filter((x) => x.dataUrl)
  instrumentAttachmentList.value = parseInstrumentJsonList(row?.instrumentAttachments).map((x) => ({
    name: x?.name || 'file',
    dataUrl: x?.dataUrl || ''
  })).filter((x) => x.dataUrl)
}
function resetInstrumentForm() {
  fillInstrumentForm(null)
  instrumentFormTab.value = 'basic'
  instrumentMfrOptions.value = []
  instrumentVendorOptions.value = []
  instrumentUnitOptions.value = []
  instrumentFormRef.value?.clearValidate?.()
}
async function loadInstrumentDictOptions(orgId) {
  const params = { page: 1, size: 500 }
  if (orgId) params.orgId = orgId
  try {
    const [mfrRes, vendorRes, unitRes] = await Promise.all([
      http.get('/md/manufacturers', { params }),
      http.get('/md/vendors', { params }),
      http.get('/md/units', { params })
    ])
    instrumentMfrOptions.value = (mfrRes?.data?.records || []).filter((r) => r.isActive !== 0)
    instrumentVendorOptions.value = (vendorRes?.data?.records || []).filter((r) => r.isActive !== 0)
    instrumentUnitOptions.value = (unitRes?.data?.records || []).filter((r) => r.isActive !== 0)
  } catch (e) {
    instrumentMfrOptions.value = []
    instrumentVendorOptions.value = []
    instrumentUnitOptions.value = []
    ElMessage.error(e?.message || '厂家/供应商/单位选项加载失败')
  }
}
async function onInstrumentOrgChange(orgId) {
  instrumentForm.manufacturerId = ''
  instrumentForm.vendorId = ''
  instrumentForm.unitId = ''
  await loadInstrumentDictOptions(orgId)
}
function onInstrumentNameInput() {
  clearTimeout(instrumentNameInitialsTimer)
  instrumentNameInitialsTimer = setTimeout(async () => {
    instrumentForm.shortCode = await fetchNameInitials(instrumentForm.instrumentName)
  }, 200)
}
function onInstrumentImageChange(file) {
  const raw = file?.raw
  if (!raw) return
  if (raw.size > 3 * 1024 * 1024) {
    ElMessage.warning('单张图片请控制在 3MB 以内')
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    instrumentImageList.value.push({ name: raw.name, dataUrl: String(reader.result || '') })
  }
  reader.readAsDataURL(raw)
}
function removeInstrumentImage(idx) {
  instrumentImageList.value.splice(idx, 1)
}
function onInstrumentAttachmentChange(file) {
  const raw = file?.raw
  if (!raw) return
  if (raw.size > 5 * 1024 * 1024) {
    ElMessage.warning('附件请控制在 5MB 以内')
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    instrumentAttachmentList.value.push({ name: raw.name, dataUrl: String(reader.result || '') })
  }
  reader.readAsDataURL(raw)
}
function removeInstrumentAttachment(idx) {
  instrumentAttachmentList.value.splice(idx, 1)
}
function previewInstrumentAttachment(row) {
  if (!row?.dataUrl) return
  const a = document.createElement('a')
  a.href = row.dataUrl
  a.target = '_blank'
  a.rel = 'noopener'
  a.download = row.name || 'attachment'
  a.click()
}
function formatInstrumentCostPrice(v) {
  if (v == null || v === '') return ''
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(4).replace(/\.?0+$/, '') : String(v)
}
function formatInstrumentDate(v) {
  if (!v) return ''
  const s = String(v)
  return s.length >= 10 ? s.slice(0, 10) : s
}
async function openInstrumentCreate() {
  await loadOrgOptions()
  instrumentDialogMode.value = 'create'
  resetInstrumentForm()
  const scope = await resolveStaffOrgScope()
  const oid = listOrgId(scope)
  if (oid) instrumentForm.orgId = oid
  else if (isPlatformAdmin.value) instrumentForm.orgId = effectiveOrgId() || orgOptions.value[0]?.id || ''
  await loadInstrumentDictOptions(instrumentForm.orgId)
  instrumentDrawerVisible.value = true
}
async function openInstrumentCopy(row) {
  await loadOrgOptions()
  instrumentDialogMode.value = 'create'
  instrumentFormTab.value = 'basic'
  fillInstrumentForm(row)
  // 复制为新增：清空主键与唯一字段，其余沿用
  instrumentForm.id = ''
  instrumentForm.instrumentCode = ''
  instrumentForm.barcode = ''
  instrumentForm.udi = ''
  await loadInstrumentDictOptions(instrumentForm.orgId)
  instrumentDrawerVisible.value = true
}
async function openInstrumentEdit(row) {
  await loadOrgOptions()
  instrumentDialogMode.value = 'edit'
  instrumentFormTab.value = 'basic'
  fillInstrumentForm(row)
  await loadInstrumentDictOptions(instrumentForm.orgId)
  instrumentDrawerVisible.value = true
}
async function submitInstrumentForm() {
  const form = instrumentFormRef.value
  if (!form) return
  await form.validate(async (ok) => {
    if (!ok) {
      instrumentFormTab.value = 'basic'
      return
    }
    instrumentSaving.value = true
    try {
      const scope = await resolveStaffOrgScope()
      const oid = listOrgId(scope) || instrumentForm.orgId
      const payload = {
        orgId: oid,
        instrumentCode: instrumentForm.instrumentCode?.trim() || null,
        instrumentName: instrumentForm.instrumentName.trim(),
        shortCode: (instrumentForm.shortCode?.trim() || '').toUpperCase() || null,
        aliasName: instrumentForm.aliasName?.trim() || null,
        englishName: instrumentForm.englishName?.trim() || null,
        brandName: instrumentForm.brandName?.trim() || null,
        spec: instrumentForm.spec?.trim() || null,
        model: instrumentForm.model?.trim() || null,
        udi: instrumentForm.udi?.trim() || null,
        registerNo: instrumentForm.registerNo?.trim() || null,
        registerValidUntil: instrumentForm.registerValidUntil || null,
        barcode: instrumentForm.barcode?.trim() || null,
        materialName: instrumentForm.materialName?.trim() || null,
        instrumentCategory: instrumentForm.instrumentCategory || null,
        instrumentType: instrumentForm.instrumentType || null,
        sterMethod: instrumentForm.sterMethod || null,
        washMethod: instrumentForm.washMethod || null,
        packRequirement: instrumentForm.packRequirement?.trim() || null,
        costPrice: instrumentForm.costPrice != null && instrumentForm.costPrice !== '' ? instrumentForm.costPrice : null,
        unitId: instrumentForm.unitId || null,
        manufacturerId: instrumentForm.manufacturerId || null,
        vendorId: instrumentForm.vendorId || null,
        storageAttr: instrumentForm.storageAttr || null,
        isHighValue: instrumentForm.isHighValue,
        isKeyMonitor: instrumentForm.isKeyMonitor,
        currentStatus: instrumentForm.currentStatus || '在用',
        isActive: instrumentForm.isActive,
        remark: instrumentForm.remark?.trim() || null,
        instrumentImages: JSON.stringify(instrumentImageList.value.filter((x) => x?.dataUrl)),
        instrumentAttachments: JSON.stringify(instrumentAttachmentList.value.filter((x) => x?.dataUrl))
      }
      if (instrumentDialogMode.value === 'edit') payload.id = instrumentForm.id
      await http.post('/md/instruments', payload)
      ElMessage.success(instrumentDialogMode.value === 'edit' ? '器械已修改' : '器械已新增')
      instrumentDrawerVisible.value = false
      await loadInstrumentPage()
    } finally {
      instrumentSaving.value = false
    }
  })
}
async function deleteInstrumentRow(row) {
  try {
    await ElMessageBox.confirm(`确认删除器械「${row.instrumentCode} ${row.instrumentName}」？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await http.delete(`/md/instruments/${row.id}`)
  ElMessage.success('已删除')
  await loadInstrumentPage()
}

/** 器械基础档案导入 */
const INSTRUMENT_IMPORT_HEADERS = [
  '产品编码', '产品名称', '通用名称', '英文名称', '品牌', '规格', '型号', 'UDI',
  '生产厂家', '供应商', '注册证号', '注册证有效期', '材质', '器械条码',
  '器械分类', '器械类型', '灭菌方式', '清洗方式', '包装要求'
]
const INSTRUMENT_IMPORT_REQUIRED = new Set(['产品名称'])
const instrumentImportVisible = ref(false)
const instrumentImportFile = ref(null)
const instrumentImportFileName = ref('')
const instrumentImportRows = ref([])
const instrumentImportSaving = ref(false)
const instrumentImportDone = ref(0)
const instrumentImportTotal = ref(0)
const instrumentImportProgress = computed(() => {
  const total = instrumentImportTotal.value
  if (!total) return 0
  return Math.min(100, Math.round((instrumentImportDone.value / total) * 100))
})
async function openInstrumentImport() {
  instrumentImportFile.value = null
  instrumentImportFileName.value = ''
  instrumentImportRows.value = []
  instrumentImportSaving.value = false
  instrumentImportDone.value = 0
  instrumentImportTotal.value = 0
  await loadOrgOptions()
  const scope = await resolveStaffOrgScope()
  const oid = listOrgId(scope) || effectiveOrgId() || orgOptions.value[0]?.id || ''
  await loadInstrumentDictOptions(oid)
  instrumentImportVisible.value = true
}
function downloadInstrumentImportTemplate() {
  const sampleMfr = instrumentMfrOptions.value[0]?.mfrName || '演示厂家'
  const sampleVendor = instrumentVendorOptions.value[0]?.vendorName || '演示供应商'
  const headers = INSTRUMENT_IMPORT_HEADERS.map((h) => (INSTRUMENT_IMPORT_REQUIRED.has(h) ? `${h}*` : h))
  const sampleVals = [
    'SSJ-0001', '持针器', '针持', 'Needle Holder', '示例品牌', '18cm', '标准型', 'UDI0001',
    sampleMfr, sampleVendor, '械注准20200001', '2030-12-31', '不锈钢', '6900000000001',
    '手术器械', '锐器', '高温蒸汽', '机洗', '独立包装'
  ]
  const aoa = [headers, sampleVals]
  const ws = XLSX.utils.aoa_to_sheet(aoa)
  // 全部按文本，避免 Excel 把编码/日期改成数字
  const range = XLSX.utils.decode_range(ws['!ref'] || 'A1')
  for (let R = range.s.r; R <= range.e.r; R++) {
    for (let C = range.s.c; C <= range.e.c; C++) {
      const addr = XLSX.utils.encode_cell({ r: R, c: C })
      if (!ws[addr]) continue
      ws[addr].t = 's'
      ws[addr].z = '@'
    }
  }
  ws['!cols'] = headers.map(() => ({ wch: 14 }))
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, '器械导入')
  XLSX.writeFile(wb, '器械基础档案导入模板.xlsx')
  ElMessage.success('模板已下载（.xlsx），请勿改表头列名后填写再导入')
}
function onInstrumentImportFileChange(file) {
  instrumentImportFile.value = file?.raw || null
  instrumentImportFileName.value = file?.name || ''
  instrumentImportRows.value = []
  if (instrumentImportFile.value) {
    nextTick(() => parseInstrumentImportFile())
  }
}
function decodeInstrumentImportBuffer(buf) {
  const encodings = ['utf-8', 'utf-16le', 'gb18030', 'gbk']
  let fallback = ''
  for (const enc of encodings) {
    try {
      const text = new TextDecoder(enc, { fatal: false }).decode(buf)
      if (!fallback) fallback = text
      if (/产品名称|器械名称/.test(text)) return text
      if (!text.includes('\uFFFD') && /产品编码|器械编码/.test(text)) return text
    } catch { /* try next */ }
  }
  return fallback || new TextDecoder('utf-8').decode(buf)
}
function normalizeInstrumentHeaderCell(h) {
  return normalizeImportHeader(h).replace(/\*+$/, '').toLowerCase()
}
function resolveInstrumentHeaderIndex(headers) {
  const aliases = {
    产品编码: ['产品编码', '器械编码', 'instrumentcode', '编码'],
    产品名称: ['产品名称', '器械名称', 'instrumentname', '名称'],
    通用名称: ['通用名称', '别名', 'aliasname'],
    英文名称: ['英文名称', '英文名', 'englishname'],
    品牌: ['品牌', '品牌名称', 'brandname', 'brand'],
    规格: ['规格', 'spec'],
    型号: ['型号', 'model'],
    UDI: ['udi', 'udi码', '唯一器械标识'],
    生产厂家: ['生产厂家', '厂家', '厂家名称', '制造商', '生产厂商', 'manufacturername', 'manufacturer'],
    供应商: ['供应商', '供应商名称', '供货商', 'vendorname', 'vendor'],
    注册证号: ['注册证号', '注册证', 'registerno'],
    注册证有效期: ['注册证有效期', '有效期', '注册证到期日', 'registervaliduntil'],
    材质: ['材质', '材料', 'materialname'],
    器械条码: ['器械条码', '条码', 'barcode'],
    器械分类: ['器械分类', '分类', 'instrumentcategory'],
    器械类型: ['器械类型', '类型', 'instrumenttype'],
    灭菌方式: ['灭菌方式', 'stermethod'],
    清洗方式: ['清洗方式', 'washmethod'],
    包装要求: ['包装要求', '包装', 'packrequirement']
  }
  // 短别名（名称/编码/厂家）可能误伤长表头，优先精确匹配完整表头
  const normalized = headers.map(normalizeInstrumentHeaderCell)
  const used = new Set()
  const map = {}
  const tryMatch = (key, allowShort) => {
    if (map[key] >= 0) return
    const list = aliases[key] || []
    for (let i = 0; i < normalized.length; i++) {
      if (used.has(i)) continue
      const nh = normalized[i]
      if (!nh) continue
      for (const a of list) {
        const na = normalizeInstrumentHeaderCell(a)
        if (!na) continue
        const short = na.length <= 2
        if (!allowShort && short) continue
        if (nh === na) {
          map[key] = i
          used.add(i)
          return
        }
      }
    }
  }
  Object.keys(aliases).forEach((key) => { map[key] = -1 })
  Object.keys(aliases).forEach((key) => tryMatch(key, false))
  Object.keys(aliases).forEach((key) => tryMatch(key, true))
  return map
}
function scoreInstrumentHeaderCol(col) {
  return INSTRUMENT_IMPORT_HEADERS.reduce((n, h) => n + (col[h] >= 0 ? 1 : 0), 0)
}
function pickInstrumentHeaderRow(matrix) {
  const scan = Math.min(matrix.length, 10)
  let best = null
  let bestScore = -1
  for (let i = 0; i < scan; i++) {
    const headers = (matrix[i] || []).map((h) => String(h ?? ''))
    const normalized = headers.map(normalizeInstrumentHeaderCell)
    const first = normalized[0] || ''
    // 模板列序完全一致时直接按位置取值（最稳）
    if (first === '产品编码' || first === '器械编码') {
      let matched = 0
      for (let c = 0; c < Math.min(headers.length, INSTRUMENT_IMPORT_HEADERS.length); c++) {
        const expect = normalizeInstrumentHeaderCell(INSTRUMENT_IMPORT_HEADERS[c])
        const actual = normalized[c] || ''
        if (!actual) continue
        if (actual === expect || actual === expect + '*' || (INSTRUMENT_IMPORT_HEADERS[c] === 'UDI' && (actual === 'udi' || actual === 'udi码'))) {
          matched++
        }
      }
      if (matched >= 8) {
        const fixed = {}
        INSTRUMENT_IMPORT_HEADERS.forEach((h, idx) => { fixed[h] = idx })
        return { headerIndex: i, headers, col: fixed, score: INSTRUMENT_IMPORT_HEADERS.length }
      }
    }
    const col = resolveInstrumentHeaderIndex(headers)
    const score = scoreInstrumentHeaderCol(col)
    if (col['产品名称'] >= 0 && score > bestScore) {
      bestScore = score
      best = { headerIndex: i, headers, col, score }
    }
  }
  return best && best.score >= 2 ? best : null
}
function cellToImportText(cell) {
  if (cell == null || cell === '') return ''
  if (cell instanceof Date && !Number.isNaN(cell.getTime())) {
    const y = cell.getFullYear()
    const m = String(cell.getMonth() + 1).padStart(2, '0')
    const d = String(cell.getDate()).padStart(2, '0')
    return `${y}-${m}-${d}`
  }
  if (typeof cell === 'object' && cell.v != null) {
    if (cell.t === 'd' && cell.v instanceof Date) return cellToImportText(cell.v)
    return String(cell.w ?? cell.v ?? '').replace(/^\ufeff/, '').trim()
  }
  return String(cell).replace(/^\ufeff/, '').trim()
}
function parseInstrumentExcelMatrix(buf) {
  try {
    const wb = XLSX.read(buf, { type: 'array', cellDates: true })
    const name = wb.SheetNames?.[0]
    if (!name) return null
    const sheet = wb.Sheets[name]
    if (!sheet || !sheet['!ref']) return null
    const range = XLSX.utils.decode_range(sheet['!ref'])
    // 至少保留模板列数，防止尾列被 Excel 裁掉后丢「包装要求」等
    range.e.c = Math.max(range.e.c, INSTRUMENT_IMPORT_HEADERS.length - 1)
    const rows = []
    for (let R = range.s.r; R <= range.e.r; R++) {
      const row = []
      let any = false
      for (let C = range.s.c; C <= range.e.c; C++) {
        const addr = XLSX.utils.encode_cell({ r: R, c: C })
        const text = cellToImportText(sheet[addr])
        if (text) any = true
        row.push(text)
      }
      if (any) rows.push(row)
    }
    return rows.length ? rows : null
  } catch {
    return null
  }
}
function matchInstrumentMfrByLabel(raw) {
  const v = String(raw || '').trim()
  if (!v) return { hit: null, ok: true }
  const nv = normalizeImportHeader(v)
  const hit = instrumentMfrOptions.value.find((m) => {
    const name = String(m.mfrName || '')
    const code = String(m.mfrCode || '')
    return name === v || normalizeImportHeader(name) === nv
      || code === v || normalizeImportHeader(code) === nv
  })
  return { hit: hit || null, ok: !!hit }
}
function matchInstrumentVendorByLabel(raw) {
  const v = String(raw || '').trim()
  if (!v) return { hit: null, ok: true }
  const nv = normalizeImportHeader(v)
  const hit = instrumentVendorOptions.value.find((m) => {
    const name = String(m.vendorName || '')
    const code = String(m.vendorCode || '')
    return name === v || normalizeImportHeader(name) === nv
      || code === v || normalizeImportHeader(code) === nv
  })
  return { hit: hit || null, ok: !!hit }
}
function matchInstrumentSterMethod(raw) {
  const v = String(raw || '').trim()
  if (!v) return { value: '', ok: true }
  const nv = normalizeImportHeader(v)
  const byValue = instrumentSterMethodOptions.find((o) => o.value === v || normalizeImportHeader(o.value) === nv)
  if (byValue) return { value: byValue.value, ok: true }
  const byLabel = instrumentSterMethodOptions.find((o) => {
    const label = String(o.label || '')
    return label === v || normalizeImportHeader(label) === nv
      || normalizeImportHeader(label).includes(nv) || nv.includes(normalizeImportHeader(label))
  })
  if (byLabel) return { value: byLabel.value, ok: true }
  if (['高温', '蒸汽', '高温蒸汽灭菌'].some((k) => nv.includes(normalizeImportHeader(k)))) {
    return { value: 'high', ok: true }
  }
  if (nv.includes('环氧') || nv === 'eo') return { value: 'eo', ok: true }
  if (nv.includes('等离子') || nv === 'plasma') return { value: 'plasma', ok: true }
  if (nv.includes('低温') || nv === 'low') return { value: 'low', ok: true }
  return { value: '', ok: false }
}
function normalizeInstrumentImportDate(raw) {
  const v = String(raw || '').trim()
  if (!v) return { value: null, ok: true }
  if (/^\d{4}-\d{2}-\d{2}$/.test(v)) return { value: v, ok: true }
  const m = v.match(/^(\d{4})[-\/.年](\d{1,2})[-\/.月](\d{1,2})/)
  if (m) {
    const y = m[1]
    const mo = String(m[2]).padStart(2, '0')
    const d = String(m[3]).padStart(2, '0')
    return { value: `${y}-${mo}-${d}`, ok: true }
  }
  // Excel 序列日（约 1900 体系）
  if (/^\d+(\.\d+)?$/.test(v)) {
    const serial = Number(v)
    if (serial >= 20000 && serial <= 80000) {
      const utc = Date.UTC(1899, 11, 30) + Math.floor(serial) * 86400000
      const dt = new Date(utc)
      const y = dt.getUTCFullYear()
      const mo = String(dt.getUTCMonth() + 1).padStart(2, '0')
      const d = String(dt.getUTCDate()).padStart(2, '0')
      return { value: `${y}-${mo}-${d}`, ok: true }
    }
  }
  return { value: null, ok: false }
}
async function loadExistingInstrumentCodeSet() {
  const set = new Set()
  const size = 500
  try {
    const scope = await resolveStaffOrgScope()
    const oid = listOrgId(scope)
    const base = { page: 1, size }
    if (oid) base.orgId = oid
    const first = await http.get('/md/instruments', { params: base })
    for (const r of (first.data.records || [])) {
      const code = String(r.instrumentCode || '').trim()
      if (code) set.add(code)
    }
    const total = Number(first.data.total || 0)
    const pages = Math.min(Math.ceil(total / size) || 1, 40)
    for (let page = 2; page <= pages; page++) {
      const res = await http.get('/md/instruments', { params: { ...base, page } })
      for (const r of (res.data.records || [])) {
        const code = String(r.instrumentCode || '').trim()
        if (code) set.add(code)
      }
    }
  } catch { /* 查重失败时仍允许解析 */ }
  return set
}
async function parseInstrumentImportFile() {
  if (!instrumentImportFile.value) {
    ElMessage.warning('请先选择文件')
    return
  }
  const scope = await resolveStaffOrgScope()
  const oid = listOrgId(scope) || effectiveOrgId() || orgOptions.value[0]?.id || ''
  await loadInstrumentDictOptions(oid)
  const existingCodes = await loadExistingInstrumentCodeSet()
  const buf = await instrumentImportFile.value.arrayBuffer()
  const text = decodeInstrumentImportBuffer(buf)
  const candidates = []
  // 优先 SheetJS（真实 xlsx/xls）；其次 HTML 表；最后纯 CSV
  const excelMatrix = parseInstrumentExcelMatrix(buf)
  if (excelMatrix?.length) candidates.push(excelMatrix)
  if (/<table[\s>]/i.test(text)) {
    const htmlMatrix = parseHtmlTableRows(text)
    if (htmlMatrix?.length) candidates.push(htmlMatrix)
  }
  if (!excelMatrix?.length) {
    const lines = text.replace(/^\ufeff/, '').split(/\r?\n/).filter((l) => l.trim())
    if (lines.length) {
      const delimiter = detectCsvDelimiter(lines[0])
      candidates.push(lines.map((l) => splitCsvLine(l, delimiter)))
    }
  }
  let picked = null
  let matrix = null
  let bestScore = -1
  for (const m of candidates) {
    const hit = pickInstrumentHeaderRow(m)
    if (hit && hit.score > bestScore) {
      bestScore = hit.score
      matrix = m
      picked = hit
    }
  }
  if (!picked || !matrix) {
    const preview = (candidates[0]?.[0] || []).map(normalizeImportHeader).filter(Boolean).slice(0, 8).join('、')
    ElMessage.error(preview
      ? `模板表头不正确（识别到：${preview}），请重新点击「下载模板」后再选择该文件解析`
      : '未能识别文件内容，请重新下载模板')
    instrumentImportRows.value = []
    return
  }
  const { headerIndex, col } = picked
  const getFrom = (cols, key) => {
    const i = col[key]
    if (i == null || i < 0) return ''
    return String(cols[i] ?? '').replace(/^\ufeff/, '').trim()
  }
  const rows = []
  const seenInFile = new Set()
  for (let li = headerIndex + 1; li < matrix.length; li++) {
    const cols = matrix[li] || []
    const instrumentCode = getFrom(cols, '产品编码')
    const instrumentName = getFrom(cols, '产品名称')
    if (!instrumentCode && !instrumentName) continue
    if (/产品编码|器械编码/.test(normalizeImportHeader(instrumentCode)) || instrumentName === '器械基础档案导入') continue
    if (/产品名称|器械名称/.test(normalizeImportHeader(instrumentName))) continue
    const mfrRaw = getFrom(cols, '生产厂家')
    const vendorRaw = getFrom(cols, '供应商')
    const mfrHit = matchInstrumentMfrByLabel(mfrRaw)
    const vendorHit = matchInstrumentVendorByLabel(vendorRaw)
    const sterHit = matchInstrumentSterMethod(getFrom(cols, '灭菌方式'))
    const dateHit = normalizeInstrumentImportDate(getFrom(cols, '注册证有效期'))
    const errors = []
    if (!instrumentName) errors.push('缺产品名称')
    // 厂家/供应商不在字典时导入过程自动创建，此处不拦截
    if (getFrom(cols, '灭菌方式') && !sterHit.ok) errors.push('灭菌方式无效')
    if (getFrom(cols, '注册证有效期') && !dateHit.ok) errors.push('注册证有效期格式错误')
    if (instrumentCode && existingCodes.has(instrumentCode)) {
      errors.push('系统已存在，请勿重复导入')
    } else if (instrumentCode && seenInFile.has(instrumentCode)) {
      errors.push('文件内产品编码重复')
    }
    if (instrumentCode) seenInFile.add(instrumentCode)
    rows.push({
      instrumentCode,
      instrumentName,
      aliasName: getFrom(cols, '通用名称') || null,
      englishName: getFrom(cols, '英文名称') || null,
      brandName: getFrom(cols, '品牌') || null,
      spec: getFrom(cols, '规格') || null,
      model: getFrom(cols, '型号') || null,
      udi: getFrom(cols, 'UDI') || null,
      manufacturerName: (mfrHit.hit?.mfrName || mfrRaw || '').trim() || null,
      manufacturerId: mfrHit.hit?.id || null,
      vendorName: (vendorHit.hit?.vendorName || vendorRaw || '').trim() || null,
      vendorId: vendorHit.hit?.id || null,
      registerNo: getFrom(cols, '注册证号') || null,
      registerValidUntil: dateHit.value,
      materialName: getFrom(cols, '材质') || null,
      barcode: getFrom(cols, '器械条码') || null,
      instrumentCategory: getFrom(cols, '器械分类') || null,
      instrumentType: getFrom(cols, '器械类型') || null,
      sterMethod: sterHit.value || null,
      washMethod: getFrom(cols, '清洗方式') || null,
      packRequirement: getFrom(cols, '包装要求') || null,
      error: errors.join('；')
    })
  }
  instrumentImportRows.value = rows
  if (!rows.length) ElMessage.warning('未解析到数据行，请在模板中填写后再解析')
  else {
    const bad = rows.filter((r) => r.error).length
    const withExt = rows.filter((r) => r.brandName || r.englishName || r.udi || r.manufacturerName || r.vendorName || r.packRequirement).length
    const tip = bad ? `，其中 ${bad} 条校验未通过` : ''
    ElMessage.success(`已解析 ${rows.length} 行${tip}（识别 ${bestScore} 列，含扩展字段 ${withExt} 行）`)
  }
}
async function ensureInstrumentMfrId(orgId, name, id) {
  if (id) return id
  const n = String(name || '').trim()
  if (!n) return null
  const hit = matchInstrumentMfrByLabel(n)
  if (hit.hit?.id) return hit.hit.id
  const res = await http.post('/md/manufacturers', { orgId, mfrName: n, isActive: 1 })
  const newId = res?.data?.id || null
  if (newId) {
    instrumentMfrOptions.value = [
      ...instrumentMfrOptions.value,
      { id: newId, mfrName: res?.data?.mfrName || n, mfrCode: res?.data?.mfrCode || '' }
    ]
  }
  return newId
}
async function ensureInstrumentVendorId(orgId, name, id) {
  if (id) return id
  const n = String(name || '').trim()
  if (!n) return null
  const hit = matchInstrumentVendorByLabel(n)
  if (hit.hit?.id) return hit.hit.id
  const res = await http.post('/md/vendors', { orgId, vendorName: n, isActive: 1 })
  const newId = res?.data?.id || null
  if (newId) {
    instrumentVendorOptions.value = [
      ...instrumentVendorOptions.value,
      { id: newId, vendorName: res?.data?.vendorName || n, vendorCode: res?.data?.vendorCode || '' }
    ]
  }
  return newId
}
async function submitInstrumentImport() {
  if (!instrumentImportRows.value.length) {
    ElMessage.warning('请先解析出数据后再导入')
    return
  }
  if (instrumentImportRows.value.some((r) => r.error)) {
    ElMessage.warning('有校验未通过的请核对！')
    return
  }
  const rows = instrumentImportRows.value
  instrumentImportSaving.value = true
  instrumentImportDone.value = 0
  instrumentImportTotal.value = rows.length
  let ok = 0
  let fail = 0
  try {
    const scope = await resolveStaffOrgScope()
    const orgId = listOrgId(scope) || effectiveOrgId() || orgOptions.value[0]?.id || null
    let lastErr = ''
    for (const r of rows) {
      try {
        const manufacturerId = await ensureInstrumentMfrId(orgId, r.manufacturerName, r.manufacturerId)
        const vendorId = await ensureInstrumentVendorId(orgId, r.vendorName, r.vendorId)
        const payload = {
          orgId,
          instrumentCode: r.instrumentCode || null,
          instrumentName: r.instrumentName,
          aliasName: r.aliasName,
          englishName: r.englishName,
          brandName: r.brandName,
          spec: r.spec,
          model: r.model,
          udi: r.udi,
          manufacturerId,
          manufacturerName: r.manufacturerName || null,
          vendorId,
          vendorName: r.vendorName || null,
          registerNo: r.registerNo,
          registerValidUntil: r.registerValidUntil,
          materialName: r.materialName,
          barcode: r.barcode,
          instrumentCategory: r.instrumentCategory,
          instrumentType: r.instrumentType,
          sterMethod: r.sterMethod,
          washMethod: r.washMethod,
          packRequirement: r.packRequirement,
          isHighValue: 0,
          isKeyMonitor: 0,
          currentStatus: '在用',
          isActive: 1
        }
        await http.post('/md/instruments', payload)
        ok++
      } catch (e) {
        fail++
        lastErr = e?.message || e?.response?.data?.message || lastErr
      } finally {
        instrumentImportDone.value += 1
      }
    }
    ElMessage.success(`导入完成：成功 ${ok} 条${fail ? `，失败 ${fail} 条${lastErr ? `（${lastErr}）` : ''}` : ''}`)
    if (ok) {
      instrumentImportVisible.value = false
      await loadInstrumentPage()
    }
  } finally {
    instrumentImportSaving.value = false
  }
}

/** 供应商维护 */
const vendorLoading = ref(false)
const vendorRows = ref([])
const vendorSelected = ref([])
const vendorTableRef = ref(null)
const vendorPanelRef = ref(null)
const vendorKeyword = ref('')
const vendorPage = ref(1)
const vendorPageSize = ref(10)
const vendorTotal = ref(0)
const vendorDrawerVisible = ref(false)
const vendorDialogMode = ref('create')
const vendorSaving = ref(false)
const vendorFormTab = ref('basic')
const vendorFormRef = ref(null)
let vendorNameInitialsTimer = null
const vendorForm = reactive({
  id: '',
  orgId: '',
  vendorCode: '',
  vendorName: '',
  shortCode: '',
  socialCreditCode: '',
  legalPerson: '',
  salesman: '',
  contactPhone: '',
  companyAddress: '',
  email: '',
  registeredCapital: '',
  companyPrincipal: '',
  businessScope: '',
  fax: '',
  website: '',
  vendorTypes: [],
  isActive: 1,
  remark: ''
})
const vendorRules = {
  orgId: [{ required: true, message: '请选择组织机构', trigger: 'change' }],
  vendorName: [{ required: true, message: '请输入供应商名称', trigger: 'blur' }]
}
function parseVendorTypes(raw) {
  if (Array.isArray(raw)) return raw.filter(Boolean)
  if (!raw) return []
  return String(raw).split(/[,，;；]/).map((s) => s.trim()).filter(Boolean)
}
function formatVendorTypes(raw) {
  const opts = vendorTypeOptions.value.length
    ? vendorTypeOptions.value
    : readVendorTypes().map((r) => ({ value: r.code, label: r.name }))
  const set = new Set(parseVendorTypes(raw))
  const labels = opts.filter((t) => set.has(t.value)).map((t) => t.label)
  // 字典已删但历史仍存的编码，直接展示编码兜底
  for (const code of set) {
    if (!opts.some((t) => t.value === code)) labels.push(code)
  }
  return labels.join('、') || ''
}
function toggleVendorType(value) {
  const idx = vendorForm.vendorTypes.indexOf(value)
  if (idx >= 0) vendorForm.vendorTypes.splice(idx, 1)
  else vendorForm.vendorTypes.push(value)
}
function vendorIndex(i) {
  return (vendorPage.value - 1) * vendorPageSize.value + i + 1
}
function searchVendorPage() {
  vendorPage.value = 1
  loadVendorPage()
}
function resetVendorQuery() {
  vendorKeyword.value = ''
  searchVendorPage()
}
function onVendorPageSizeChange() {
  vendorPage.value = 1
  loadVendorPage()
}
function onVendorSelectionChange(rows) { vendorSelected.value = rows }
function onVendorRowDblclick(row) {
  vendorTableRef.value?.toggleRowSelection(row, !vendorSelected.value.some((r) => r.id === row.id))
}
function vendorRowClassName({ row }) {
  return vendorSelected.value.some((r) => r.id === row.id) ? 'org-row-selected' : ''
}
async function loadVendorPage() {
  vendorLoading.value = true
  try {
    refreshVendorTypeOptions()
    const scope = await resolveStaffOrgScope()
    await loadOrgOptions()
    const kw = vendorKeyword.value?.trim() || undefined
    const params = { page: Number(vendorPage.value) || 1, size: Number(vendorPageSize.value) || 10 }
    if (kw) params.keyword = kw
    const oid = listOrgId(scope)
    if (oid) params.orgId = oid
    const res = await http.get('/md/vendors', { params })
    vendorRows.value = res?.data?.records || []
    vendorTotal.value = Number(res?.data?.total || 0)
    vendorSelected.value = []
  } catch (e) {
    ElMessage.error(e?.message || '供应商列表加载失败')
  } finally {
    vendorLoading.value = false
  }
}
function fillVendorForm(row) {
  vendorForm.id = row?.id || ''
  vendorForm.orgId = row?.orgId || ''
  vendorForm.vendorCode = row?.vendorCode || ''
  vendorForm.vendorName = row?.vendorName || ''
  vendorForm.shortCode = row?.shortCode || ''
  vendorForm.socialCreditCode = row?.socialCreditCode || ''
  vendorForm.legalPerson = row?.legalPerson || ''
  vendorForm.salesman = row?.salesman || ''
  vendorForm.contactPhone = row?.contactPhone || ''
  vendorForm.companyAddress = row?.companyAddress || ''
  vendorForm.email = row?.email || ''
  vendorForm.registeredCapital = row?.registeredCapital || ''
  vendorForm.companyPrincipal = row?.companyPrincipal || ''
  vendorForm.businessScope = row?.businessScope || ''
  vendorForm.fax = row?.fax || ''
  vendorForm.website = row?.website || ''
  vendorForm.vendorTypes = parseVendorTypes(row?.vendorTypes)
  vendorForm.isActive = row?.isActive ?? 1
  vendorForm.remark = row?.remark || ''
}
function resetVendorForm() {
  fillVendorForm(null)
  vendorFormTab.value = 'basic'
  vendorFormRef.value?.clearValidate?.()
}
async function fetchNameInitials(name) {
  const n = String(name || '').trim()
  if (!n) return ''
  try {
    const res = await http.get('/md/name-initials', { params: { name: n } })
    return String(res?.data?.initials || '').toUpperCase()
  } catch {
    return ''
  }
}
function onVendorNameInput() {
  clearTimeout(vendorNameInitialsTimer)
  vendorNameInitialsTimer = setTimeout(async () => {
    vendorForm.shortCode = await fetchNameInitials(vendorForm.vendorName)
  }, 200)
}
async function openVendorCreate() {
  await loadOrgOptions()
  refreshVendorTypeOptions()
  vendorDialogMode.value = 'create'
  resetVendorForm()
  const scope = await resolveStaffOrgScope()
  const oid = listOrgId(scope)
  if (oid) vendorForm.orgId = oid
  else if (isPlatformAdmin.value) vendorForm.orgId = effectiveOrgId() || orgOptions.value[0]?.id || ''
  vendorDrawerVisible.value = true
}
async function openVendorEdit(row) {
  await loadOrgOptions()
  refreshVendorTypeOptions()
  vendorDialogMode.value = 'edit'
  vendorFormTab.value = 'basic'
  fillVendorForm(row)
  vendorDrawerVisible.value = true
}
async function submitVendorForm() {
  const form = vendorFormRef.value
  if (!form) return
  await form.validate(async (ok) => {
    if (!ok) return
    vendorSaving.value = true
    try {
      const scope = await resolveStaffOrgScope()
      const oid = listOrgId(scope) || vendorForm.orgId
      const payload = {
        orgId: oid,
        vendorCode: vendorForm.vendorCode?.trim() || null,
        vendorName: vendorForm.vendorName.trim(),
        shortCode: (vendorForm.shortCode?.trim() || '').toUpperCase() || null,
        socialCreditCode: vendorForm.socialCreditCode?.trim() || null,
        legalPerson: vendorForm.legalPerson?.trim() || null,
        salesman: vendorForm.salesman?.trim() || null,
        contactPhone: vendorForm.contactPhone?.trim() || null,
        companyAddress: vendorForm.companyAddress?.trim() || null,
        email: vendorForm.email?.trim() || null,
        registeredCapital: vendorForm.registeredCapital?.trim() || null,
        companyPrincipal: vendorForm.companyPrincipal?.trim() || null,
        businessScope: vendorForm.businessScope?.trim() || null,
        fax: vendorForm.fax?.trim() || null,
        website: vendorForm.website?.trim() || null,
        vendorTypes: vendorForm.vendorTypes.length ? vendorForm.vendorTypes.join(',') : null,
        isActive: vendorForm.isActive,
        remark: vendorForm.remark?.trim() || null
      }
      if (vendorDialogMode.value === 'edit') payload.id = vendorForm.id
      await http.post('/md/vendors', payload)
      ElMessage.success(vendorDialogMode.value === 'edit' ? '供应商已修改' : '供应商已新增')
      vendorDrawerVisible.value = false
      await loadVendorPage()
    } finally {
      vendorSaving.value = false
    }
  })
}
async function deleteVendorRow(row) {
  try {
    await ElMessageBox.confirm(`确认删除供应商「${row.vendorCode} ${row.vendorName}」？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await http.delete(`/md/vendors/${row.id}`)
  ElMessage.success('已删除')
  await loadVendorPage()
}

/** 生产厂家维护 */
const mfrLoading = ref(false)
const mfrRows = ref([])
const mfrSelected = ref([])
const mfrTableRef = ref(null)
const mfrPanelRef = ref(null)
const mfrKeyword = ref('')
const mfrPage = ref(1)
const mfrPageSize = ref(10)
const mfrTotal = ref(0)
const mfrDrawerVisible = ref(false)
const mfrDialogMode = ref('create')
const mfrSaving = ref(false)
const mfrFormTab = ref('basic')
const mfrFormRef = ref(null)
let mfrNameInitialsTimer = null
const mfrForm = reactive({
  id: '',
  orgId: '',
  mfrCode: '',
  mfrName: '',
  shortCode: '',
  socialCreditCode: '',
  legalPerson: '',
  salesman: '',
  contactPhone: '',
  companyAddress: '',
  email: '',
  isActive: 1,
  remark: ''
})
const mfrRules = {
  orgId: [{ required: true, message: '请选择组织机构', trigger: 'change' }],
  mfrName: [{ required: true, message: '请输入生产厂家名称', trigger: 'blur' }]
}
function mfrIndex(i) {
  return (mfrPage.value - 1) * mfrPageSize.value + i + 1
}
function searchMfrPage() {
  mfrPage.value = 1
  loadMfrPage()
}
function resetMfrQuery() {
  mfrKeyword.value = ''
  searchMfrPage()
}
function onMfrPageSizeChange() {
  mfrPage.value = 1
  loadMfrPage()
}
function onMfrSelectionChange(rows) { mfrSelected.value = rows }
function onMfrRowDblclick(row) {
  mfrTableRef.value?.toggleRowSelection(row, !mfrSelected.value.some((r) => r.id === row.id))
}
function mfrRowClassName({ row }) {
  return mfrSelected.value.some((r) => r.id === row.id) ? 'org-row-selected' : ''
}
async function loadMfrPage() {
  mfrLoading.value = true
  try {
    const scope = await resolveStaffOrgScope()
    await loadOrgOptions()
    const kw = mfrKeyword.value?.trim() || undefined
    const params = { page: Number(mfrPage.value) || 1, size: Number(mfrPageSize.value) || 10 }
    if (kw) params.keyword = kw
    const oid = listOrgId(scope)
    if (oid) params.orgId = oid
    const res = await http.get('/md/manufacturers', { params })
    mfrRows.value = res?.data?.records || []
    mfrTotal.value = Number(res?.data?.total || 0)
    mfrSelected.value = []
  } catch (e) {
    ElMessage.error(e?.message || '生产厂家列表加载失败')
  } finally {
    mfrLoading.value = false
  }
}
function fillMfrForm(row) {
  mfrForm.id = row?.id || ''
  mfrForm.orgId = row?.orgId || ''
  mfrForm.mfrCode = row?.mfrCode || ''
  mfrForm.mfrName = row?.mfrName || ''
  mfrForm.shortCode = row?.shortCode || ''
  mfrForm.socialCreditCode = row?.socialCreditCode || ''
  mfrForm.legalPerson = row?.legalPerson || ''
  mfrForm.salesman = row?.salesman || ''
  mfrForm.contactPhone = row?.contactPhone || ''
  mfrForm.companyAddress = row?.companyAddress || ''
  mfrForm.email = row?.email || ''
  mfrForm.isActive = row?.isActive ?? 1
  mfrForm.remark = row?.remark || ''
}
function resetMfrForm() {
  fillMfrForm(null)
  mfrFormTab.value = 'basic'
  mfrFormRef.value?.clearValidate?.()
}
function onMfrNameInput() {
  clearTimeout(mfrNameInitialsTimer)
  mfrNameInitialsTimer = setTimeout(async () => {
    mfrForm.shortCode = await fetchNameInitials(mfrForm.mfrName)
  }, 200)
}
async function openMfrCreate() {
  await loadOrgOptions()
  mfrDialogMode.value = 'create'
  resetMfrForm()
  const scope = await resolveStaffOrgScope()
  const oid = listOrgId(scope)
  if (oid) mfrForm.orgId = oid
  else if (isPlatformAdmin.value) mfrForm.orgId = effectiveOrgId() || orgOptions.value[0]?.id || ''
  mfrDrawerVisible.value = true
}
async function openMfrEdit(row) {
  await loadOrgOptions()
  mfrDialogMode.value = 'edit'
  mfrFormTab.value = 'basic'
  fillMfrForm(row)
  mfrDrawerVisible.value = true
}
async function submitMfrForm() {
  const form = mfrFormRef.value
  if (!form) return
  await form.validate(async (ok) => {
    if (!ok) return
    mfrSaving.value = true
    try {
      const scope = await resolveStaffOrgScope()
      const oid = listOrgId(scope) || mfrForm.orgId
      const payload = {
        orgId: oid,
        mfrCode: mfrForm.mfrCode?.trim() || null,
        mfrName: mfrForm.mfrName.trim(),
        shortCode: (mfrForm.shortCode?.trim() || '').toUpperCase() || null,
        socialCreditCode: mfrForm.socialCreditCode?.trim() || null,
        legalPerson: mfrForm.legalPerson?.trim() || null,
        salesman: mfrForm.salesman?.trim() || null,
        contactPhone: mfrForm.contactPhone?.trim() || null,
        companyAddress: mfrForm.companyAddress?.trim() || null,
        email: mfrForm.email?.trim() || null,
        isActive: mfrForm.isActive,
        remark: mfrForm.remark?.trim() || null
      }
      if (mfrDialogMode.value === 'edit') payload.id = mfrForm.id
      await http.post('/md/manufacturers', payload)
      ElMessage.success(mfrDialogMode.value === 'edit' ? '生产厂家已修改' : '生产厂家已新增')
      mfrDrawerVisible.value = false
      await loadMfrPage()
    } finally {
      mfrSaving.value = false
    }
  })
}
async function deleteMfrRow(row) {
  try {
    await ElMessageBox.confirm(`确认删除生产厂家「${row.mfrCode} ${row.mfrName}」？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await http.delete(`/md/manufacturers/${row.id}`)
  ElMessage.success('已删除')
  await loadMfrPage()
}

/** 设备台账 */
const deviceLoading = ref(false)
const deviceRows = ref([])
const deviceSelected = ref([])
const deviceTableRef = ref(null)
const devicePanelRef = ref(null)
const deviceKeyword = ref('')
const devicePage = ref(1)
const devicePageSize = ref(10)
const deviceTotal = ref(0)
const deviceDrawerVisible = ref(false)
const deviceDialogMode = ref('create')
const deviceSaving = ref(false)
const deviceFormTab = ref('basic')
const deviceFormRef = ref(null)
const deviceMfrOptions = ref([])
const deviceVendorOptions = ref([])
const deviceUnitOptions = ref([])
const deviceStaffOptions = ref([])
const deviceDeptOptions = ref([])
const deviceCampusOptions = ref([])
const deviceForm = reactive({
  id: '',
  orgId: '',
  deviceCode: '',
  deviceName: '',
  spec: '',
  model: '',
  unit: '',
  serialNo: '',
  deviceType: '',
  washProgramName: '正常清洗',
  installLocation: '',
  areaName: '',
  capabilityParams: '',
  enabledDate: '',
  deviceStatus: '在用',
  operatorId: '',
  operatorName: '',
  manufacturerId: '',
  vendorId: '',
  brandName: '',
  countryName: '',
  deviceRegNo: '',
  useDeptId: '',
  manageDeptId: '',
  campusId: '',
  regionName: '',
  deviceAdminId: '',
  dailyOwnerId: '',
  qualifiedCertNo: '',
  createdByName: '',
  createdAt: '',
  productionDate: '',
  originalValue: null,
  purchaseDate: '',
  maintainCycle: '',
  maintainPlan: '',
  lastMaintainAt: '',
  maintainExpireWarn: '',
  inspectCertNo: '',
  inspectValidUntil: '',
  certAttachment: '',
  certAttachmentData: '',
  isActive: 1,
  remark: ''
})
const deviceImageList = ref([])
const deviceMaintainLogList = ref([])
const deviceAdverseList = ref([])
const deviceTypeOptions = ['清洗机', '灭菌器', '封口机', '干燥柜', '其他']
const washProgramOptions = ['正常清洗']
const deviceRules = {
  orgId: [{ required: true, message: '请选择组织机构', trigger: 'change' }],
  deviceName: [{ required: true, message: '请输入设备名称', trigger: 'blur' }],
  deviceType: [{ required: true, message: '请选择设备类型', trigger: 'change' }]
}
const deviceStatusOptions = computed(() => {
  const names = (deviceStatusRows.value.length ? deviceStatusRows.value : readDeviceStatuses())
    .map((r) => r.name)
    .filter(Boolean)
  const cur = deviceForm.deviceStatus
  if (cur && !names.includes(cur)) return [cur, ...names]
  return names
})
const deviceAssetCardRef = ref(null)
const deviceAssetCardTitle = computed(() => {
  const org = orgOptions.value.find((o) => o.id === deviceForm.orgId)
  const name = org?.campusName || '本机构'
  return `${name}专用固定资产`
})
const deviceCardSpecModel = computed(() => {
  const parts = [deviceForm.spec, deviceForm.model].map((s) => (s || '').trim()).filter(Boolean)
  return [...new Set(parts)].join(' ')
})
const deviceCardOriginalValueText = computed(() => {
  const v = deviceForm.originalValue
  if (v == null || v === '') return '—'
  const n = Number(v)
  return Number.isFinite(n) ? n.toFixed(2) : String(v)
})
const deviceCardQrUrl = computed(() => {
  const code = (deviceForm.deviceCode || deviceForm.id || '').trim()
  if (!code) return ''
  return `https://api.qrserver.com/v1/create-qr-code/?size=120x120&margin=6&data=${encodeURIComponent(code)}`
})
function printDeviceAssetCard() {
  const el = deviceAssetCardRef.value
  if (!el) return
  const win = window.open('', '_blank', 'width=720,height=640')
  if (!win) {
    ElMessage.warning('浏览器拦截了打印窗口，请允许弹窗后重试')
    return
  }
  win.document.write(`<!DOCTYPE html><html><head><meta charset="utf-8"><title>${deviceAssetCardTitle.value}</title>
<style>
  body{margin:24px;font-family:Microsoft YaHei,sans-serif;color:#303133}
  .device-asset-card{width:420px;border-collapse:collapse;table-layout:fixed;border:1px solid #333}
  .device-asset-card th,.device-asset-card td{border:1px solid #333;padding:6px 8px;font-size:12px;vertical-align:middle}
  .device-asset-card__title{text-align:center;font-size:14px;font-weight:600;padding:8px}
  .device-asset-card__label{width:26%;background:#f5f5f5;white-space:nowrap}
  .device-asset-card__value{word-break:break-all}
  .device-asset-card__qr{width:30%;text-align:center}
  .device-asset-card__qr img{width:88px;height:88px}
</style></head><body>${el.innerHTML}</body></html>`)
  win.document.close()
  win.focus()
  setTimeout(() => {
    win.print()
    win.close()
  }, 300)
}
function parseDeviceJsonList(raw) {
  if (!raw) return []
  if (Array.isArray(raw)) return raw
  try {
    const parsed = JSON.parse(raw)
    return Array.isArray(parsed) ? parsed : []
  } catch {
    return []
  }
}
function deviceIndex(i) {
  return (devicePage.value - 1) * devicePageSize.value + i + 1
}
function searchDevicePage() {
  devicePage.value = 1
  loadDevicePage()
}
function resetDeviceQuery() {
  deviceKeyword.value = ''
  searchDevicePage()
}
function onDevicePageSizeChange() {
  devicePage.value = 1
  loadDevicePage()
}
function onDeviceSelectionChange(rows) { deviceSelected.value = rows }
function onDeviceRowDblclick(row) {
  deviceTableRef.value?.toggleRowSelection(row, !deviceSelected.value.some((r) => r.id === row.id))
}
function deviceRowClassName({ row }) {
  return deviceSelected.value.some((r) => r.id === row.id) ? 'org-row-selected' : ''
}
async function loadDevicePage() {
  refreshDeviceStatusOptions()
  deviceLoading.value = true
  try {
    const scope = await resolveStaffOrgScope()
    await loadOrgOptions()
    const kw = deviceKeyword.value?.trim() || undefined
    const params = { page: Number(devicePage.value) || 1, size: Number(devicePageSize.value) || 10 }
    if (kw) params.keyword = kw
    const oid = listOrgId(scope)
    if (oid) params.orgId = oid
    const res = await http.get('/md/devices', { params })
    deviceRows.value = res?.data?.records || []
    deviceTotal.value = Number(res?.data?.total || 0)
    deviceSelected.value = []
  } catch (e) {
    ElMessage.error(e?.message || '设备列表加载失败')
  } finally {
    deviceLoading.value = false
  }
}
function fillDeviceForm(row) {
  deviceForm.id = row?.id || ''
  deviceForm.orgId = row?.orgId || ''
  deviceForm.deviceCode = row?.deviceCode || ''
  deviceForm.deviceName = row?.deviceName || ''
  deviceForm.spec = row?.spec || ''
  deviceForm.model = row?.model || ''
  deviceForm.unit = row?.unit || ''
  deviceForm.serialNo = row?.serialNo || ''
  deviceForm.deviceType = row?.deviceType || ''
  deviceForm.washProgramName = row?.washProgramName || '正常清洗'
  deviceForm.installLocation = row?.installLocation || ''
  deviceForm.areaName = row?.areaName || ''
  deviceForm.capabilityParams = row?.capabilityParams || ''
  deviceForm.enabledDate = row?.enabledDate || ''
  deviceForm.deviceStatus = row?.deviceStatus || defaultDeviceStatus()
  deviceForm.operatorId = row?.operatorId || ''
  deviceForm.operatorName = row?.operatorName || ''
  deviceForm.manufacturerId = row?.manufacturerId || ''
  deviceForm.vendorId = row?.vendorId || ''
  deviceForm.brandName = row?.brandName || ''
  deviceForm.countryName = row?.countryName || ''
  deviceForm.deviceRegNo = row?.deviceRegNo || ''
  deviceForm.useDeptId = row?.useDeptId || ''
  deviceForm.manageDeptId = row?.manageDeptId || ''
  deviceForm.campusId = row?.campusId || ''
  deviceForm.regionName = row?.regionName || ''
  deviceForm.deviceAdminId = row?.deviceAdminId || ''
  deviceForm.dailyOwnerId = row?.dailyOwnerId || ''
  deviceForm.qualifiedCertNo = row?.qualifiedCertNo || ''
  deviceForm.createdByName = row?.createdByName || ''
  deviceForm.createdAt = row?.createdAt || ''
  deviceForm.productionDate = row?.productionDate || ''
  deviceForm.originalValue = row?.originalValue != null && row?.originalValue !== '' ? Number(row.originalValue) : null
  deviceForm.purchaseDate = row?.purchaseDate || ''
  deviceForm.maintainCycle = row?.maintainCycle || ''
  deviceForm.maintainPlan = row?.maintainPlan || ''
  deviceForm.lastMaintainAt = row?.lastMaintainAt || ''
  deviceForm.maintainExpireWarn = row?.maintainExpireWarn || ''
  deviceForm.inspectCertNo = row?.inspectCertNo || ''
  deviceForm.inspectValidUntil = row?.inspectValidUntil || ''
  deviceForm.certAttachment = row?.certAttachment || ''
  // 列表不回填 base64；未重传时由后端按文件名保留原附件
  deviceForm.certAttachmentData = ''
  deviceForm.isActive = row?.isActive ?? 1
  deviceForm.remark = row?.remark || ''
  deviceImageList.value = parseDeviceJsonList(row?.deviceImages).map((x) => ({
    name: x?.name || 'image',
    dataUrl: x?.dataUrl || ''
  })).filter((x) => x.dataUrl)
  deviceMaintainLogList.value = parseDeviceJsonList(row?.maintainLogs).map((x) => ({
    maintainAt: x?.maintainAt || '',
    content: x?.content || '',
    operator: x?.operator || ''
  }))
  deviceAdverseList.value = parseDeviceJsonList(row?.adverseEvents).map((x) => ({
    eventAt: x?.eventAt || '',
    title: x?.title || '',
    content: x?.content || '',
    level: x?.level || ''
  }))
}
function resetDeviceForm() {
  fillDeviceForm(null)
  deviceFormTab.value = 'basic'
  deviceMfrOptions.value = []
  deviceVendorOptions.value = []
  deviceUnitOptions.value = []
  deviceStaffOptions.value = []
  deviceDeptOptions.value = []
  deviceCampusOptions.value = []
  deviceFormRef.value?.clearValidate?.()
}
function currentDeviceStaffName() {
  try {
    return JSON.parse(localStorage.getItem('cssd_staff') || '{}')?.staffName || ''
  } catch {
    return ''
  }
}
function formatDeviceCreatedAt(v) {
  if (!v) return ''
  const s = String(v)
  return s.length >= 10 ? s.slice(0, 10) : s
}
function onDeviceImageChange(file) {
  const raw = file?.raw
  if (!raw) return
  if (raw.size > 3 * 1024 * 1024) {
    ElMessage.warning('单张图片请控制在 3MB 以内')
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    deviceImageList.value.push({ name: raw.name, dataUrl: String(reader.result || '') })
  }
  reader.readAsDataURL(raw)
}
function removeDeviceImage(idx) {
  deviceImageList.value.splice(idx, 1)
}
function addDeviceMaintainLog() {
  deviceMaintainLogList.value.push({ maintainAt: '', content: '', operator: '' })
}
function removeDeviceMaintainLog(idx) {
  deviceMaintainLogList.value.splice(idx, 1)
}
function addDeviceAdverseEvent() {
  deviceAdverseList.value.push({ eventAt: '', title: '', content: '', level: '' })
}
function removeDeviceAdverseEvent(idx) {
  deviceAdverseList.value.splice(idx, 1)
}
async function loadDeviceDictOptions(orgId) {
  const params = { page: 1, size: 500 }
  if (orgId) params.orgId = orgId
  try {
    const [mfrRes, vendorRes, unitRes, staffRes, deptRes, campusRes] = await Promise.all([
      http.get('/md/manufacturers', { params }),
      http.get('/md/vendors', { params }),
      http.get('/md/units', { params }),
      http.get('/md/staffs', { params }),
      http.get('/md/depts', { params }),
      http.get('/md/areas', { params })
    ])
    deviceMfrOptions.value = (mfrRes?.data?.records || []).filter((r) => r.isActive !== 0)
    deviceVendorOptions.value = (vendorRes?.data?.records || []).filter((r) => r.isActive !== 0)
    deviceUnitOptions.value = (unitRes?.data?.records || []).filter((r) => r.isActive !== 0)
    deviceStaffOptions.value = (staffRes?.data?.records || []).filter((r) => r.isActive !== 0)
    deviceDeptOptions.value = (deptRes?.data?.records || []).filter((r) => r.isActive !== 0)
    deviceCampusOptions.value = (campusRes?.data?.records || []).filter((r) => r.isActive !== 0)
  } catch (e) {
    deviceMfrOptions.value = []
    deviceVendorOptions.value = []
    deviceUnitOptions.value = []
    deviceStaffOptions.value = []
    deviceDeptOptions.value = []
    deviceCampusOptions.value = []
    ElMessage.error(e?.message || '设备字典选项加载失败')
  }
}
async function onDeviceOrgChange(orgId) {
  deviceForm.manufacturerId = ''
  deviceForm.vendorId = ''
  deviceForm.unit = ''
  deviceForm.operatorId = ''
  deviceForm.operatorName = ''
  deviceForm.useDeptId = ''
  deviceForm.manageDeptId = ''
  deviceForm.campusId = ''
  deviceForm.deviceAdminId = ''
  deviceForm.dailyOwnerId = ''
  await loadDeviceDictOptions(orgId)
}
function onDeviceCertFileChange(file) {
  const raw = file?.raw
  if (!raw) return
  if (raw.size > 5 * 1024 * 1024) {
    ElMessage.warning('证书附件请控制在 5MB 以内')
    return
  }
  const reader = new FileReader()
  reader.onload = () => {
    deviceForm.certAttachment = raw.name
    deviceForm.certAttachmentData = String(reader.result || '')
  }
  reader.readAsDataURL(raw)
}
function clearDeviceCert() {
  deviceForm.certAttachment = ''
  deviceForm.certAttachmentData = ''
}
async function openDeviceCreate() {
  refreshDeviceStatusOptions()
  await loadOrgOptions()
  deviceDialogMode.value = 'create'
  resetDeviceForm()
  const scope = await resolveStaffOrgScope()
  const oid = listOrgId(scope)
  if (oid) deviceForm.orgId = oid
  else if (isPlatformAdmin.value) deviceForm.orgId = effectiveOrgId() || orgOptions.value[0]?.id || ''
  deviceForm.createdByName = currentDeviceStaffName()
  deviceForm.createdAt = new Date().toISOString().slice(0, 10)
  await loadDeviceDictOptions(deviceForm.orgId)
  deviceDrawerVisible.value = true
}
async function openDeviceEdit(row) {
  refreshDeviceStatusOptions()
  await loadOrgOptions()
  deviceDialogMode.value = 'edit'
  deviceFormTab.value = 'basic'
  fillDeviceForm(row)
  await loadDeviceDictOptions(deviceForm.orgId)
  deviceDrawerVisible.value = true
}
async function submitDeviceForm() {
  const form = deviceFormRef.value
  if (!form) return
  await form.validate(async (ok) => {
    if (!ok) return
    deviceSaving.value = true
    try {
      const scope = await resolveStaffOrgScope()
      const oid = listOrgId(scope) || deviceForm.orgId
      const payload = {
        orgId: oid,
        deviceCode: deviceForm.deviceCode?.trim() || null,
        deviceName: deviceForm.deviceName.trim(),
        spec: deviceForm.spec?.trim() || null,
        model: deviceForm.model?.trim() || null,
        unit: deviceForm.unit?.trim() || null,
        serialNo: deviceForm.serialNo?.trim() || null,
        deviceType: deviceForm.deviceType?.trim() || null,
        washProgramName: deviceForm.washProgramName?.trim() || '正常清洗',
        installLocation: deviceForm.installLocation?.trim() || null,
        areaName: deviceForm.areaName?.trim() || null,
        capabilityParams: deviceForm.capabilityParams?.trim() || null,
        enabledDate: deviceForm.enabledDate || null,
        deviceStatus: deviceForm.deviceStatus || defaultDeviceStatus(),
        operatorId: deviceForm.operatorId || null,
        manufacturerId: deviceForm.manufacturerId || null,
        vendorId: deviceForm.vendorId || null,
        brandName: deviceForm.brandName?.trim() || null,
        countryName: deviceForm.countryName?.trim() || null,
        deviceRegNo: deviceForm.deviceRegNo?.trim() || null,
        useDeptId: deviceForm.useDeptId || null,
        manageDeptId: deviceForm.manageDeptId || null,
        campusId: deviceForm.campusId || null,
        regionName: deviceForm.regionName?.trim() || null,
        deviceAdminId: deviceForm.deviceAdminId || null,
        dailyOwnerId: deviceForm.dailyOwnerId || null,
        qualifiedCertNo: deviceForm.qualifiedCertNo?.trim() || null,
        productionDate: deviceForm.productionDate || null,
        originalValue: deviceForm.originalValue != null && deviceForm.originalValue !== '' ? deviceForm.originalValue : null,
        purchaseDate: deviceForm.purchaseDate || null,
        deviceImages: JSON.stringify(deviceImageList.value.filter((x) => x?.dataUrl)),
        maintainLogs: JSON.stringify(deviceMaintainLogList.value),
        adverseEvents: JSON.stringify(deviceAdverseList.value),
        maintainCycle: deviceForm.maintainCycle?.trim() || null,
        maintainPlan: deviceForm.maintainPlan?.trim() || null,
        lastMaintainAt: deviceForm.lastMaintainAt || null,
        maintainExpireWarn: deviceForm.maintainExpireWarn?.trim() || null,
        inspectCertNo: deviceForm.inspectCertNo?.trim() || null,
        inspectValidUntil: deviceForm.inspectValidUntil || null,
        certAttachment: deviceForm.certAttachment?.trim() || null,
        certAttachmentData: deviceForm.certAttachmentData || null,
        isActive: deviceForm.isActive,
        remark: deviceForm.remark?.trim() || null
      }
      if (deviceDialogMode.value === 'edit') payload.id = deviceForm.id
      await http.post('/md/devices', payload)
      ElMessage.success(deviceDialogMode.value === 'edit' ? '设备已修改' : '设备已新增')
      deviceDrawerVisible.value = false
      await loadDevicePage()
    } finally {
      deviceSaving.value = false
    }
  })
}
async function deleteDeviceRow(row) {
  try {
    await ElMessageBox.confirm(`确认删除设备「${row.deviceCode} ${row.deviceName}」？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await http.delete(`/md/devices/${row.id}`)
  ElMessage.success('已删除')
  await loadDevicePage()
}

/** 单位维护（仿院区维护） */
const unitLoading = ref(false)
const unitRows = ref([])
const unitSelected = ref([])
const unitTableRef = ref(null)
const unitPanelRef = ref(null)
const unitKeyword = ref('')
const unitPage = ref(1)
const unitPageSize = ref(10)
const unitTotal = ref(0)
const unitDrawerVisible = ref(false)
const unitDialogMode = ref('create')
const unitSaving = ref(false)
const unitFormRef = ref(null)
const unitForm = reactive({
  id: '',
  orgId: '',
  unitCode: '',
  unitName: '',
  isActive: 1,
  remark: ''
})
const unitRules = {
  orgId: [{ required: true, message: '请选择组织机构', trigger: 'change' }],
  unitName: [{ required: true, message: '请输入单位名称', trigger: 'blur' }]
}
function unitIndex(i) {
  return (unitPage.value - 1) * unitPageSize.value + i + 1
}
function searchUnitPage() {
  unitPage.value = 1
  loadUnitPage()
}
function resetUnitQuery() {
  unitKeyword.value = ''
  searchUnitPage()
}
function onUnitPageSizeChange() {
  unitPage.value = 1
  loadUnitPage()
}
function onUnitSelectionChange(rows) { unitSelected.value = rows }
function onUnitRowDblclick(row) {
  unitTableRef.value?.toggleRowSelection(row, !unitSelected.value.some((r) => r.id === row.id))
}
function unitRowClassName({ row }) {
  return unitSelected.value.some((r) => r.id === row.id) ? 'org-row-selected' : ''
}
async function loadUnitPage() {
  unitLoading.value = true
  try {
    const scope = await resolveStaffOrgScope()
    await loadOrgOptions()
    const kw = unitKeyword.value?.trim() || undefined
    const params = { page: Number(unitPage.value) || 1, size: Number(unitPageSize.value) || 10 }
    if (kw) params.keyword = kw
    const oid = listOrgId(scope)
    if (oid) params.orgId = oid
    const res = await http.get('/md/units', { params })
    const records = res?.data?.records
    const rows = (Array.isArray(records) ? records : []).map((r) => ({
      ...r,
      orgLabel: orgLabelById(r.orgId) || ''
    }))
    unitTotal.value = Number(res?.data?.total || rows.length || 0)
    unitRows.value = rows
    unitSelected.value = []
  } catch (e) {
    ElMessage.error(e?.message || '单位列表加载失败')
  } finally {
    unitLoading.value = false
  }
}
function fillUnitForm(row) {
  unitForm.id = row?.id || ''
  unitForm.orgId = row?.orgId || ''
  unitForm.unitCode = row?.unitCode || ''
  unitForm.unitName = row?.unitName || ''
  unitForm.isActive = row?.isActive ?? 1
  unitForm.remark = row?.remark || ''
}
function resetUnitForm() {
  fillUnitForm(null)
  unitFormRef.value?.clearValidate?.()
}
async function openUnitCreate() {
  await loadOrgOptions()
  unitDialogMode.value = 'create'
  resetUnitForm()
  const scope = await resolveStaffOrgScope()
  const oid = listOrgId(scope)
  if (oid) unitForm.orgId = oid
  else if (isPlatformAdmin.value) unitForm.orgId = effectiveOrgId() || orgOptions.value[0]?.id || ''
  unitDrawerVisible.value = true
}
async function openUnitEdit(row) {
  await loadOrgOptions()
  unitDialogMode.value = 'edit'
  fillUnitForm(row)
  unitDrawerVisible.value = true
}
async function submitUnitForm() {
  const form = unitFormRef.value
  if (!form) return
  await form.validate(async (ok) => {
    if (!ok) return
    unitSaving.value = true
    try {
      const scope = await resolveStaffOrgScope()
      const oid = listOrgId(scope) || unitForm.orgId
      const payload = {
        orgId: oid,
        unitCode: unitForm.unitCode?.trim() || null,
        unitName: unitForm.unitName.trim(),
        isActive: unitForm.isActive,
        remark: unitForm.remark?.trim() || null
      }
      if (unitDialogMode.value === 'edit') payload.id = unitForm.id
      await http.post('/md/units', payload)
      ElMessage.success(unitDialogMode.value === 'edit' ? '单位已修改' : '单位已新增')
      unitDrawerVisible.value = false
      await loadUnitPage()
    } catch {
      await loadUnitPage()
    } finally {
      unitSaving.value = false
    }
  })
}
async function deleteUnitRow(row) {
  try {
    await ElMessageBox.confirm(`确认删除单位「${row.unitCode} ${row.unitName}」？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch { return }
  await http.delete(`/md/units/${row.id}`)
  ElMessage.success('已删除')
  await loadUnitPage()
}

function ensureData(name) {
  if (name === 'org') loadOrg()
  else if (name === 'staffs') loadStaff()
  else if (name === 'perms') loadPerms()
  else if (name === 'campuses') loadCampusPage()
  else if (name === 'warehouses') loadWarehousePage()
  else if (name === 'vendors') loadVendorPage()
  else if (name === 'manufacturers') loadMfrPage()
  else if (name === 'instruments') loadInstrumentPage()
  else if (name === 'templates') loadTplPage()
  else if (name === 'devices') loadDevicePage()
  else if (name === 'units') loadUnitPage()
  else if (name === 'depts') {
    loadDeptTree()
    loadDeptPage()
  }
  else if (name === 'sys-config') loadSysConfigPage()
}

watch(active, (name) => ensureData(name), { immediate: true })
watch(selectedOrgId, () => {
  const name = active.value
  if (name === 'depts') {
    deptTreeFilterId.value = ''
    deptPage.value = 1
    loadDeptTree()
    loadDeptPage()
  } else if (name === 'staffs') {
    staffRoleFilter.value = ''
    staffPage.value = 1
    loadStaff()
  } else {
    ensureData(name)
  }
})
onMounted(async () => {
  await initOrgContext()
  ensureData(active.value)
})
</script>
<style scoped>
.md-page {
  height: 100%;
  /* 右侧不留 padding，抽屉才能贴齐工作区右缘 */
  padding: 12px 0 0 12px;
  box-sizing: border-box;
  overflow: hidden;
}
/* 器械包档案：页面四周与容器间隙均为 3px */
.md-page--compact {
  padding: 3px;
}
.org-panel {
  position: relative;
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
}
/* 器械包档案：对齐常规回收三栏布局（搜索 / 操作 / 明细） */
.tpl-panel {
  gap: 3px;
  min-height: 0;
  box-sizing: border-box;
}
.staff-page {
  flex-direction: row;
}
.staff-side {
  width: 260px;
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  min-height: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
  overflow: hidden;
}
.staff-side .sys-tree-node {
  font-size: 14px;
  gap: 8px;
}
.staff-side .sys-tree-ico {
  font-size: 16px;
}
.staff-side :deep(.el-tree-node__content) {
  height: 32px;
}
.staff-side :deep(.el-tree-node__expand-icon) {
  font-size: 14px;
}
.staff-main {
  flex: 1;
  min-width: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
/* 对齐常规回收默认表格行高（padding 8px / line-height 23px） */
.tpl-panel .md-table.detail-table :deep(.el-table__header th.el-table__cell) {
  padding: 8px 0;
}
.tpl-panel .md-table.detail-table :deep(.el-table__body td.el-table__cell) {
  padding: 8px 0 !important;
  height: auto;
}
.tpl-panel .md-table.detail-table :deep(.el-table__body td.el-table__cell .cell) {
  line-height: 23px;
}
/* 器械包新增/修改弹窗：对齐常规回收「新增单据」全屏内容区部署 */
.tpl-panel :deep(.tpl-dialog-modal.el-overlay),
.tpl-panel :deep(.tpl-pick-dialog-modal.el-overlay),
.tpl-panel :deep(.tpl-barcode-dialog-modal.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
  z-index: 20 !important;
}
.tpl-panel :deep(.tpl-pick-dialog-modal.el-overlay),
.tpl-panel :deep(.tpl-barcode-dialog-modal.el-overlay) {
  z-index: 30 !important;
}
.tpl-panel :deep(.tpl-dialog-modal .el-overlay-dialog),
.tpl-panel :deep(.tpl-pick-dialog-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: stretch !important;
  justify-content: stretch !important;
  padding: 3px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.tpl-panel :deep(.tpl-barcode-dialog-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  display: flex !important;
  align-items: center !important;
  justify-content: center !important;
  padding: 3px !important;
  box-sizing: border-box;
  overflow: hidden;
}
.tpl-panel :deep(.tpl-barcode-dialog.el-dialog) {
  margin: 0 !important;
  border-radius: 8px;
  overflow: hidden;
}
.tpl-panel :deep(.tpl-barcode-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
}
.tpl-panel :deep(.tpl-barcode-dialog .el-dialog__body) {
  padding: 12px 16px !important;
}
.tpl-panel :deep(.tpl-barcode-dialog .el-dialog__footer) {
  padding: 8px 16px 14px !important;
}
.tpl-barcode-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.tpl-barcode-meta {
  font-size: 13px;
  line-height: 1.7;
  color: #303133;
}
.tpl-barcode-label {
  display: inline-block;
  min-width: 56px;
  color: #909399;
  margin-right: 8px;
}
.tpl-barcode-canvas-wrap {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 110px;
  padding: 12px;
  background: #fff;
  border: 1px dashed #dcdfe6;
  border-radius: 6px;
}
.tpl-barcode-svg {
  max-width: 100%;
}
.tpl-barcode-error {
  color: #f56c6c;
  font-size: 13px;
  text-align: center;
}
.tpl-panel :deep(.tpl-item-dialog.el-dialog) {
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
.tpl-panel :deep(.tpl-item-dialog .el-dialog__header) {
  padding: 0 !important;
  margin: 0 !important;
  flex-shrink: 0;
}
.tpl-panel :deep(.tpl-item-dialog .el-dialog__header.show-close) {
  padding-right: 0 !important;
}
.tpl-panel :deep(.tpl-item-dialog .el-dialog__body) {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  padding: 3px !important;
  display: flex;
  flex-direction: column;
}
.tpl-panel :deep(.tpl-item-dialog .el-dialog__footer) {
  flex-shrink: 0;
  padding: 10px 16px !important;
  border-top: 1px solid #e6eaf0;
}
.tpl-panel .tpl-pick-pager {
  flex-shrink: 0;
  display: flex;
  justify-content: flex-end;
  padding: 6px 8px;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  box-sizing: border-box;
}
.tpl-panel .tpl-pick-pager :deep(.el-pagination) {
  --el-pagination-font-size: 13px;
  --el-pagination-button-width: 30px;
  --el-pagination-button-height: 30px;
}
.tpl-panel .add-action-box .tpl-flow-form {
  flex: 1;
  min-width: 0;
}
.tpl-panel .add-dialog-hd {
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
.tpl-panel .add-dialog-title {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.5px;
  color: #1f2a37;
  line-height: 42px;
}
.tpl-panel .add-dialog-close {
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
.tpl-panel .add-dialog-close:hover {
  background: #ff4d4f;
  color: #fff;
}
.tpl-panel .add-dialog-main {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 3px;
}
.tpl-panel .add-search-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 3px;
  margin: 0;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
  box-sizing: border-box;
}
.tpl-panel .add-action-box {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 3px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
  box-sizing: border-box;
}
.tpl-panel .add-form-grid {
  margin: 0;
  padding: 0;
}
.tpl-panel .add-form-grid :deep(.el-form-item) {
  margin: 3px 8px 3px 0;
}
.tpl-panel .add-field {
  width: 160px;
}
.tpl-panel .add-field-num {
  width: 120px;
}
.tpl-panel .add-field-remark {
  width: 240px;
}
.tpl-panel .tpl-flow-form {
  width: 100%;
}
.tpl-panel .add-dialog-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  border: 1px solid #e6eaf0;
  border-radius: 4px;
  background: #fff;
}
.tpl-panel .add-dialog-ft {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  width: 100%;
}
.device-item-dialog .device-dialog-main {
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 3px 8px 8px;
  box-sizing: border-box;
  overflow: hidden;
}
.device-item-dialog .device-dialog-tabs {
  flex-shrink: 0;
  margin: 0;
}
.device-item-dialog .device-dialog-tabs :deep(.el-tabs__header) {
  margin-bottom: 6px;
}
.device-item-dialog .device-dialog-form {
  flex: 1;
  min-height: 0;
  overflow-x: hidden;
  overflow-y: auto;
  padding-right: 4px;
  scrollbar-width: thin;
  scrollbar-color: #9aa3ad transparent;
}
.device-item-dialog .device-dialog-form::-webkit-scrollbar {
  width: 6px;
  height: 0;
}
.device-item-dialog .device-dialog-form::-webkit-scrollbar-thumb {
  background: #9aa3ad;
  border-radius: 3px;
}
.device-item-dialog .device-dialog-form::-webkit-scrollbar-track {
  background: transparent;
}
.device-item-dialog .device-dialog-form::-webkit-scrollbar:horizontal {
  display: none;
  height: 0;
}
.device-item-dialog .device-form-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  column-gap: 10px;
  row-gap: 0;
  align-items: start;
  width: 100%;
  max-width: 100%;
}
.device-item-dialog .device-form-grid > .el-form-item {
  margin-bottom: 10px;
  min-width: 0;
}
.device-item-dialog .device-form-grid :deep(.el-form-item__label) {
  white-space: normal;
  line-height: 1.25;
  height: auto;
  align-items: center;
}
.device-item-dialog .device-form-span-2 {
  grid-column: span 2;
}
.device-item-dialog .device-form-span-3 {
  grid-column: span 3;
}
.device-item-dialog .device-ext-pane,
.device-item-dialog .device-asset-card-wrap {
  max-width: 100%;
  overflow-x: hidden;
}
@media (max-width: 1280px) {
  .device-item-dialog .device-form-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
  .device-item-dialog .device-form-span-3 {
    grid-column: span 3;
  }
}
@media (max-width: 960px) {
  .device-item-dialog .device-form-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .device-item-dialog .device-form-span-2,
  .device-item-dialog .device-form-span-3 {
    grid-column: span 2;
  }
}
.tpl-panel .md-search-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 10px 12px;
  box-shadow: 0 1px 2px rgba(16, 24, 40, 0.04);
  box-sizing: border-box;
}
.tpl-panel .md-search-form {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 10px;
  margin: 0;
  padding: 0;
}
.tpl-panel .md-search-form :deep(.el-form-item) {
  margin: 0;
  padding: 0;
}
.tpl-panel .md-search-form :deep(.el-form-item__label) {
  padding-right: 6px;
  height: 32px;
  line-height: 32px;
}
.tpl-panel .md-search-form :deep(.el-form-item__content) {
  line-height: 32px;
}
.tpl-panel .md-search-input {
  width: 260px;
}
.tpl-panel .md-action-box {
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
.tpl-panel .md-detail-box {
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
.tpl-panel .detail-table :deep(.el-table__header th.el-table__cell) {
  background: #d6e4ff !important;
  color: #1f2a37;
  font-weight: 700;
  border-right: 1px solid #adc6ff !important;
  border-bottom: 1px solid #91caff !important;
}
.tpl-panel .detail-table :deep(.el-table__header th.el-table__cell .cell) {
  text-align: center;
}
.device-ledger .detail-table :deep(.el-table__header th.el-table__cell .cell) {
  text-align: left;
}
.device-ledger .detail-table :deep(.el-table-column--selection .cell),
.device-ledger .detail-table :deep(th.el-table__cell.is-center .cell),
.device-ledger .detail-table :deep(td.el-table__cell.is-center .cell) {
  text-align: center;
}
.device-ledger .detail-table :deep(.el-table__header .cell) {
  font-weight: 700;
  color: #1f2a37;
}
.device-ledger .md-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar-track,
.device-ledger .md-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar-track {
  background: #e8e8e8;
  border-radius: 8px;
}
.device-ledger .md-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar-thumb,
.device-ledger .md-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar-thumb {
  border-radius: 8px;
  background: #333;
}
.device-ledger .md-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar-thumb:hover,
.device-ledger .md-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar-thumb:hover {
  background: #000;
}
.device-ledger .md-table-wrap :deep(.el-scrollbar__bar.is-horizontal) {
  height: 14px !important;
  opacity: 1 !important;
}
.device-ledger .md-table-wrap :deep(.el-scrollbar__bar.is-horizontal .el-scrollbar__thumb) {
  border-radius: 7px;
  background: #333;
}
.device-ledger .md-table-wrap :deep(.el-scrollbar__bar.is-horizontal:hover .el-scrollbar__thumb),
.device-ledger .md-table-wrap :deep(.el-scrollbar__bar.is-horizontal .el-scrollbar__thumb:hover) {
  background: #000;
}
.tpl-enable-icon {
  font-size: 18px;
  vertical-align: middle;
}
.tpl-enable-icon.is-yes {
  color: #16a34a;
}
.tpl-enable-icon.is-no {
  color: #94a3b8;
}
.tpl-panel .detail-table :deep(.el-table-column--selection .cell) {
  display: flex;
  justify-content: center;
  align-items: center;
  padding-left: 0;
  padding-right: 0;
}
.tpl-panel .detail-table :deep(.el-table__body td.el-table__cell) {
  border-right: 1px solid #eef1f5;
}
.tpl-panel .detail-table :deep(.el-table__body tr:hover > td.el-table__cell),
.tpl-panel .detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell),
.tpl-panel .detail-table :deep(.el-table__fixed-right .el-table__body tr:hover > td.el-table__cell),
.tpl-panel .detail-table :deep(.el-table__fixed-right .el-table__body tr.hover-row > td.el-table__cell) {
  background: #d6eaff !important;
  color: #0b5f8a !important;
}
.tpl-panel .detail-table :deep(.el-table__body tr:hover > td.el-table__cell .cell),
.tpl-panel .detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell .cell) {
  color: #0b5f8a !important;
}
.tpl-panel .detail-pager {
  flex-shrink: 0;
  padding: 8px 12px;
  display: flex;
  justify-content: flex-end;
  border-top: 1px solid #eef1f5;
}
.tpl-panel .detail-pager :deep(.el-pagination) {
  --el-pagination-font-size: 13px;
  --el-pagination-button-width: 30px;
  --el-pagination-button-height: 30px;
}
.md-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}
.md-table-wrap :deep(.el-table) {
  width: 100%;
}
/* 列宽超出时明细区出现横向滚动条（位于翻页条上方） */
.md-table-wrap :deep(.el-table__inner-wrapper),
.md-table-wrap :deep(.el-table__body-wrapper),
.md-table-wrap :deep(.el-scrollbar__wrap) {
  overflow-x: auto !important;
}
/* 仅加粗底部横向滚动条；纵向宽度不改 */
.md-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar,
.md-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar {
  height: 16px;
}
.md-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar-thumb,
.md-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar-thumb {
  border-radius: 8px;
}
.md-table-wrap :deep(.el-scrollbar__bar.is-horizontal) {
  height: 12px !important;
}
.md-table-wrap :deep(.el-scrollbar__bar.is-horizontal .el-scrollbar__thumb) {
  border-radius: 6px;
}
.md-pager {
  flex-shrink: 0;
  padding: 10px 12px 8px 0;
  display: flex;
  align-items: center;
  justify-content: flex-start;
  flex-wrap: wrap;
  gap: 4px;
  box-sizing: border-box;
}
/* 抽屉/弹窗挂在内容容器内：绝对定位，不挡顶栏、页签与左侧菜单 */
.org-panel :deep(.org-drawer-modal.el-overlay),
.org-panel :deep(.el-overlay.is-drawer),
.org-panel :deep(.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
}
/* 器械弹窗：铺满主工作区，仅盖住列表区域 */
.org-panel :deep(.instrument-dialog-modal.el-overlay) {
  background-color: color-mix(in srgb, var(--brand-dark, #0b5f66) 22%, transparent) !important;
  z-index: 30 !important;
}
.org-panel :deep(.instrument-dialog-modal .el-overlay-dialog) {
  position: absolute !important;
  inset: 0 !important;
  overflow: hidden;
  display: flex !important;
  align-items: stretch !important;
  justify-content: stretch !important;
  padding: 10px 12px 12px !important;
  box-sizing: border-box;
}
.org-panel :deep(.instrument-dialog.el-dialog) {
  position: relative !important;
  width: 100% !important;
  max-width: none !important;
  height: 100% !important;
  margin: 0 !important;
  top: auto !important;
  left: auto !important;
  transform: none !important;
  display: flex !important;
  flex-direction: column !important;
  overflow: hidden;
}
/* 右侧抽屉贴齐容器右缘，去掉圆角造成的“悬空”感 */
.org-panel :deep(.el-drawer.rtl),
.org-panel :deep(.el-drawer),
.sys-config-page :deep(.el-drawer.rtl),
.sys-config-page :deep(.el-drawer) {
  right: 0 !important;
  border-top-right-radius: 0 !important;
  border-bottom-right-radius: 0 !important;
}
.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 8px;
  padding-right: 12px;
  box-sizing: border-box;
}
.toolbar-search {
  width: 220px;
}
.toolbar-search :deep(.el-input__wrapper) {
  height: 32px;
  box-sizing: border-box;
}
.toolbar-btn {
  height: 32px !important;
  min-height: 32px !important;
  padding: 0 14px !important;
  margin: 0 !important;
  font-size: 13px;
  line-height: 1;
  box-sizing: border-box;
}
.toolbar-btn :deep(.el-icon) {
  font-size: 14px;
}
.toolbar-btn--search {
  background: color-mix(in srgb, var(--brand) 14%, #ffffff) !important;
  border-color: color-mix(in srgb, var(--brand) 35%, #dcdfe6) !important;
  color: var(--brand) !important;
}
.toolbar-btn--search:hover {
  background: color-mix(in srgb, var(--brand) 22%, #ffffff) !important;
  border-color: var(--brand) !important;
  color: var(--brand) !important;
}
.toolbar-btn--refresh {
  background: #eef5ff !important;
  border-color: #c6d8f5 !important;
  color: #3a6bb5 !important;
}
.toolbar-btn--refresh:hover {
  background: #e0ecff !important;
  border-color: #9db8e8 !important;
  color: #2f5ea3 !important;
}
.hint { color: var(--muted, #5a7380); font-size: 13px; }
.md-table {
  width: 100%;
  background: #fff;
}
/* 固定行高，操作按钮不得撑高 */
.md-table :deep(.el-table__body td.el-table__cell) {
  padding: 4px 0 !important;
  height: 40px;
}
.md-table :deep(.el-table__body td.el-table__cell .cell) {
  line-height: 22px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
/* 表头：浅灰底 + 参考图同款标题字体（微软雅黑/苹方，14px，半粗深灰） */
.md-table :deep(.el-table__header-wrapper th.el-table__cell),
.md-table :deep(.el-table__fixed-header-wrapper th.el-table__cell),
.md-table :deep(.el-table__header th.el-table__cell) {
  background-color: #f5f7fa !important;
  padding: 10px 0;
}
.md-table :deep(.el-table__header .cell) {
  font-family: "PingFang SC", "Microsoft YaHei", "Segoe UI", sans-serif;
  font-size: 14px;
  font-weight: 600;
  color: #555555;
  line-height: 22px;
  letter-spacing: 0.02em;
  white-space: nowrap;
}
.org-ops {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-wrap: nowrap;
  gap: 4px;
  height: 24px;
  line-height: 1;
}
.org-ops-btn {
  height: 24px !important;
  min-height: 24px !important;
  padding: 0 8px !important;
  margin: 0 !important;
  font-size: 12px !important;
  line-height: 22px !important;
}
/* 悬停：主题色约 16% 混白，一眼能看出当前行 */
.md-table :deep(.el-table__body tr:hover > td.el-table__cell) {
  background-color: color-mix(in srgb, var(--brand) 16%, #ffffff) !important;
}
/* 勾选：主题色约 32% 混白，比悬停更深一档，色差明显 */
.md-table :deep(.el-table__body tr.org-row-selected > td.el-table__cell) {
  background-color: color-mix(in srgb, var(--brand) 32%, #ffffff) !important;
}
/* 勾选后再悬停：再略加深，仍保持“已选”观感 */
.md-table :deep(.el-table__body tr.org-row-selected:hover > td.el-table__cell) {
  background-color: color-mix(in srgb, var(--brand) 40%, #ffffff) !important;
}
/* 抽屉顶栏：主题色浅渐变，相对白底表单与顶栏有明显色差，随 --brand 换主题 */
.org-panel :deep(.el-drawer__header),
.sys-config-page :deep(.el-drawer__header) {
  margin-bottom: 0;
  padding: 0;
  border-bottom: 1px solid color-mix(in srgb, var(--brand) 28%, #d0d7dc);
  background: linear-gradient(
    90deg,
    color-mix(in srgb, var(--brand) 28%, #ffffff) 0%,
    color-mix(in srgb, var(--brand) 16%, var(--brand-soft, #eef6f7)) 55%,
    color-mix(in srgb, var(--brand) 22%, #ffffff) 100%
  );
}
.org-drawer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  width: 100%;
  box-sizing: border-box;
  padding: 14px 16px;
  background: transparent;
}
.org-drawer-title {
  flex: 1;
  min-width: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--ink, var(--el-text-color-primary));
  line-height: 1.4;
}
.drawer-footer {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 12px;
  width: 100%;
}
.org-panel :deep(.el-drawer__footer),
.sys-config-page :deep(.el-drawer__footer) {
  display: flex;
  justify-content: center;
  padding: 12px 16px 16px;
}
.staff-form-tabs {
  margin: 0 0 8px;
}
.staff-form-tabs :deep(.el-tabs__header) {
  margin-bottom: 8px;
}
.staff-form-tabs :deep(.el-tabs__nav-wrap::after) {
  height: 1px;
}
.staff-train-pane {
  min-height: 200px;
}
.staff-form-grid :deep(.el-form-item) {
  margin-bottom: 14px;
}
.staff-form-grid :deep(.el-input-number .el-input__inner) {
  text-align: left;
}
.vendor-type-lights {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  width: 100%;
}
.vendor-type-light {
  border: 1px solid #dcdfe6;
  background: #f5f7fa;
  color: #606266;
  border-radius: 4px;
  padding: 6px 10px;
  font-size: 12px;
  line-height: 1.3;
  cursor: pointer;
  transition: all 0.15s ease;
}
.vendor-type-light:hover {
  border-color: var(--brand, #1aa6a0);
  color: var(--brand, #1aa6a0);
}
.vendor-type-light.is-on {
  background: var(--brand, #1aa6a0);
  border-color: var(--brand, #1aa6a0);
  color: #fff;
}
.device-cert-upload {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  width: 100%;
}
.device-cert-name {
  font-size: 13px;
  color: #606266;
  word-break: break-all;
}
.device-asset-card-wrap {
  padding: 4px 0 8px;
}
.device-asset-card-print {
  max-width: 420px;
}
.device-asset-card {
  width: 100%;
  border-collapse: collapse;
  table-layout: fixed;
  background: #fff;
  border: 1px solid #c0c4cc;
}
.device-asset-card th,
.device-asset-card td {
  border: 1px solid #c0c4cc;
  padding: 6px 8px;
  font-size: 12px;
  color: #303133;
  vertical-align: middle;
  line-height: 1.35;
}
.device-asset-card__title {
  text-align: center;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.5px;
  padding: 8px;
}
.device-asset-card__label {
  width: 26%;
  background: #fafafa;
  color: #606266;
  white-space: nowrap;
}
.device-asset-card__value {
  width: 44%;
  word-break: break-all;
}
.device-asset-card__qr {
  width: 30%;
  text-align: center;
  vertical-align: middle;
  background: #fff;
  padding: 4px;
}
.device-asset-card__qr img {
  width: 88px;
  height: 88px;
  display: inline-block;
}
.device-asset-card__qr-empty {
  color: #c0c4cc;
  font-size: 11px;
}
.device-asset-card__hint {
  margin: 8px 0 0;
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
}
.device-ext-pane {
  padding: 4px 0 8px;
}
.device-ext-toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}
.device-image-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 12px;
}
.device-image-item {
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  overflow: hidden;
  background: #fff;
}
.device-image-item img {
  width: 100%;
  height: 110px;
  object-fit: cover;
  display: block;
  background: #f5f7fa;
}
.tpl-pack-image-main {
  padding: 12px 16px 8px;
  min-height: 280px;
}
.device-image-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  padding: 6px 8px;
  font-size: 12px;
  color: #606266;
}
.device-image-meta span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.auth-toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}
.auth-tree-wrap {
  max-height: 420px;
  overflow: auto;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 4px;
  padding: 8px 10px;
}
.auth-tree-node {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}
.auth-default-tag {
  margin-left: 4px;
  font-size: 11px;
  color: #fff;
  background: var(--brand, #1aa6a0);
  border-radius: 3px;
  padding: 0 5px;
  line-height: 16px;
}
.auth-tree-ico {
  color: #909399;
  font-size: 14px;
}
.auth-footer {
  display: flex;
  justify-content: center;
  gap: 12px;
}
.dept-page {
  overflow: hidden;
}
.dept-body {
  display: flex;
  flex: 1;
  min-height: 0;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  overflow: hidden;
  background: #fff;
}
.dept-side {
  width: 260px;
  flex-shrink: 0;
  border-right: 1px solid #e4e7ed;
  display: flex;
  flex-direction: column;
  background: #fafbfc;
  min-height: 0;
}
.dept-tree {
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding: 6px 4px;
}
.dept-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  padding: 8px 10px 0;
  overflow: hidden;
}
.dept-main .toolbar {
  flex-shrink: 0;
}
.dept-main .md-table-wrap {
  flex: 1;
  min-height: 0;
}
.sys-config-page {
  position: relative;
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
}
.sys-config-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 8px;
  flex-shrink: 0;
}
.sys-config-filters {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.sys-config-label {
  font-size: 13px;
  color: #606266;
  white-space: nowrap;
}
.sys-config-campus {
  width: 200px;
}
.sys-config-name {
  width: 180px;
}
.sys-config-name :deep(.el-input__wrapper),
.sys-config-campus :deep(.el-select__wrapper) {
  min-height: 32px;
}
.sys-config-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
.sys-config-body {
  display: flex;
  flex: 1;
  min-height: 0;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  overflow: hidden;
  background: #fff;
}
.sys-config-tree {
  width: 220px;
  flex-shrink: 0;
  border-right: 1px solid #e4e7ed;
  overflow: auto;
  padding: 8px 4px;
  background: #fafbfc;
}
.sys-tree-node {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}
.sys-tree-ico {
  color: var(--brand);
  font-size: 14px;
}
.sys-config-tree .sys-tree-node {
  font-size: 14px;
  gap: 8px;
}
.sys-config-tree .sys-tree-ico {
  font-size: 16px;
}
.sys-config-tree :deep(.el-tree-node__content) {
  height: 32px;
}
.sys-config-tree :deep(.el-tree-node__expand-icon) {
  font-size: 14px;
}
.sys-config-main {
  flex: 1;
  min-width: 0;
  padding: 0;
  overflow: hidden;
}
.sys-config-table {
  height: 100%;
}
.sys-config-page :deep(.org-drawer-modal.el-overlay),
.sys-config-page :deep(.el-overlay) {
  position: absolute !important;
  inset: 0 !important;
  background-color: transparent !important;
}
</style>

<style>
/* 授权弹窗：顶栏铺满整宽并盖住上沿，不留白边 */
.org-auth-dialog.el-dialog {
  padding: 0;
  overflow: hidden;
}
.org-auth-dialog .el-dialog__header {
  margin: 0;
  margin-right: 0;
  padding: 14px 16px;
  border-bottom: 1px solid color-mix(in srgb, var(--brand) 28%, #d0d7dc);
  background: linear-gradient(
    90deg,
    color-mix(in srgb, var(--brand) 28%, #ffffff) 0%,
    color-mix(in srgb, var(--brand) 16%, var(--brand-soft, #eef6f7)) 55%,
    color-mix(in srgb, var(--brand) 22%, #ffffff) 100%
  );
}
.org-auth-dialog .el-dialog__title {
  color: var(--ink, var(--el-text-color-primary));
  font-weight: 600;
}
.org-auth-dialog .el-dialog__body {
  padding: 8px 16px 8px;
}
.org-auth-dialog .auth-tabs {
  margin: 0 0 8px;
}
.org-auth-dialog .auth-tabs .el-tabs__header {
  margin-bottom: 8px;
}
.org-auth-dialog .auth-tabs .el-tabs__nav-wrap::after {
  height: 1px;
}
.org-auth-dialog .el-dialog__footer {
  border-top: 1px solid var(--el-border-color-lighter);
  padding: 12px 16px 16px;
  display: flex;
  justify-content: center;
}
.instrument-dialog.el-dialog {
  max-width: none;
}
.instrument-dialog .el-dialog__header {
  padding: 0;
  flex-shrink: 0;
}
.instrument-dialog .org-drawer-header {
  width: 100%;
  box-sizing: border-box;
  padding: 14px 16px;
}
.instrument-dialog .el-dialog__body {
  flex: 1 1 auto;
  min-height: 0;
  max-height: none;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  padding: 0 16px;
}
.instrument-dialog-body {
  display: flex;
  flex-direction: column;
  flex: 1 1 auto;
  min-height: 0;
  height: 100%;
}
.instrument-dialog-tabs {
  flex-shrink: 0;
  margin: 4px 0 0;
  background: #fff;
  z-index: 2;
}
.instrument-dialog-scroll {
  flex: 1 1 auto;
  min-height: 0;
  overflow-y: auto;
  padding: 4px 4px 12px;
}
.instrument-form-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  column-gap: 10px;
  row-gap: 2px;
  align-items: start;
}
.instrument-form-grid > .el-form-item {
  margin-bottom: 12px;
}
.instrument-form-span-5 {
  grid-column: 1 / -1;
}
.instrument-switch-row {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  column-gap: 10px;
  align-items: center;
}
.instrument-switch-row > .el-form-item {
  margin-bottom: 12px;
}
.instrument-preview-dialog .el-dialog__body {
  min-height: 520px;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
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
.vendor-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 16px;
  row-gap: 2px;
  align-items: start;
}
.vendor-form-grid > .el-form-item {
  margin-bottom: 12px;
}
.vendor-form-span-2 {
  grid-column: 1 / -1;
}
.instrument-dialog .el-dialog__footer {
  flex-shrink: 0;
  justify-content: center !important;
}
.instrument-dialog .drawer-footer,
.instrument-dialog .instrument-dialog-footer {
  width: 100%;
  justify-content: center !important;
}
.org-auth-dialog .auth-footer {
  display: flex;
  justify-content: center;
  gap: 12px;
  width: 100%;
}
.staff-import-toolbar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}
.staff-import-file {
  font-size: 13px;
  color: var(--muted, #5a7380);
  max-width: 220px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.staff-import-ok {
  color: #67c23a;
  font-weight: 600;
}
.staff-import-fail {
  color: #f56c6c;
  font-weight: 600;
}
.staff-import-progress {
  margin: 0 0 12px;
}
.staff-import-progress-text {
  margin-top: 6px;
  font-size: 13px;
  color: var(--muted, #5a7380);
  text-align: center;
}
</style>
