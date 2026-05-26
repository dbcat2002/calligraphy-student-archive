<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useEmployeeStore } from '@/stores/employee'

const router = useRouter()
const employeeStore = useEmployeeStore()
const username = ref('admin')
const password = ref('admin@2026')
const loading = ref(false)

async function handleLogin() {
  if (!username.value || !password.value) return
  loading.value = true
  try {
    await employeeStore.login(username.value, password.value)
    router.push('/dashboard')
  } catch {
    // error already shown by request interceptor
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="login-wrap">
    <div class="login-card">
      <div style="text-align:center;margin-bottom:32px">
        <div style="width:56px;height:56px;border-radius:14px;background:linear-gradient(135deg,#6366f1,#8b5cf6);display:inline-flex;align-items:center;justify-content:center;color:#fff;font-weight:700;font-size:28px;margin-bottom:16px">墨</div>
        <h1 style="font-size:22px;font-weight:700;color:var(--gray-900);margin-bottom:4px">学员档案系统</h1>
        <p style="color:var(--gray-500);font-size:13px">中老年硬笔书法 · 登录</p>
      </div>

      <div class="form-row">
        <label class="label">账号</label>
        <input v-model="username" class="input" placeholder="请输入账号" @keyup.enter="handleLogin" />
      </div>
      <div class="form-row">
        <label class="label">密码</label>
        <input v-model="password" type="password" class="input" placeholder="请输入密码" @keyup.enter="handleLogin" />
      </div>

      <div style="display:flex;align-items:center;justify-content:space-between;margin-bottom:20px">
        <label class="checkbox">
          <input type="checkbox" checked /> <span style="font-size:13px;color:var(--gray-600)">记住我</span>
        </label>
        <a href="#" style="font-size:13px">忘记密码？</a>
      </div>

      <button
        class="btn btn-primary btn-lg"
        style="width:100%;justify-content:center"
        :disabled="loading"
        @click="handleLogin"
      >
        {{ loading ? '登录中...' : '登 录' }}
      </button>

      <div style="text-align:center;margin-top:20px;font-size:12px;color:var(--gray-400)">
        默认账号 admin / admin@2026
      </div>
    </div>
  </div>
</template>
