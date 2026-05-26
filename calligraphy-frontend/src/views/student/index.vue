<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getStudentList, type StudentListVO, type StudentQuery } from '@/api/student'
import { getTeamList, type TeamVO } from '@/api/system'
import { STAGE_OPTIONS, STAGE_LABELS, STAGE_TAG_TYPE, DEAL_LABELS, DEAL_980, DEAL_3980 } from '@/constants'

const router = useRouter()
const loading = ref(false)
const list = ref<StudentListVO[]>([])
const total = ref(0)
const query = ref<StudentQuery>({ pageNum: 1, pageSize: 20 })

// Filters
const keyword = ref('')
const filterStage = ref('')
const filterTeamId = ref<number | undefined>()
const filterOwnerId = ref<number | undefined>()
const filterIntent = ref('')
const filterRisk = ref('')
const filterUserStatus = ref('')
const filterAssignment = ref('')

// Options
const teamOptions = ref<TeamVO[]>([])
const stageOptions = STAGE_OPTIONS
const intentOptions = [
  { value: 'A', label: 'A 强意向' },
  { value: 'B', label: 'B 中意向' },
  { value: 'C', label: 'C 弱意向' },
  { value: 'D', label: 'D 无意向' }
]
const riskOptions = [
  { value: 'normal', label: '正常' },
  { value: 'attention', label: '关注' },
  { value: 'high_risk', label: '高危' },
  { value: 'lost', label: '流失' }
]
const userStatusOptions = [
  { value: 'just_enrolled', label: '刚入营' },
  { value: 'high_engagement', label: '高参与' },
  { value: 'starting_silent', label: '开始沉默' },
  { value: 're_active', label: '重新活跃' },
  { value: 'starting_consult', label: '开始咨询' },
  { value: 'hesitating', label: '犹豫观察' },
  { value: 'high_intent', label: '高意向' },
  { value: 'dealt', label: '已成交' },
  { value: 'stable_learning', label: '稳定学习' },
  { value: 'churn_risk', label: '有流失风险' }
]
const assignmentOptions = [
  { value: 'assigned', label: '已分配' },
  { value: 'unassigned', label: '待分配' }
]

async function fetchData() {
  loading.value = true
  try {
    const res = await getStudentList({
      keyword: keyword.value || undefined,
      currentStage: filterStage.value || undefined,
      teamId: filterTeamId.value,
      intentLevel: filterIntent.value || undefined,
      riskStatus: filterRisk.value || undefined,
      userStatus: filterUserStatus.value || undefined,
      assignmentStatus: filterAssignment.value || undefined,
      pageNum: query.value.pageNum,
      pageSize: query.value.pageSize
    })
    if (res.data.code === 0) {
      list.value = res.data.data.records
      total.value = res.data.data.total
    }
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
  filterStage.value = ''
  filterTeamId.value = undefined
  filterOwnerId.value = undefined
  filterIntent.value = ''
  filterRisk.value = ''
  filterUserStatus.value = ''
  filterAssignment.value = ''
  query.value.pageNum = 1
  fetchData()
}

function handlePageChange(page: number) {
  query.value.pageNum = page
  fetchData()
}

function handleSizeChange(size: number) {
  query.value.pageSize = size
  query.value.pageNum = 1
  fetchData()
}

function goDetail(id: number) {
  router.push(`/student/${id}`)
}

function stageLabel(stage: string) {
  return STAGE_LABELS[stage] || stage
}

function stageTagType(stage: string) {
  return STAGE_TAG_TYPE[stage] || 'info'
}

function intentLabel(intent: string) {
  const map: Record<string, string> = { A: 'A 强意向', B: 'B 中意向', C: 'C 弱意向', D: 'D 无意向' }
  return map[intent] || intent
}

function intentTagType(intent: string) {
  const map: Record<string, string> = { A: 'danger', B: 'warning', C: 'info', D: 'info' }
  return map[intent] || 'info'
}

function dealLabel(deal: string) {
  return DEAL_LABELS[deal] || deal
}

function riskLabel(risk: string) {
  const map: Record<string, string> = { normal: '正常', attention: '关注', high_risk: '高危', lost: '流失' }
  return map[risk] || risk
}

function riskTagType(risk: string) {
  const map: Record<string, string> = { normal: 'success', attention: 'warning', high_risk: 'danger', lost: 'danger' }
  return map[risk] || 'info'
}

function userStatusLabel(status: string) {
  const map: Record<string, string> = {
    just_enrolled: '刚入营', high_engagement: '高参与', starting_silent: '开始沉默',
    re_active: '重新活跃', starting_consult: '开始咨询', hesitating: '犹豫观察',
    high_intent: '高意向', dealt: '已成交', stable_learning: '稳定学习', churn_risk: '有流失风险'
  }
  return map[status] || status
}

function userStatusTagType(status: string) {
  const map: Record<string, string> = {
    just_enrolled: '', high_engagement: 'success', starting_silent: 'warning',
    re_active: 'success', starting_consult: '', hesitating: 'warning',
    high_intent: 'danger', dealt: 'success', stable_learning: '', churn_risk: 'danger'
  }
  return map[status] || 'info'
}

function formatTime(time: string) {
  if (!time) return ''
  const d = new Date(time)
  const now = new Date()
  const diff = now.getTime() - d.getTime()
  const hours = Math.floor(diff / 3600000)
  if (hours < 1) return '刚刚'
  if (hours < 24) return `${hours} 小时前`
  const days = Math.floor(hours / 24)
  if (days < 30) return `${days} 天前`
  return `${Math.floor(days / 30)} 周前`
}

onMounted(async () => {
  try {
    const res = await getTeamList()
    if (res.data.code === 0) teamOptions.value = res.data.data
  } catch {}
  fetchData()
})
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">学员列表</div>
      <div class="page-subtitle">数据范围由角色决定 — 班主任只看自己当前/历史/被授权学员；主管看下属；管理员看全部</div>
    </div>
    <div class="flex gap-2">
      <router-link to="/student/import" class="btn btn-default">📥 批量导入</router-link>
      <router-link to="/student/create" class="btn btn-primary">➕ 新增学员</router-link>
      <button class="btn btn-default">📤 导出 Excel</button>
    </div>
  </div>

  <div class="banner banner-info">
    <span>🛡️</span>
    <div>当前数据范围由系统根据您的角色自动过滤，您看到的是您有权查看的学员数据。</div>
  </div>

  <!-- 筛选栏 -->
  <div class="filter-bar">
    <div>
      <label class="label">关键词</label>
      <el-input v-model="keyword" placeholder="姓名 / 昵称 / 手机号" clearable style="width:180px" />
    </div>
    <div>
      <label class="label">当前阶段</label>
      <el-select v-model="filterStage" placeholder="全部" clearable style="width:130px">
        <el-option v-for="o in stageOptions" :key="o.value" :value="o.value" :label="o.label" />
      </el-select>
    </div>
    <div>
      <label class="label">所属团队</label>
      <el-select v-model="filterTeamId" placeholder="全部" clearable style="width:130px">
        <el-option v-for="t in teamOptions" :key="t.id" :value="t.id" :label="t.teamName" />
      </el-select>
    </div>
    <div>
      <label class="label">意向</label>
      <el-select v-model="filterIntent" placeholder="全部" clearable style="width:130px">
        <el-option v-for="o in intentOptions" :key="o.value" :value="o.value" :label="o.label" />
      </el-select>
    </div>
    <div>
      <label class="label">风险</label>
      <el-select v-model="filterRisk" placeholder="全部" clearable style="width:130px">
        <el-option v-for="o in riskOptions" :key="o.value" :value="o.value" :label="o.label" />
      </el-select>
    </div>
    <div>
      <label class="label">用户状态</label>
      <el-select v-model="filterUserStatus" placeholder="全部" clearable style="width:130px">
        <el-option v-for="o in userStatusOptions" :key="o.value" :value="o.value" :label="o.label" />
      </el-select>
    </div>
    <div>
      <label class="label">分配状态</label>
      <el-select v-model="filterAssignment" placeholder="全部" clearable style="width:130px">
        <el-option v-for="o in assignmentOptions" :key="o.value" :value="o.value" :label="o.label" />
      </el-select>
    </div>
    <div class="filter-actions">
      <button class="btn btn-default" @click="handleReset">重置</button>
      <button class="btn btn-primary" @click="handleSearch">🔍 查询</button>
    </div>
  </div>

  <!-- 表格 -->
  <el-table :data="list" v-loading="loading" stripe style="width:100%">
    <el-table-column type="selection" width="40" />
    <el-table-column prop="studentNo" label="学员编号" width="160">
      <template #default="{ row }">
        <a href="javascript:void(0)" @click="goDetail(row.id)" style="color:var(--primary-600)">{{ row.studentNo }}</a>
      </template>
    </el-table-column>
    <el-table-column label="姓名 / 昵称" min-width="140">
      <template #default="{ row }">
        <div class="flex items-center gap-2">
          <div class="avatar-circle avatar-sm" :style="{ background: ['#fb7185','#0ea5e9','#f59e0b','#10b981','#8b5cf6','#ef4444'][row.id % 6] }">{{ row.name?.[0] }}</div>
          <div><b>{{ row.name }}</b><div class="text-sm text-muted">{{ row.wechatNickname }}</div></div>
        </div>
      </template>
    </el-table-column>
    <el-table-column prop="phone" label="手机号" width="120" />
    <el-table-column label="当前阶段" width="90">
      <template #default="{ row }">
        <el-tag :type="stageTagType(row.currentStage)" size="small">{{ stageLabel(row.currentStage) }}</el-tag>
      </template>
    </el-table-column>
    <el-table-column prop="currentOwnerName" label="负责人" width="80" />
    <el-table-column label="意向" width="90">
      <template #default="{ row }">
        <el-tag v-if="row.intentLevel" :type="intentTagType(row.intentLevel)" size="small">{{ intentLabel(row.intentLevel) }}</el-tag>
      </template>
    </el-table-column>
    <el-table-column label="成交状态" width="90">
      <template #default="{ row }">
        <el-tag v-if="row.dealStatus === DEAL_980 || row.dealStatus === DEAL_3980" type="success" size="small">{{ dealLabel(row.dealStatus) }}</el-tag>
        <el-tag v-else size="small">{{ dealLabel(row.dealStatus) }}</el-tag>
      </template>
    </el-table-column>
    <el-table-column label="用户状态" width="90">
      <template #default="{ row }">
        <el-tag v-if="row.userStatus" :type="userStatusTagType(row.userStatus)" size="small">{{ userStatusLabel(row.userStatus) }}</el-tag>
      </template>
    </el-table-column>
    <el-table-column label="风险" width="70">
      <template #default="{ row }">
        <el-tag :type="riskTagType(row.riskStatus)" size="small">{{ riskLabel(row.riskStatus) }}</el-tag>
      </template>
    </el-table-column>
    <el-table-column label="标签" min-width="120">
      <template #default="{ row }">
        <el-tag v-for="tag in (row.tags || []).slice(0, 3)" :key="tag.id" size="small" :color="tag.tagColor" style="color:#fff;margin:1px;border:none">
          {{ tag.sourceType === 'auto' ? '🤖 ' : '' }}{{ tag.tagName }}
        </el-tag>
      </template>
    </el-table-column>
    <el-table-column label="最近跟进" width="90">
      <template #default="{ row }">{{ formatTime(row.lastFollowupAt) }}</template>
    </el-table-column>
    <el-table-column label="操作" width="120" fixed="right">
      <template #default="{ row }">
        <a href="javascript:void(0)" @click="goDetail(row.id)" style="color:var(--primary-600)">查看</a>
        <a href="javascript:void(0)" style="color:var(--primary-600);margin-left:8px">流转</a>
        <a v-if="row.assignmentStatus === 'assigned'" href="javascript:void(0)" style="color:var(--primary-600);margin-left:8px" @click="goDetail(row.id)">编辑</a>
        <span v-else class="text-muted text-sm" style="margin-left:8px">（仅只读 · 历史承接）</span>
      </template>
    </el-table-column>
  </el-table>

  <div class="pagination">
    <span>共 <b>{{ total }}</b> 条 · 每页 <el-select v-model="query.pageSize" size="small" style="width:70px" @change="handleSizeChange">
      <el-option :value="20" label="20" />
      <el-option :value="50" label="50" />
    </el-select> 条</span>
    <el-pagination
      v-model:current-page="query.pageNum"
      :page-size="query.pageSize"
      :total="total"
      layout="prev, pager, next"
      @current-change="handlePageChange"
    />
  </div>
</template>
