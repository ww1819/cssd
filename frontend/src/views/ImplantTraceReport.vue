<template>
  <div class="page clinical-page">
    <div class="clinical-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="科室">
              <el-select v-model="query.deptId" clearable filterable placeholder="全部" class="search-ctl">
                <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="关键字">
              <el-input v-model="query.keyword" clearable placeholder="患者 / 植入物 / UDI / 包号" class="search-ctl search-ctl--wide" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="手术日期">
              <el-date-picker v-model="query.dateFrom" type="date" value-format="YYYY-MM-DD" placeholder="开始日期" class="search-ctl search-ctl--date" />
            </el-form-item>
            <el-form-item label="至">
              <el-date-picker v-model="query.dateTo" type="date" value-format="YYYY-MM-DD" placeholder="结束日期" class="search-ctl search-ctl--date" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="search">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
              <el-button @click="exportList">导出</el-button>
            </el-form-item>
          </div>
        </el-form>
      </div>
      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table v-loading="loading" :data="pagedRows" border height="100%" class="detail-table" empty-text="暂无植入物追溯记录" @selection-change="selected = $event">
            <el-table-column type="selection" width="48" align="center" header-align="center" />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" />
            <el-table-column prop="surgeryDate" label="手术日期" min-width="110" align="center" />
            <el-table-column prop="deptName" label="科室" min-width="110" show-overflow-tooltip />
            <el-table-column prop="patientInfo" label="患者信息" min-width="160" show-overflow-tooltip />
            <el-table-column prop="surgeryName" label="手术名称" min-width="140" show-overflow-tooltip />
            <el-table-column prop="implantName" label="植入物名称" min-width="140" show-overflow-tooltip />
            <el-table-column prop="udi" label="UDI" min-width="140" show-overflow-tooltip />
            <el-table-column prop="lotNo" label="批号" min-width="130" show-overflow-tooltip />
            <el-table-column prop="expireDate" label="效期" min-width="110" align="center" />
            <el-table-column prop="packBarcode" label="器械包号" min-width="150" show-overflow-tooltip />
            <el-table-column prop="sterLoadNo" label="灭菌锅次" min-width="140" show-overflow-tooltip />
            <el-table-column prop="nurseName" label="使用护士" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="traceStatus" label="追溯状态" min-width="100" align="center" />
          </el-table>
        </div>
        <div class="detail-pager">
          <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :total="rows.length" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onActivated, onMounted, reactive, ref } from 'vue'
import * as XLSX from 'xlsx'
import http from '../api'
import { ElMessage } from 'element-plus'

function monthRange() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  const from = `${d.getFullYear()}-${p(d.getMonth() + 1)}-01`
  const last = new Date(d.getFullYear(), d.getMonth() + 1, 0).getDate()
  const to = `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(last)}`
  return { from, to }
}

const loading = ref(false)
const rows = ref([])
const selected = ref([])
const depts = ref([])
const page = ref(1)
const pageSize = ref(10)
const init = monthRange()
const query = reactive({ deptId: '', keyword: '', dateFrom: init.from, dateTo: init.to })
const pagedRows = computed(() => rows.value.slice((page.value - 1) * pageSize.value, page.value * pageSize.value))
function rowIndex(i) { return (page.value - 1) * pageSize.value + i + 1 }

async function loadList() {
  loading.value = true
  try {
    const data = (await http.get('/report/implant-trace', {
      params: { from: query.dateFrom, to: query.dateTo, deptId: query.deptId || undefined, keyword: query.keyword || undefined }
    }))?.data
    rows.value = Array.isArray(data) ? data : []
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '植入物汇总追溯报表加载失败')
  } finally {
    loading.value = false
  }
}
async function search() {
  page.value = 1
  await loadList()
}
async function resetQuery() {
  const r = monthRange()
  query.deptId = ''
  query.keyword = ''
  query.dateFrom = r.from
  query.dateTo = r.to
  await search()
}
function exportList() {
  const list = selected.value.length ? selected.value : rows.value
  const aoa = [['序号', '手术日期', '科室', '患者信息', '手术名称', '植入物名称', 'UDI', '批号', '效期', '器械包号', '灭菌锅次', '使用护士', '追溯状态']]
  list.forEach((row, i) => aoa.push([i + 1, row.surgeryDate, row.deptName, row.patientInfo, row.surgeryName, row.implantName, row.udi, row.lotNo, row.expireDate, row.packBarcode, row.sterLoadNo, row.nurseName, row.traceStatus]))
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet(aoa), '植入物汇总追溯')
  XLSX.writeFile(wb, `植入物汇总追溯报表_${query.dateFrom}_${query.dateTo}.xlsx`)
}

onMounted(async () => {
  try { depts.value = (await http.get('/md/depts', { params: { size: 200 } }))?.data?.records || [] } catch { depts.value = [] }
  await loadList()
})
onActivated(loadList)
</script>

<style scoped src="./report-page.css"></style>
