<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { STAGE_LABELS } from '@/constants'
import {
  getTransferList,
  cancelTransfer,
  type TransferVO,
  type TransferQuery
} from '@/api/transfer'

const router = useRouter()
const loading = ref(false)
const list = ref<TransferVO[]>([])
const total = ref(0)
const activeTab = ref('')
const query = ref<TransferQuery>({ pageNum: 1, pageSize: 20 })

const filterType = ref('')

const typeOptions = [
  { value: 'intra_team', label: '同团队' },
  { value: 'cross_team', label: '跨团队' },
  { value: 'deal_to_next', label: '成交转下阶段' },
  { value: 'no_deal_continue', label: '未成交继续' },
  { value: 'supervisor_assign', label: '主管分配' },
  { value: 'admin_force', label: '管理员强制' }
]

async function fetchData() {
  loading.value = true
  try {
    const res = await getTransferList({
      status: activeTab.value || undefined,
      transferType: filterType.value || undefined,
      pageNum: query.value.pageNum,
      pageSize: query.value.pageSize
    })
    const d = res as any
    list.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function handleTabClick(tab: string) {
  activeTab.value = tab === 'all' ? '' : tab
  query.value.pageNum = 1
  fetchData()
}

function handleSearch() {
  query.value.pageNum = 1
  fetchData()
}

function handlePageChange(page: number) {
  query.value.pageNum = page
  fetchData()
}

async function handleCancel(id: number) {
  try {
    const { value } = await ElMessageBox.prompt('请输入取消原因', '取消流转', { confirmButtonText: '确认', cancelButtonText: '返回' })
    await cancelTransfer(id, value)
    ElMessage.success('已取消')
    fetchData()
  } catch {}
}

function typeLabel(type: string) {
  const map: Record<string, string> = { intra_team: '同团队', cross_team: '跨团队', deal_to_next: '成交转下阶段', no_deal_continue: '未成交继续', supervisor_assign: '主管分配', admin_force: '管理员强制' }
  return map[type] || type
}
function typeTagType(type: string) {
  const map: Record<string, string> = { intra_team: '', cross_team: 'warning', deal_to_next: 'success', no_deal_continue: 'info', supervisor_assign: '', admin_force: 'danger' }
  return map[type] || 'info'
}
function statusLabel(s: string) {
  const map: Record<string, string> = { draft: '草稿', pending: '待接收', accepted: '已接收', rejected: '已退回', cancelled: '已取消' }
  return map[s] || s
}
function statusTagType(s: string) {
  const map: Record<string, string> = { draft: 'info', pending: 'warning', accepted: 'success', rejected: 'danger', cancelled: 'info' }
  return map[s] || 'info'
}
function stageLabel(s: string) {
  return STAGE_LABELS[s] || s
}
function fmtTime(t: string) {
  if (!t) return '—'
  return t.replace('T', ' ').substring(5, 16)
}

onMounted(() => fetchData())
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">流转列表</div>
      <div class="page-subtitle">所有流转单 · 数据范围由角色决定</div>
    </div>
    <router-link to="/transfer/create" class="btn btn-primary">发起流转</router-link>
  </div>

  <div class="tabs">
    <div :class="['tab', { active: activeTab === '' }]" @click="handleTabClick('all')">全部 <span class="count">{{ total }}</span></div>
    <div :class="['tab', { active: activeTab === 'draft' }]" @click="handleTabClick('draft')">草稿</div>
    <div :class="['tab', { active: activeTab === 'pending' }]" @click="handleTabClick('pending')">待接收</div>
    <div :class="['tab', { active: activeTab === 'accepted' }]" @click="handleTabClick('accepted')">已接收</div>
    <div :class="['tab', { active: activeTab === 'rejected' }]" @click="handleTabClick('rejected')">已退回</div>
    <div :class="['tab', { active: activeTab === 'cancelled' }]" @click="handleTabClick('cancelled')">已取消</div>
  </div>

  <div class="filter-bar">
    <div>
      <label class="label">流转类型</label>
      <el-select v-model="filterType" placeholder="全部" clearable style="width:160px" @change="handleSearch">
        <el-option v-for="o in typeOptions" :key="o.value" :value="o.value" :label="o.label" />
      </el-select>
    </div>
    <div class="filter-actions">
      <button class="btn btn-primary" @click="handleSearch">查询</button>
    </div>
  </div>

  <el-table :data="list" v-loading="loading" stripe style="width:100%">
    <el-table-column label="流转单号" width="150">
      <template #default="{ row }">
        <a href="javascript:void(0)" @click="router.push(`/transfer/${row.id}`)" style="color:var(--primary-600)">{{ row.transferNo }}</a>
      </template>
    </el-table-column>
    <el-table-column label="学员" width="100">
      <template #default="{ row }">{{ row.studentName }}</template>
    </el-table-column>
    <el-table-column label="类型" width="120">
      <template #default="{ row }">
        <el-tag :type="typeTagType(row.transferType)" size="small">{{ typeLabel(row.transferType) }}</el-tag>
      </template>
    </el-table-column>
    <el-table-column label="从 / 到" min-width="180">
      <template #default="{ row }">
        {{ row.fromOwnerName }} → {{ row.toOwnerName || row.toSupervisorName }}
        <span class="text-sm text-muted" v-if="row.fromStage && row.toTeamName">({{ stageLabel(row.fromStage) }}→{{ row.toTeamName }})</span>
      </template>
    </el-table-column>
    <el-table-column label="成交" width="90">
      <template #default="{ row }">
        <el-tag v-if="row.isDealt" type="success" size="small">已成交</el-tag>
      </template>
    </el-table-column>
    <el-table-column label="状态" width="90">
      <template #default="{ row }">
        <el-tag :type="statusTagType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
      </template>
    </el-table-column>
    <el-table-column label="发起时间" width="120">
      <template #default="{ row }">{{ fmtTime(row.submittedAt || row.createdAt) }}</template>
    </el-table-column>
    <el-table-column label="处理时间" width="120">
      <template #default="{ row }">{{ fmtTime(row.acceptedAt || row.rejectedAt || row.cancelledAt) }}</template>
    </el-table-column>
    <el-table-column label="操作" width="140" fixed="right">
      <template #default="{ row }">
        <a href="javascript:void(0)" @click="router.push(`/transfer/${row.id}`)" style="color:var(--primary-600)">查看</a>
        <a v-if="row.status === 'pending' || row.status === 'draft'" href="javascript:void(0)" style="color:var(--danger);margin-left:8px" @click="handleCancel(row.id)">取消</a>
      </template>
    </el-table-column>
  </el-table>

  <div class="pagination">
    <span>共 <b>{{ total }}</b> 条</span>
    <el-pagination v-model:current-page="query.pageNum" :page-size="query.pageSize" :total="total" layout="prev, pager, next" @current-change="handlePageChange" />
  </div>
</template>
