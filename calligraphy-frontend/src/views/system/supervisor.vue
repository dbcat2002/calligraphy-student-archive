<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getSupervisorTree, getSupervisorList, getSupervisorHistory,
  assignSupervisor, changeSupervisor, closeSupervisorRelation,
  type SupervisorTreeVO, type SupervisorRelationVO, type SupervisorHistoryVO,
  getTeamList, getEmployeeList, type TeamVO, type EmployeeVO
} from '@/api/system'
import { useEmployeeStore } from '@/stores/employee'
import { TEAM_TYPE_STYLE } from '@/constants'

const store = useEmployeeStore()

const loading = ref(false)
const treeData = ref<SupervisorTreeVO[]>([])
const relations = ref<SupervisorRelationVO[]>([])
const historyList = ref<SupervisorHistoryVO[]>([])
const activeTab = ref('active')

// Dialogs
const showAssignDialog = ref(false)
const showChangeDialog = ref(false)
const assignForm = ref({ memberId: undefined as number | undefined, supervisorId: undefined as number | undefined, teamId: undefined as number | undefined, reason: '' })
const changeForm = ref({ memberId: undefined as number | undefined, newSupervisorId: undefined as number | undefined, reason: '' })

// Dropdown data
const teamOptions = ref<TeamVO[]>([])
const teacherOptions = ref<EmployeeVO[]>([])
const supervisorOptions = ref<EmployeeVO[]>([])

const teamTypeConfig = TEAM_TYPE_STYLE

async function fetchTree() {
  try {
    const data: any = await getSupervisorTree()
    treeData.value = data || []
  } catch { treeData.value = [] }
}

async function fetchRelations() {
  loading.value = true
  try {
    const status = activeTab.value === 'active' ? 'active' : activeTab.value === 'inactive' ? 'inactive' : undefined
    const data: any = await getSupervisorList({ status })
    relations.value = data || []
  } finally {
    loading.value = false
  }
}

async function fetchHistory() {
  try {
    const data: any = await getSupervisorHistory()
    historyList.value = data || []
  } catch { historyList.value = [] }
}

async function fetchDropdownData() {
  try {
    const [teams, emps]: any[] = await Promise.all([getTeamList(), getEmployeeList({ pageNum: 1, pageSize: 200 })])
    teamOptions.value = teams || []
    const allEmps = emps?.records || []
    // Supervisors = employees with supervisor role
    supervisorOptions.value = allEmps.filter((e: EmployeeVO) =>
      e.primaryRoleName?.includes('主管')
    )
    teacherOptions.value = allEmps.filter((e: EmployeeVO) =>
      ['班主任'].some(r => e.primaryRoleName?.includes('班主任'))
    )
  } catch { /* ignore */ }
}

function openAssign() {
  assignForm.value = { memberId: undefined, supervisorId: undefined, teamId: undefined, reason: '' }
  showAssignDialog.value = true
}

function openChange(rel: SupervisorRelationVO) {
  changeForm.value = { memberId: rel.memberId, newSupervisorId: undefined, reason: '' }
  showChangeDialog.value = true
}

async function submitAssign() {
  if (!assignForm.value.memberId || !assignForm.value.supervisorId || !assignForm.value.teamId) {
    ElMessage.warning('请填写完整')
    return
  }
  try {
    await assignSupervisor(assignForm.value as any)
    ElMessage.success('分配成功')
    showAssignDialog.value = false
    refreshAll()
  } catch (e: any) {
    ElMessage.error(e?.message || '分配失败')
  }
}

async function submitChange() {
  if (!changeForm.value.memberId || !changeForm.value.newSupervisorId || !changeForm.value.reason) {
    ElMessage.warning('请填写完整')
    return
  }
  try {
    await changeSupervisor(changeForm.value as any)
    ElMessage.success('变更成功')
    showChangeDialog.value = false
    refreshAll()
  } catch (e: any) {
    ElMessage.error(e?.message || '变更失败')
  }
}

async function handleClose(id: number) {
  try {
    await ElMessageBox.confirm('确认关闭此主管关系？', '提示', { type: 'warning' })
    await closeSupervisorRelation(id)
    ElMessage.success('已关闭')
    refreshAll()
  } catch { /* cancelled */ }
}

function refreshAll() {
  fetchTree()
  fetchRelations()
  fetchHistory()
}

onMounted(() => {
  fetchTree()
  fetchRelations()
  fetchHistory()
  fetchDropdownData()
})
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">🔗 主管成员关系</div>
      <div class="page-subtitle">每位班主任同时只能有 1 个 active 主管 · 切换主管自动同步学员的 supervisor</div>
    </div>
    <button v-perm="'supervisor:assign'" class="btn btn-primary" @click="openAssign">➕ 分配主管关系</button>
  </div>

  <div class="two-col">
    <!-- 左：当前关系树 -->
    <div class="card">
      <div class="card-title mb-3">📊 当前关系树（active）</div>
      <div v-if="treeData.length === 0" class="text-muted" style="padding:20px;text-align:center">暂无数据</div>
      <div v-for="team in treeData" :key="team.teamId" style="font-size:13.5px">
        <div style="padding:8px 0">
          <b>{{ teamTypeConfig[team.teamType]?.icon || '📁' }} {{ team.teamName }}</b>
          <div v-for="sup in team.supervisors" :key="sup.supervisorId" style="padding-left:24px;margin-top:8px">
            <div :style="{ padding: '6px 0', borderLeft: `2px solid ${teamTypeConfig[team.teamType]?.borderColor || '#ddd'}`, paddingLeft: '12px', marginLeft: '8px' }">
              👥 <b>{{ sup.supervisorName }}</b> <span class="text-muted">({{ sup.supervisorCode }})</span>
              <div style="padding-left:24px;margin-top:6px">
                <div v-for="mem in sup.members" :key="mem.memberId">
                  🧑‍🏫 {{ mem.memberName }} ({{ mem.memberCode }}) <span v-if="mem.studentCount" class="tag tag-info">{{ mem.studentCount }} 学员</span>
                </div>
                <div v-if="sup.members.length === 0" class="text-muted" style="padding:4px 0">暂无成员</div>
              </div>
            </div>
          </div>
          <div v-if="team.supervisors.length === 0" class="text-muted" style="padding-left:24px">暂无主管</div>
        </div>
        <div class="divider" />
      </div>
    </div>

    <!-- 右：变更历史 -->
    <div class="card">
      <div class="card-title mb-3">📜 关系变更历史</div>
      <div v-if="historyList.length === 0" class="text-muted" style="padding:20px;text-align:center">暂无历史</div>
      <div class="timeline">
        <div v-for="h in historyList" :key="h.id" class="timeline-item">
          <div class="timeline-time">{{ h.endedAt || h.createdAt }} · {{ h.operatorName }}操作</div>
          <div class="timeline-title">{{ h.memberName }} 主管 → {{ h.supervisorName }}</div>
          <div class="timeline-desc">变更原因：{{ h.changeReason }}</div>
        </div>
      </div>
    </div>
  </div>

  <!-- 全部关系表 -->
  <div class="card mt-4">
    <div class="card-title mb-3">🗂️ 关系列表</div>
    <div class="filter-bar" style="margin-bottom:12px">
      <div>
        <label class="label">状态</label>
        <select v-model="activeTab" class="select" @change="fetchRelations">
          <option value="active">Active</option>
          <option value="inactive">Inactive</option>
          <option value="">全部</option>
        </select>
      </div>
    </div>
    <table class="table">
      <thead>
        <tr><th>主管</th><th>成员</th><th>所属团队</th><th>建立时间</th><th>状态</th><th>操作</th></tr>
      </thead>
      <tbody>
        <tr v-for="rel in relations" :key="rel.id" :style="{ opacity: rel.status === 'inactive' ? 0.5 : 1 }">
          <td>{{ rel.supervisorName }}</td>
          <td>{{ rel.memberName }}</td>
          <td>{{ rel.teamName }}</td>
          <td>{{ rel.startedAt }}</td>
          <td>
            <span :class="['tag', rel.status === 'active' ? 'tag-success' : '']">{{ rel.status }}</span>
          </td>
          <td class="table-actions">
            <template v-if="rel.status === 'active'">
              <a v-perm="'supervisor:change'" href="#" @click.prevent="openChange(rel)">变更主管</a>
              <a v-perm="'supervisor:close'" href="#" class="danger" @click.prevent="handleClose(rel.id)">关闭</a>
            </template>
            <template v-else>
              <a href="#">查看</a>
            </template>
          </td>
        </tr>
      </tbody>
    </table>
  </div>

  <!-- 分配主管弹窗 -->
  <el-dialog v-model="showAssignDialog" title="分配主管关系" width="500px" destroy-on-close>
    <el-form label-width="90px">
      <el-form-item label="成员" required>
        <el-select v-model="assignForm.memberId" filterable placeholder="选择班主任" style="width:100%">
          <el-option v-for="t in teacherOptions" :key="t.id" :label="`${t.realName} (${t.username})`" :value="t.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="主管" required>
        <el-select v-model="assignForm.supervisorId" filterable placeholder="选择主管" style="width:100%">
          <el-option v-for="s in supervisorOptions" :key="s.id" :label="`${s.realName} (${s.username})`" :value="s.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="所属团队" required>
        <el-select v-model="assignForm.teamId" placeholder="选择团队" style="width:100%">
          <el-option v-for="t in teamOptions" :key="t.id" :label="t.teamName" :value="t.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="原因">
        <el-input v-model="assignForm.reason" type="textarea" :rows="2" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="showAssignDialog = false">取消</el-button>
      <el-button type="primary" @click="submitAssign">确定</el-button>
    </template>
  </el-dialog>

  <!-- 变更主管弹窗 -->
  <el-dialog v-model="showChangeDialog" title="变更主管" width="500px" destroy-on-close>
    <el-form label-width="90px">
      <el-form-item label="新主管" required>
        <el-select v-model="changeForm.newSupervisorId" filterable placeholder="选择新主管" style="width:100%">
          <el-option v-for="s in supervisorOptions" :key="s.id" :label="`${s.realName} (${s.username})`" :value="s.id" />
        </el-select>
      </el-form-item>
      <el-form-item label="变更原因" required>
        <el-input v-model="changeForm.reason" type="textarea" :rows="3" placeholder="请说明变更原因" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="showChangeDialog = false">取消</el-button>
      <el-button type="primary" @click="submitChange">确定</el-button>
    </template>
  </el-dialog>
</template>
