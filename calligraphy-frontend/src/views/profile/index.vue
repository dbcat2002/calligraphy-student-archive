<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useEmployeeStore } from '@/stores/employee'
import { changePassword } from '@/api/auth'

const store = useEmployeeStore()

const showPasswordDialog = ref(false)
const oldPassword = ref('')
const newPassword = ref('')
const confirmPassword = ref('')

async function handleChangePassword() {
  if (!oldPassword.value) { ElMessage.warning('请输入旧密码'); return }
  if (!newPassword.value) { ElMessage.warning('请输入新密码'); return }
  if (newPassword.value !== confirmPassword.value) { ElMessage.warning('两次密码不一致'); return }
  if (newPassword.value.length < 6) { ElMessage.warning('密码至少6位'); return }

  try {
    await changePassword(oldPassword.value, newPassword.value)
    ElMessage.success('密码修改成功，请重新登录')
    showPasswordDialog.value = false
    oldPassword.value = ''
    newPassword.value = ''
    confirmPassword.value = ''
    // Logout after password change
    setTimeout(() => store.logout(), 1500)
  } catch {}
}
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">⚙️ 个人中心</div>
      <div class="page-subtitle">查看和修改个人信息</div>
    </div>
  </div>

  <div class="card" style="max-width:600px">
    <div class="card-header">
      <div class="card-title">基本信息</div>
      <button class="btn btn-default btn-sm" @click="showPasswordDialog = true">🔑 修改密码</button>
    </div>

    <div class="form-row">
      <label class="label">账号</label>
      <div style="padding:7px 0;color:var(--gray-700)">{{ store.employee?.username }}</div>
    </div>
    <div class="form-row">
      <label class="label">姓名</label>
      <div style="padding:7px 0;color:var(--gray-700)">{{ store.employee?.realName }}</div>
    </div>
    <div class="form-row">
      <label class="label">角色</label>
      <div style="padding:7px 0">
        <span v-for="code in store.employee?.roleCodes" :key="code" class="tag tag-primary" style="margin-right:4px">{{ code }}</span>
      </div>
    </div>
    <div class="form-row">
      <label class="label">权限点数</label>
      <div style="padding:7px 0;color:var(--gray-700)">{{ store.employee?.permissions?.length || 0 }}</div>
    </div>
  </div>

  <!-- 修改密码弹窗 -->
  <el-dialog v-model="showPasswordDialog" title="修改密码" width="400px" :close-on-click-modal="false">
    <div class="form-row">
      <label class="label">旧密码 <span class="required">*</span></label>
      <input v-model="oldPassword" type="password" class="input" placeholder="请输入旧密码" />
    </div>
    <div class="form-row">
      <label class="label">新密码 <span class="required">*</span></label>
      <input v-model="newPassword" type="password" class="input" placeholder="至少6位" />
    </div>
    <div class="form-row">
      <label class="label">确认密码 <span class="required">*</span></label>
      <input v-model="confirmPassword" type="password" class="input" placeholder="再次输入新密码" />
    </div>
    <template #footer>
      <button class="btn btn-default" @click="showPasswordDialog = false">取消</button>
      <button class="btn btn-primary" @click="handleChangePassword">确定</button>
    </template>
  </el-dialog>
</template>
