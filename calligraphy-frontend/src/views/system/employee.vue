<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getEmployeeList, createEmployee, updateEmployee, toggleEmployeeStatus, resetEmployeePassword, type EmployeeVO, type EmployeeQuery } from '@/api/system'
import { useEmployeeStore } from '@/stores/employee'

const store = useEmployeeStore()

const loading = ref(false)
const list = ref<EmployeeVO[]>([])
const total = ref(0)
const query = ref<EmployeeQuery>({ pageNum: 1, pageSize: 20 })

// Filter defaults
const keyword = ref('')
const filterTeamId = ref<number | undefined>()
const filterRoleId = ref<number | undefined>()
const filterStatus = ref<number | undefined>()

// Roles/teams for dropdown (from seed data)
const roleOptions = [
  { value: 1, label: '管理员' },
  { value: 2, label: '训练营主管' },
  { value: 3, label: '训练营班主任' },
  { value: 4, label: '陪伴营主管' },
  { value: 5, label: '陪伴营班主任' },
  { value: 6, label: '会员服务主管' },
  { value: 7, label: '会员服务班主任' }
]
const teamOptions = [
  { value: 1, label: '训练营' },
  { value: 2, label: '陪伴营' },
  { value: 3, label: '会员服务' }
]

// Dialog
const dialogVisible = ref(false)
const dialogTitle = ref('新增员工')
const editingId = ref<number | null>(null)
const form = ref({
  username: '',
  realName: '',
  phone: '',
  email: '',
  teamId: null as number | null,
  primaryRoleId: null as number | null,
  remark: ''
})

async function fetchData() {
  loading.value = true
  try {
    const data: any = await getEmployeeList({
      ...query.value,
      keyword: keyword.value || undefined,
      teamId: filterTeamId.value,
      primaryRoleId: filterRoleId.value,
      status: filterStatus.value
    })
    list.value = data.records || []
    total.value = data.total || 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.value.pageNum = 1
  fetchData()
}

function handleReset() {
  keyword.value = ''
  filterTeamId.value = undefined
  filterRoleId.value = undefined
  filterStatus.value = undefined
  query.value.pageNum = 1
  fetchData()
}

function handlePageChange(page: number) {
  query.value.pageNum = page
  fetchData()
}

function openCreate() {
  editingId.value = null
  dialogTitle.value = '新增员工'
  form.value = { username: '', realName: '', phone: '', email: '', teamId: null, primaryRoleId: null, remark: '' }
  dialogVisible.value = true
}

function openEdit(row: EmployeeVO) {
  editingId.value = row.id
  dialogTitle.value = '编辑员工'
  form.value = {
    username: row.username,
    realName: row.realName,
    phone: row.phone || '',
    email: row.email || '',
    teamId: row.teamId,
    primaryRoleId: row.primaryRoleId,
    remark: row.remark || ''
  }
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!form.value.realName) { ElMessage.warning('请填写姓名'); return }
  if (!editingId.value && !form.value.username) { ElMessage.warning('请填写账号'); return }
  if (!form.value.teamId) { ElMessage.warning('请选择团队'); return }
  if (!form.value.primaryRoleId) { ElMessage.warning('请选择角色'); return }

  try {
    if (editingId.value) {
      await updateEmployee(editingId.value, {
        realName: form.value.realName,
        phone: form.value.phone || undefined,
        email: form.value.email || undefined,
        teamId: form.value.teamId || undefined,
        primaryRoleId: form.value.primaryRoleId || undefined,
        remark: form.value.remark || undefined
      })
      ElMessage.success('更新成功')
    } else {
      await createEmployee({
        username: form.value.username,
        realName: form.value.realName,
        phone: form.value.phone || undefined,
        email: form.value.email || undefined,
        teamId: form.value.teamId!,
        primaryRoleId: form.value.primaryRoleId!,
        remark: form.value.remark || undefined
      })
      ElMessage.success('创建成功，默认密码 123456')
    }
    dialogVisible.value = false
    fetchData()
  } catch {}
}

async function handleToggleStatus(row: EmployeeVO) {
  const newStatus = row.status === 1 ? 0 : 1
  const action = newStatus === 0 ? '禁用' : '恢复'
  try {
    await ElMessageBox.confirm(`确定${action}员工 ${row.realName}？`, '提示', { type: 'warning' })
    await toggleEmployeeStatus(row.id, newStatus)
    ElMessage.success(`${action}成功`)
    fetchData()
  } catch {}
}

async function handleResetPassword(row: EmployeeVO) {
  try {
    await ElMessageBox.confirm(`确定重置 ${row.realName} 的密码为 123456？`, '提示', { type: 'warning' })
    await resetEmployeePassword(row.id)
    ElMessage.success('密码已重置为 123456')
  } catch {}
}

function getRoleTagType(roleName: string) {
  if (roleName.includes('管理员')) return 'tag-info'
  if (roleName.includes('主管')) return 'tag-purple'
  return 'tag-success'
}

function formatLoginTime(row: EmployeeVO) {
  if (!row.lastLoginAt) return '—'
  const d = row.lastLoginAt.replace('T', ' ').substring(0, 16)
  return row.lastLoginIp ? `${d} · ${row.lastLoginIp}` : d
}

onMounted(fetchData)
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">👤 员工管理</div>
      <div class="page-subtitle">系统员工 · 数据库表 sys_employee</div>
    </div>
    <button v-perm="'employee:create'" class="btn btn-primary" @click="openCreate">➕ 新增员工</button>
  </div>

  <div class="filter-bar">
    <div><label class="label">关键词</label><input v-model="keyword" class="input" placeholder="账号 / 姓名 / 手机号" @keyup.enter="handleSearch" /></div>
    <div><label class="label">所属团队</label>
      <select v-model="filterTeamId" class="select">
        <option :value="undefined">全部</option>
        <option v-for="t in teamOptions" :key="t.value" :value="t.value">{{ t.label }}</option>
      </select>
    </div>
    <div><label class="label">主角色</label>
      <select v-model="filterRoleId" class="select">
        <option :value="undefined">全部</option>
        <option v-for="r in roleOptions" :key="r.value" :value="r.value">{{ r.label }}</option>
      </select>
    </div>
    <div><label class="label">状态</label>
      <select v-model="filterStatus" class="select">
        <option :value="undefined">全部</option>
        <option :value="1">启用</option>
        <option :value="0">禁用</option>
      </select>
    </div>
    <div class="filter-actions">
      <button class="btn btn-default" @click="handleReset">重置</button>
      <button class="btn btn-primary" @click="handleSearch">🔍 查询</button>
    </div>
  </div>

  <table class="table">
    <thead>
      <tr><th>账号</th><th>姓名</th><th>主角色</th><th>所属团队</th><th>当前主管</th><th>名下学员</th><th>状态</th><th>最近登录</th><th>操作</th></tr>
    </thead>
    <tbody>
      <tr v-for="row in list" :key="row.id" :style="row.status === 0 ? 'opacity:.6' : ''">
        <td><b>{{ row.username }}</b></td>
        <td>{{ row.realName }}</td>
        <td><span :class="['tag', getRoleTagType(row.primaryRoleName)]">{{ row.primaryRoleName }}</span></td>
        <td>{{ row.teamName || '—' }}</td>
        <td>{{ row.currentSupervisorName || '—' }}</td>
        <td>{{ row.currentStudentCount ?? '—' }}</td>
        <td><span :class="['tag', row.status === 1 ? 'tag-success' : 'tag-danger']">{{ row.status === 1 ? '启用' : '已禁用' }}</span></td>
        <td>{{ formatLoginTime(row) }}</td>
        <td class="table-actions">
          <button @click="openEdit(row)">编辑</button>
          <button v-if="row.status === 1" class="danger" v-perm="'employee:disable'" @click="handleToggleStatus(row)">禁用</button>
          <button v-if="row.status === 0" v-perm="'employee:disable'" @click="handleToggleStatus(row)">恢复</button>
          <button v-perm="'employee:disable'" @click="handleResetPassword(row)">重置密码</button>
        </td>
      </tr>
      <tr v-if="!loading && list.length === 0">
        <td colspan="9" style="text-align:center;padding:40px;color:var(--gray-400)">暂无数据</td>
      </tr>
    </tbody>
  </table>

  <div class="pagination" v-if="total > query.pageSize">
    <span>共 {{ total }} 条</span>
    <div class="page-list">
      <span
        v-for="p in Math.ceil(total / query.pageSize)"
        :key="p"
        :class="['page-item', { active: query.pageNum === p }]"
        @click="handlePageChange(p)"
      >{{ p }}</span>
    </div>
  </div>

  <!-- 新增/编辑弹窗 -->
  <el-dialog v-model="dialogVisible" :title="dialogTitle" width="520px" :close-on-click-modal="false">
    <div class="form-row">
      <label class="label">账号 <span class="required">*</span></label>
      <input v-model="form.username" class="input" placeholder="请输入账号" :disabled="!!editingId" />
    </div>
    <div class="form-row">
      <label class="label">姓名 <span class="required">*</span></label>
      <input v-model="form.realName" class="input" placeholder="请输入姓名" />
    </div>
    <div class="form-grid">
      <div class="form-row">
        <label class="label">手机号</label>
        <input v-model="form.phone" class="input" placeholder="手机号" />
      </div>
      <div class="form-row">
        <label class="label">邮箱</label>
        <input v-model="form.email" class="input" placeholder="邮箱" />
      </div>
    </div>
    <div class="form-grid">
      <div class="form-row">
        <label class="label">所属团队 <span class="required">*</span></label>
        <select v-model="form.teamId" class="select">
          <option :value="null" disabled>请选择</option>
          <option v-for="t in teamOptions" :key="t.value" :value="t.value">{{ t.label }}</option>
        </select>
      </div>
      <div class="form-row">
        <label class="label">主角色 <span class="required">*</span></label>
        <select v-model="form.primaryRoleId" class="select">
          <option :value="null" disabled>请选择</option>
          <option v-for="r in roleOptions" :key="r.value" :value="r.value">{{ r.label }}</option>
        </select>
      </div>
    </div>
    <div class="form-row">
      <label class="label">备注</label>
      <textarea v-model="form.remark" class="textarea" placeholder="备注信息" />
    </div>
    <template #footer>
      <button class="btn btn-default" @click="dialogVisible = false">取消</button>
      <button class="btn btn-primary" @click="handleSubmit">确定</button>
    </template>
  </el-dialog>
</template>
