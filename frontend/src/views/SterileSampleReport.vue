<template>
  <div class="page clinical-page">
    <div class="clinical-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="抽查结果">
              <el-select v-model="query.sampleResult" clearable placeholder="全部" class="search-ctl">
                <el-option label="合格" value="pass" />
                <el-option label="不合格" value="fail" />
              </el-select>
            </el-form-item>
            <el-form-item label="抽查日期">
              <el-date-picker v-model="query.dateFrom" type="date" value-format="YYYY-MM-DD" placeholder="开始日期" class="search-ctl search-ctl--date" />
            </el-form-item>
            <el-form-item label="至">
              <el-date-picker v-model="query.dateTo" type="date" value-format="YYYY-MM-DD" placeholder="结束日期" class="search-ctl search-ctl--date" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="search">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
              <el-button @click="exportList">导出</el-button>
              <el-button type="primary" plain @click="openAdd">登记抽查</el-button>
            </el-form-item>
          </div>
        </el-form>
      </div>
      <div class="detail-box">
        <div class="detail-table-wrap">
          <el-table v-loading="loading" :data="pagedRows" border height="100%" class="detail-table" empty-text="暂无菌物品质量抽查记录" @selection-change="selected = $event">
            <el-table-column type="selection" width="48" align="center" header-align="center" />
            <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" />
            <el-table-column prop="sampleDate" label="抽查日期" min-width="120" align="center" />
            <el-table-column prop="packQty" label="抽查包数量" min-width="110" align="center" />
            <el-table-column prop="sampleResult" label="抽查结果" min-width="100" align="center" />
            <el-table-column prop="failItems" label="不合格项" min-width="180" show-overflow-tooltip />
            <el-table-column prop="reviewerName" label="复核人" min-width="100" align="center" show-overflow-tooltip />
            <el-table-column prop="capaRecord" label="整改记录" min-width="200" show-overflow-tooltip />
          </el-table>
        </div>
        <div class="detail-pager">
          <el-pagination v-model:current-page="page" v-model:page-size="pageSize" :total="rows.length" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background />
        </div>
      </div>
    </div>

    <el-dialog v-model="addVisible" title="登记无菌物品质量抽查" width="520px" destroy-on-close>
      <el-form label-width="100px">
        <el-form-item label="抽查日期">
          <el-date-picker v-model="form.sampleDate" type="date" value-format="YYYY-MM-DD" placeholder="抽查日期" style="width: 100%" />
        </el-form-item>
        <el-form-item label="抽查包数量">
          <el-input-number v-model="form.packQty" :min="1" :max="9999" />
        </el-form-item>
        <el-form-item label="抽查结果">
          <el-select v-model="form.sampleResult" placeholder="请选择" style="width: 100%">
            <el-option label="合格" value="pass" />
            <el-option label="不合格" value="fail" />
          </el-select>
        </el-form-item>
        <el-form-item label="不合格项">
          <el-input v-model="form.failItems" type="textarea" :rows="2" placeholder="不合格时填写" />
        </el-form-item>
        <el-form-item label="复核人">
          <el-input v-model="form.reviewerName" placeholder="复核人" />
        </el-form-item>
        <el-form-item label="整改记录">
          <el-input v-model="form.capaRecord" type="textarea" :rows="2" placeholder="整改记录" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveSample">保存</el-button>
      </template>
    </el-dialog>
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
function today() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}
function currentStaffName() {
  try { return JSON.parse(localStorage.getItem('cssd_staff') || 'null')?.staffName || '' } catch { return '' }
}

const loading = ref(false)
const saving = ref(false)
const addVisible = ref(false)
const rows = ref([])
const selected = ref([])
const page = ref(1)
const pageSize = ref(10)
const init = monthRange()
const query = reactive({ sampleResult: '', dateFrom: init.from, dateTo: init.to })
const form = reactive({ sampleDate: today(), packQty: 1, sampleResult: 'pass', failItems: '', reviewerName: '', capaRecord: '' })
const pagedRows = computed(() => rows.value.slice((page.value - 1) * pageSize.value, page.value * pageSize.value))
function rowIndex(i) { return (page.value - 1) * pageSize.value + i + 1 }

async function loadList() {
  loading.value = true
  try {
    const data = (await http.get('/report/sterile-sample', {
      params: { from: query.dateFrom, to: query.dateTo, sampleResult: query.sampleResult || undefined }
    }))?.data
    rows.value = Array.isArray(data) ? data : []
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '无菌物品质量抽查汇总表加载失败')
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
  query.sampleResult = ''
  query.dateFrom = r.from
  query.dateTo = r.to
  await search()
}
function openAdd() {
  form.sampleDate = today()
  form.packQty = 1
  form.sampleResult = 'pass'
  form.failItems = ''
  form.reviewerName = currentStaffName()
  form.capaRecord = ''
  addVisible.value = true
}
async function saveSample() {
  saving.value = true
  try {
    await http.post('/report/sterile-sample', { ...form })
    ElMessage.success('抽查记录已保存')
    addVisible.value = false
    await loadList()
  } catch (e) {
    ElMessage.error(e?.message || '保存失败')
  } finally {
    saving.value = false
  }
}
function exportList() {
  const list = selected.value.length ? selected.value : rows.value
  const aoa = [['序号', '抽查日期', '抽查包数量', '抽查结果', '不合格项', '复核人', '整改记录']]
  list.forEach((row, i) => aoa.push([i + 1, row.sampleDate, row.packQty, row.sampleResult, row.failItems, row.reviewerName, row.capaRecord]))
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet(aoa), '无菌物品质量抽查')
  XLSX.writeFile(wb, `无菌物品质量抽查汇总表_${query.dateFrom}_${query.dateTo}.xlsx`)
}

onMounted(loadList)
onActivated(loadList)
</script>

<style scoped src="./report-page.css"></style>
