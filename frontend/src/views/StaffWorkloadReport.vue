<template>
  <div class="page clinical-page">
    <div class="clinical-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="人员姓名">
              <el-input v-model="query.staffName" clearable placeholder="人员姓名" class="search-ctl" @keyup.enter="search" />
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
          <el-table v-loading="loading" :data="pagedRows" border height="100%" class="detail-table" empty-text="暂无人员工作量汇总" @selection-change="selected = $event">
            <el-table-column type="selection" width="48" align="center" header-align="center" />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" />
            <el-table-column prop="period" label="统计周期" min-width="110" align="center" />
            <el-table-column prop="staffName" label="人员姓名" min-width="110" show-overflow-tooltip />
            <el-table-column prop="postName" label="岗位（清洗 / 包装 / 灭菌 / 发放）" min-width="220" show-overflow-tooltip />
            <el-table-column prop="washQty" label="清洗包数量" min-width="110" align="center" />
            <el-table-column prop="packQty" label="包装包数量" min-width="110" align="center" />
            <el-table-column prop="loadQty" label="装载锅次" min-width="100" align="center" />
            <el-table-column prop="reviewQty" label="复核数量" min-width="100" align="center" />
            <el-table-column prop="distQty" label="发放包数量" min-width="110" align="center" />
            <el-table-column prop="abnormalQty" label="异常数量" min-width="100" align="center" />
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

const loading = ref(false)
const rows = ref([])
const selected = ref([])
const page = ref(1)
const pageSize = ref(10)
const init = monthRange()
const query = reactive({ staffName: '', dateFrom: init.from, dateTo: init.to })
const pagedRows = computed(() => rows.value.slice((page.value - 1) * pageSize.value, page.value * pageSize.value))
function rowIndex(i) { return (page.value - 1) * pageSize.value + i + 1 }

async function loadList() {
  loading.value = true
  try {
    const data = (await http.get('/report/staff-workload', { params: { from: query.dateFrom, to: query.dateTo, staffName: query.staffName || undefined } }))?.data
    rows.value = Array.isArray(data) ? data : []
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '人员工作量汇总报表加载失败')
  } finally {
    loading.value = false
  }
}
async function search() { page.value = 1; await loadList() }
async function resetQuery() {
  const r = monthRange()
  query.staffName = ''
  query.dateFrom = r.from
  query.dateTo = r.to
  await search()
}
function exportList() {
  const list = selected.value.length ? selected.value : rows.value
  const aoa = [['序号', '统计周期', '人员姓名', '岗位（清洗 / 包装 / 灭菌 / 发放）', '清洗包数量', '包装包数量', '装载锅次', '复核数量', '发放包数量', '异常数量']]
  list.forEach((row, i) => aoa.push([i + 1, row.period, row.staffName, row.postName, row.washQty, row.packQty, row.loadQty, row.reviewQty, row.distQty, row.abnormalQty]))
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet(aoa), '人员工作量汇总')
  XLSX.writeFile(wb, `人员工作量汇总报表_${query.dateFrom}_${query.dateTo}.xlsx`)
}
onMounted(loadList)
onActivated(loadList)
</script>

<style scoped src="./report-page.css"></style>
