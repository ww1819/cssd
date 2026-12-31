<template>
  <div class="trace-page">
    <div class="trace-search-box">
      <div class="trace-search">
        <el-input
          v-model="code"
          clearable
          placeholder="请输入包唯一码 / RFID / 灭菌批次号"
          @keyup.enter="search"
        />
        <el-button type="primary" :loading="loading" @click="search">查询</el-button>
        <el-button type="primary" :disabled="!data" @click="exportDetail">导出追溯明细</el-button>
        <el-button type="primary" plain :disabled="!data" @click="printCert">追溯凭证</el-button>
      </div>
    </div>

    <div class="trace-card">
      <div class="trace-card-hd static">
        <div class="trace-head-title">
          <span>包信息</span>
          <template v-if="loadMatches.length > 1">
            <span class="trace-head-split">-</span>
            <span>该批次共 {{ loadMatches.length }} 包，当前显示</span>
            <el-select v-model="selectedBarcode" size="small" style="width:220px" @change="onPickMatch">
              <el-option
                v-for="row in loadMatches"
                :key="row.barcode"
                :label="(row.barcode || '') + '  ' + (row.templateName || '')"
                :value="row.barcode"
              />
            </el-select>
          </template>
        </div>
        <div class="trace-head-actions">
          <span v-if="data" :class="['trace-ok', header.traceOk ? 'is-ok' : 'is-bad']">{{ header.traceLabel || '追溯正常' }}</span>
        </div>
      </div>
      <div class="trace-head">
        <div class="trace-head-main">
          <div class="trace-head-row">
            <span>包唯一码：<b>{{ header.barcode || '—' }}</b></span>
            <span>RFID：<b>{{ header.rfidUid || '—' }}</b></span>
            <span>包模板名称：<b>{{ header.templateName || '—' }}</b></span>
            <span>包类型：<b>{{ header.packCategoryLabel || '—' }}</b></span>
          </div>
          <div class="trace-head-row">
            <span>灭菌批次号：<b>{{ header.sterLoadNo || '—' }}</b></span>
            <span>失效日期：<b>{{ header.expireDate || '—' }}</b></span>
            <span>当前状态：<b>{{ header.statusLabel || '—' }}</b></span>
          </div>
        </div>
      </div>
    </div>

    <div class="trace-flow">
      <el-popover
        v-for="(step, i) in steps"
        :key="step.key"
        placement="bottom"
        trigger="hover"
        :width="280"
        :show-after="120"
        popper-class="trace-node-popper"
      >
        <template #reference>
          <div
            class="trace-node"
            :class="{
              done: step.done,
              current: step.current && !step.warn,
              warn: step.warn,
              active: selectedKey === step.key,
              last: i === steps.length - 1
            }"
            @click="selectedKey = step.key"
          >
            <div class="trace-node-dot">
              <el-icon :size="22"><component :is="stepIcon(step.key)" /></el-icon>
              <span v-if="step.badge" class="trace-badge">{{ step.badge }}</span>
            </div>
            <div class="trace-node-name">{{ step.title }}</div>
          </div>
        </template>
        <div class="trace-tip">
          <div class="trace-tip-title">{{ nodeDetailOf(step.key).title || step.title }}</div>
          <div class="trace-tip-line">状态：{{ step.done ? (step.warn ? '异常' : '已完成') : '未完成' }}</div>
          <div v-if="step.time" class="trace-tip-line">时间：{{ step.time }}</div>
          <div v-if="step.staff" class="trace-tip-line">人员：{{ step.staff }}</div>
          <div
            v-for="f in nodeDetailOf(step.key).fields || []"
            :key="f.label"
            class="trace-tip-line"
          >{{ f.label }}：{{ f.value }}</div>
        </div>
      </el-popover>
    </div>

    <div class="trace-card">
      <div class="trace-card-hd" @click="detailOpen = !detailOpen">
        <span>{{ nodeDetail.title || '节点明细' }}</span>
        <el-icon><component :is="detailOpen ? ArrowUp : ArrowDown" /></el-icon>
      </div>
      <div v-show="detailOpen" class="trace-detail">
        <div class="trace-detail-fields">
          <span v-for="f in nodeDetail.fields || []" :key="f.label">
            {{ f.label }}：<b :class="{ pass: f.value === '合格', fail: f.value === '不合格' }">{{ f.value }}</b>
          </span>
        </div>
        <div class="trace-detail-actions">
          <el-button
            v-for="act in nodeDetail.actions || []"
            :key="act.key"
            size="small"
            @click="onAction(act.key)"
          >{{ act.label }}</el-button>
        </div>
      </div>
    </div>

    <div class="trace-bottom">
      <div class="trace-card trace-items">
        <div class="trace-card-hd static">包内器械清单</div>
        <div class="trace-items-body">
          <el-table :data="itemRows" border stripe size="small" height="100%" empty-text="暂无包内器械">
            <el-table-column prop="instrumentCode" label="器械编码" min-width="110" show-overflow-tooltip />
            <el-table-column prop="instrumentName" label="器械名称" min-width="110" show-overflow-tooltip />
            <el-table-column prop="spec" label="规格" min-width="90" show-overflow-tooltip />
            <el-table-column prop="qty" label="数量" width="70" align="center" />
            <el-table-column prop="traceStatus" label="追溯状态" width="90" align="center" />
          </el-table>
        </div>
      </div>
      <div class="trace-card trace-related">
        <div class="trace-card-hd static">关联追溯信息</div>
        <div class="trace-related-body">
          <div v-for="group in relatedGroups" :key="group.title" class="trace-related-group">
            <div class="trace-related-group-hd">{{ group.title }}</div>
            <div v-for="row in group.rows" :key="group.title + row.label" class="trace-related-row">
              <span>{{ row.label }}</span>
              <b :class="{ pass: row.tone === 'pass', fail: row.tone === 'fail' }">{{ row.value || '—' }}</b>
            </div>
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="curveVisible" title="灭菌曲线" width="560px">
      <pre class="trace-curve">{{ curveText }}</pre>
    </el-dialog>
    <el-dialog v-model="reportVisible" title="监测报告" width="640px">
      <el-table :data="reportRows" border size="small" empty-text="暂无监测报告">
        <el-table-column prop="kind" label="监测类型" width="120" />
        <el-table-column prop="result" label="结果" width="90" />
        <el-table-column prop="operator" label="操作人员" min-width="100" />
        <el-table-column prop="time" label="结果时间" min-width="140" />
        <el-table-column label="报告" width="90" align="center">
          <template #default="{ row }">
            <el-link v-if="row.url" :href="row.url" target="_blank" type="primary">打开</el-link>
            <span v-else>—</span>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import * as XLSX from 'xlsx'
import QRCode from 'qrcode'
import { ElMessage } from 'element-plus'
import {
  ArrowDown, ArrowUp, Box, Brush, CircleCheck, FirstAidKit,
  OfficeBuilding, Opportunity, Van, Checked, Goods
} from '@element-plus/icons-vue'
import http from '../api'

const route = useRoute()
const code = ref('')
const loading = ref(false)
const data = ref(null)
const selectedKey = ref('ster')
const selectedBarcode = ref('')
const detailOpen = ref(true)
const curveVisible = ref(false)
const reportVisible = ref(false)

const header = computed(() => data.value?.header || fallbackHeader(data.value))
const steps = computed(() => data.value?.steps || fallbackSteps(data.value))
const itemRows = computed(() => data.value?.itemRows || fallbackItems(data.value))
const related = computed(() => data.value?.related || fallbackRelated(data.value))
const relatedGroups = computed(() => {
  const groups = related.value?.groups
  if (Array.isArray(groups) && groups.length) return groups
  return fallbackRelated(data.value).groups
})
const loadMatches = computed(() => data.value?.loadMatches || [])
const nodeDetail = computed(() => {
  const map = data.value?.nodeDetails || fallbackNodeDetails(data.value)
  return map[selectedKey.value] || map.ster || { title: '节点明细', fields: [], actions: [] }
})
function nodeDetailOf(key) {
  const map = data.value?.nodeDetails || fallbackNodeDetails(data.value)
  return map[key] || { title: '', fields: [] }
}
const curveText = computed(() => {
  const raw = data.value?.sterLoad?.paramsJson
  if (!raw) return '暂无灭菌曲线参数'
  try { return JSON.stringify(JSON.parse(raw), null, 2) } catch { return String(raw) }
})
const reportRows = computed(() => {
  const load = data.value?.sterLoad || {}
  const rows = []
  if (load.id) {
    rows.push({ kind: '物理监测', result: resultText(load.bdResult || load.pcdResult), operator: load.operatorName || '—', time: fmtTime(load.finishedAt), url: load.reportUrl })
    rows.push({ kind: '化学监测', result: resultText(load.chemResult), operator: load.operatorName || '—', time: fmtTime(load.finishedAt), url: load.reportUrl })
    rows.push({ kind: '生物监测', result: resultText(load.bioResult), operator: load.reviewStaffName || load.operatorName || '—', time: fmtTime(load.reviewedAt || load.finishedAt), url: load.reportUrl })
  }
  for (const m of data.value?.monitors || []) {
    rows.push({
      kind: m.monitorKind || '监测',
      result: resultText(m.resultCode),
      operator: m.operatorName || '—',
      time: fmtTime(m.resultAt),
      url: m.reportUrl
    })
  }
  return rows
})

function stepIcon(key) {
  return {
    recycle: Box,
    wash: Brush,
    pack: Checked,
    load: Goods,
    ster: Opportunity,
    review: CircleCheck,
    store: OfficeBuilding,
    dist: Van,
    receive: Checked,
    use: FirstAidKit
  }[key] || Box
}

function resultText(v) {
  const s = String(v || '').trim().toLowerCase()
  if (!s) return '待结果'
  if (s === 'pass' || s === '合格') return '合格'
  if (s === 'fail' || s === '不合格') return '不合格'
  return String(v)
}

function fmtTime(v) {
  if (!v) return '—'
  return String(v).replace('T', ' ').slice(0, 16)
}

function dash(v) {
  return v == null || v === '' ? '—' : v
}

function statusText(s) {
  return ({
    packed: '已配包', washed: '已清洗', checked: '已核包', in_ster: '灭菌中', ster_done: '灭菌完成',
    released: '已放行', stored: '已入库', distributed: '已发放', received: '科室已签收',
    pre_checked: '术前已核', used: '已使用', vendor_taken: '已归还', ster_failed: '灭菌不合格',
    recalled: '已召回', expired: '已过期'
  })[s] || s || '—'
}

function categoryText(v) {
  return ({ cssd_set: '常规器械包', or_set: '手术室包', loan: '寄消包', external: '外来器械包' })[v] || v || '—'
}

function fallbackHeader(payload) {
  const inst = payload?.instance || {}
  if (!payload?.instance) {
    return {
      barcode: '',
      rfidUid: '',
      templateName: '',
      packCategoryLabel: '',
      sterLoadNo: '',
      expireDate: '',
      statusLabel: '',
      traceOk: null,
      traceLabel: ''
    }
  }
  const bad = inst.isolateFlag === 1 || ['ster_failed', 'recalled', 'expired'].includes(inst.status)
  return {
    barcode: inst.barcode,
    rfidUid: inst.rfidUid,
    templateName: inst.templateName,
    packCategoryLabel: categoryText(inst.packCategory),
    sterLoadNo: inst.sterLoadNo,
    expireDate: inst.expireDate || '—',
    statusLabel: statusText(inst.status),
    traceOk: !bad,
    traceLabel: bad ? '追溯异常' : '追溯正常'
  }
}

function fallbackSteps(payload) {
  const inst = payload?.instance || {}
  const status = inst.status || ''
  const doneMap = {
    recycle: !!(payload?.recycle || inst.recycleBillId),
    wash: !!(payload?.wash || inst.washBatchId),
    pack: !!(inst.packedAt || inst.checkedAt),
    load: !!inst.sterLoadId,
    ster: !!(inst.sterilizedAt || payload?.sterLoad?.finishedAt),
    review: !!(inst.releasedAt || payload?.sterLoad?.reviewedAt),
    store: !!(inst.storedAt || ['stored', 'distributed', 'received', 'pre_checked', 'used'].includes(status)),
    dist: !!(payload?.dist || inst.distBillId || ['distributed', 'received', 'pre_checked', 'used'].includes(status)),
    receive: !!(payload?.dist?.receivedAt || ['received', 'pre_checked', 'used'].includes(status)),
    use: !!(payload?.useChecks?.length || ['pre_checked', 'used'].includes(status))
  }
  const titles = [
    ['recycle', '回收'], ['wash', '清洗消毒'], ['pack', '检查包装'], ['load', '灭菌装载'], ['ster', '灭菌处理'],
    ['review', '冷却复核'], ['store', '无菌库存'], ['dist', '申领发放'], ['receive', '科室签收'], ['use', '手术使用']
  ]
  const rows = titles.map(([key, title]) => ({ key, title, done: !!doneMap[key], warn: false, badge: 0, current: false }))
  if (!payload?.instance) return rows
  let idx = 0
  rows.forEach((r, i) => { if (r.done) idx = i })
  if (rows[idx]) rows[idx].current = true
  return rows
}

function fallbackItems(payload) {
  const bad = fallbackHeader(payload).traceOk === false
  return (payload?.items || []).map((it) => ({
    instrumentCode: it.instrumentCode,
    instrumentName: it.instrumentName,
    spec: it.spec || it.model || '',
    qty: it.actualQty ?? it.qty ?? 0,
    traceStatus: bad ? '异常' : '正常'
  }))
}

function relatedRow(label, value, tone = '') {
  return { label, value: dash(value), tone }
}
function fallbackRelated(payload) {
  const inst = payload?.instance || {}
  const wash = payload?.wash || {}
  const load = payload?.sterLoad || {}
  const dist = payload?.dist || {}
  const recycle = payload?.recycle || {}
  const use = (payload?.useChecks || [])[0] || {}
  const deviceRows = [
    relatedRow('清洗设备', wash.deviceName || wash.deviceNo),
    relatedRow('灭菌设备', load.deviceName || inst.deviceName || inst.deviceNo)
  ].filter((r) => r.value !== '—')
  const staffRows = [
    relatedRow('回收人员', recycle.recycStaffName || recycle.receiverName),
    relatedRow('清洗人员', wash.operatorName),
    relatedRow('配包人员', inst.packerName),
    relatedRow('核包人员', inst.checkerName),
    relatedRow('灭菌人员', load.operatorName),
    relatedRow('复核人员', load.reviewStaffName || inst.releaseStaffName),
    relatedRow('入库人员', inst.storeStaffName),
    relatedRow('发放人员', dist.distStaffName),
    relatedRow('签收人员', dist.receiverName),
    relatedRow('使用核查', use.checkerName)
  ].filter((r) => r.value !== '—')
  const qualityRows = [
    wash.checkResult && relatedRow('清洗检测', resultText(wash.checkResult), resultText(wash.checkResult) === '合格' ? 'pass' : resultText(wash.checkResult) === '不合格' ? 'fail' : ''),
    inst.packResult && relatedRow('包装结果', resultText(inst.packResult), resultText(inst.packResult) === '合格' ? 'pass' : resultText(inst.packResult) === '不合格' ? 'fail' : ''),
    (load.bdResult || load.pcdResult) && relatedRow('物理监测', resultText(load.bdResult || load.pcdResult), resultText(load.bdResult || load.pcdResult) === '合格' ? 'pass' : ''),
    load.chemResult && relatedRow('化学监测', resultText(load.chemResult), resultText(load.chemResult) === '合格' ? 'pass' : resultText(load.chemResult) === '不合格' ? 'fail' : ''),
    load.bioResult && relatedRow('生物监测', resultText(load.bioResult), resultText(load.bioResult) === '合格' ? 'pass' : resultText(load.bioResult) === '不合格' ? 'fail' : '')
  ].filter(Boolean)
  const doneCount = (payload?.steps || fallbackSteps(payload)).filter((s) => s.done).length
  const current = (payload?.steps || fallbackSteps(payload)).find((s) => s.current)
  const auditRows = payload?.instance
    ? [
        relatedRow('当前节点', current?.title),
        relatedRow('已完成节点', `${doneCount} / 10`),
        relatedRow('当前状态', statusText(inst.status)),
        relatedRow('使用患者', use.patientName || inst.patientName)
      ].filter((r) => r.value !== '—')
    : []
  const groups = [
    { title: '设备信息', rows: deviceRows.length ? deviceRows : [relatedRow('说明', payload?.instance ? '暂无记录' : '—')] },
    { title: '操作人员', rows: staffRows.length ? staffRows : [relatedRow('说明', payload?.instance ? '暂无记录' : '—')] },
    { title: '质量记录', rows: qualityRows.length ? qualityRows : [relatedRow('说明', payload?.instance ? '暂无记录' : '—')] },
    { title: '过程记录', rows: auditRows.length ? auditRows : [relatedRow('说明', payload?.instance ? '暂无记录' : '—')] }
  ]
  const join = (rows) => rows.filter((r) => r.label !== '说明').map((r) => `${r.label}：${r.value}`).join('；') || '—'
  return {
    groups,
    devices: join(deviceRows),
    staffs: join(staffRows),
    quality: join(qualityRows),
    audit: join(auditRows)
  }
}

function fallbackNodeDetails(payload) {
  const inst = payload?.instance || {}
  const load = payload?.sterLoad || {}
  const wash = payload?.wash || {}
  const recycle = payload?.recycle || {}
  const dist = payload?.dist || {}
  const use = (payload?.useChecks || [])[0] || {}
  const f = (label, value) => ({ label, value: dash(value) })
  return {
    recycle: { title: '回收节点明细', fields: [f('回收单号', recycle.billNo || inst.recycleBillNo), f('来源科室', recycle.deptName), f('回收时间', fmtTime(recycle.recycAt)), f('回收人员', recycle.recycStaffName)], actions: [] },
    wash: { title: '清洗消毒节点明细', fields: [f('清洗批次', wash.batchNo || inst.washBatchNo), f('清洗设备', wash.deviceName || wash.deviceNo), f('清洗程序', wash.programName || wash.washMode), f('开始时间', fmtTime(wash.startedAt)), f('清洗检测', resultText(wash.checkResult)), f('操作人员', wash.operatorName)], actions: [] },
    pack: { title: '检查包装节点明细', fields: [f('配包人员', inst.packerName), f('配包时间', fmtTime(inst.packedAt)), f('核包人员', inst.checkerName), f('核包时间', fmtTime(inst.checkedAt)), f('包装结果', resultText(inst.packResult))], actions: [] },
    load: { title: '灭菌装载节点明细', fields: [f('灭菌批次', inst.sterLoadNo), f('灭菌器编号', inst.deviceNo || load.deviceNo), f('装载时间', fmtTime(load.loadedAt || load.startedAt)), f('操作人员', load.operatorName)], actions: [] },
    ster: { title: '灭菌处理节点明细', fields: [f('灭菌器编号', inst.deviceNo || load.deviceNo), f('灭菌程序', inst.programName || load.programName), f('开始时间', fmtTime(load.sterStartedAt || inst.sterilizedAt)), f('物理监测', resultText(load.bdResult || load.pcdResult)), f('化学监测', resultText(load.chemResult)), f('操作人员', load.operatorName)], actions: [{ key: 'curve', label: '查看灭菌曲线' }, { key: 'report', label: '查看监测报告' }] },
    review: { title: '冷却复核节点明细', fields: [f('复核人员', load.reviewStaffName || inst.releaseStaffName), f('复核时间', fmtTime(load.reviewedAt || inst.releasedAt)), f('放行状态', load.releaseStatus), f('生物监测', resultText(load.bioResult))], actions: [{ key: 'report', label: '查看监测报告' }] },
    store: { title: '无菌库存节点明细', fields: [f('入库时间', fmtTime(inst.storedAt)), f('入库仓库', inst.warehouseName), f('入库人员', inst.storeStaffName), f('当前科室', inst.locDeptName)], actions: [] },
    dist: { title: '申领发放节点明细', fields: [f('申领单号', inst.applyBillNo), f('发放单号', inst.distBillNo || dist.billNo), f('发放人员', dist.distStaffName), f('发放时间', fmtTime(dist.distAt))], actions: [] },
    receive: { title: '科室签收节点明细', fields: [f('签收人员', dist.receiverName), f('签收时间', fmtTime(dist.receivedAt)), f('签收地点', dist.receivePlace || dist.deptName)], actions: [] },
    use: { title: '手术使用节点明细', fields: [f('患者姓名', use.patientName || inst.patientName), f('住院号', use.patientNo || inst.patientNo), f('床号', use.bedNo || inst.bedNo), f('术者', use.surgeonName || inst.surgeonName), f('手术名称', use.surgeryName || inst.surgeryName), f('核查人员', use.checkerName), f('核查时间', fmtTime(use.checkedAt))], actions: [] }
  }
}

async function search() {
  const q = String(code.value || '').trim()
  if (!q) {
    ElMessage.warning('请输入包唯一码 / RFID / 灭菌批次号')
    return
  }
  loading.value = true
  try {
    data.value = (await http.get('/trace', { params: { code: q } })).data
    selectedBarcode.value = data.value?.header?.barcode || data.value?.instance?.barcode || q
    const flow = data.value?.steps || fallbackSteps(data.value)
    selectedKey.value = data.value?.currentNodeKey || flow.find((s) => s.current)?.key || 'ster'
    detailOpen.value = true
  } catch (e) {
    data.value = null
  } finally {
    loading.value = false
  }
}

async function onPickMatch(barcode) {
  code.value = barcode
  await search()
}

function onAction(key) {
  if (key === 'curve') {
    curveVisible.value = true
    return
  }
  if (key === 'report') {
    const url = data.value?.sterLoad?.reportUrl || (data.value?.monitors || []).find((m) => m.reportUrl)?.reportUrl
    if (url) {
      window.open(url, '_blank')
      return
    }
    reportVisible.value = true
  }
}

function exportDetail() {
  if (!data.value) return
  const aoa = [
    ['包唯一码', header.value.barcode, 'RFID', header.value.rfidUid],
    ['包模板名称', header.value.templateName, '包类型', header.value.packCategoryLabel],
    ['灭菌批次号', header.value.sterLoadNo, '失效日期', header.value.expireDate],
    ['当前状态', header.value.statusLabel, '追溯结论', header.value.traceLabel],
    [],
    ['流程节点', '完成', '时间', '人员'],
    ...steps.value.map((s) => [s.title, s.done ? '是' : '否', s.time || '—', s.staff || '—']),
    [],
    ['器械编码', '器械名称', '规格', '数量', '追溯状态'],
    ...itemRows.value.map((r) => [r.instrumentCode, r.instrumentName, r.spec, r.qty, r.traceStatus]),
    [],
    ...relatedGroups.value.flatMap((g) => [[g.title], ...g.rows.map((r) => [r.label, r.value]), []])
  ]
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, XLSX.utils.aoa_to_sheet(aoa), '追溯明细')
  XLSX.writeFile(wb, `追溯明细_${header.value.barcode || code.value}.xlsx`)
}

function currentStaffName() {
  try {
    return JSON.parse(localStorage.getItem('cssd_staff') || '{}')?.staffName || '—'
  } catch {
    return '—'
  }
}

function nowPrintTime() {
  const d = new Date()
  const p = (n) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())} ${p(d.getHours())}:${p(d.getMinutes())}`
}

function shortStepTime(v) {
  if (!v) return '—'
  const s = String(v).replace('T', ' ')
  const m = s.match(/(\d{2})-(\d{2})[ T](\d{2}):(\d{2})/)
  if (m) return `${m[1]}-${m[2]} ${m[3]}:${m[4]}`
  return s.slice(5, 16) || '—'
}

function fieldOf(key, label) {
  const fields = nodeDetailOf(key).fields || []
  return fields.find((f) => f.label === label)?.value || '—'
}

async function printCert() {
  if (!data.value) return
  const inst = data.value.instance || {}
  const load = data.value.sterLoad || {}
  const apply = data.value.apply || {}
  const dist = data.value.dist || {}
  const use = (data.value.useChecks || [])[0] || {}
  const barcode = header.value.barcode || inst.barcode || ''
  let qrUrl = ''
  try {
    qrUrl = await QRCode.toDataURL(barcode || 'trace', { margin: 0, width: 88 })
  } catch {
    qrUrl = ''
  }
  const itemHtml = itemRows.value.map((r) => `<tr><td>${esc(r.instrumentCode)}</td><td>${esc(r.instrumentName)}</td><td>${esc(r.spec)}</td><td>${esc(r.qty)}</td><td>${esc(r.traceStatus)}</td></tr>`).join('')
  const stepHtml = steps.value.map((s) => `<div class="step"><div class="step-name">${esc(s.title)}</div><div class="step-time">${esc(shortStepTime(s.time))}</div></div>`).join('')
  const sterRows = [
    ['灭菌器编号', fieldOf('ster', '灭菌器编号') !== '—' ? fieldOf('ster', '灭菌器编号') : (inst.deviceNo || load.deviceNo)],
    ['灭菌程序', fieldOf('ster', '灭菌程序') !== '—' ? fieldOf('ster', '灭菌程序') : (inst.programName || load.programName)],
    ['灭菌开始', fmtTime(load.sterStartedAt || inst.sterilizedAt)],
    ['灭菌结束', fmtTime(load.finishedAt || inst.sterilizedAt)],
    ['物理监测', fieldOf('ster', '物理监测')],
    ['化学监测', fieldOf('ster', '化学监测')],
    ['生物监测', fieldOf('review', '生物监测')],
    ['复核人员', fieldOf('review', '复核人员')]
  ].map(([k, v]) => `<tr><td class="k">${esc(k)}</td><td>${esc(v)}</td></tr>`).join('')
  const conclusion = header.value.traceOk
    ? '该包从回收至手术使用链路完整，可作为院感核查与追溯凭证。'
    : '该包追溯链路存在异常，请立即停止使用并上报院感科。'
  const patient = [use.patientName || inst.patientName, (use.patientNo || inst.patientNo) && `住院号${use.patientNo || inst.patientNo}`, (use.bedNo || inst.bedNo) && `床号${use.bedNo || inst.bedNo}`].filter(Boolean).join(' / ')
  const html = `<!doctype html><html><head><meta charset="utf-8"><title>单包追溯凭证</title>
    <style>
      @page { size: A4; margin: 12mm; }
      body { margin: 0; font-family: "Microsoft YaHei", sans-serif; color: #1e333a; background: #fff; }
      .sheet { border: 1px solid #c5d4dc; padding: 16px 18px 12px; }
      .top { display: flex; justify-content: space-between; align-items: flex-start; }
      .brand { flex: 1; text-align: center; }
      .brand h1 { margin: 0; font-size: 22px; letter-spacing: 1px; }
      .brand h2 { margin: 4px 0 0; font-size: 20px; }
      .en { width: 120px; text-align: right; color: #5a7380; font-size: 11px; }
      .qr { width: 72px; height: 72px; margin: 4px 0 2px auto; display: block; }
      .code { font-size: 12px; font-weight: 700; text-align: right; }
      .meta { display: flex; justify-content: space-between; margin: 8px 0 10px; font-size: 13px; }
      .grid { display: grid; grid-template-columns: 1fr 1fr; gap: 4px 24px; font-size: 13px; margin-bottom: 12px; }
      .steps { display: flex; justify-content: space-between; margin: 8px 0 12px; }
      .step { flex: 1; text-align: center; font-size: 12px; }
      .step-name { font-weight: 600; }
      .step-time { color: #5a7380; margin-top: 2px; }
      table { width: 100%; border-collapse: collapse; margin: 0 0 12px; font-size: 13px; }
      th, td { border: 1px solid #8aa0ab; padding: 6px 8px; text-align: left; }
      th { background: #f3f6f8; }
      td.k { width: 120px; background: #f8fafb; }
      .clinic { display: grid; grid-template-columns: 1fr 1fr; gap: 4px 24px; font-size: 13px; margin: 4px 0 14px; }
      .foot { display: flex; justify-content: space-between; gap: 24px; font-size: 13px; }
      .sign div { margin: 8px 0; }
      .line { display: inline-block; min-width: 140px; border-bottom: 1px solid #1e333a; }
      .note { margin-top: 12px; text-align: center; color: #5a7380; font-size: 12px; }
    </style></head><body>
    <div class="sheet">
      <div class="top">
        <div style="width:120px"></div>
        <div class="brand"><h1>消毒供应中心</h1><h2>单包追溯凭证</h2></div>
        <div class="en">Traceability Certificate${qrUrl ? `<img class="qr" src="${qrUrl}" alt="QR">` : ''}<div class="code">${esc(barcode)}</div></div>
      </div>
      <div class="meta"><span>打印时间：${esc(nowPrintTime())}</span><span>操作人：${esc(currentStaffName())}</span></div>
      <div class="grid">
        <div>包唯一码：${esc(header.value.barcode)}</div><div>RFID：${esc(header.value.rfidUid)}</div>
        <div>包模板名称：${esc(header.value.templateName)}</div><div>包类型：${esc(header.value.packCategoryLabel)}</div>
        <div>灭菌批次号：${esc(header.value.sterLoadNo)}</div><div>灭菌日期：${esc(inst.sterilizeDate || load.sterilizeDate)}</div>
        <div>失效日期：${esc(header.value.expireDate)}</div><div>当前状态：${esc(header.value.statusLabel)}</div>
      </div>
      <div class="steps">${stepHtml}</div>
      <table><thead><tr><th>项目</th><th>内容</th></tr></thead><tbody>${sterRows}</tbody></table>
      <table><thead><tr><th>器械编码</th><th>器械名称</th><th>规格</th><th>数量</th><th>追溯状态</th></tr></thead>
        <tbody>${itemHtml || '<tr><td colspan="5">暂无</td></tr>'}</tbody></table>
      <div class="clinic">
        <div>申领科室：${esc(apply.deptName || dist.deptName || inst.locDeptName)}</div>
        <div>手术名称：${esc(use.surgeryName || inst.surgeryName || apply.surgeryName)}</div>
        <div>手术日期：${esc(use.surgeryDate || apply.surgeryDate)}</div>
        <div>手术间：${esc(use.surgeryRoom)}</div>
        <div>患者信息：${esc(patient)}</div>
        <div></div>
        <div>使用护士：${esc(use.circulatingNurse || use.checkerName || use.scannerName)}</div>
        <div></div>
      </div>
      <div class="foot">
        <div>追溯结论：${esc(conclusion)}</div>
        <div class="sign">
          <div>操作人员签名：<span class="line"></span></div>
          <div>复核人员签名：<span class="line"></span></div>
          <div>打印人签名：<span class="line"></span></div>
        </div>
      </div>
      <div class="note">本凭证由系统自动打印，仅作为该包追溯记录留存；如信息异常请立即停止使用并上报院感科。</div>
    </div>
    </body></html>`
  const w = window.open('', '_blank')
  if (!w) {
    ElMessage.warning('浏览器拦截了打印窗口')
    return
  }
  w.document.write(html)
  w.document.close()
  w.focus()
  w.print()
}

function esc(v) {
  return String(dash(v)).replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]))
}

onMounted(() => {
  const q = String(route.query.code || '').trim()
  if (q) {
    code.value = q
    search()
  }
})
</script>

<style scoped>
.trace-page {
  height: 100%;
  padding: 3px;
  box-sizing: border-box;
  background: #f5f7fa;
  display: flex;
  flex-direction: column;
  gap: 3px;
  overflow: hidden;
}
.trace-search-box {
  flex-shrink: 0;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  padding: 10px 12px;
}
.trace-search {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.trace-search :deep(.el-input) { width: 280px; }
.trace-head-title {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  min-width: 0;
  font-weight: 600;
}
.trace-head-split { color: #8aa0ab; font-weight: 500; }
.trace-head-title span:not(:first-child) {
  font-weight: 500;
  color: #5a7380;
}
.trace-head {
  padding: 12px 16px;
}
.trace-head-main { min-width: 0; flex: 1; }
.trace-head-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 22px;
  color: #5a7380;
  font-size: 13px;
  line-height: 24px;
}
.trace-head-row b { color: #1e333a; font-weight: 600; }
.trace-head-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}
.trace-ok {
  display: inline-flex;
  align-items: center;
  height: 28px;
  padding: 0 12px;
  border-radius: 4px;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
}
.trace-ok.is-ok { background: #67c23a; }
.trace-ok.is-bad { background: #f56c6c; }
.trace-flow {
  flex-shrink: 0;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin: 0;
  padding: 12px 8px 8px;
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
}
.trace-flow > * {
  flex: 1;
  min-width: 0;
}
.trace-flow :deep(.el-tooltip__trigger),
.trace-flow :deep(.el-popover__reference) {
  flex: 1;
  min-width: 0;
}
.trace-node {
  position: relative;
  width: 100%;
  text-align: center;
  cursor: pointer;
  color: #8aa0ab;
}
.trace-node:not(.last)::after {
  content: '';
  position: absolute;
  top: 24px;
  left: calc(50% + 28px);
  right: calc(-50% + 28px);
  height: 3px;
  background: #d9e2ec;
}
.trace-node.done:not(.last)::after { background: #9ec9f5; }
.trace-node.current:not(.last)::after,
.trace-node.warn:not(.last)::after { background: #d9e2ec; }
.trace-node-dot {
  position: relative;
  z-index: 1;
  width: 48px;
  height: 48px;
  margin: 0 auto 8px;
  border-radius: 50%;
  background: #eef2f6;
  color: #9aa8b3;
  display: flex;
  align-items: center;
  justify-content: center;
}
.trace-node.done .trace-node-dot { background: #409eff; color: #fff; }
.trace-node.warn .trace-node-dot { background: #e6a23c; color: #fff; }
.trace-node.current .trace-node-dot { background: #67c23a; color: #fff; }
.trace-node.active .trace-node-name { color: #1e333a; font-weight: 600; }
.trace-node-name { font-size: 14px; white-space: nowrap; }
.trace-node.done .trace-node-name,
.trace-node.warn .trace-node-name,
.trace-node.current .trace-node-name { color: #334155; }
.trace-badge {
  position: absolute;
  top: -4px;
  right: -6px;
  min-width: 18px;
  height: 18px;
  padding: 0 4px;
  border-radius: 9px;
  background: #f56c6c;
  color: #fff;
  font-size: 12px;
  line-height: 18px;
}
.trace-tip-title {
  font-weight: 600;
  margin-bottom: 6px;
  color: #0b5f66;
}
.trace-tip-line {
  font-size: 13px;
  line-height: 22px;
  color: #1e333a;
}
.trace-card {
  background: #fff;
  border: 1px solid #e6eaf0;
  border-radius: 6px;
  margin-bottom: 0;
}
.trace-page > .trace-card { flex-shrink: 0; }
.trace-card-hd {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  font-weight: 600;
  cursor: pointer;
  border-bottom: 1px solid #eef2f6;
}
.trace-card-hd.static { cursor: default; }
.trace-detail {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
}
.trace-detail-fields {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 18px;
  color: #5a7380;
  font-size: 13px;
}
.trace-detail-fields b { color: #1e333a; font-weight: 600; }
.trace-detail-fields b.pass { color: #67c23a; }
.trace-detail-fields b.fail { color: #f56c6c; }
.trace-detail-actions { display: flex; gap: 8px; flex-shrink: 0; }
.trace-bottom {
  flex: 1;
  min-height: 280px;
  display: grid;
  grid-template-columns: 1.4fr 1fr;
  gap: 3px;
}
.trace-items, .trace-related {
  margin-bottom: 0;
  min-height: 0;
  display: flex;
  flex-direction: column;
}
.trace-items-body {
  flex: 1;
  min-height: 240px;
  padding: 0;
}
.trace-items :deep(.el-table) { margin: 0; height: 100%; }
.trace-related-body {
  flex: 1;
  min-height: 240px;
  padding: 10px 12px 12px;
  color: #334155;
  font-size: 13px;
  overflow: auto;
}
.trace-related-group + .trace-related-group { margin-top: 10px; }
.trace-related-group-hd {
  font-weight: 600;
  color: #0b5f66;
  margin-bottom: 4px;
}
.trace-related-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  line-height: 24px;
  border-bottom: 1px dashed #eef2f6;
}
.trace-related-row span { color: #5a7380; flex-shrink: 0; }
.trace-related-row b { color: #1e333a; font-weight: 600; text-align: right; }
.trace-related-row b.pass { color: #67c23a; }
.trace-related-row b.fail { color: #f56c6c; }
.trace-curve {
  margin: 0;
  max-height: 360px;
  overflow: auto;
  background: #f8fafc;
  padding: 12px;
  font-size: 12px;
  white-space: pre-wrap;
}
@media (max-width: 1100px) {
  .trace-page { overflow: auto; }
  .trace-bottom { grid-template-columns: 1fr; min-height: 240px; }
  .trace-flow { overflow-x: auto; }
  .trace-node { min-width: 88px; }
}
</style>

<style>
.trace-node-popper.el-popper {
  background: #e7f4f5 !important;
  border: 1px solid #b7d6d9 !important;
  box-shadow: 0 8px 20px rgba(15, 122, 130, 0.16) !important;
}
.trace-node-popper.el-popper .el-popper__arrow::before {
  background: #e7f4f5 !important;
  border: 1px solid #b7d6d9 !important;
}
</style>
