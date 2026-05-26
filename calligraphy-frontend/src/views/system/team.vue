<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getTeamList, createTeam, updateTeam, type TeamVO } from '@/api/system'
import { useEmployeeStore } from '@/stores/employee'
import { STAGE_TRAINING, STAGE_OPTIONS, TEAM_TYPE_STYLE } from '@/constants'

const store = useEmployeeStore()

const loading = ref(false)
const teams = ref<TeamVO[]>([])
const showDialog = ref(false)
const dialogTitle = ref('新增团队')
const editingId = ref<number | null>(null)

const form = ref({
  teamCode: '',
  teamName: '',
  teamType: STAGE_TRAINING,
  description: '',
  sortOrder: 0
})

const teamTypeOptions = STAGE_OPTIONS.map(s => ({
  ...s,
  icon: TEAM_TYPE_STYLE[s.value]?.icon || '',
  color: TEAM_TYPE_STYLE[s.value]?.color || '',
  bgColor: TEAM_TYPE_STYLE[s.value]?.bgColor || ''
}))

function getTypeConfig(teamType: string) {
  return teamTypeOptions.find(t => t.value === teamType) || teamTypeOptions[0]
}

async function fetchData() {
  loading.value = true
  try {
    const data: any = await getTeamList()
    teams.value = data || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingId.value = null
  dialogTitle.value = '新增团队'
  form.value = { teamCode: '', teamName: '', teamType: STAGE_TRAINING, description: '', sortOrder: 0 }
  showDialog.value = true
}

function openEdit(team: TeamVO) {
  editingId.value = team.id
  dialogTitle.value = '编辑团队'
  form.value = {
    teamCode: team.teamCode,
    teamName: team.teamName,
    teamType: team.teamType,
    description: team.description || '',
    sortOrder: team.sortOrder
  }
  showDialog.value = true
}

async function submitForm() {
  if (!form.value.teamCode || !form.value.teamName || !form.value.teamType) {
    ElMessage.warning('请填写必填项')
    return
  }
  try {
    if (editingId.value) {
      await updateTeam(editingId.value, {
        teamName: form.value.teamName,
        teamType: form.value.teamType,
        description: form.value.description,
        sortOrder: form.value.sortOrder
      })
      ElMessage.success('更新成功')
    } else {
      await createTeam(form.value)
      ElMessage.success('创建成功')
    }
    showDialog.value = false
    fetchData()
  } catch (e: any) {
    ElMessage.error(e?.message || '操作失败')
  }
}

onMounted(fetchData)
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">🏢 团队管理</div>
      <div class="page-subtitle">{{ teams.length }} 个核心团队 · 数据库表 org_team</div>
    </div>
    <button v-perm="'team:create'" class="btn btn-primary" @click="openCreate">➕ 新增团队</button>
  </div>

  <div v-loading="loading" class="three-col">
    <div v-for="team in teams" :key="team.id" class="card" :style="{ borderTop: `3px solid ${getTypeConfig(team.teamType).color}` }">
      <div class="flex items-center gap-2 mb-3">
        <div :style="{ width: '40px', height: '40px', borderRadius: '8px', background: getTypeConfig(team.teamType).bgColor, display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: '20px' }">
          {{ getTypeConfig(team.teamType).icon }}
        </div>
        <div>
          <div style="font-weight:600;font-size:16px">{{ team.teamName }}</div>
          <div class="text-sm text-muted">{{ team.teamType }}</div>
        </div>
      </div>
      <div class="dl">
        <dt>团队编码</dt><dd>{{ team.teamCode }}</dd>
        <dt>主管</dt><dd>{{ team.supervisorName || '—' }}</dd>
        <dt>班主任</dt><dd>{{ team.teacherCount }} 人</dd>
        <dt>当前学员</dt><dd>{{ team.studentCount }} 人</dd>
        <dt>本月新增</dt><dd>+ {{ team.monthNewCount }}</dd>
      </div>
      <div class="flex gap-2 mt-4">
        <button v-perm="'team:update'" class="btn btn-default btn-sm" @click="openEdit(team)">编辑</button>
        <button class="btn btn-default btn-sm" @click="$router.push(`/system/supervisor`)">查看成员</button>
      </div>
    </div>
  </div>

  <!-- 新增/编辑弹窗 -->
  <el-dialog v-model="showDialog" :title="dialogTitle" width="500px" destroy-on-close>
    <el-form label-width="90px">
      <el-form-item label="团队编码" required>
        <el-input v-model="form.teamCode" :disabled="!!editingId" placeholder="如 training_camp" />
      </el-form-item>
      <el-form-item label="团队名称" required>
        <el-input v-model="form.teamName" placeholder="如 训练营" />
      </el-form-item>
      <el-form-item label="团队类型" required>
        <el-select v-model="form.teamType" style="width:100%">
          <el-option v-for="t in teamTypeOptions" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="说明">
        <el-input v-model="form.description" type="textarea" :rows="3" />
      </el-form-item>
      <el-form-item label="排序">
        <el-input-number v-model="form.sortOrder" :min="0" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="showDialog = false">取消</el-button>
      <el-button type="primary" @click="submitForm">确定</el-button>
    </template>
  </el-dialog>
</template>
