<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getMyInitiatedTransfers,
  cancelTransfer,
  type TransferVO
} from '@/api/transfer'

const router = useRouter()
const loading = ref(false)
const list = ref<TransferVO[]>([])
const total = ref(0)
const pageNum = ref(1)
const activeTab = ref('')

async function fetchData() {
  loading.value = true
  try {
    const res = await getMyInitiatedTransfers({ pageNum: pageNum.value, pageSize: 20 })
    const d = res as any
    let records: TransferVO[] = d.records || []
    if (activeTab.value) {
      records = records.filter((t: TransferVO) => t.status === activeTab.value)
    }
    list.value = records
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function handleTabClick(tab: string) {
  activeTab.value = tab === 'all' ? '' : tab
  fetchData()
}

function handlePageChange(page: number) {
  pageNum.value = page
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
function statusLabel(s: string) {
  const map: Record<string, string> = { draft: '草稿', pending: '待接收', accepted: '已接收', rejected: '已退回', cancelled: '已取消' }
  return map[s] || s
}
function statusTagType(s: string) {
  const map: Record<string, string> = { draft: 'info', pending: 'warning', accepted: 'success', rejected: 'danger', cancelled: 'info' }
  return map[s] || 'info'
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
      <div class="page-title">我发起的流转</div>
      <div class="page-subtitle">跟踪您发起的流转状态变化</div>
    </div>
    <router-link to="/transfer/create" class="btn btn-primary">发起新流转</router-link>
  </div>

  <div class="tabs">
    <div :class="['tab', { active: !activeTab }]" @click="handleTabClick('all')">全部</div>
    <div :class="['tab', { active: activeTab === 'draft' }]" @click="handleTabClick('draft')">草稿</div>
    <div :class="['tab', { active: activeTab === 'pending' }]" @click="handleTabClick('pending')">待接收</div>
    <div :class="['tab', { active: activeTab === 'accepted' }]" @click="handleTabClick('accepted')">已接收</div>
    <div :class="['tab', { active: activeTab === 'rejected' }]" @click="handleTabClick('rejected')">已退回</div>
    <div :class="['tab', { active: activeTab === 'cancelled' }]" @click="handleTabClick('cancelled')">已取消</div>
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
        <el-tag size="small">{{ typeLabel(row.transferType) }}</el-tag>
      </template>
    </el-table-column>
    <el-table-column label="接收人" width="120">
      <template #default="{ row }">{{ row.toOwnerName || row.toSupervisorName || '—' }}</template>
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
    <el-table-column label="操作" width="160" fixed="right">
      <template #default="{ row }">
        <a href="javascript:void(0)" @click="router.push(`/transfer/${row.id}`)" style="color:var(--primary-600)">查看</a>
        <a v-if="row.status === 'pending'" href="javascript:void(0)" style="color:var(--danger);margin-left:8px" @click="handleCancel(row.id)">取消</a>
        <router-link v-if="row.status === 'draft'" :to="`/transfer/create?id=${row.id}`" style="color:var(--primary-600);margin-left:8px">编辑</router-link>
      </template>
    </el-table-column>
  </el-table>

  <div class="pagination">
    <span>共 <b>{{ total }}</b> 条</span>
    <el-pagination v-model:current-page="pageNum" :page-size="20" :total="total" layout="prev, pager, next" @current-change="handlePageChange" />
  </div>
</template>
