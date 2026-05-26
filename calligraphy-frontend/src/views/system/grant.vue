<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getGrantList, createGrant, revokeGrant,
  type DataGrantVO, type DataGrantQuery,
  getEmployeeList, getTeamList, type EmployeeVO, type TeamVO
} from '@/api/system'
import { useEmployeeStore } from '@/stores/employee'

const store = useEmployeeStore()

const loading = ref(false)
const list = ref<DataGrantVO[]>([])
const total = ref(0)
const query = ref<DataGrantQuery>({ pageNum: 1, pageSize: 20 })

// Filters
const filterGranteeName = ref('')
const filterTargetType = ref('')
const filterGrantType = ref('')
const filterStatus = ref('')

// Create dialog
const showDialog = ref(false)
const form = ref({
  granteeEmployeeId: undefined as number | undefined,
  targetType: 'student',
  targetId: undefined as number | undefined,
  grantType: 'read_only',
  validUntil: '',
  reason: ''
})

// Dropdown data
const employeeOptions = ref<EmployeeVO[]>([])
const teamOptions = ref<TeamVO[]>([])

async function fetchData() {
  loading.value = true
  try {
    const params: DataGrantQuery = {
      granteeName: filterGranteeName.value || undefined,
      targetType: filterTargetType.value || undefined,
      grantType: filterGrantType.value || undefined,
      status: filterStatus.value || undefined,
      pageNum: query.value.pageNum,
      pageSize: query.value.pageSize
    }
    const data: any = await getGrantList(params)
    list.value = data?.records || []
    total.value = data?.total || 0
  } finally {
    loading.value = false
  }
}

async function fetchDropdownData() {
  try {
    const [emps, teams]: any[] = await Promise.all([
      getEmployeeList({ pageNum: 1, pageSize: 200 }),
      getTeamList()
    ])
    employeeOptions.value = emps?.records || []
    teamOptions.value = teams || []
  } catch { /* ignore */ }
}

function handleSearch() {
  query.value.pageNum = 1
  fetchData()
}

function handlePageChange(page: number) {
  query.value.pageNum = page
  fetchData()
}

function openCreate() {
  form.value = {
    granteeEmployeeId: undefined,
    targetType: 'student',
    targetId: undefined,
    grantType: 'read_only',
    validUntil: '',
    reason: ''
  }
  showDialog.value = true
}

async function submitCreate() {
  if (!form.value.granteeEmployeeId || !form.value.targetId) {
    ElMessage.warning('请填写完整')
    return
  }
  try {
    const data: any = {
      granteeEmployeeId: form.value.granteeEmployeeId,
      targetType: form.value.targetType,
      targetId: form.value.targetId,
      grantType: form.value.grantType,
      reason: form.value.reason
    }
    if (form.value.validUntil) {
      data.validUntil = form.value.validUntil
    }
    await createGrant(data)
    ElMessage.success('创建成功')
    showDialog.value = false
    fetchData()
  } catch (e: any) {
    ElMessage.error(e?.message || '创建失败')
  }
}

async function handleRevoke(id: number) {
  try {
    await ElMessageBox.confirm('确认撤销此授权？', '提示', { type: 'warning' })
    await revokeGrant(id)
    ElMessage.success('已撤销')
    fetchData()
  } catch { /* cancelled */ }
}

function getStatusLabel(status: string) {
  const map: Record<string, string> = { active: '有效', revoked: '已撤销', expired: '已过期' }
  return map[status] || status
}

function getStatusClass(status: string) {
  if (status === 'active') return 'tag-success'
  return ''
}

onMounted(() => {
  fetchData()
  fetchDropdownData()
})
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">🔐 数据授权</div>
      <div class="page-subtitle">临时授权某用户查看特定学员或整个团队的数据 · 数据库表 org_employee_data_grant</div>
    </div>
    <button v-perm="'grant:create'" class="btn btn-primary" @click="openCreate">➕ 创建授权</button>
  </div>

  <div class="banner banner-info">
    <span>💡</span><div>授权 = 在权限三层模型中提供"GRANTED"数据范围。授权可设置有效期，到期自动失效；授权人可随时撤销。</div>
  </div>

  <div class="filter-bar">
    <div><label class="label">被授权人</label><input v-model="filterGranteeName" class="input" placeholder="姓名" /></div>
    <div>
      <label class="label">授权对象类型</label>
      <select v-model="filterTargetType" class="select">
        <option value="">全部</option>
        <option value="student">学员</option>
        <option value="team">团队</option>
      </select>
    </div>
    <div>
      <label class="label">授权类型</label>
      <select v-model="filterGrantType" class="select">
        <option value="">全部</option>
        <option value="read_only">read_only 只读</option>
        <option value="full">full 完整</option>
      </select>
    </div>
    <div>
      <label class="label">状态</label>
      <select v-model="filterStatus" class="select">
        <option value="">全部</option>
        <option value="active">有效</option>
        <option value="revoked">已撤销</option>
        <option value="expired">已过期</option>
      </select>
    </div>
    <div class="filter-actions"><button class="btn btn-primary" @click="handleSearch">🔍 查询</button></div>
  </div>

  <table v-loading="loading" class="table">
    <thead>
      <tr><th>被授权人</th><th>对象类型</th><th>对象</th><th>授权类型</th><th>授权人</th><th>授权时间</th><th>有效期</th><th>原因</th><th>状态</th><th>操作</th></tr>
    </thead>
    <tbody>
      <tr v-for="item in list" :key="item.id" :style="{ opacity: (item.status === 'expired' || item.status === 'revoked') ? 0.6 : 1 }">
        <td>{{ item.granteeEmployeeName }}</td>
        <td><span class="tag">{{ item.targetType === 'student' ? '学员' : '团队' }}</span></td>
        <td>{{ item.targetName || item.targetId }}</td>
        <td><span class="tag tag-info">{{ item.grantType }}</span></td>
        <td>{{ item.grantedByName }}</td>
        <td>{{ item.createdAt }}</td>
        <td>{{ item.validUntil ? `至 ${item.validUntil}` : '永久' }}</td>
        <td>{{ item.reason }}</td>
        <td><span :class="['tag', getStatusClass(item.status)]">{{ getStatusLabel(item.status) }}</span></td>
        <td class="table-actions">
          <template v-if="item.status === 'active'">
            <a v-perm="'grant:revoke'" href="#" class="danger" @click.prevent="handleRevoke(item.id)">撤销</a>
          </template>
          <template v-else>
            <a href="#">查看</a>
          </template>
        </td>
      </tr>
      <tr v-if="list.length === 0 && !loading">
        <td colspan="10" style="text-align:center;padding:40px;color:var(--text-muted)">暂无授权记录</td>
      </tr>
    </tbody>
  </table>

  <div v-if="total > query.pageSize" style="display:flex;justify-content:flex-end;margin-top:16px">
    <el-pagination
      :current-page="query.pageNum"
      :page-size="query.pageSize"
      :total="total"
      layout="prev, pager, next"
      @current-change="handlePageChange"
    />
  </div>

  <!-- 创建授权弹窗 -->
  <el-dialog v-model="showDialog" title="创建授权" width="500px" destroy-on-close>
    <el-form label-width="100px">
      <el-form-item label="被授权人" required>
        <el-select v-model="form.granteeEmployeeId" filterable placeholder="选择员工" style="width:100%">
          <el-option v-for="e in employeeOptions" :key="e.id" :label="`${e.realName} (${e.username})`" :value="e.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="对象类型" required>
        <el-select v-model="form.targetType" style="width:100%">
          <option value="student">学员</option>
          <option value="team">团队</option>
        </el-select>
      </el-form-item>
      <el-form-item label="授权对象" required>
        <el-select v-if="form.targetType === 'team'" v-model="form.targetId" placeholder="选择团队" style="width:100%">
          <el-option v-for="t in teamOptions" :key="t.id" :label="t.teamName" :value="t.id" />
        </el-select>
        <el-input v-else v-model="form.targetId" placeholder="学员ID（Sprint 3 完善选择器）" />
      </el-form-item>
      <el-form-item label="授权类型">
        <el-select v-model="form.grantType" style="width:100%">
          <el-option label="read_only 只读" value="read_only" />
          <el-option label="full 完整" value="full" />
        </el-select>
      </el-form-item>
      <el-form-item label="有效期">
        <el-date-picker v-model="form.validUntil" type="datetime" placeholder="留空则永久有效" style="width:100%" value-format="YYYY-MM-DD HH:mm:ss" />
      </el-form-item>
      <el-form-item label="原因">
        <el-input v-model="form.reason" type="textarea" :rows="3" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="showDialog = false">取消</el-button>
      <el-button type="primary" @click="submitCreate">确定</el-button>
    </template>
  </el-dialog>
</template>
