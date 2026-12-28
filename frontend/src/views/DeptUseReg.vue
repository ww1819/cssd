<template>
  <div class="page use-reg-page">
    <div class="use-reg-panel">
      <div class="search-box">
        <el-form :inline="true" class="search-form" @submit.prevent="search">
          <div class="search-row">
            <el-form-item label="使用单号">
              <el-input v-model="query.useBillNo" clearable placeholder="使用单号" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="患者姓名">
              <el-input v-model="query.patientName" clearable placeholder="患者姓名" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="住院号">
              <el-input v-model="query.patientNo" clearable placeholder="住院号" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
            <el-form-item label="包条码">
              <el-input v-model="query.barcode" clearable placeholder="包条码" class="search-ctl" @keyup.enter="search" />
            </el-form-item>
          </div>
          <div class="search-row">
            <el-form-item label="使用科室">
              <el-select v-model="query.deptName" clearable filterable placeholder="全部" class="search-ctl">
                <el-option v-for="d in deptOptions" :key="d" :label="d" :value="d" />
              </el-select>
            </el-form-item>
            <el-form-item label="手术间">
              <el-select v-model="query.surgeryRoom" clearable filterable placeholder="全部" class="search-ctl">
                <el-option v-for="r in roomOptions" :key="r" :label="r" :value="r" />
              </el-select>
            </el-form-item>
            <el-form-item label="使用状态">
              <el-select v-model="query.status" clearable placeholder="全部" class="search-ctl">
                <el-option label="待使用" value="pending" />
                <el-option label="已使用" value="used" />
              </el-select>
            </el-form-item>
            <el-form-item label="使用日期">
              <el-date-picker
                v-model="query.useDate"
                type="date"
                placeholder="使用日期"
                value-format="YYYY-MM-DD"
                class="search-ctl"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" @click="search">查询</el-button>
              <el-button @click="resetQuery">重置</el-button>
            </el-form-item>
          </div>
        </el-form>
      </div>

      <div ref="splitRef" class="split-body">
        <div class="left-pane" :style="leftPaneStyle">
          <div class="pane-title">病人信息</div>
          <div class="detail-table-wrap">
            <el-table
              v-loading="loading"
              :data="pagedRows"
              border
              height="100%"
              class="detail-table"
              highlight-current-row
              empty-text="暂无病人信息"
              :row-class-name="leftRowClass"
              @current-change="onSelectBill"
            >
              <el-table-column type="index" label="序号" width="64" align="center" :index="rowIndex" />
              <el-table-column prop="useBillNo" label="使用单号" min-width="140" sortable show-overflow-tooltip />
              <el-table-column prop="deptName" label="使用科室" min-width="90" sortable show-overflow-tooltip />
              <el-table-column prop="patientName" label="患者姓名" min-width="90" show-overflow-tooltip />
              <el-table-column prop="patientNo" label="住院号" min-width="90" show-overflow-tooltip />
              <el-table-column label="状态" width="88" align="center">
                <template #default="{ row }">
                  <el-tag size="small" effect="light" :type="row.status === 'used' ? 'success' : 'warning'">
                    {{ row.statusLabel }}
                  </el-tag>
                </template>
              </el-table-column>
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

        <div class="split-handle" title="左右拖动调整宽度" @mousedown.prevent="onSplitDown"></div>

        <div class="right-pane">
          <div class="pane-title">
            <template v-if="detail.patientName">使用登记-<span class="patient-em">{{ detail.patientName }}</span>-已登记数量{{ (detail.packs || []).length }}</template>
            <template v-else>使用登记 {{ detail.useBillNo || '' }}</template>
          </div>
          <div v-if="detail.id" class="right-body">
            <div class="info-grid">
              <div>患者姓名：<span class="patient-em">{{ detail.patientName || '—' }}</span></div>
              <div>住院号：<span class="patient-em">{{ detail.patientNo || '—' }}</span></div>
              <div>手术名称：{{ detail.surgeryName || '—' }}</div>
              <div>床号：{{ detail.bedNo || '—' }}</div>
              <div>手术台次：{{ detail.sessionNo || '—' }}</div>
              <div>手术医生：{{ detail.surgeonName || '—' }}</div>
              <div>手术间：{{ detail.surgeryRoom || '—' }}</div>
              <div>手术日期：{{ formatDate(detail.surgeryDate) || '—' }}</div>
              <div>巡回护士：{{ detail.circulateNurse || '—' }}</div>
              <div>麻醉师：{{ detail.anesthetistName || '—' }}</div>
              <div>扫描人：{{ detail.scannerName || '—' }}</div>
              <div>确认人：{{ detail.confirmerName || '—' }}</div>
              <div>使用时间：{{ formatDateTime(detail.useTime) || '—' }}</div>
              <div class="info-field">
                备注：
                <el-input v-model="detail.remark" class="remark-input" :disabled="detail.status === 'used'" placeholder="备注" />
              </div>
            </div>
            <div class="scan-row">
              <el-input
                v-model="scanBarcode"
                class="scan-input"
                clearable
                placeholder="请扫描包条码"
                :disabled="detail.status === 'used'"
                @keyup.enter="scanPack"
              />
              <el-button type="primary" :disabled="detail.status === 'used'" @click="scanPack">扫码登记</el-button>
              <el-button type="primary" :disabled="detail.status === 'used'" @click="confirmUse">确认使用</el-button>
              <el-button type="danger" @click="cancelUse">撤销登记</el-button>
              <el-button type="primary" @click="printUseBill">打印使用单</el-button>
            </div>
            <div class="record-title">使用登记记录</div>
            <div class="detail-table-wrap detail-table-wrap--record">
              <el-table
                :data="detail.packs || []"
                border
                class="detail-table"
                empty-text="请扫描包条码登记"
                :row-class-name="packRowClass"
                max-height="240"
              >
                <el-table-column type="index" label="序号" width="64" align="center" />
                <el-table-column prop="barcode" label="包条码" min-width="140" sortable show-overflow-tooltip />
                <el-table-column prop="templateName" label="包名称" min-width="110" sortable show-overflow-tooltip />
                <el-table-column prop="templateCode" label="包编码" min-width="90" show-overflow-tooltip />
                <el-table-column prop="sterBatch" label="灭菌批次" min-width="130" show-overflow-tooltip />
                <el-table-column prop="expireDate" label="失效日期" width="110" align="center" />
                <el-table-column prop="qty" label="数量" width="64" align="center" />
                <el-table-column label="是否植入物" width="96" align="center">
                  <template #default="{ row }">
                    <el-tag v-if="Number(row.isImplant) === 1" type="danger" size="small" effect="light">是</el-tag>
                    <span v-else>否</span>
                  </template>
                </el-table-column>
                <el-table-column prop="location" label="所在库位" min-width="100" show-overflow-tooltip />
                <el-table-column label="使用状态" width="90" align="center">
                  <template #default="{ row }">
                    <el-tag size="small" effect="light" :type="row.useStatus === '已使用' ? 'success' : 'warning'">
                      {{ row.useStatus }}
                    </el-tag>
                  </template>
                </el-table-column>
              </el-table>
            </div>
          </div>
          <div v-else class="right-empty">请选择左侧使用登记单</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import QRCode from 'qrcode'
import http from '../api'

const loading = ref(false)
const rows = ref([])
const detail = ref({})
const scanBarcode = ref('')
const currentId = ref('')
const splitRef = ref(null)
const leftWidth = ref(620)
const page = ref(1)
const pageSize = ref(10)
const leftPaneStyle = computed(() => ({
  width: leftWidth.value + 'px',
  flex: '0 0 ' + leftWidth.value + 'px'
}))

const query = reactive({
  useBillNo: '',
  patientName: '',
  patientNo: '',
  barcode: '',
  deptName: '',
  surgeryRoom: '',
  status: '',
  useDate: ''
})
const appliedQuery = reactive({ ...query })

function formatDate(v) {
  return String(v || '').replace('T', ' ').slice(0, 10)
}
function formatDateTime(v) {
  const s = String(v || '').replace('T', ' ')
  return s ? s.slice(0, 16) : ''
}

const mappedRows = computed(() => (rows.value || []).map((row) => ({
  ...row,
  surgeryDate: formatDate(row.surgeryDate),
  useDate: formatDate(row.useTime || row.surgeryDate)
})))

const deptOptions = computed(() => [...new Set(mappedRows.value.map((r) => r.deptName).filter(Boolean))])
const roomOptions = computed(() => [...new Set(mappedRows.value.map((r) => r.surgeryRoom).filter(Boolean))])

const filteredRows = computed(() => {
  const q = appliedQuery
  return mappedRows.value.filter((row) => {
    if (q.useBillNo && !(row.useBillNo || '').includes(q.useBillNo.trim()) && !(row.applyBillNo || '').includes(q.useBillNo.trim())) return false
    if (q.barcode && !(row.barcodes || []).some((b) => String(b || '').includes(q.barcode.trim()))) return false
    if (q.patientName && !(row.patientName || '').includes(q.patientName.trim())) return false
    if (q.patientNo && !(row.patientNo || '').includes(q.patientNo.trim())) return false
    if (q.deptName && row.deptName !== q.deptName) return false
    if (q.surgeryRoom && row.surgeryRoom !== q.surgeryRoom) return false
    if (q.status && row.status !== q.status) return false
    if (q.useDate && row.useDate !== q.useDate) return false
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

function leftRowClass({ row }) {
  return row.id === currentId.value ? 'is-current' : ''
}
function packRowClass({ row }) {
  if (row.expired || Number(row.isImplant) === 1) return 'pack-row--warn'
  return ''
}

function search() {
  Object.assign(appliedQuery, query)
  page.value = 1
}

function resetQuery() {
  query.useBillNo = ''
  query.patientName = ''
  query.patientNo = ''
  query.barcode = ''
  query.deptName = ''
  query.surgeryRoom = ''
  query.status = ''
  query.useDate = ''
  search()
}

async function reload() {
  loading.value = true
  try {
    rows.value = (await http.get('/dept/use-reg'))?.data || []
    if (currentId.value) {
      const still = (rows.value || []).some((r) => r.id === currentId.value)
      if (still) await loadDetail(currentId.value)
      else {
        currentId.value = ''
        detail.value = {}
      }
    } else if (filteredRows.value.length) {
      await loadDetail(filteredRows.value[0].id)
    }
  } catch (e) {
    rows.value = []
    ElMessage.error(e?.message || '使用登记加载失败')
  } finally {
    loading.value = false
  }
}

async function loadDetail(id) {
  if (!id) return
  currentId.value = id
  const data = (await http.get('/dept/use-reg/' + id))?.data || {}
  data.packs = (data.packs || []).map((p) => ({ ...p, expireDate: formatDate(p.expireDate) }))
  data.remark = data.remark || ''
  detail.value = data
}

function onSplitDown(ev) {
  const startX = ev.clientX
  const startW = leftWidth.value
  const wrap = splitRef.value
  const maxW = Math.max(360, (wrap?.clientWidth || 900) - 280)
  const onMove = (e) => {
    leftWidth.value = Math.min(maxW, Math.max(320, startW + e.clientX - startX))
  }
  const onUp = () => {
    window.removeEventListener('mousemove', onMove)
    window.removeEventListener('mouseup', onUp)
  }
  window.addEventListener('mousemove', onMove)
  window.addEventListener('mouseup', onUp)
}

async function onSelectBill(row) {
  if (!row?.id) return
  try {
    await loadDetail(row.id)
  } catch (e) {
    ElMessage.error(e?.message || '使用登记详情加载失败')
  }
}

async function scanPack() {
  const barcode = scanBarcode.value.trim()
  if (!detail.value.id) {
    ElMessage.warning('请先选择使用登记单')
    return
  }
  if (!barcode) {
    ElMessage.warning('请扫描包条码')
    return
  }
  try {
    const data = (await http.post('/dept/use-reg/' + detail.value.id + '/scan', { barcode }))?.data || {}
    data.packs = (data.packs || []).map((p) => ({ ...p, expireDate: formatDate(p.expireDate) }))
    detail.value = data
    scanBarcode.value = ''
    await reloadListOnly()
  } catch (e) {
    if (e?.code == null) {
      ElMessage.error(e?.message || '扫码登记失败')
    }
  }
}

async function reloadListOnly() {
  rows.value = (await http.get('/dept/use-reg'))?.data || []
}

async function confirmUse() {
  if (!detail.value.id) return
  try {
    await ElMessageBox.confirm('确认使用当前已登记的包？', '确认使用', { type: 'warning' })
  } catch {
    return
  }
  try {
    const data = (await http.post('/dept/use-reg/' + detail.value.id + '/confirm', {
      remark: detail.value.remark
    }))?.data || {}
    data.packs = (data.packs || []).map((p) => ({ ...p, expireDate: formatDate(p.expireDate) }))
    detail.value = data
    ElMessage.success('已确认使用')
    await reloadListOnly()
  } catch (e) {
    if (e?.code == null) {
      ElMessage.error(e?.message || '确认使用失败')
    }
  }
}

function escHtml(v) {
  return String(v ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
}
function printNow() {
  const now = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${now.getFullYear()}-${p(now.getMonth() + 1)}-${p(now.getDate())} ${p(now.getHours())}:${p(now.getMinutes())}`
}
function dash(v) {
  const s = String(v ?? '').trim()
  return s || ''
}
async function printUseBill() {
  if (!detail.value?.id) {
    ElMessage.warning('请先选择使用登记单')
    return
  }
  const d = detail.value
  const billNo = d.useBillNo || ''
  let qrUrl = ''
  try {
    qrUrl = await QRCode.toDataURL(billNo || d.id, { margin: 0, width: 88 })
  } catch {
    qrUrl = ''
  }
  const packs = d.packs || []
  const minRows = 16
  const packRows = []
  for (let i = 0; i < Math.max(packs.length, minRows); i++) {
    const p = packs[i]
    packRows.push(`<tr>
      <td class="c">${p ? i + 1 : ''}</td>
      <td>${p ? escHtml(p.barcode) : ''}</td>
      <td>${p ? escHtml(p.templateName) : ''}</td>
      <td>${p ? escHtml(p.templateCode) : ''}</td>
      <td>${p ? escHtml(p.sterBatch) : ''}</td>
      <td class="c">${p ? escHtml(p.expireDate) : ''}</td>
      <td class="c">${p ? (Number(p.isImplant) === 1 ? '是' : '否') : ''}</td>
      <td>${p ? escHtml(p.remark || '') : ''}</td>
    </tr>`)
  }
  const sessionText = dash(d.sessionNo) ? `${dash(d.sessionNo)} 台` : ''
  const html = `<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8" />
  <title>CSSD 器械使用记录单</title>
  <style>
    @page { size: A4; margin: 12mm; }
    * { box-sizing: border-box; }
    body { margin: 0; font-family: "SimSun", "Microsoft YaHei", serif; color: #000; font-size: 13px; }
    .sheet { width: 100%; min-height: 270mm; display: flex; flex-direction: column; }
    .hd { position: relative; text-align: center; padding: 4px 96px 8px; }
    .hd h1 { margin: 0; font-size: 26px; letter-spacing: 2px; font-weight: 700; }
    .qr { position: absolute; right: 0; top: 0; width: 78px; text-align: center; }
    .qr img { width: 72px; height: 72px; display: block; margin: 0 auto; }
    .qr span { display: block; font-size: 11px; margin-top: 2px; }
    .meta { display: flex; justify-content: flex-end; gap: 28px; margin: 4px 0 8px; }
    .sec { font-weight: 700; margin: 8px 0 4px; }
    table { width: 100%; border-collapse: collapse; }
    td, th { border: 1px solid #000; padding: 5px 6px; vertical-align: middle; }
    .info td { width: 33.33%; }
    .patient td { width: 50%; }
    .packs { flex: 1; }
    .packs th { font-weight: 700; text-align: center; }
    .packs td { height: 26px; }
    .c { text-align: center; }
    .sign { margin-top: 8px; }
    .sign td { height: 32px; }
    .remark { min-height: 36px; }
    .ft { display: flex; justify-content: space-between; margin-top: 10px; font-size: 12px; }
  </style>
</head>
<body>
  <div class="sheet">
    <div class="hd">
      <h1>CSSD 器械使用记录单</h1>
      <div class="qr">
        ${qrUrl ? `<img src="${qrUrl}" alt="二维码" />` : ''}
        <span>二维码</span>
      </div>
    </div>
    <div class="meta">
      <span>使用单号：${escHtml(billNo)}</span>
      <span>打印时间：${escHtml(printNow())}</span>
    </div>
    <div class="sec">单据信息</div>
    <table class="info">
      <tr>
        <td>使用科室：${escHtml(d.deptName)}</td>
        <td>使用日期：${escHtml(formatDate(d.surgeryDate) || formatDate(d.useTime))}</td>
        <td>手术台次：${escHtml(sessionText)}</td>
      </tr>
      <tr>
        <td>手术间：${escHtml(d.surgeryRoom)}</td>
        <td>单据状态：${escHtml(d.statusLabel || (d.status === 'used' ? '已使用' : '待使用'))}</td>
        <td>使用时间：${escHtml(formatDateTime(d.useTime))}</td>
      </tr>
    </table>
    <div class="sec">患者与手术信息</div>
    <table class="patient">
      <tr>
        <td>患者姓名：${escHtml(d.patientName)}</td>
        <td>住院号：${escHtml(d.patientNo)}</td>
      </tr>
      <tr>
        <td>手术名称：${escHtml(d.surgeryName)}</td>
        <td>病案号：${escHtml(d.medicalRecordNo || d.patientNo)}</td>
      </tr>
      <tr>
        <td>手术医生：${escHtml(d.surgeonName)}</td>
        <td>巡回护士：${escHtml(d.circulateNurse)}</td>
      </tr>
    </table>
    <div class="sec">器械包明细</div>
    <table class="packs">
      <thead>
        <tr>
          <th style="width:48px">序号</th>
          <th>包条码</th>
          <th>包名称</th>
          <th>包编码</th>
          <th>灭菌批次</th>
          <th style="width:92px">失效日期</th>
          <th style="width:78px">是否植入物</th>
          <th>备注</th>
        </tr>
      </thead>
      <tbody>
        ${packRows.join('')}
      </tbody>
    </table>
    <table class="sign">
      <tr>
        <td>使用登记人：${escHtml(d.scannerName || d.confirmerName)}</td>
        <td>双人核对人：</td>
        <td>签字时间：${escHtml(formatDateTime(d.useTime))}</td>
      </tr>
      <tr>
        <td class="remark" colspan="3">备注：${escHtml(d.remark || '手术开始前清点确认，包体完整、条码清晰、在有效期内使用。')}</td>
      </tr>
    </table>
    <div class="ft">
      <span>签字确认</span>
      <span>本单仅用于器械使用追溯，作为质控留存依据</span>
    </div>
  </div>
  <script>
    window.onload = function () {
      window.focus();
      window.print();
    };
  <\/script>
</body>
</html>`
  const win = window.open('', '_blank', 'width=900,height=700')
  if (!win) {
    ElMessage.warning('浏览器拦截了打印窗口，请允许弹窗后重试')
    return
  }
  win.document.write(html)
  win.document.close()
}

async function cancelUse() {
  if (!detail.value.id) return
  try {
    await ElMessageBox.confirm('撤销当前使用登记？', '撤销登记', { type: 'warning' })
  } catch {
    return
  }
  try {
    const data = (await http.post('/dept/use-reg/' + detail.value.id + '/cancel'))?.data || {}
    data.packs = (data.packs || []).map((p) => ({ ...p, expireDate: formatDate(p.expireDate) }))
    detail.value = data
    ElMessage.success('已撤销登记')
    await reloadListOnly()
  } catch (e) {
    if (e?.code == null) {
      ElMessage.error(e?.message || '撤销登记失败')
    }
  }
}

onMounted(async () => {
  search()
  await reload()
})
</script>

<style scoped>
.use-reg-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  overflow: hidden;
  background: #f5f7fa;
}
.use-reg-panel {
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-height: 0;
}
.search-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 10px 12px;
}
.search-form {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.search-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px 10px;
}
.search-form :deep(.el-form-item) { margin: 0; }
.search-form :deep(.el-form-item__label) {
  padding-right: 6px;
  height: 32px;
  line-height: 32px;
}
.search-ctl,
.search-form :deep(.search-ctl.el-input),
.search-form :deep(.search-ctl.el-select),
.search-form :deep(.search-ctl.el-date-editor) {
  width: 140px;
}
.split-body {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 0;
}
.left-pane,
.right-pane {
  min-height: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.left-pane { min-width: 320px; }
.right-pane { flex: 1; min-width: 280px; }
.split-handle {
  flex: 0 0 6px;
  width: 6px;
  align-self: stretch;
  cursor: col-resize;
  position: relative;
  background: transparent;
}
.split-handle::after {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 2px;
  width: 2px;
  background: #d7dee8;
  border-radius: 1px;
}
.split-handle:hover::after,
.split-handle:active::after {
  background: #409eff;
}
.pane-title {
  flex-shrink: 0;
  padding: 10px 12px;
  font-weight: 700;
  color: #1f2a37;
  border-bottom: 1px solid #eef1f5;
}
.patient-em {
  color: #f56c6c;
  font-weight: 700;
}
.detail-table-wrap {
  flex: 1;
  min-height: 0;
  overflow: hidden;
}
.detail-table-wrap--record {
  flex: none;
  margin: 0 -12px;
  width: calc(100% + 24px);
}
.detail-table-wrap--record :deep(.el-table) {
  border-left: none;
  border-right: none;
}
.detail-table-wrap :deep(.el-table__inner-wrapper),
.detail-table-wrap :deep(.el-table__body-wrapper),
.detail-table-wrap :deep(.el-scrollbar__wrap) {
  overflow-x: auto !important;
}
.detail-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar,
.detail-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar {
  height: 16px;
}
.detail-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar-track,
.detail-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar-track {
  background: #e8e8e8;
  border-radius: 8px;
}
.detail-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar-thumb,
.detail-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar-thumb {
  border-radius: 8px;
  background: #333;
}
.detail-table-wrap :deep(.el-scrollbar__wrap)::-webkit-scrollbar-thumb:hover,
.detail-table-wrap :deep(.el-table__body-wrapper)::-webkit-scrollbar-thumb:hover {
  background: #000;
}
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal) {
  height: 14px !important;
  opacity: 1 !important;
}
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal .el-scrollbar__thumb) {
  border-radius: 7px;
  background: #333;
}
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal:hover .el-scrollbar__thumb),
.detail-table-wrap :deep(.el-scrollbar__bar.is-horizontal .el-scrollbar__thumb:hover) {
  background: #000;
}
.detail-table :deep(.el-table__header th.el-table__cell) {
  background: #d6e4ff !important;
  color: #1f2a37;
  font-weight: 700;
  border-right: 1px solid #adc6ff !important;
  border-bottom: 1px solid #91caff !important;
}
.detail-table :deep(.el-table__body td.el-table__cell) {
  border-right: 1px solid #eef1f5;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell) {
  background: #d6eaff !important;
  color: #0b5f8a !important;
}
.detail-table :deep(.el-table__body tr:hover > td.el-table__cell .cell),
.detail-table :deep(.el-table__body tr.hover-row > td.el-table__cell .cell) {
  color: #0b5f8a !important;
}
.detail-table :deep(.pack-row--warn > td.el-table__cell) {
  background: #fdecee !important;
}
.detail-table :deep(.is-current > td.el-table__cell) {
  background: #e8f4ff !important;
}
.detail-pager {
  flex-shrink: 0;
  padding: 8px 12px;
  border-top: 1px solid #eef1f5;
  display: flex;
  justify-content: flex-end;
}
.detail-pager :deep(.el-pagination) {
  --el-pagination-font-size: 13px;
  --el-pagination-button-width: 30px;
  --el-pagination-button-height: 30px;
}
.right-body {
  flex: 1;
  min-height: 0;
  overflow: auto;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.info-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px 12px;
  color: #334155;
  font-size: 13px;
}
.info-field {
  display: flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
}
.scan-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
  margin: 0 -12px;
  padding: 10px 12px;
  border-top: 1px solid #eef1f5;
  border-bottom: 1px solid #eef1f5;
}
.scan-input,
.scan-row :deep(.scan-input.el-input) {
  width: 25%;
  flex: 0 0 25%;
}
.record-title {
  font-weight: 700;
  color: #1f2a37;
  margin-bottom: -2px;
}
.remark-input,
.remark-item :deep(.remark-input.el-input) {
  width: 180px;
}
.right-empty {
  padding: 24px 12px;
  color: #94a3b8;
}
</style>
