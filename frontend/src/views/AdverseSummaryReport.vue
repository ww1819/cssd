<template>
  <div class="page clinical-page">
    <div class="clinical-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="发生科室">
              <el-select v-model="query.deptId" clearable filterable placeholder="全部" class="search-ctl">
                <el-option v-for="d in depts" :key="d.id" :label="d.deptName" :value="d.id" />
              </el-select>
            </el-form-item>
            <el-form-item label="事件类型">
              <el-select v-model="query.eventType" clearable placeholder="全部" class="search-ctl">
                <el-option v-for="t in eventTypes" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="闭环状态">
              <el-select v-model="query.closedStatus" clearable placeholder="全部" class="search-ctl">
                <el-option label="未闭环" value="open" />
                <el-option label="已闭环" value="closed" />
                <el-option label="已驳回" value="rejected" />
              </el-select>
            </el-form-item>
            <el-form-item label="上报时间">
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
          <el-table v-loading="loading" :data="pagedRows" border height="100%" class="detail-table" empty-text="暂无不良事件汇总" @selection-change="selected = $event">
            <el-table-column type="selection" width="48" align="center" header-align="center" />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" />
            <el-table-column prop="reportedAt" label="上报时间" min-width="150" align="center" />
            <el-table-column prop="eventType" label="事件类型" min-width="130" show-overflow-tooltip />
            <el-table-column prop="deptName" label="发生科室" min-width="110" show-overflow-tooltip />
            <el-table-column prop="relatedPacks" label="涉及器械包 / 植入物" min-width="180" show-overflow-tooltip />
            <el-table-column prop="eventDesc" label="事件简述" min-width="180" show-overflow-tooltip />
            <el-table-column prop="riskLevel" label="风险等级" min-width="90" align="center" />
            <el-table-column prop="handleMeasure" label="处置措施" min-width="160" show-overflow-tooltip />
            <el-table-column prop="closedStatus" label="闭环状态" min-width="90" align="center" />
            <el-table-column prop="reporterName" label="上报人" min-width="90" align="center" show-overflow-tooltip />
            <el-table-column prop="reviewerName" label="审核人" min-width="90" align="center" show-overflow-tooltip />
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

const eventTypes = [
  { value: 'wet', label: '湿包' },
  { value: 'pack_break', label: '包装破损' },
  { value: 'label', label: '标识错误' },
  { value: 'missing', label: '器械缺失损坏' },
  { value: 'ster_fail', label: '灭菌不合格' },
  { value: 'bio_fail', label: '生物监测不合格' },
  { value: 'expired', label: '过期包' },
  { value: 'dist_error', label: '发放错误' },
  { value: 'wash_fail', label: '清洗不合格' },
  { value: 'other', label: '其他' }
]
const loading = ref(false)
const rows = ref([])
const selected = ref([])
const depts = ref([])
const page = ref(1)
const pageSize = ref(10)
const init = monthRange()
const query = reactive({ deptId: '', eventType: '', closedStatus: '', dateFrom: init.from, dateTo: init.to })
const pagedRows = computed(() => rows.value.slice((page.value - 1) * pageSize.value, page.value * pageSize.value))
function rowIndex(i) { return (page.value - 1) * pageSize.value + i + 1 }

async function loadList() {
  loading.value = true
  try {
    const data = (await http.get('/report/adverse-summary', {
      params: { from: query.dateFrom, to: query.dateTo, deptId: query.deptId || undefined, eventType: query.eventType || undefined, closedStatus: query.closedStatus || undefined }
    }))?.data
    rows.value = Array.isArray(data) ? data : []
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '不良事件汇总报表加载失败')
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
  query.eventType = ''
  query.closedStatus = ''
  query.dateFrom = r.from
  query.dateTo = r.to
  await search()
}
function exportList() {
  const list = selected.value.length ? selected.value : rows.value
  const aoa = [['序号', '上报时间', '事件类型', '发生科室', '涉及器械包 / 植入物', '事件简述', '风险等级', '处置措施', '闭环状态', '上报人', '审核人']]
  list.forEach((row, i) => aoa.push([i + 1, row.reportedAt, row.eventType, row.deptName, row.relatedPacks, row.eventDesc, row.riskLevel, row.handleMeasure, row.closedStatus, row.reporterName, row.reviewerName]))
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet(aoa), '不良事件汇总')
  XLSX.writeFile(wb, `不良事件汇总报表_${query.dateFrom}_${query.dateTo}.xlsx`)
}

onMounted(async () => {
  try { depts.value = (await http.get('/md/depts', { params: { size: 200 } }))?.data?.records || [] } catch { depts.value = [] }
  await loadList()
})
onActivated(loadList)
</script>

<style scoped src="./report-page.css"></style>
