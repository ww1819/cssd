<template>
  <div class="page clinical-page">
    <div class="clinical-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="科室名称">
              <el-select v-model="query.deptId" clearable filterable placeholder="全部" class="search-ctl">
                <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="统计周期">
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
          <el-table v-loading="loading" :data="pagedRows" border height="100%" class="detail-table" empty-text="暂无科室计费汇总" @selection-change="selected = $event">
            <el-table-column type="selection" width="48" align="center" header-align="center" />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" />
            <el-table-column prop="period" label="统计周期" min-width="110" align="center" />
            <el-table-column prop="deptName" label="科室名称" min-width="120" show-overflow-tooltip />
            <el-table-column prop="packQty" label="器械包计费总数" min-width="130" align="center" />
            <el-table-column label="各类包费用合计" min-width="130" align="right">
              <template #default="{ row }">{{ money(row.packAmount) }}</template>
            </el-table-column>
            <el-table-column label="耗材分摊费用" min-width="120" align="right">
              <template #default="{ row }">{{ money(row.materialCost) }}</template>
            </el-table-column>
            <el-table-column label="人工分摊费用" min-width="120" align="right">
              <template #default="{ row }">{{ money(row.laborCost) }}</template>
            </el-table-column>
            <el-table-column label="调整金额" min-width="110" align="right">
              <template #default="{ row }">{{ money(row.adjustAmount) }}</template>
            </el-table-column>
            <el-table-column label="应收金额" min-width="110" align="right">
              <template #default="{ row }">{{ money(row.receivable) }}</template>
            </el-table-column>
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
  return { from, to: `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(last)}` }
}
function money(v) {
  const n = Number(v || 0)
  return n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const loading = ref(false)
const rows = ref([])
const selected = ref([])
const depts = ref([])
const page = ref(1)
const pageSize = ref(10)
const init = monthRange()
const query = reactive({ deptId: '', dateFrom: init.from, dateTo: init.to })
const pagedRows = computed(() => rows.value.slice((page.value - 1) * pageSize.value, page.value * pageSize.value))
function rowIndex(i) { return (page.value - 1) * pageSize.value + i + 1 }

async function loadList() {
  loading.value = true
  try {
    const data = (await http.get('/report/dept-charge-summary', { params: { from: query.dateFrom, to: query.dateTo, deptId: query.deptId || undefined } }))?.data
    rows.value = Array.isArray(data) ? data : []
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '科室计费汇总报表加载失败')
  } finally {
    loading.value = false
  }
}
async function search() { page.value = 1; await loadList() }
async function resetQuery() {
  const r = monthRange()
  query.deptId = ''
  query.dateFrom = r.from
  query.dateTo = r.to
  await search()
}
function exportList() {
  const list = selected.value.length ? selected.value : rows.value
  const aoa = [['序号', '统计周期', '科室名称', '器械包计费总数', '各类包费用合计', '耗材分摊费用', '人工分摊费用', '调整金额', '应收金额']]
  list.forEach((row, i) => aoa.push([i + 1, row.period, row.deptName, row.packQty, money(row.packAmount), money(row.materialCost), money(row.laborCost), money(row.adjustAmount), money(row.receivable)]))
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet(aoa), '科室计费汇总')
  XLSX.writeFile(wb, `科室计费汇总报表_${query.dateFrom}_${query.dateTo}.xlsx`)
}
onMounted(async () => {
  try { depts.value = (await http.get('/md/depts', { params: { size: 200 } }))?.data?.records || [] } catch { depts.value = [] }
  await loadList()
})
onActivated(loadList)
</script>

<style scoped src="./report-page.css"></style>
