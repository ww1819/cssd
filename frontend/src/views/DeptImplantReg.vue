<template>
  <div class="page clinical-page">
    <div class="clinical-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="科室">
              <el-select v-model="query.deptId" clearable filterable placeholder="全部科室" class="search-ctl search-ctl--dept">
                <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="患者姓名">
              <el-input v-model="query.patientName" clearable placeholder="患者姓名" class="search-ctl search-ctl--bill" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="住院号">
              <el-input v-model="query.patientNo" clearable placeholder="住院号" class="search-ctl search-ctl--bill" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="植入物">
              <el-input v-model="query.implantName" clearable placeholder="植入物名称 / UDI / 条码" class="search-ctl search-ctl--bill" @keyup.enter="search" />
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
          </div>
        </el-form>
      </div>

      <div class="action-box">
        <el-button :icon="Refresh" @click="loadList">刷新</el-button>
      </div>

      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table
            v-loading="loading"
            :data="pagedRows"
            border
            height="100%"
            class="detail-table"
            empty-text="暂无植入物登记"
          >
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" fixed />
            <el-table-column prop="useDate" label="使用日期" width="120" align="center" />
            <el-table-column prop="patientName" label="患者姓名" min-width="100" show-overflow-tooltip />
            <el-table-column prop="patientNo" label="住院号" min-width="120" show-overflow-tooltip />
            <el-table-column prop="surgeryName" label="手术名称" min-width="140" show-overflow-tooltip />
            <el-table-column prop="surgeonName" label="主刀医生" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="implantName" label="植入物名称" min-width="140" show-overflow-tooltip />
            <el-table-column prop="specModel" label="规格型号" min-width="120" show-overflow-tooltip />
            <el-table-column prop="udiBarcode" label="UDI/条码" min-width="140" show-overflow-tooltip />
            <el-table-column prop="lotNo" label="批号" min-width="120" show-overflow-tooltip />
            <el-table-column prop="qty" label="数量" width="72" align="center" />
            <el-table-column prop="checker1" label="核对人1" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="checker2" label="核对人2" min-width="100" align="center" show-overflow-tooltip />
          </el-table>
        </div>
        <div class="detail-pager">
          <el-pagination
            v-model:current-page="page"
            v-model:page-size="pageSize"
            :total="filteredRows.length"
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
import { computed, onActivated, onMounted, reactive, ref } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import http from '../api'
import { ElMessage } from 'element-plus'

const depts = ref([])
const loading = ref(false)
const rows = ref([])
const page = ref(1)
const pageSize = ref(10)

const query = reactive({
  deptId: '',
  patientName: '',
  patientNo: '',
  implantName: '',
  dateFrom: '',
  dateTo: ''
})
const appliedQuery = reactive({ ...query })

const filteredRows = computed(() => {
  const q = appliedQuery
  return rows.value.filter((r) => {
    if (q.deptId && r.deptId && r.deptId !== q.deptId) return false
    if (q.patientName && !(r.patientName || '').includes(q.patientName.trim())) return false
    if (q.patientNo && !(r.patientNo || '').includes(q.patientNo.trim())) return false
    if (q.implantName) {
      const kw = q.implantName.trim()
      if (!(r.implantName || '').includes(kw) && !(r.udiBarcode || '').includes(kw) && !(r.lotNo || '').includes(kw)) return false
    }
    if (q.dateFrom && r.useDate && r.useDate < q.dateFrom) return false
    if (q.dateTo && r.useDate && r.useDate > q.dateTo) return false
    return true
  })
})
const pagedRows = computed(() => {
  const start = (page.value - 1) * pageSize.value
  return filteredRows.value.slice(start, start + pageSize.value)
})
function rowIndex(i) {
  return (page.value - 1) * pageSize.value + i + 1
}
function search() {
  Object.assign(appliedQuery, query)
  page.value = 1
}
function resetQuery() {
  query.deptId = ''
  query.patientName = ''
  query.patientNo = ''
  query.implantName = ''
  query.dateFrom = ''
  query.dateTo = ''
  search()
}

async function loadList() {
  loading.value = true
  try {
    const data = (await http.get('/dept-implant-reg'))?.data
    rows.value = Array.isArray(data) ? data : []
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '植入物登记加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  try {
    depts.value = (await http.get('/md/depts', { params: { size: 200 } }))?.data?.records || []
  } catch {
    depts.value = []
  }
  search()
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
.search-ctl--dept { width: 220px; }
.search-ctl--bill { width: 200px; }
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
</style>
