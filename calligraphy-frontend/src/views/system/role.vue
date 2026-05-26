<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getRoleList, createRole, updateRole, deleteRole, type RoleVO } from '@/api/system'

const loading = ref(false)
const list = ref<RoleVO[]>([])

// Dialog
const dialogVisible = ref(false)
const dialogTitle = ref('新增角色')
const editingId = ref<number | null>(null)
const form = ref({ roleCode: '', roleName: '', description: '', sortOrder: 0 })

async function fetchData() {
  loading.value = true
  try {
    const data: any = await getRoleList()
    list.value = data || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  dialogTitle.value = '新增角色'
  form.value = { roleCode: '', roleName: '', description: '', sortOrder: 0 }
  dialogVisible.value = true
}

function openEdit(row: RoleVO) {
  editingId.value = row.id
  dialogTitle.value = '编辑角色'
  form.value = {
    roleCode: row.roleCode,
    roleName: row.roleName,
    description: row.description || '',
    sortOrder: row.sortOrder || 0
  }
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!editingId.value && !form.value.roleCode) { ElMessage.warning('请填写角色编码'); return }
  if (!form.value.roleName) { ElMessage.warning('请填写角色名'); return }

  try {
    if (editingId.value) {
      await updateRole(editingId.value, {
        roleName: form.value.roleName,
        description: form.value.description || undefined,
        sortOrder: form.value.sortOrder
      })
      ElMessage.success('更新成功')
    } else {
      await createRole({
        roleCode: form.value.roleCode,
        roleName: form.value.roleName,
        description: form.value.description || undefined,
        sortOrder: form.value.sortOrder
      })
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    fetchData()
  } catch {}
}

async function handleDelete(row: RoleVO) {
  if (row.isBuiltin === 1) {
    ElMessage.warning('内置角色不可删除')
    return
  }
  try {
    await ElMessageBox.confirm(`确定删除角色 ${row.roleName}？`, '提示', { type: 'warning' })
    await deleteRole(row.id)
    ElMessage.success('删除成功')
    fetchData()
  } catch {}
}

onMounted(fetchData)
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">🎭 角色管理</div>
      <div class="page-subtitle">7 个内置角色（不可删除） + 自定义角色 · 数据库表 sys_role</div>
    </div>
    <button v-perm="'role:create'" class="btn btn-primary" @click="openCreate">➕ 新增角色</button>
  </div>

  <table class="table">
    <thead>
      <tr><th>角色编码</th><th>角色名</th><th>类型</th><th>说明</th><th>权限点数</th><th>关联用户</th><th>状态</th><th>操作</th></tr>
    </thead>
    <tbody>
      <tr v-for="row in list" :key="row.id">
        <td><code>{{ row.roleCode }}</code></td>
        <td><b>{{ row.roleName }}</b></td>
        <td><span :class="['tag', row.isBuiltin === 1 ? 'tag-warning' : 'tag-primary']">{{ row.isBuiltin === 1 ? '内置' : '自定义' }}</span></td>
        <td>{{ row.description || '—' }}</td>
        <td>{{ row.permCount }}</td>
        <td>{{ row.userCount }}</td>
        <td><span :class="['tag', row.status === 1 ? 'tag-success' : 'tag-danger']">{{ row.status === 1 ? '启用' : '禁用' }}</span></td>
        <td class="table-actions">
          <router-link v-perm="'permission:assign'" :to="`/system/permission?roleId=${row.id}`">分配权限</router-link>
          <button v-perm="'role:update'" @click="openEdit(row)">编辑</button>
          <button v-perm="'role:delete'" class="danger" @click="handleDelete(row)">删除</button>
        </td>
      </tr>
    </tbody>
  </table>

  <!-- 新增/编辑弹窗 -->
  <el-dialog v-model="dialogVisible" :title="dialogTitle" width="480px" :close-on-click-modal="false">
    <div class="form-row">
      <label class="label">角色编码 <span class="required">*</span></label>
      <input v-model="form.roleCode" class="input" placeholder="如 tc_teacher" :disabled="!!editingId" />
    </div>
    <div class="form-row">
      <label class="label">角色名 <span class="required">*</span></label>
      <input v-model="form.roleName" class="input" placeholder="如 训练营班主任" />
    </div>
    <div class="form-row">
      <label class="label">说明</label>
      <input v-model="form.description" class="input" placeholder="角色说明" />
    </div>
    <div class="form-row">
      <label class="label">排序</label>
      <input v-model.number="form.sortOrder" type="number" class="input" />
    </div>
    <template #footer>
      <button class="btn btn-default" @click="dialogVisible = false">取消</button>
      <button class="btn btn-primary" @click="handleSubmit">确定</button>
    </template>
  </el-dialog>
</template>
