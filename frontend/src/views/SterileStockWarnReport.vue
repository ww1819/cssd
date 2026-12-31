<template>
  <div class="page clinical-page">
    <div class="clinical-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="器械包模板">
              <el-input v-model="query.templateName" clearable placeholder="器械包模板名称" class="search-ctl search-ctl--wide" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="统计日期">
              <el-date-picker v-model="query.statDate" type="date" value-format="YYYY-MM-DD" placeholder="统计日期" class="search-ctl search-ctl--date" />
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
          <el-table v-loading="loading" :data="pagedRows" border height="100%" class="detail-table" empty-text="暂无菌库存预警汇总" @selection-change="selected = $event">
            <el-table-column type="selection" width="48" align="center" header-align="center" />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" />
            <el-table-column prop="statDate" label="统计日期" min-width="120" align="center" />
            <el-table-column prop="templateName" label="器械包模板名称" min-width="160" show-overflow-tooltip />
            <el-table-column prop="inStockQty" label="在库数量" min-width="100" align="center" />
            <el-table-column prop="nearExpireQty" label="近效期数量" min-width="110" align="center" />
            <el-table-column prop="belowBaseQty" label="低于基数预警数量" min-width="150" align="center" />
            <el-table-column prop="locationName" label="所在位置" min-width="160" show-overflow-tooltip />
            <el-table-column prop="suggestQty" label="建议补货量" min-width="110" align="center" />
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

function today() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

const loading = ref(false)
const rows = ref([])
const selected = ref([])
const page = ref(1)
const pageSize = ref(10)
const query = reactive({ templateName: '', statDate: today() })
const pagedRows = computed(() => rows.value.slice((page.value - 1) * pageSize.value, page.value * pageSize.value))
function rowIndex(i) { return (page.value - 1) * pageSize.value + i + 1 }

async function loadList() {
  loading.value = true
  try {
    const data = (await http.get('/report/sterile-stock-warn', { params: { statDate: query.statDate, templateName: query.templateName || undefined } }))?.data
    rows.value = Array.isArray(data) ? data : []
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '无菌库存预警汇总报表加载失败')
  } finally {
    loading.value = false
  }
}
async function search() { page.value = 1; await loadList() }
async function resetQuery() {
  query.templateName = ''
  query.statDate = today()
  await search()
}
function exportList() {
  const list = selected.value.length ? selected.value : rows.value
  const aoa = [['序号', '统计日期', '器械包模板名称', '在库数量', '近效期数量', '低于基数预警数量', '所在位置', '建议补货量']]
  list.forEach((row, i) => aoa.push([i + 1, row.statDate, row.templateName, row.inStockQty, row.nearExpireQty, row.belowBaseQty, row.locationName, row.suggestQty]))
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet(aoa), '无菌库存预警汇总')
  XLSX.writeFile(wb, `无菌库存预警汇总报表_${query.statDate}.xlsx`)
}
onMounted(loadList)
onActivated(loadList)
</script>

<style scoped src="./report-page.css"></style>
