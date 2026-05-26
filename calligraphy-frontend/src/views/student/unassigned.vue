<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getStudentList,
  batchAssignStudents,
  type StudentListVO,
  type StudentQuery
} from '@/api/student'
import { getTeamList, getEmployeeList, type TeamVO } from '@/api/system'
import { STAGE_LABELS } from '@/constants'

const loading = ref(false)
const list = ref<StudentListVO[]>([])
const total = ref(0)
const query = ref<StudentQuery>({ pageNum: 1, pageSize: 20, assignmentStatus: 'unassigned' })

// Filters
const filterPeriod = ref('')
const filterSource = ref('')
const filterBatch = ref('')
const filterDateRange = ref('')
const keyword = ref('')

// Options
const teamOptions = ref<TeamVO[]>([])
const employeeOptions = ref<any[]>([])

// Selection
const selectedIds = ref<number[]>([])

// Assign form
const assignOwnerId = ref<number | undefined>()
const assignMode = ref<'average' | 'single'>('single')

async function fetchData() {
  loading.value = true
  try {
    const res = await getStudentList({
      keyword: keyword.value || undefined,
      trainingCampPeriod: filterPeriod.value || undefined,
      sourceChannel: filterSource.value || undefined,
      assignmentStatus: 'unassigned',
      pageNum: query.value.pageNum,
      pageSize: query.value.pageSize
    })
    if (res.data && res.data.code === 0) {
      list.value = res.data.data.records
      total.value = res.data.data.total
    } else {
      // request.ts unwraps response
      const d = res as any
      list.value = d.records || []
      total.value = d.total || 0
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
  filterPeriod.value = ''
  filterSource.value = ''
  filterBatch.value = ''
  filterDateRange.value = ''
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

function handleSelectionChange(rows: StudentListVO[]) {
  selectedIds.value = rows.map(r => r.id)
}

async function handleBatchAssign() {
  if (selectedIds.value.length === 0) {
    ElMessage.warning('请先选择学员')
    return
  }
  if (!assignOwnerId.value) {
    ElMessage.warning('请选择要分配的班主任')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确认将 ${selectedIds.value.length} 名学员分配给选定的班主任？`,
      '批量分配',
      { type: 'warning' }
    )

    await batchAssignStudents({
      studentIds: selectedIds.value,
      ownerId: assignOwnerId.value,
      distributionMode: assignMode.value
    })

    ElMessage.success(`成功分配 ${selectedIds.value.length} 名学员`)
    selectedIds.value = []
    fetchData()
  } catch {
    // cancelled
  }
}

function stageLabel(stage: string) {
  return STAGE_LABELS[stage] || stage
}

onMounted(async () => {
  try {
    const teamRes = await getTeamList()
    teamOptions.value = Array.isArray(teamRes) ? teamRes : (teamRes as any).data || []
  } catch {}
  try {
    const empRes = await getEmployeeList({ pageNum: 1, pageSize: 200 })
    employeeOptions.value = (empRes as any).records || (empRes as any).data?.records || []
  } catch {}
  fetchData()
})
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">📦 待分配池（场景 S6）</div>
      <div class="page-subtitle">共 <b>{{ total }}</b> 人 · 主管批量分配给班主任</div>
    </div>
  </div>

  <div class="banner banner-info">
    <span>💡</span>
    <div>仅当前主管下属班主任可被选为接收人，跨团队不可。分配后该学员立即从池中消失，并写入 owner_history（source_type=supervisor_assign）。</div>
  </div>

  <!-- Filters -->
  <div class="filter-bar">
    <div>
      <label class="label">期数</label>
      <el-input v-model="filterPeriod" placeholder="训练营期数" clearable style="width:140px" />
    </div>
    <div>
      <label class="label">来源渠道</label>
      <el-select v-model="filterSource" placeholder="全部" clearable style="width:130px">
        <el-option value="抖音直播" label="抖音直播" />
        <el-option value="线下活动" label="线下活动" />
        <el-option value="转介绍" label="转介绍" />
      </el-select>
    </div>
    <div>
      <label class="label">关键词</label>
      <el-input v-model="keyword" placeholder="姓名 / 昵称 / 手机号" clearable style="width:180px" />
    </div>
    <div class="filter-actions">
      <button class="btn btn-default" @click="handleReset">重置</button>
      <button class="btn btn-primary" @click="handleSearch">查询</button>
    </div>
  </div>

  <!-- Batch assign bar -->
  <div v-if="selectedIds.length > 0" class="card mb-4" style="background:linear-gradient(90deg,#eef2ff,#f5f3ff)">
    <div style="display:flex;align-items:center;gap:12px;flex-wrap:wrap">
      <div style="font-size:14px"><b>已选 {{ selectedIds.length }} / {{ total }}</b></div>
      <div style="border-left:1px solid var(--gray-300);height:24px"></div>
      <div style="display:flex;align-items:center;gap:8px">
        <span class="text-sm">分配给班主任：</span>
        <el-select v-model="assignOwnerId" placeholder="请选择" style="width:220px">
          <el-option v-for="e in employeeOptions" :key="e.id" :value="e.id" :label="`${e.realName} (${e.username})`" />
        </el-select>
      </div>
      <div style="display:flex;align-items:center;gap:8px">
        <span class="text-sm">分配方式：</span>
        <label style="display:flex;align-items:center;gap:4px;cursor:pointer">
          <input type="radio" v-model="assignMode" value="average" /> 平均分配
        </label>
        <label style="display:flex;align-items:center;gap:4px;cursor:pointer">
          <input type="radio" v-model="assignMode" value="single" /> 仅给该班主任
        </label>
      </div>
      <div style="margin-left:auto;display:flex;gap:8px">
        <button class="btn btn-default btn-sm" @click="selectedIds = []">取消选择</button>
        <button class="btn btn-primary" @click="handleBatchAssign">立即分配 {{ selectedIds.length }} 人</button>
      </div>
    </div>
  </div>

  <!-- Table -->
  <el-table :data="list" v-loading="loading" stripe style="width:100%" @selection-change="handleSelectionChange">
    <el-table-column type="selection" width="40" />
    <el-table-column label="学员姓名" min-width="100">
      <template #default="{ row }">
        <b>{{ row.name }}</b>
      </template>
    </el-table-column>
    <el-table-column prop="wechatNickname" label="微信昵称" width="120" />
    <el-table-column prop="phone" label="手机号" width="120" />
    <el-table-column prop="city" label="城市" width="80" />
    <el-table-column prop="ageRange" label="年龄段" width="80" />
    <el-table-column prop="sourceChannel" label="来源渠道" width="100" />
    <el-table-column label="当前阶段" width="90">
      <template #default="{ row }">
        <el-tag size="small">{{ stageLabel(row.currentStage) }}</el-tag>
      </template>
    </el-table-column>
    <el-table-column prop="currentTeamName" label="所属团队" width="100" />
  </el-table>

  <div class="pagination">
    <span>共 <b>{{ total }}</b> 条 · 已选 {{ selectedIds.length }} 条</span>
    <el-pagination
      v-model:current-page="query.pageNum"
      :page-size="query.pageSize"
      :total="total"
      layout="prev, pager, next"
      @current-change="handlePageChange"
    />
  </div>
</template>

<style scoped>
.text-sm { font-size: 13px; }
.mb-4 { margin-bottom: 16px; }
</style>
