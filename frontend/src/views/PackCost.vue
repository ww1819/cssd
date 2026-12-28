<template>
  <div class="page cost-page">
    <div class="cost-panel">
      <div class="cost-toolbar">
        <div class="cost-fields">
          <label>器械包模板:</label>
          <el-select v-model="form.templateId" filterable placeholder="请选择器械包模板" class="cost-ctl cost-ctl--tpl" @change="onTemplateChange">
            <el-option v-for="t in templates" :key="t.id" :label="t.templateName" :value="t.id" />
          </el-select>
          <label>包规格:</label>
          <el-input :model-value="sheet.packSpec || '-'" disabled class="cost-ctl" />
          <label>测算版本:</label>
          <el-input v-model="form.versionNo" maxlength="32" class="cost-ctl cost-ctl--ver" />
          <label>生效时间:</label>
          <el-date-picker v-model="form.effectiveDate" type="date" value-format="YYYY-MM-DD" class="cost-ctl cost-ctl--date" />
        </div>
        <div class="cost-actions">
          <el-button type="primary" plain :loading="saving" @click="generate">生成标准成本单</el-button>
          <el-button :icon="Download" @click="exportSheet">导出</el-button>
        </div>
      </div>

      <div class="cost-main">
        <section class="cost-card cost-card--left">
          <div class="cost-card-hd">成本构成</div>
          <div class="cost-metrics">
            <div class="cost-metric">
              <span>耗材成本</span>
              <b>{{ money(sheet.materialCost) }}</b>
            </div>
            <div class="cost-metric">
              <span>人工分摊</span>
              <b>{{ money(sheet.laborCost) }}</b>
            </div>
            <div class="cost-metric">
              <span>设备能耗折旧</span>
              <b>{{ money(sheet.equipCost) }}</b>
            </div>
            <div class="cost-metric">
              <span>器械折旧</span>
              <b>{{ money(sheet.instrumentCost) }}</b>
            </div>
          </div>
          <div class="cost-total">标准成本合计: {{ money(sheet.standardTotal) }}/包</div>
          <el-table :data="sheet.lines || []" border class="cost-table" empty-text="请选择器械包模板后测算">
            <el-table-column prop="costItem" label="成本项" width="90" align="center" />
            <el-table-column prop="basis" label="计算依据" min-width="220" show-overflow-tooltip />
            <el-table-column label="金额" width="110" align="right">
              <template #default="{ row }">{{ money(row.amount) }}</template>
            </el-table-column>
          </el-table>
        </section>

        <section class="cost-card cost-card--right">
          <div class="cost-card-hd">标准成本 vs 实际成本</div>
          <div class="cost-chart">
            <div class="cost-chart-y">
              <span v-for="tick in yTicks" :key="tick">{{ tick }}</span>
            </div>
            <div class="cost-chart-body">
              <div class="cost-bars">
                <div class="cost-bar-col">
                  <div class="cost-bar cost-bar--std" :style="{ height: barHeight(sheet.standardTotal) }">
                    <em>{{ money(sheet.standardTotal) }}</em>
                  </div>
                  <span>标准成本</span>
                </div>
                <div class="cost-bar-col">
                  <div class="cost-bar cost-bar--act" :style="{ height: barHeight(sheet.actualTotal) }">
                    <em>{{ money(sheet.actualTotal) }}</em>
                  </div>
                  <span>实际成本</span>
                </div>
              </div>
              <div class="cost-diff" :class="{ up: Number(sheet.diffAmount || 0) > 0, down: Number(sheet.diffAmount || 0) < 0 }">
                差异 {{ signedMoney(sheet.diffAmount) }}
              </div>
            </div>
          </div>
        </section>
      </div>

      <div class="cost-footer">
        <div><span>成本单号:</span> {{ sheet.billNo || '未生成' }}</div>
        <div><span>适用包模板:</span> {{ sheet.templateName || '-' }}</div>
        <div><span>生效单价:</span> {{ sheet.effectiveDate || form.effectiveDate || '-' }}</div>
        <div><span>制单人:</span> {{ sheet.makerName || staffName || '-' }}</div>
        <div><span>审核状态:</span> {{ sheet.auditStatusLabel || '待审核' }}</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onActivated, onMounted, reactive, ref } from 'vue'
import { Download } from '@element-plus/icons-vue'
import * as XLSX from 'xlsx'
import http from '../api'
import { ElMessage } from 'element-plus'

const templates = ref([])
const saving = ref(false)
const sheet = reactive({
  billNo: '',
  templateName: '',
  packSpec: '',
  versionNo: '',
  effectiveDate: '',
  materialCost: 0,
  laborCost: 0,
  equipCost: 0,
  instrumentCost: 0,
  standardTotal: 0,
  actualTotal: 0,
  diffAmount: 0,
  makerName: '',
  auditStatusLabel: '待审核',
  lines: []
})
const form = reactive({
  templateId: '',
  versionNo: '',
  effectiveDate: ''
})

const staffName = computed(() => {
  try {
    return JSON.parse(localStorage.getItem('cssd_staff') || '{}')?.staffName || ''
  } catch {
    return ''
  }
})
const chartMax = computed(() => {
  const max = Math.max(Number(sheet.standardTotal || 0), Number(sheet.actualTotal || 0), 10)
  return Math.ceil(max / 10) * 10
})
const yTicks = computed(() => {
  const max = chartMax.value
  return [max, Math.round(max * 0.75), Math.round(max * 0.5), Math.round(max * 0.25), 0]
})

function today() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}
function defaultVersion() {
  return 'V' + today().replace(/-/g, '')
}
function money(v) {
  const n = Number(v || 0)
  return `${n.toFixed(2)}元`
}
function signedMoney(v) {
  const n = Number(v || 0)
  const sign = n > 0 ? '+' : ''
  return `${sign}${n.toFixed(2)}元`
}
function barHeight(v) {
  const max = chartMax.value || 1
  const pct = Math.max(8, Math.round((Number(v || 0) / max) * 100))
  return `${pct}%`
}
function applySheet(data) {
  Object.assign(sheet, {
    billNo: '',
    templateName: '',
    packSpec: '',
    versionNo: '',
    effectiveDate: '',
    materialCost: 0,
    laborCost: 0,
    equipCost: 0,
    instrumentCost: 0,
    standardTotal: 0,
    actualTotal: 0,
    diffAmount: 0,
    makerName: '',
    auditStatusLabel: '待审核',
    lines: []
  }, data || {})
  if (data?.versionNo) form.versionNo = data.versionNo
  if (data?.effectiveDate) form.effectiveDate = String(data.effectiveDate).slice(0, 10)
}

async function loadTemplates() {
  templates.value = (await http.get('/cost/pack/templates'))?.data || []
  if (!form.templateId && templates.value.length) {
    form.templateId = templates.value[0].id
    await onTemplateChange()
  }
}
async function onTemplateChange() {
  if (!form.templateId) return
  const hit = templates.value.find((x) => x.id === form.templateId)
  if (hit) sheet.packSpec = hit.packSpec
  try {
    const data = (await http.get('/cost/pack/latest', { params: { templateId: form.templateId } }))?.data
    applySheet(data)
  } catch (e) {
    ElMessage.error(e?.message || '成本测算加载失败')
  }
}
async function generate() {
  if (!form.templateId) {
    ElMessage.warning('请选择器械包模板')
    return
  }
  saving.value = true
  try {
    const data = (await http.post('/cost/pack/generate', {
      templateId: form.templateId,
      versionNo: form.versionNo,
      effectiveDate: form.effectiveDate
    }))?.data
    applySheet(data)
    ElMessage.success('标准成本单已生成')
  } catch (e) {
    ElMessage.error(e?.message || '生成失败')
  } finally {
    saving.value = false
  }
}
function exportSheet() {
  if (!form.templateId) {
    ElMessage.warning('请先选择器械包模板')
    return
  }
  const aoa = [
    ['成本单号', sheet.billNo || '未生成'],
    ['适用包模板', sheet.templateName || ''],
    ['包规格', sheet.packSpec || ''],
    ['测算版本', sheet.versionNo || form.versionNo],
    ['生效时间', sheet.effectiveDate || form.effectiveDate],
    ['耗材成本', Number(sheet.materialCost || 0)],
    ['人工分摊', Number(sheet.laborCost || 0)],
    ['设备能耗折旧', Number(sheet.equipCost || 0)],
    ['器械折旧', Number(sheet.instrumentCost || 0)],
    ['标准成本合计', Number(sheet.standardTotal || 0)],
    ['实际成本', Number(sheet.actualTotal || 0)],
    ['差异', Number(sheet.diffAmount || 0)],
    ['制单人', sheet.makerName || staffName.value],
    ['审核状态', sheet.auditStatusLabel || '待审核'],
    [],
    ['成本项', '计算依据', '金额']
  ]
  for (const line of sheet.lines || []) {
    aoa.push([line.costItem, line.basis, Number(line.amount || 0)])
  }
  const ws = XLSX.utils.aoa_to_sheet(aoa)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, '包成本测算')
  XLSX.writeFile(wb, `包成本测算_${sheet.templateName || '未命名'}.xlsx`)
}

onMounted(async () => {
  form.versionNo = defaultVersion()
  form.effectiveDate = today()
  try {
    await loadTemplates()
  } catch (e) {
    ElMessage.error(e?.message || '器械包模板加载失败')
  }
})
onActivated(() => {
  if (form.templateId) onTemplateChange()
})
</script>

<style scoped>
.cost-page {
  height: 100%;
  padding: 8px;
  box-sizing: border-box;
  overflow: auto;
  background: #f4f7fb;
}
.cost-panel {
  min-height: 100%;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
  padding: 14px 16px 16px;
  box-sizing: border-box;
}
.cost-toolbar {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
  flex-wrap: wrap;
}
.cost-fields {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 10px;
}
.cost-fields label {
  color: #4b5563;
  font-size: 13px;
}
.cost-ctl { width: 160px; }
.cost-ctl--tpl { width: 200px; }
.cost-ctl--ver { width: 140px; }
.cost-ctl--date { width: 150px; }
.cost-actions {
  display: flex;
  gap: 8px;
}
.cost-main {
  display: grid;
  grid-template-columns: 1.35fr 0.85fr;
  gap: 16px;
  margin-top: 16px;
}
.cost-card {
  border: 1px solid #e8eef5;
  border-radius: 8px;
  padding: 12px;
  min-height: 360px;
}
.cost-card-hd {
  font-size: 15px;
  font-weight: 700;
  color: #1f2a37;
  margin-bottom: 12px;
}
.cost-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 10px;
}
.cost-metric {
  background: #f7fbff;
  border: 1px solid #e5eef8;
  border-radius: 8px;
  padding: 10px 8px;
  text-align: center;
}
.cost-metric span {
  display: block;
  color: #64748b;
  font-size: 12px;
}
.cost-metric b {
  display: block;
  margin-top: 6px;
  color: #0f766e;
  font-size: 20px;
}
.cost-total {
  margin: 12px 0;
  font-weight: 700;
  color: #1f2a37;
}
.cost-table :deep(.el-table__header th.el-table__cell) {
  background: #eef6f4 !important;
  color: #1f6f68;
}
.cost-chart {
  display: flex;
  height: 300px;
  gap: 8px;
}
.cost-chart-y {
  width: 36px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  color: #94a3b8;
  font-size: 12px;
  padding-bottom: 28px;
}
.cost-chart-body {
  flex: 1;
  display: flex;
  flex-direction: column;
}
.cost-bars {
  flex: 1;
  display: flex;
  align-items: flex-end;
  justify-content: center;
  gap: 48px;
  border-left: 1px solid #e5e7eb;
  border-bottom: 1px solid #e5e7eb;
  padding: 8px 16px 0;
}
.cost-bar-col {
  width: 72px;
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: flex-end;
}
.cost-bar {
  width: 42px;
  min-height: 8px;
  border-radius: 4px 4px 0 0;
  position: relative;
}
.cost-bar em {
  position: absolute;
  top: -20px;
  left: 50%;
  transform: translateX(-50%);
  font-style: normal;
  font-size: 12px;
  color: #334155;
  white-space: nowrap;
}
.cost-bar--std { background: #3b82f6; }
.cost-bar--act { background: #22c55e; }
.cost-bar-col span {
  margin-top: 8px;
  font-size: 12px;
  color: #475569;
}
.cost-diff {
  margin-top: 10px;
  text-align: right;
  color: #16a34a;
  font-weight: 700;
}
.cost-diff.up { color: #16a34a; }
.cost-diff.down { color: #dc2626; }
.cost-footer {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px 16px;
  margin-top: 16px;
  padding-top: 12px;
  border-top: 1px solid #eef2f7;
  color: #1f2a37;
  font-size: 13px;
}
.cost-footer span {
  color: #64748b;
  margin-right: 6px;
}
@media (max-width: 1100px) {
  .cost-main,
  .cost-metrics,
  .cost-footer {
    grid-template-columns: 1fr;
  }
}
</style>
