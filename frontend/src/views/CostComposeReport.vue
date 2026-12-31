<template>
  <div class="page clinical-page">
    <div class="clinical-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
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
          <el-table v-loading="loading" :data="pagedRows" border height="100%" class="detail-table" empty-text="暂无成本构成汇总" @selection-change="selected = $event">
            <el-table-column type="selection" width="48" align="center" header-align="center" />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" />
            <el-table-column prop="period" label="统计周期" min-width="110" align="center" />
            <el-table-column label="直接耗材成本" min-width="120" align="right">
              <template #default="{ row }">{{ money(row.materialCost) }}</template>
            </el-table-column>
            <el-table-column label="人工分摊成本" min-width="120" align="right">
              <template #default="{ row }">{{ money(row.laborCost) }}</template>
            </el-table-column>
            <el-table-column label="设备折旧分摊成本" min-width="150" align="right">
              <template #default="{ row }">{{ money(row.equipCost) }}</template>
            </el-table-column>
            <el-table-column label="能源分摊成本" min-width="120" align="right">
              <template #default="{ row }">{{ money(row.energyCost) }}</template>
            </el-table-column>
            <el-table-column label="总成本" min-width="110" align="right">
              <template #default="{ row }">{{ money(row.totalCost) }}</template>
            </el-table-column>
            <el-table-column prop="costRatio" label="各成本占比" min-width="280" show-overflow-tooltip />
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
const page = ref(1)
const pageSize = ref(10)
const init = monthRange()
const query = reactive({ dateFrom: init.from, dateTo: init.to })
const pagedRows = computed(() => rows.value.slice((page.value - 1) * pageSize.value, page.value * pageSize.value))
function rowIndex(i) { return (page.value - 1) * pageSize.value + i + 1 }

async function loadList() {
  loading.value = true
  try {
    const data = (await http.get('/report/cost-compose', { params: { from: query.dateFrom, to: query.dateTo } }))?.data
    rows.value = Array.isArray(data) ? data : []
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '成本构成汇总分析报表加载失败')
  } finally {
    loading.value = false
  }
}
async function search() { page.value = 1; await loadList() }
async function resetQuery() {
  const r = monthRange()
  query.dateFrom = r.from
  query.dateTo = r.to
  await search()
}
function exportList() {
  const list = selected.value.length ? selected.value : rows.value
  const aoa = [['序号', '统计周期', '直接耗材成本', '人工分摊成本', '设备折旧分摊成本', '能源分摊成本', '总成本', '各成本占比']]
  list.forEach((row, i) => aoa.push([i + 1, row.period, money(row.materialCost), money(row.laborCost), money(row.equipCost), money(row.energyCost), money(row.totalCost), row.costRatio]))
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet(aoa), '成本构成汇总')
  XLSX.writeFile(wb, `成本构成汇总分析报表_${query.dateFrom}_${query.dateTo}.xlsx`)
}
onMounted(loadList)
onActivated(loadList)
</script>

<style scoped src="./report-page.css"></style>
