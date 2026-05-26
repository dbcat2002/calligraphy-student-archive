<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { STAGE_LABELS } from '@/constants'
import {
  getMyPendingTransfers,
  acceptTransfer,
  rejectTransfer,
  type TransferVO
} from '@/api/transfer'

const router = useRouter()
const loading = ref(false)
const list = ref<TransferVO[]>([])
const total = ref(0)
const pageNum = ref(1)

async function fetchData() {
  loading.value = true
  try {
    const res = await getMyPendingTransfers({ pageNum: pageNum.value, pageSize: 20 })
    const d = res as any
    list.value = d.records || []
    total.value = d.total || 0
  } finally {
    loading.value = false
  }
}

function handlePageChange(page: number) {
  pageNum.value = page
  fetchData()
}

async function handleAccept(id: number) {
  try {
    await ElMessageBox.confirm('确认接收该流转？接收后学员归属将自动更新。', '接收流转', { type: 'warning' })
    await acceptTransfer(id)
    ElMessage.success('接收成功')
    fetchData()
  } catch {}
}

async function handleReject(id: number) {
  try {
    const { value } = await ElMessageBox.prompt('请输入退回原因（必填）', '退回流转', {
      confirmButtonText: '确认退回',
      cancelButtonText: '取消',
      inputValidator: (v: string) => v ? true : '退回原因必填'
    })
    await rejectTransfer(id, value)
    ElMessage.success('已退回')
    fetchData()
  } catch {}
}

function typeLabel(type: string) {
  const map: Record<string, string> = { intra_team: '同团队', cross_team: '跨团队', deal_to_next: '成交转下阶段', no_deal_continue: '未成交继续', supervisor_assign: '主管分配', admin_force: '管理员强制' }
  return map[type] || type
}
function stageLabel(s: string) {
  return STAGE_LABELS[s] || s
}
function fmtTime(t: string) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 16)
}
function timeAgo(t: string) {
  if (!t) return ''
  const diff = Date.now() - new Date(t).getTime()
  const h = Math.floor(diff / 3600000)
  if (h < 1) return '刚刚'
  if (h < 24) return `${h} 小时前`
  return `${Math.floor(h / 24)} 天前`
}

onMounted(() => fetchData())
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">待我接收</div>
      <div class="page-subtitle">需要您处理的流转单 · 接收 / 退回（须填原因）</div>
    </div>
  </div>

  <div v-if="total > 0" class="banner banner-warning">
    <span>⏰</span>
    <div><b>{{ total }} 个流转单等待您处理</b> · 请尽快接收或退回，避免学员沟通断档</div>
  </div>

  <div v-if="!loading && list.length === 0" class="card" style="text-align:center;padding:40px">
    <div style="font-size:48px;opacity:.3">📭</div>
    <div class="text-muted mt-4">暂无待接收的流转单</div>
  </div>

  <div style="display:grid;gap:14px">
    <div v-for="t in list" :key="t.id" class="card">
      <div style="display:flex;gap:16px;align-items:flex-start">
        <div class="avatar-circle" style="width:48px;height:48px;font-size:18px;background:#fb7185;flex-shrink:0;display:flex;align-items:center;justify-content:center;border-radius:50%;color:#fff">{{ t.studentName?.[0] || '?' }}</div>
        <div style="flex:1;min-width:0">
          <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:8px">
            <h3 style="font-size:16px;margin:0">
              <a href="javascript:void(0)" @click="router.push(`/student/${t.studentId}`)">{{ t.studentName }}</a>
            </h3>
            <span class="text-muted text-sm">{{ t.studentNo }}</span>
            <el-tag size="small">{{ typeLabel(t.transferType) }}</el-tag>
            <el-tag v-if="t.isDealt" type="success" size="small">已成交</el-tag>
            <el-tag type="warning" size="small">待接收</el-tag>
          </div>

          <div style="display:grid;grid-template-columns:auto 1fr auto 1fr;gap:4px 16px;font-size:13px;margin-bottom:12px">
            <span class="text-muted">流转单</span><span><a href="javascript:void(0)" @click="router.push(`/transfer/${t.id}`)">{{ t.transferNo }}</a></span>
            <span class="text-muted">发起人</span><span>{{ t.initiatorName }}</span>
            <span class="text-muted">从</span><span>{{ t.fromOwnerName }} · {{ stageLabel(t.fromStage) }}</span>
            <span class="text-muted">到</span><span><b>我</b> · {{ t.toTeamName }}</span>
            <span class="text-muted">类型</span><span>{{ typeLabel(t.transferType) }}</span>
            <span class="text-muted">发起时间</span><span>{{ timeAgo(t.submittedAt) }}</span>
          </div>

          <div v-if="t.stageSummary || t.riskAlert" style="background:var(--gray-50);padding:14px;border-radius:8px;margin-bottom:12px">
            <div v-if="t.stageSummary">
              <div class="text-sm text-muted mb-1">阶段总结</div>
              <div style="font-size:13.5px;line-height:1.7">{{ t.stageSummary }}</div>
            </div>
            <div v-if="t.riskAlert" style="margin-top:10px">
              <div class="text-sm text-muted mb-1">⚠️ 风险提示</div>
              <div style="font-size:13.5px;line-height:1.7">{{ t.riskAlert }}</div>
            </div>
          </div>

          <div style="display:flex;gap:8px">
            <button class="btn btn-default" @click="router.push(`/transfer/${t.id}`)">查看详情</button>
            <div style="flex:1"></div>
            <button v-if="t.transferType !== 'admin_force'" class="btn btn-danger" @click="handleReject(t.id)">退回</button>
            <button class="btn btn-success" @click="handleAccept(t.id)">接收</button>
          </div>
        </div>
      </div>
    </div>
  </div>

  <div v-if="total > 20" class="pagination">
    <span>共 <b>{{ total }}</b> 条</span>
    <el-pagination v-model:current-page="pageNum" :page-size="20" :total="total" layout="prev, pager, next" @current-change="handlePageChange" />
  </div>
</template>

<style scoped>
.text-sm { font-size: 13px; }
.text-muted { color: var(--gray-500); }
.mb-1 { margin-bottom: 4px; }
.mt-4 { margin-top: 16px; }
</style>
