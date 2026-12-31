<template>
  <el-container class="shell">
    <el-aside :width="asideWidth" class="aside" :class="{ collapsed: asideCollapsed }">
      <div class="logo">
        <span class="logo-mark" aria-hidden="true">
          <img class="logo-img" src="/cssd-icon.ico" alt="CSSD" width="28" height="28" />
        </span>
        <span v-show="!asideCollapsed" class="logo-text">消毒供应追溯系统软件</span>
      </div>
      <nav class="nav">
        <div
          v-for="item in menus"
          :key="item.path"
          class="nav-row"
          @mouseenter="onEnter(item)"
          @mouseleave="onLeave"
        >
          <a
            href="javascript:;"
            class="nav-item"
            :class="{ active: isActive(item), open: flyKey === item.path }"
            :title="asideCollapsed ? item.label : undefined"
            @click.prevent="onClickMain(item)"
          >
            <span class="nav-ico" aria-hidden="true">
              <el-icon :size="18"><component :is="item.icon" /></el-icon>
            </span>
            <span class="nav-label">{{ item.label }}</span>
          </a>
        </div>
      </nav>
    </el-aside>

    <Teleport to="body">
      <div
        v-show="flyMenu"
        class="flyout"
        :style="flyStyle"
        @mouseenter="onFlyEnter"
        @mouseleave="onLeave"
      >
        <div
          v-for="group in flyMenu?.groups || []"
          :key="group.title"
          class="fly-col"
        >
          <div class="fly-head">
            <el-icon :size="16" v-if="group.icon"><component :is="group.icon" /></el-icon>
            <span>{{ group.title }}</span>
          </div>
          <a
            v-for="sub in group.items"
            :key="(sub.path || '') + ':' + (sub.tab || sub.label)"
            href="javascript:;"
            class="fly-link"
            :class="{ active: isSubActive(flyMenu, sub) }"
            @click.prevent="goSub(flyMenu, sub)"
          >{{ sub.label }}</a>
        </div>
      </div>
    </Teleport>

    <el-container class="work">
      <el-header class="hdr">
        <button
          type="button"
          class="aside-toggle"
          :title="asideCollapsed ? '展开菜单' : '收起菜单'"
          @click="toggleAside"
        >
          <el-icon :size="18"><Fold v-if="!asideCollapsed" /><Expand v-else /></el-icon>
        </button>
        <div class="hdr-org-unit">
          <span class="hdr-org-label">机构单位:</span>
          <el-select
            :model-value="selectedOrgId"
            filterable
            :clearable="isPlatformAdmin"
            :disabled="!isPlatformAdmin"
            placeholder="全部机构"
            class="hdr-org-select"
            :style="{ width: hdrOrgSelectWidth }"
            @update:model-value="onHdrOrgChange"
          >
            <el-option
              v-for="o in orgOptions"
              :key="o.id"
              :label="o.campusName"
              :value="o.id"
            />
          </el-select>
        </div>
        <div class="hdr-spacer" />
        <div class="hdr-user">
          <el-dropdown trigger="click" placement="bottom-end" @command="onUserCommand">
            <button type="button" class="user-trigger">
              <span class="user">{{ staff?.staffName }}（{{ staff?.staffNo }} / {{ roleLabel }}）</span>
              <el-icon :size="14" class="user-caret"><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu class="user-menu">
                <el-dropdown-item command="theme">
                  <el-icon><Brush /></el-icon>
                  <span>自定义主题</span>
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon>
                  <span>退出</span>
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <el-popover
            placement="bottom-end"
            :width="460"
            trigger="hover"
            :show-after="180"
            popper-class="about-popper"
            @show="loadAbout"
          >
            <template #reference>
              <button type="button" class="about-btn" aria-label="系统信息">
                <el-icon :size="16"><MoreFilled /></el-icon>
              </button>
            </template>
            <div class="about-panel">
              <div class="about-title">系统信息</div>
              <dl class="about-dl">
                <div class="about-row">
                  <dt>系统名称</dt>
                  <dd>{{ about.name }}</dd>
                </div>
                <div class="about-row">
                  <dt>系统版本</dt>
                  <dd>{{ about.version }}</dd>
                </div>
                <div class="about-row">
                  <dt>前端技术栈</dt>
                  <dd>{{ about.frontendStack }}</dd>
                </div>
                <div class="about-row">
                  <dt>后端技术栈</dt>
                  <dd>{{ about.backendStack }}</dd>
                </div>
                <div class="about-row">
                  <dt>服务状态</dt>
                  <dd>
                    <span class="about-status" :class="about.status === 'UP' ? 'ok' : 'bad'">
                      {{ about.status === 'UP' ? '正常' : about.status }}
                    </span>
                  </dd>
                </div>
              </dl>
            </div>
          </el-popover>
        </div>
      </el-header>

      <!-- 多页签表头（参考云会计风格） -->
      <div class="tabbar">
        <button type="button" class="tab-home" title="刷新当前页面" @click="refreshCurrent">
          <el-icon :size="16"><RefreshRight /></el-icon>
        </button>
        <div class="tab-scroll">
          <div
            v-for="t in openTabs"
            :key="t.key"
            class="work-tab"
            :class="{ active: t.key === activeKey }"
            @click="activateTab(t)"
          >
            <span class="work-tab-title">{{ t.title }}</span>
            <button
              v-if="t.key !== '/station'"
              type="button"
              class="work-tab-close"
              title="关闭"
              @click.stop="closeTab(t)"
            >
              <el-icon :size="12"><Close /></el-icon>
            </button>
          </div>
        </div>
      </div>

      <el-main class="main">
        <router-view v-slot="{ Component }">
          <keep-alive :max="30">
            <component :is="Component" v-if="Component" :key="currentViewKey" />
          </keep-alive>
        </router-view>
      </el-main>
    </el-container>

    <el-dialog
      v-model="themeVisible"
      title="自定义主题"
      width="620px"
      destroy-on-close
      class="theme-dialog"
      @closed="onThemeDialogClosed"
    >
      <p class="theme-hint">选择一套主题色。带「默认」标记的是系统当前默认主题（医疗青绿）。</p>
      <div class="theme-grid">
        <button
          v-for="t in themes"
          :key="t.id"
          type="button"
          class="theme-card"
          :class="{ active: themeDraft === t.id }"
          @click="previewTheme(t.id)"
        >
          <span class="theme-swatch" :style="{ background: `linear-gradient(135deg, ${t.vars.stationFrom}, ${t.vars.stationTo})` }" />
          <span class="theme-meta">
            <span class="theme-name">
              {{ t.name }}
              <em v-if="t.isDefault" class="theme-default">默认</em>
            </span>
            <span class="theme-desc">{{ t.desc }}</span>
          </span>
          <el-icon v-if="themeDraft === t.id" class="theme-check" :size="18"><Select /></el-icon>
        </button>
      </div>
      <template #footer>
        <el-button @click="cancelTheme">取消</el-button>
        <el-button type="primary" @click="confirmTheme">应用主题</el-button>
      </template>
    </el-dialog>
  </el-container>
</template>
<script setup>
import { computed, nextTick, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  initOrgContext,
  isPlatformAdmin,
  orgOptions,
  selectedOrgId,
  setSelectedOrgId
} from '../orgContext'
import {
  RefreshRight, Brush, Box, CircleCheck, Van,
  OfficeBuilding, FirstAidKit, Search, Bell, Setting,
  Share, Collection, User, Close, ArrowDown,
  Fold, Expand, MoreFilled, SwitchButton, Select, FolderOpened,
  Warning, Coin, DataAnalysis, Key, Tools, Cpu
} from '@element-plus/icons-vue'
import { THEMES, applyTheme, getThemeId } from '../theme'

const router = useRouter()
const route = useRoute()
const themes = THEMES

/** 顶栏机构名展示宽度：按名称字数自适应，不显示机构编码 */
const hdrOrgSelectWidth = computed(() => {
  const hit = orgOptions.value.find((o) => o.id === selectedOrgId.value)
  const name = (hit?.campusName || (isPlatformAdmin.value ? '全部机构' : '') || '').trim()
  const len = Math.max([...name].length, 4)
  // 13px 字号下中文约 13~14px/字，另加箭头与内边距
  const px = Math.min(Math.max(len * 14 + 32, 96), 560)
  return `${px}px`
})

const themeVisible = ref(false)
const themeSaved = ref(getThemeId())
const themeDraft = ref(getThemeId())

function openThemeDialog() {
  themeSaved.value = getThemeId()
  themeDraft.value = themeSaved.value
  themeVisible.value = true
}
function previewTheme(id) {
  themeDraft.value = id
  applyTheme(id)
}
function confirmTheme() {
  applyTheme(themeDraft.value)
  themeSaved.value = themeDraft.value
  themeVisible.value = false
  ElMessage.success('主题已应用')
}
function cancelTheme() {
  applyTheme(themeSaved.value)
  themeDraft.value = themeSaved.value
  themeVisible.value = false
}
function onThemeDialogClosed() {
  if (getThemeId() !== themeSaved.value) {
    applyTheme(themeSaved.value)
    themeDraft.value = themeSaved.value
  }
}

const asideCollapsed = ref(localStorage.getItem('cssd_aside_collapsed') === '1')
const asideWidth = computed(() => (asideCollapsed.value ? '64px' : '228px'))
function toggleAside() {
  asideCollapsed.value = !asideCollapsed.value
  localStorage.setItem('cssd_aside_collapsed', asideCollapsed.value ? '1' : '0')
  flyKey.value = null
}
function onHdrOrgChange(id) {
  setSelectedOrgId(id)
}
onMounted(() => {
  initOrgContext()
})

<<<<<<< HEAD
const SYS_NAME = '医用消毒供应中心（CSSD）质量追溯管理系统'
const SYS_VERSION = 'V 2.16'
const FE_STACK = 'Vue 3 / Element Plus / Vite'
const BE_STACK = 'Spring Boot 3 / MyBatis-Plus / PostgreSQL'
const about = ref({
  name: SYS_NAME,
  version: SYS_VERSION,
  frontendStack: FE_STACK,
  backendStack: BE_STACK,
=======
const FE_VERSION = 'V1.0'
const about = ref({
  name: '消毒供应追溯系统软件',
  version: FE_VERSION,
  frontend: FE_VERSION,
  backend: '—',
  build: '一期',
>>>>>>> affa53542c9f0a3ddad9e3420ca0a89106c482e1
  status: '—'
})
let aboutLoaded = false
async function loadAbout() {
  if (aboutLoaded) return
  try {
    const raw = await fetch('/api/health')
    const body = await raw.json()
    const d = body?.data || {}
    about.value = {
<<<<<<< HEAD
      name: SYS_NAME,
      version: SYS_VERSION,
      frontendStack: FE_STACK,
      backendStack: BE_STACK,
=======
      name: d.name || '消毒供应追溯系统软件',
      version: d.version || FE_VERSION,
      frontend: FE_VERSION,
      backend: d.backend || d.version || '—',
      build: d.build || '一期',
>>>>>>> affa53542c9f0a3ddad9e3420ca0a89106c482e1
      status: d.status || 'UP'
    }
    aboutLoaded = true
  } catch {
    about.value = { ...about.value, status: '离线' }
  }
}

const mdTitles = {
  org: '组织机构维护',
  campuses: '院区维护',
  warehouses: '仓库维护',
  depts: '科室维护',
  staffs: '人员档案',
  perms: '权限管理',
  vendors: '供应商维护',
  manufacturers: '生产厂家维护',
  instruments: '器械基础档案',
  templates: '器械包档案',
  devices: '设备台账',
  units: '单位维护',
  'sys-config': '系统配置'
}

const recycleTitles = {
  regular: '常规回收',
  manage: '回收审批',
  'ext-recycle': '外器回收',
  'ext-bill': '回收查询',
  'ext-manage': '外器管理',
  'return-reg': '退包登记',
  'return-manage': '退包管理'
}

const washTitles = {
  register: '清洗登记',
  manage: '清洗检查'
}

const tabDefaults = { '/md': 'org', '/recycle': 'regular', '/wash': 'register' }

const supplyPaths = ['/recycle', '/wash', '/pack', '/pack-qc', '/ster-workbench', '/ster-review', '/ster', '/dist-apply', '/dept-replenish', '/ster-store', '/bypass', '/return-approve', '/ster-count']
const deptPaths = [
  '/clinical',
  '/dept/apply-query',
  '/dept/receive',
  '/dept/stock',
  '/dept/return',
  '/dept/count',
  '/dept/count-query',
  '/dept/use-sign',
  '/dept/use-trace',
  '/dept/use-stat-report',
  '/dept/recv-report',
  '/dept/use-qty-report',
  '/dept/implant-reg'
]

const allMenus = [
  {
    path: '/supply',
    label: '供应中心',
    icon: FolderOpened,
    authId: 'supply',
    groups: [
      {
        title: '回收管理',
        icon: RefreshRight,
        authId: 'recycle',
        items: [
          { label: '常规回收', path: '/recycle', tab: 'regular', authId: 'recycle-regular' },
          { label: '外器回收', path: '/recycle', tab: 'ext-recycle', authId: 'recycle-ext-recycle' },
          { label: '回收审批', path: '/recycle', tab: 'manage', authId: 'recycle-manage' },
          { label: '回收查询', path: '/recycle', tab: 'ext-bill', authId: 'recycle-ext-bill' },
          { label: '退包登记', path: '/recycle', tab: 'return-reg', authId: 'recycle-return-reg' }
        ]
      },
      {
        title: '清洗管理',
        icon: Brush,
        authId: 'wash',
        items: [
          { label: '清洗登记', path: '/wash', tab: 'register', authId: 'wash-register' },
          { label: '清洗检查', path: '/wash', tab: 'manage', authId: 'wash-manage' }
        ]
      },
      {
        title: '包装管理',
        icon: Box,
        authId: 'pack',
        items: [
          { label: '包装登记', path: '/pack', authId: 'pack' },
          { label: '包装质控', path: '/pack-qc', authId: 'pack-qc' }
        ]
      },
      {
        title: '灭菌管理',
        icon: Cpu,
        authId: 'ster-mgmt',
        items: [
          { label: '灭菌登记', path: '/ster-workbench', authId: 'ster-workbench' },
          { label: '监测复核', path: '/ster-review', authId: 'ster-review' }
        ]
      },
      {
        title: '库房管理',
        icon: FirstAidKit,
        authId: 'bypass',
        items: [
          { label: '复核入库', path: '/ster-store', authId: 'ster-store' },
          { label: '库存查询', path: '/bypass', authId: 'bypass' },
          { label: '退库审批', path: '/return-approve', authId: 'return-approve' },
          { label: '库存盘点', path: '/ster-count', authId: 'ster-count' }
        ]
      },
      {
        title: '发放管理',
        icon: CircleCheck,
        authId: 'ster',
        items: [
          { label: '发放登记', path: '/dist-apply', authId: 'ster' },
          { label: '科室补货申请', path: '/dept-replenish', authId: 'dept-replenish' }
        ]
      }
    ]
  },
  {
    path: '/dept-mgmt',
    label: '科室管理',
    icon: OfficeBuilding,
    authId: 'dept-mgmt',
    groups: [
      {
        title: '科室领用',
        icon: OfficeBuilding,
        authId: 'dept-recv',
        items: [
          { label: '物品申请', path: '/clinical', authId: 'clinical' },
          { label: '领用查询', path: '/dept/apply-query', authId: 'dept-apply-query' }
        ]
      },
      {
        title: '二级库',
        icon: FirstAidKit,
        authId: 'dept-wh',
        items: [
          { label: '签收确认', path: '/dept/receive', authId: 'dept-receive' },
          { label: '库存查询', path: '/dept/stock', authId: 'dept-stock' },
          { label: '退库申请', path: '/dept/return', authId: 'dept-return' }
        ]
      },
      {
        title: '盘点管理',
        icon: Collection,
        authId: 'dept-count-mgmt',
        items: [
          { label: '科室盘点', path: '/dept/count', authId: 'dept-count' },
          { label: '盘点查询', path: '/dept/count-query', authId: 'dept-count-query' }
        ]
      },
      {
        title: '科室使用',
        icon: Search,
        authId: 'dept-use',
        items: [
          { label: '使用登记', path: '/dept/use-sign', authId: 'dept-use-sign' },
          { label: '使用追溯', path: '/dept/use-trace', authId: 'dept-use-trace' }
        ]
      },
      {
        title: '科室使用报表',
        icon: DataAnalysis,
        authId: 'dept-use-report',
        items: [
          { label: '进销存报表', path: '/dept/use-stat-report', authId: 'dept-use-stat-report' },
          { label: '月结存报表', path: '/dept/recv-report', authId: 'dept-recv-report' },
          { label: '使用统计', path: '/dept/use-qty-report', authId: 'dept-use-qty-report' },
          { label: '植入物登记', path: '/dept/implant-reg', authId: 'dept-implant-reg' }
        ]
      }
    ]
  },
  {
    path: '/device-mgmt',
    label: '设备管理',
    icon: Cpu,
    authId: 'device-mgmt',
    groups: [
      {
        title: '设备管理',
        icon: Cpu,
        authId: 'device-mgmt',
        items: [
          { label: '设备台账', path: '/md', tab: 'devices', authId: 'md-devices' }
        ]
      }
    ]
  },
  {
    path: '/adverse',
    label: '不良事件处理',
    icon: Warning,
    authId: 'adverse',
    groups: [
      {
        title: '不良事件处理',
        icon: Warning,
        authId: 'adverse',
        items: [
          { label: '不良事件登记', path: '/adverse/register', authId: 'adverse-register' },
          { label: '质控审批', path: '/adverse/approve', authId: 'adverse-approve' },
          { label: '不良事件台账', path: '/adverse/ledger', authId: 'adverse-ledger' }
        ]
      }
    ]
  },
  {
    path: '/cost',
    label: '成本核算管理',
    icon: Coin,
    authId: 'cost',
    groups: [
      {
        title: '成本核算管理',
        icon: Coin,
        authId: 'cost',
        items: [
          { label: '包成本测算', path: '/cost/pack', authId: 'cost-pack' },
          { label: '科室计费明细', path: '/cost/charge', authId: 'cost-charge' },
          { label: '工作量统计', path: '/cost/workload', authId: 'cost-workload' },
          { label: '成本核算报表', path: '/cost/report', authId: 'cost-report' },
          { label: '核算台账', path: '/cost/ledger', authId: 'cost-ledger' }
        ]
      }
    ]
  },
  {
    path: '/report',
    label: '报表统计管理',
    icon: DataAnalysis,
    authId: 'report',
    groups: [
      {
        title: '院感质量类',
        icon: CircleCheck,
        authId: 'report-infection',
        items: [
          { label: '质量监测汇总报表', path: '/report/quality-monitor', authId: 'report-quality-monitor' },
          { label: '不良事件汇总报表', path: '/report/adverse-summary', authId: 'report-adverse-summary' },
          { label: '植入物汇总追溯报表', path: '/report/implant-trace', authId: 'report-implant-trace' },
          { label: '无菌物品质量抽查汇总表', path: '/report/sterile-sample', authId: 'report-sterile-sample' }
        ]
      },
      {
        title: '绩效工作量类',
        icon: DataAnalysis,
        authId: 'report-perf',
        items: [
          { label: '人员工作量汇总报表', path: '/report/staff-workload', authId: 'report-staff-workload' },
          { label: '科室领用消耗汇总报表', path: '/report/dept-consume', authId: 'report-dept-consume' },
          { label: '灭菌负荷汇总报表', path: '/report/ster-load', authId: 'report-ster-load' }
        ]
      },
      {
        title: '成本-计费类',
        icon: Coin,
        authId: 'report-cost-bill',
        items: [
          { label: '科室计费汇总报表', path: '/report/dept-charge-summary', authId: 'report-dept-charge-summary' },
          { label: '成本构成汇总分析报表', path: '/report/cost-compose', authId: 'report-cost-compose' },
          { label: '成本差异分析报表', path: '/report/cost-diff', authId: 'report-cost-diff' }
        ]
      },
      {
        title: '全院汇总运营类',
        icon: Collection,
        authId: 'report-ops',
        items: [
          { label: '全院复用器械流转汇总报表', path: '/report/reuse-flow', authId: 'report-reuse-flow' },
          { label: '无菌库存预警汇总报表', path: '/report/sterile-stock-warn', authId: 'report-sterile-stock-warn' },
          { label: '外来器械汇总报表', path: '/report/external-summary', authId: 'report-external-summary' }
        ]
      }
    ]
  },
  { path: '/trace', label: '追溯查询', icon: Search, authId: 'trace' },
  { path: '/alerts', label: '告警与召回', icon: Bell, authId: 'alerts' },
  {
    path: '/md',
    label: '系统管理',
    icon: Setting,
    authId: 'md',
    groups: [
      {
        title: '机构管理',
        icon: Key,
        items: [
          { label: '组织机构维护', tab: 'org', authId: 'md-org' }
        ]
      },
      {
        title: '组织基础',
        icon: Share,
        items: [
          { label: '院区维护', tab: 'campuses', authId: 'md-campuses' },
          { label: '仓库维护', tab: 'warehouses', authId: 'md-warehouses' },
          { label: '科室维护', tab: 'depts', authId: 'md-depts' }
        ]
      },
      {
        title: '人员权限',
        icon: User,
        items: [
          { label: '人员档案', tab: 'staffs', authId: 'md-staffs' },
          { label: '权限管理', tab: 'perms', authId: 'md-perms' }
        ]
      },
      {
        title: '业务字典',
        icon: Collection,
        items: [
          { label: '供应商维护', tab: 'vendors', authId: 'md-vendors' },
          { label: '生产厂家维护', tab: 'manufacturers', authId: 'md-manufacturers' },
          { label: '器械基础档案', tab: 'instruments', authId: 'md-instruments' },
          { label: '器械包档案', tab: 'templates', authId: 'md-templates' },
          { label: '单位维护', tab: 'units', authId: 'md-units' }
        ]
      },
      {
        title: '系统配置',
        icon: Tools,
        items: [
          { label: '系统配置', tab: 'sys-config', authId: 'md-sys-config' }
        ]
      }
    ]
  }
]

/** null = 不限制；Set = 仅这些授权键可见 */
function readMenuAuthSet() {
  try {
    const raw = localStorage.getItem('cssd_menu_auth')
    if (!raw) return null
    const list = JSON.parse(raw)
    if (!Array.isArray(list)) return null
    const set = new Set(list)
    if (set.has('pack')) set.add('pack-qc')
    if (set.has('pack') || set.has('ster') || set.has('ster-mgmt')) set.add('ster-workbench')
    if (set.has('ster-workbench') || set.has('ster-mgmt')) set.add('ster-review')
    if (set.has('bypass') || set.has('warehouse-mgmt')) set.add('ster-store')
    if (set.has('bypass') || set.has('warehouse-mgmt')) set.add('return-approve')
    if (set.has('bypass') || set.has('warehouse-mgmt')) set.add('ster-count')
    if (set.has('dept-item-apply')) set.add('clinical')
    if (set.has('ster')) set.add('dept-replenish')
    if (set.has('adverse')) {
      set.add('adverse-register')
      set.add('adverse-approve')
      set.add('adverse-ledger')
    }
    if (set.has('cost') || set.has('cost-pack') || set.has('cost-charge')) {
      set.add('cost-pack')
      set.add('cost-charge')
      set.add('cost-workload')
      set.add('cost-report')
      set.add('cost-ledger')
    }
    if (set.has('report') || set.has('report-infection') || set.has('report-perf') || set.has('report-cost-bill') || set.has('report-ops')) {
      set.add('report')
      set.add('report-infection')
      set.add('report-quality-monitor')
      set.add('report-adverse-summary')
      set.add('report-implant-trace')
      set.add('report-sterile-sample')
      set.add('report-perf')
      set.add('report-staff-workload')
      set.add('report-dept-consume')
      set.add('report-ster-load')
      set.add('report-cost-bill')
      set.add('report-dept-charge-summary')
      set.add('report-cost-compose')
      set.add('report-cost-diff')
      set.add('report-ops')
      set.add('report-reuse-flow')
      set.add('report-sterile-stock-warn')
      set.add('report-external-summary')
    }
    const hasDeptMenu = set.has('dept-mgmt') || set.has('dept-recv') || set.has('clinical')
      || set.has('dept-apply-query')
      || set.has('dept-item-apply')
    if (hasDeptMenu) {
      set.add('dept-mgmt')
      set.add('dept-recv')
      set.add('dept-wh')
      set.add('dept-receive')
      set.add('dept-stock')
      set.add('dept-return')
      set.add('dept-count-mgmt')
      set.add('dept-count')
      set.add('dept-count-query')
      set.add('dept-use')
      set.add('dept-use-sign')
      set.add('dept-use-trace')
      set.add('dept-use-report')
      set.add('dept-use-stat-report')
      set.add('dept-recv-report')
      set.add('dept-use-qty-report')
      set.add('dept-implant-reg')
    }
    return set
  } catch {
    return null
  }
}

function tabKey(path, query = {}) {
  const def = tabDefaults[path]
  if (def) return `${path}?tab=${query.tab || def}`
  return path
}

/** 顶部页签切换保留页面；左侧菜单再次打开则刷新（抬高 epoch 强制重建） */
const viewEpoch = reactive({})
const currentViewKey = computed(() => {
  const key = tabKey(route.path, route.query)
  return `${key}__${viewEpoch[key] || 0}`
})
function bumpView(path, query = {}) {
  const key = tabKey(path, query)
  viewEpoch[key] = (viewEpoch[key] || 0) + 1
}

/** 按登录账号绑定的菜单授权过滤侧栏；无授权数据则显示全部（演示账号） */
const menus = computed(() => {
  const set = readMenuAuthSet()
  if (!set) return allMenus
  return allMenus
    .map((item) => {
      if (!item.groups) {
        return set.has(item.authId) ? item : null
      }
      const groups = (item.groups || [])
        .map((g) => {
          const explicit = (g.items || []).filter((sub) => set.has(sub.authId))
          if (explicit.length) return { ...g, items: explicit }
          if (set.has(item.authId) || (g.authId && set.has(g.authId))) {
            return { ...g, items: g.items || [] }
          }
          return null
        })
        .filter(Boolean)
      return groups.length ? { ...item, groups } : null
    })
    .filter(Boolean)
})

const flyKey = ref(null)
const flyStyle = ref({})
let leaveTimer = null

function defaultHomeTab() {
  return { key: '/station', path: '/station', query: {}, title: '首页' }
}

const openTabs = ref([defaultHomeTab()])
const activeKey = ref(openTabs.value[0]?.key || '/station')

const flyMenu = computed(() => menus.value.find(m => m.path === flyKey.value && m.groups) || null)

const staff = computed(() => {
  try { return JSON.parse(localStorage.getItem('cssd_staff') || 'null') } catch { return null }
})
const roleMap = { admin: '管理员', nurse_lead: '护士长', operator: '操作员', qc: '质检员', delivery: '下送', clinical: '临床', surgeon: '术者' }
const roleLabel = computed(() => roleMap[staff.value?.role] || staff.value?.role)

const pathTitles = {
  '/station': '首页',
  '/pack': '包装登记',
  '/pack-qc': '包装质控',
  '/ster-workbench': '灭菌登记',
  '/ster-review': '监测复核',
  '/ster-store': '复核入库',
  '/ster-count': '库存盘点',
  '/ster': '发放登记',
  '/dist-apply': '发放登记',
  '/dept-replenish': '科室补货申请',
  '/dist': '入库发放',
  '/adverse': '不良事件处理',
  '/adverse/register': '不良事件登记',
  '/adverse/approve': '质控审批',
  '/adverse/ledger': '不良事件台账',
  '/cost': '成本核算管理',
  '/cost/pack': '包成本测算',
  '/cost/charge': '科室计费明细',
  '/cost/workload': '工作量统计',
  '/cost/report': '成本核算报表',
  '/cost/ledger': '核算台账',
  '/report': '报表统计管理',
  '/report/quality-monitor': '质量监测汇总报表',
  '/report/adverse-summary': '不良事件汇总报表',
  '/report/implant-trace': '植入物汇总追溯报表',
  '/report/sterile-sample': '无菌物品质量抽查汇总表',
  '/report/staff-workload': '人员工作量汇总报表',
  '/report/dept-consume': '科室领用消耗汇总报表',
  '/report/ster-load': '灭菌负荷汇总报表',
  '/report/dept-charge-summary': '科室计费汇总报表',
  '/report/cost-compose': '成本构成汇总分析报表',
  '/report/cost-diff': '成本差异分析报表',
  '/report/reuse-flow': '全院复用器械流转汇总报表',
  '/report/sterile-stock-warn': '无菌库存预警汇总报表',
  '/report/external-summary': '外来器械汇总报表',
  '/clinical': '物品申请',
  '/dept/apply-query': '领用查询',
  '/dept/receive': '签收确认',
  '/dept/stock': '科室二级库库存查询',
  '/dept/return': '退库申请',
  '/dept/count': '科室盘点',
  '/dept/count-query': '盘点查询',
  '/dept/use-sign': '使用登记',
  '/dept/use-trace': '使用追溯',
  '/dept/use-stat-report': '进销存报表',
  '/dept/recv-report': '月结存报表',
  '/dept/use-qty-report': '使用统计',
  '/dept/implant-reg': '植入物登记',
  '/bypass': '库存查询',
  '/return-approve': '退库审批',
  '/trace': '追溯查询',
  '/alerts': '告警与召回'
}

function titleOf(path, query = {}) {
  if (path === '/md') return mdTitles[query.tab || 'org'] || '系统管理'
  if (path === '/recycle') return recycleTitles[query.tab || 'regular'] || '回收管理'
  if (path === '/wash') return washTitles[query.tab || 'register'] || '清洗管理'
  return pathTitles[path] || menus.value.find(x => x.path === path)?.label || path
}

function ensureTab(path, query = {}) {
  const key = tabKey(path, query)
  const title = titleOf(path, query)
  const hit = openTabs.value.find(t => t.key === key)
  if (!hit) {
    openTabs.value.push({ key, path, query: { ...query }, title })
  } else {
    hit.title = title
  }
  activeKey.value = key
}

watch(
  () => [route.path, route.query.tab],
  () => {
    if (route.path === '/login') return
    const def = tabDefaults[route.path]
    if (def && !route.query.tab) {
      router.replace({ path: route.path, query: { tab: def } })
      return
    }
    const q = def ? { tab: route.query.tab || def } : {}
    ensureTab(route.path, q)
  },
  { immediate: true }
)

function activateTab(t) {
  // 顶部页签切换：不 bump，走 keep-alive 缓存
  router.push({ path: t.path, query: t.query })
}
function closeTab(t) {
  const idx = openTabs.value.findIndex(x => x.key === t.key)
  if (idx < 0) return
  const wasActive = activeKey.value === t.key
  openTabs.value.splice(idx, 1)
  delete viewEpoch[t.key]
  if (!openTabs.value.length) {
    const home = defaultHomeTab()
    ensureTab(home.path, home.query)
    router.push({ path: home.path, query: home.query })
    return
  }
  if (wasActive) {
    const next = openTabs.value[Math.max(0, idx - 1)]
    activateTab(next)
  }
}
function refreshCurrent() {
  bumpView(route.path, route.query)
}

function isDeviceLedgerRoute() {
  return route.path === '/md' && (route.query.tab || '') === 'devices'
}
function isActive(item) {
  if (item.path === '/supply') return supplyPaths.includes(route.path)
  if (item.path === '/dept-mgmt') return deptPaths.includes(route.path)
  if (item.path === '/device-mgmt') return isDeviceLedgerRoute()
  if (item.path === '/md') {
    if (isDeviceLedgerRoute()) return false
    return route.path === '/md' || route.path.startsWith('/md/')
  }
  if (item.groups) return route.path === item.path || route.path.startsWith(item.path + '/')
  return route.path === item.path || route.path.startsWith(item.path + '/')
}
function isSubActive(parent, sub) {
  const path = sub.path || parent?.path
  if (!path || route.path !== path) return false
  if (sub.tab) {
    const def = tabDefaults[path] || ''
    return (route.query.tab || def) === sub.tab
  }
  return true
}

function placeFlyout(el) {
  const rect = el.getBoundingClientRect()
  flyStyle.value = {
    top: `${Math.max(72, rect.top - 8)}px`,
    left: `${rect.right + 8}px`
  }
}

function onEnter(item) {
  clearTimeout(leaveTimer)
  if (!item.groups) {
    flyKey.value = null
    return
  }
  flyKey.value = item.path
  nextTick(() => {
    const rows = document.querySelectorAll('.nav-row')
    const idx = menus.value.findIndex(m => m.path === item.path)
    const row = rows[idx]
    if (row) placeFlyout(row)
  })
}
function onFlyEnter() {
  clearTimeout(leaveTimer)
}
function onLeave() {
  clearTimeout(leaveTimer)
  leaveTimer = setTimeout(() => { flyKey.value = null }, 160)
}

function onClickMain(item) {
  // 有子菜单：点击只展开飞出菜单，不直接打开页面
  if (item.groups?.length) {
    clearTimeout(leaveTimer)
    if (flyKey.value === item.path) {
      flyKey.value = null
      return
    }
    flyKey.value = item.path
    nextTick(() => {
      const rows = document.querySelectorAll('.nav-row')
      const idx = menus.value.findIndex(m => m.path === item.path)
      const row = rows[idx]
      if (row) placeFlyout(row)
    })
    return
  }
  flyKey.value = null
  // 左侧菜单打开：强制刷新该页
  bumpView(item.path, {})
  router.push(item.path)
}

function goSub(parent, sub) {
  flyKey.value = null
  const path = sub.path || parent.path
  const query = sub.tab ? { tab: sub.tab } : {}
  // 左侧菜单树打开：强制刷新该页
  bumpView(path, query)
  router.push({ path, query })
}

function onUserCommand(cmd) {
  if (cmd === 'theme') openThemeDialog()
  else if (cmd === 'logout') logout()
}
function logout() {
  const keepTheme = localStorage.getItem('cssd_theme')
  const keepAside = localStorage.getItem('cssd_aside_collapsed')
  localStorage.clear()
  if (keepTheme) localStorage.setItem('cssd_theme', keepTheme)
  if (keepAside) localStorage.setItem('cssd_aside_collapsed', keepAside)
  router.push('/login')
}
</script>
<style scoped>
.shell { height: 100%; }
.work {
  min-width: 0;
  height: 100%;
  overflow: hidden;
}

.aside {
  position: relative;
  z-index: 20;
  display: flex;
  flex-direction: column;
  background: linear-gradient(180deg, var(--aside-from) 0%, var(--aside-mid) 45%, var(--aside-to) 100%);
  border-right: 1px solid color-mix(in srgb, var(--brand-dark) 10%, transparent);
  box-shadow: inset -1px 0 0 rgba(255, 255, 255, 0.5);
  transition: width 0.2s ease, background 0.25s ease;
  overflow: hidden;
}

.logo {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 64px;
  padding: 0 16px 0 18px;
  box-sizing: border-box;
}
.aside.collapsed .logo {
  justify-content: center;
  padding: 0;
}
.logo-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  line-height: 0;
  border-radius: 50%;
  overflow: hidden;
}
.logo-img {
  display: block;
  width: 28px;
  height: 28px;
  object-fit: cover;
}
.logo-text {
  font-family: "Segoe UI Semibold", "PingFang SC", "Microsoft YaHei", sans-serif;
  font-weight: 650;
  font-size: 15px;
  letter-spacing: 0.02em;
  line-height: 28px;
  color: var(--brand-dark);
  white-space: nowrap;
}

.nav {
  flex: 1;
  padding: 4px 10px 16px;
  overflow-y: auto;
  overflow-x: hidden;
}
.aside.collapsed .nav { padding: 4px 8px 16px; }

.nav-row { margin-bottom: 2px; }

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 42px;
  padding: 0 12px;
  border-radius: 10px;
  color: var(--ink);
  text-decoration: none;
  font-size: 18px;
  font-weight: 700;
  line-height: 1;
  box-sizing: border-box;
  transition: background 0.18s ease, color 0.18s ease, box-shadow 0.18s ease;
}
.aside.collapsed .nav-item {
  justify-content: center;
  padding: 0;
  gap: 0;
}

/* 固定图标槽：所有菜单图标同一竖线，文字同一起点 */
.nav-ico {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  flex-shrink: 0;
}
.nav-item :deep(.el-icon) {
  display: block;
  width: 18px;
  height: 18px;
  color: var(--muted);
  transition: color 0.18s ease;
}
.nav-item :deep(.el-icon svg) {
  display: block;
  width: 18px;
  height: 18px;
}

.nav-label {
  flex: 1;
  min-width: 0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  line-height: 22px;
}
.aside.collapsed .nav-label { display: none; }

.nav-item:hover,
.nav-item.open {
  background: #fff;
  color: var(--brand);
  box-shadow: 0 4px 14px color-mix(in srgb, var(--brand-dark) 12%, transparent);
}
.nav-item:hover :deep(.el-icon),
.nav-item.open :deep(.el-icon) { color: var(--brand); }

.nav-item.active {
  background: #fff;
  color: var(--brand);
  box-shadow: 0 4px 14px color-mix(in srgb, var(--brand-dark) 12%, transparent), 0 1px 2px color-mix(in srgb, var(--brand-dark) 6%, transparent);
}
.nav-item.active :deep(.el-icon) { color: var(--brand); }

.hdr {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  height: 52px;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid #e4ecee;
  padding-left: 8px;
}
.aside-toggle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 36px;
  margin: 0;
  padding: 0;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #5a7380;
  cursor: pointer;
  flex-shrink: 0;
  transition: background 0.15s ease, color 0.15s ease;
}
.aside-toggle:hover {
  background: var(--brand-soft);
  color: var(--brand);
}
.hdr-org-unit {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  margin-left: 8px;
  flex-shrink: 0;
  max-width: min(620px, 60vw);
}
.hdr-org-label {
  font-size: 13px;
  color: #5a7380;
  white-space: nowrap;
}
.hdr-org-select {
  max-width: min(560px, 55vw);
  flex-shrink: 1;
}
.hdr-org-select :deep(.el-select__wrapper) {
  min-height: 28px;
  width: 100%;
  padding: 0 4px 0 0;
  border: none !important;
  box-shadow: none !important;
  background: transparent !important;
  cursor: pointer;
}
.hdr-org-select :deep(.el-select__wrapper.is-focused),
.hdr-org-select :deep(.el-select__wrapper.is-hovering:not(.is-focused)) {
  border: none !important;
  box-shadow: none !important;
  background: transparent !important;
}
.hdr-org-select :deep(.el-select__selection) {
  flex-wrap: nowrap;
  overflow: visible;
}
.hdr-org-select :deep(.el-select__selected-item),
.hdr-org-select :deep(.el-select__placeholder) {
  font-size: 13px;
  color: #3d5560;
  font-weight: 500;
  overflow: visible;
  text-overflow: clip;
  white-space: nowrap;
}
.hdr-org-select :deep(.el-select__caret) {
  color: #5a7380;
  flex-shrink: 0;
}
.hdr-spacer { flex: 1; }
.hdr-user {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  margin-right: 8px;
}
.user-trigger {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin: 0;
  padding: 6px 8px 6px 10px;
  border: none;
  border-radius: 8px;
  background: transparent;
  cursor: pointer;
  color: #3d5560;
  transition: background 0.15s ease, color 0.15s ease;
}
.user-trigger:hover {
  background: var(--brand-soft);
  color: var(--brand);
}
.user { font-size: 14px; }
.user-caret { color: #8aa0aa; }
.user-trigger:hover .user-caret { color: var(--brand); }

.about-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 32px;
  height: 32px;
  margin: 0;
  padding: 0;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: #8aa0aa;
  cursor: pointer;
  transition: background 0.15s ease, color 0.15s ease;
}
.about-btn :deep(.el-icon) {
  transform: rotate(90deg);
}
.about-btn:hover {
  background: var(--brand-soft);
  color: var(--brand);
}

.about-panel { padding: 2px 2px 4px; }
.about-title {
  font-size: 14px;
  font-weight: 650;
  color: var(--brand-dark);
  margin-bottom: 10px;
}
.about-dl { margin: 0; }
.about-row {
  display: flex;
  align-items: baseline;
  gap: 12px;
  padding: 5px 0;
  border-bottom: 1px solid #eef3f4;
  font-size: 13px;
}
.about-row:last-child { border-bottom: none; }
.about-row dt {
  width: 84px;
  flex-shrink: 0;
  margin: 0;
  color: #8aa0aa;
  font-weight: 400;
}
.about-row dd {
  margin: 0;
  color: #3d5560;
  word-break: break-all;
}
.about-status.ok { color: var(--brand); font-weight: 600; }
.about-status.bad { color: #c45656; font-weight: 600; }

.theme-hint {
  margin: 0 0 14px;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.5;
}
.theme-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}
.theme-card {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  margin: 0;
  padding: 12px;
  border: 1px solid #e4ecee;
  border-radius: 12px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}
.theme-card:hover {
  border-color: color-mix(in srgb, var(--brand) 45%, #e4ecee);
  box-shadow: 0 4px 14px color-mix(in srgb, var(--brand-dark) 10%, transparent);
}
.theme-card.active {
  border-color: var(--brand);
  box-shadow: 0 0 0 1px var(--brand), 0 4px 14px color-mix(in srgb, var(--brand-dark) 12%, transparent);
}
.theme-swatch {
  width: 40px;
  height: 40px;
  border-radius: 10px;
  flex-shrink: 0;
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.25);
}
.theme-meta { flex: 1; min-width: 0; }
.theme-name {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
  font-weight: 600;
  color: var(--ink);
}
.theme-default {
  font-style: normal;
  font-size: 11px;
  font-weight: 600;
  color: var(--brand);
  background: var(--brand-soft);
  padding: 1px 6px;
  border-radius: 999px;
}
.theme-desc {
  display: block;
  margin-top: 2px;
  font-size: 12px;
  color: var(--muted);
}
.theme-check { color: var(--brand); flex-shrink: 0; }

/* 页签栏：无底线、非边框；选中页签白底贴合下方内容区 */
.tabbar {
  display: flex;
  align-items: flex-end;
  height: 36px;
  /* 比左侧菜单树更淡，拉开色差 */
  background: color-mix(in srgb, var(--brand-soft) 38%, #ffffff);
  border: none;
  border-bottom: none;
  padding: 4px 8px 0 4px;
  gap: 2px;
  box-sizing: border-box;
}
.tab-home {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 36px;
  height: 32px;
  flex-shrink: 0;
  border: none;
  background: transparent;
  color: var(--muted);
  cursor: pointer;
  border-radius: 6px 6px 0 0;
  margin: 0 2px;
}
.tab-home:hover { color: var(--brand); background: rgba(255, 255, 255, 0.55); }

.tab-scroll {
  display: flex;
  align-items: flex-end;
  flex: 1;
  min-width: 0;
  overflow-x: auto;
  gap: 2px;
}
.tab-scroll::-webkit-scrollbar { height: 0; }

.work-tab {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 14px;
  color: var(--muted);
  font-size: 15px;
  cursor: pointer;
  white-space: nowrap;
  user-select: none;
  border: none;
  border-radius: 6px 6px 0 0;
  background: transparent;
  box-sizing: border-box;
  transition: background 0.15s ease, color 0.15s ease;
}
.work-tab:hover { color: var(--brand); background: rgba(255, 255, 255, 0.45); }
.work-tab.active {
  background: #fff;
  color: var(--brand);
  font-weight: 600;
  box-shadow: none;
}
.work-tab-close {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: #8aa0aa;
  cursor: pointer;
  padding: 0;
}
.work-tab-close:hover {
  background: color-mix(in srgb, var(--brand) 12%, #fff);
  color: var(--brand);
}

.main {
  position: relative;
  flex: 1;
  min-height: 0;
  overflow: hidden;
  background: #fff;
  padding: 0;
}
</style>

<style>
.flyout {
  position: fixed;
  z-index: 3000;
  display: flex;
  align-items: flex-start;
  gap: 48px;
  width: max-content;
  min-width: 0;
  max-width: min(1180px, calc(100vw - 220px));
  flex-wrap: wrap;
  padding: 20px 24px 22px;
  background: #fff;
  border-radius: 12px;
  box-shadow:
    0 12px 40px color-mix(in srgb, var(--brand-dark) 16%, transparent),
    0 2px 8px color-mix(in srgb, var(--brand-dark) 8%, transparent);
  border: 1px solid color-mix(in srgb, var(--brand-dark) 8%, transparent);
}
.fly-col {
  min-width: max-content;
  flex: 0 0 auto;
}
.fly-head {
  display: flex;
  align-items: center;
  gap: 6px;
  padding-bottom: 10px;
  margin-bottom: 8px;
  border-bottom: 1px solid #e8eef0;
  color: var(--brand-dark);
  font-weight: 650;
  font-size: 16px;
}
.fly-head .el-icon { color: var(--brand); }
.fly-link {
  display: block;
  padding: 8px 6px;
  color: #4a6270;
  font-size: 15px;
  font-weight: 500;
  text-decoration: none;
  white-space: nowrap;
  border-radius: 6px;
  transform-origin: left center;
  transition: background 0.15s ease, color 0.15s ease, font-size 0.15s ease, transform 0.15s ease, font-weight 0.15s ease;
}
.fly-link:hover {
  background: var(--brand-soft);
  color: var(--brand);
  font-size: 17px;
  font-weight: 700;
  transform: scale(1.06);
}
.fly-link.active {
  color: var(--brand);
  font-weight: 600;
  background: var(--brand-soft);
}

/* 账号下拉：图标 + 文案，分隔线 */
.user-menu.el-dropdown-menu {
  min-width: 188px;
  padding: 8px;
  border-radius: 12px;
  border: 1px solid color-mix(in srgb, var(--brand-dark) 8%, transparent);
  box-shadow:
    0 12px 32px color-mix(in srgb, var(--brand-dark) 14%, transparent),
    0 2px 8px color-mix(in srgb, var(--brand-dark) 6%, transparent);
}
.user-menu .el-dropdown-menu__item {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 40px;
  padding: 0 12px;
  margin: 0;
  border-radius: 8px;
  line-height: 1;
  color: #3d5560;
  font-size: 14px;
}
.user-menu .el-dropdown-menu__item .el-icon {
  margin: 0;
  font-size: 16px;
  color: #5a7380;
}
.user-menu .el-dropdown-menu__item:not(.is-disabled):hover {
  background: var(--brand-soft);
  color: var(--brand);
}
.user-menu .el-dropdown-menu__item:not(.is-disabled):hover .el-icon {
  color: var(--brand);
}
.user-menu .el-dropdown-menu__item--divided {
  margin-top: 8px;
  border-top: 1px solid #e8eef0;
}
.user-menu .el-dropdown-menu__item--divided::before {
  display: none;
}
</style>
