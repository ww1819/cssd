<template>
  <div class="login-wrap">
    <div class="login-card">
      <div class="login-logo" aria-hidden="true">
        <svg viewBox="0 0 88 88" width="72" height="72">
          <path
            class="logo-tube"
            d="M18 28c8-14 28-18 40-8 6 5 10 14 8 24"
            fill="none"
            stroke="#5b9bd5"
            stroke-width="3.2"
            stroke-linecap="round"
          />
          <path
            class="logo-tube"
            d="M62 22c10 4 16 16 12 28-3 10-12 16-22 16"
            fill="none"
            stroke="#7eb6e8"
            stroke-width="2.4"
            stroke-linecap="round"
            opacity="0.7"
          />
          <path
            class="logo-shield"
            d="M44 14c10 6 22 8 28 10v22c0 16-12 28-28 34C28 74 16 62 16 46V24c6-2 18-4 28-10z"
            fill="none"
            stroke="#3ec6b0"
            stroke-width="3.5"
            stroke-linejoin="round"
          />
          <path
            class="logo-drop"
            d="M44 30c0 0-10 14-10 22a10 10 0 0 0 20 0c0-8-10-22-10-22z"
            fill="#4a90e2"
          />
        </svg>
      </div>

      <h2 class="login-title">消毒供应追溯系统软件</h2>
      <p class="login-sub">院感控制 · 流程追溯 · 质量监测</p>

      <form class="login-form" @submit.prevent="go">
        <label class="field">
          <span class="field-label">账号</span>
          <input v-model="staffNo" class="field-input" type="text" autocomplete="username" />
          <el-icon class="field-icon" :size="20"><User /></el-icon>
        </label>
        <label class="field">
          <span class="field-label">密码</span>
          <input v-model="password" class="field-input" type="password" autocomplete="current-password" />
          <el-icon class="field-icon" :size="20"><Lock /></el-icon>
        </label>
        <button class="login-btn" type="submit" :disabled="loading">
          {{ loading ? '登录中…' : '登录' }}
        </button>
      </form>

      <p class="login-foot">忘记密码？联系系统管理员</p>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { User, Lock } from '@element-plus/icons-vue'
import http from '../api'
import { ElMessage } from 'element-plus'

const router = useRouter()
const staffNo = ref('')
const password = ref('')
const loading = ref(false)

async function go() {
  if (!staffNo.value.trim() || !password.value) {
    ElMessage.warning('请输入账号和密码')
    return
  }
  loading.value = true
  try {
    const res = await http.post('/auth/login', { staffNo: staffNo.value, password: password.value })
    const staff = { ...(res.data.staff || {}) }
    if (String(staff.staffNo || '').toLowerCase() === 'admin') {
      delete staff.orgId
      delete staff.orgCode
    } else if (!staff.orgId && !staff.orgCode && staff.staffNo) {
      const m = String(staff.staffNo).match(/^cssd_(\d+)$/i)
      if (m) staff.orgCode = m[1]
    }
    localStorage.setItem('cssd_token', res.data.token)
    localStorage.setItem('cssd_staff', JSON.stringify(staff))
    localStorage.setItem('cssd_menus', JSON.stringify(res.data.menus || []))
    const menuAuth = res.data.menuAuth
    if (Array.isArray(menuAuth)) {
      localStorage.setItem('cssd_menu_auth', JSON.stringify(menuAuth))
    } else {
      localStorage.removeItem('cssd_menu_auth')
    }
    ElMessage.success('登录成功')
    let home = '/station'
    if (Array.isArray(menuAuth) && menuAuth.length) {
      if (menuAuth.includes('station')) home = '/station'
      else if (menuAuth.includes('md') || menuAuth.some((k) => String(k).startsWith('md-'))) home = '/md'
      else if (menuAuth.includes('supply') || menuAuth.some((k) => ['recycle', 'wash', 'pack', 'ster', 'bypass'].some((p) => String(k).startsWith(p)))) home = '/recycle'
      else if (menuAuth.includes('dept-mgmt') || menuAuth.includes('clinical') || menuAuth.includes('dept-item-apply')) home = '/clinical'
      else if (menuAuth.includes('trace')) home = '/trace'
      else if (menuAuth.includes('alerts')) home = '/alerts'
      else if (menuAuth.includes('adverse') || menuAuth.includes('adverse-register')) home = '/adverse/register'
      else if (menuAuth.includes('adverse-approve')) home = '/adverse/approve'
      else if (menuAuth.includes('adverse-ledger')) home = '/adverse/ledger'
      else if (menuAuth.includes('cost') || menuAuth.includes('cost-pack')) home = '/cost/pack'
      else if (menuAuth.includes('cost-charge')) home = '/cost/charge'
      else if (menuAuth.includes('cost-workload')) home = '/cost/workload'
      else if (menuAuth.includes('cost-report')) home = '/cost/report'
      else if (menuAuth.includes('cost-ledger')) home = '/cost/ledger'
      else if (menuAuth.includes('report')) home = '/report'
    }
    router.push(home)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrap {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: url('/home-banner.png') center center / cover no-repeat;
}

.login-card {
  width: 400px;
  padding: 36px 42px 28px;
  border-radius: 18px;
  background: #fff;
  box-shadow: 0 12px 40px rgba(8, 40, 70, 0.22);
  text-align: center;
  box-sizing: border-box;
}

.login-logo {
  display: flex;
  justify-content: center;
  margin-bottom: 10px;
}

.login-title {
  margin: 0;
  font-size: 22px;
  font-weight: 700;
  color: #2f3640;
  letter-spacing: 0.5px;
  line-height: 1.35;
}

.login-sub {
  margin: 8px 0 28px;
  font-size: 13px;
  color: #9aa3ad;
  letter-spacing: 0.5px;
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.field {
  display: grid;
  grid-template-columns: 42px 1fr 28px;
  align-items: center;
  column-gap: 8px;
  padding: 6px 2px 10px;
  border-bottom: 1px solid #d8dee6;
  cursor: text;
}

.field:focus-within {
  border-bottom-color: #4a90e2;
}

.field-label {
  font-size: 15px;
  color: #6b7280;
  text-align: left;
  user-select: none;
}

.field-input {
  width: 100%;
  border: 0;
  outline: none;
  background: transparent;
  font-size: 15px;
  color: #303133;
  line-height: 24px;
  padding: 0;
  min-width: 0;
}

.field-icon {
  color: #4a90e2;
  justify-self: end;
}

.login-btn {
  margin-top: 18px;
  width: 100%;
  height: 46px;
  border: 0;
  border-radius: 999px;
  color: #fff;
  font-size: 17px;
  font-weight: 600;
  letter-spacing: 4px;
  cursor: pointer;
  background: linear-gradient(90deg, #5aa6f0 0%, #4a90e2 55%, #3f82d6 100%);
  box-shadow: 0 8px 18px rgba(74, 144, 226, 0.35);
  transition: filter 0.15s ease, transform 0.15s ease;
}

.login-btn:hover:not(:disabled) {
  filter: brightness(1.05);
}

.login-btn:active:not(:disabled) {
  transform: translateY(1px);
}

.login-btn:disabled {
  opacity: 0.7;
  cursor: wait;
}

.login-foot {
  margin: 22px 0 0;
  font-size: 13px;
  color: #6b7280;
}
</style>
