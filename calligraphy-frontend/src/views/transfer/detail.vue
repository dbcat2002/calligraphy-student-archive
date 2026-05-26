<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { STAGE_LABELS } from '@/constants'
import {
  getTransferDetail,
  acceptTransfer,
  rejectTransfer,
  cancelTransfer,
  type TransferVO
} from '@/api/transfer'

const route = useRoute()
const router = useRouter()
const transfer = ref<TransferVO | null>(null)
const loading = ref(true)

async function fetchData() {
  loading.value = true
  try {
    const id = Number(route.params.id)
    const res = await getTransferDetail(id)
    transfer.value = res as any
  } finally {
    loading.value = false
  }
}

async function handleAccept() {
  if (!transfer.value) return
  try {
    await ElMessageBox.confirm('确认接收？接收后学员归属将自动更新。', '接收流转', { type: 'warning' })
    await acceptTransfer(transfer.value.id)
    ElMessage.success('接收成功')
    fetchData()
  } catch {}
}

async function handleReject() {
  if (!transfer.value) return
  try {
    const { value } = await ElMessageBox.prompt('请输入退回原因（必填）', '退回流转', {
      inputValidator: (v: string) => v ? true : '退回原因必填'
    })
    await rejectTransfer(transfer.value!.id, value)
    ElMessage.success('已退回')
    fetchData()
  } catch {}
}

async function handleCancel() {
  if (!transfer.value) return
  try {
    const { value } = await ElMessageBox.prompt('请输入取消原因', '取消流转')
    await cancelTransfer(transfer.value.id, value)
    ElMessage.success('已取消')
    fetchData()
  } catch {}
}

function statusLabel(s: string) {
  const map: Record<string, string> = { draft: '草稿', pending: '待接收', accepted: '已接收', rejected: '已退回', cancelled: '已取消' }
  return map[s] || s
}
function statusTagType(s: string) {
  const map: Record<string, string> = { draft: 'info', pending: 'warning', accepted: 'success', rejected: 'danger', cancelled: 'info' }
  return map[s] || 'info'
}
function typeLabel(type: string) {
  const map: Record<string, string> = { intra_team: '同团队', cross_team: '跨团队', deal_to_next: '成交转下阶段', no_deal_continue: '未成交继续', supervisor_assign: '主管分配', admin_force: '管理员强制' }
  return map[type] || type
}
function stageLabel(s: string) {
  return STAGE_LABELS[s] || s
}
function fmtTime(t: string) {
  if (!t) return '—'
  return t.replace('T', ' ').substring(0, 19)
}
function actionLabel(a: string) {
  const map: Record<string, string> = { create: '创建草稿', submit: '提交', accept: '接收', reject: '退回', cancel: '取消', admin_force_create: '管理员强制创建' }
  return map[a] || a
}

onMounted(() => fetchData())
</script>

<template>
  <div v-if="transfer" class="page-header">
    <div>
      <div class="page-title">流转单 {{ transfer.transferNo }}</div>
      <div class="page-subtitle">学员 {{ transfer.studentName }} · {{ typeLabel(transfer.transferType) }} · {{ transfer.fromOwnerName }} → {{ transfer.toOwnerName || transfer.toSupervisorName }}</div>
    </div>
    <div class="flex gap-2">
      <button class="btn btn-default" @click="router.back()">返回列表</button>
      <button v-if="transfer.status === 'pending'" class="btn btn-danger" @click="handleReject">退回</button>
      <button v-if="transfer.status === 'pending'" class="btn btn-success" @click="handleAccept">接收</button>
      <button v-if="transfer.status === 'draft' || transfer.status === 'pending'" class="btn btn-default" @click="handleCancel">取消</button>
    </div>
  </div>

  <!-- Status Banner -->
  <div v-if="transfer?.status === 'accepted'" class="banner banner-success">
    <span>✓</span>
    <div><b>已接收</b> · 由 {{ transfer.toOwnerName }} 于 {{ fmtTime(transfer.acceptedAt) }} 接收 · 学员归属、阶段、团队、主管均已自动更新 · 原负责人转为有限只读</div>
  </div>
  <div v-if="transfer?.status === 'pending'" class="banner banner-warning">
    <span>⏰</span>
    <div><b>待接收</b> · 等待 {{ transfer.toOwnerName || transfer.toSupervisorName }} 处理</div>
  </div>
  <div v-if="transfer?.status === 'rejected'" class="banner banner-danger">
    <span>❌</span>
    <div><b>已退回</b> · 原因：{{ transfer.rejectReason }}</div>
  </div>

  <div v-if="transfer" class="two-col">
    <!-- Left: Details -->
    <div class="card">
      <div class="card-title mb-4">基本信息</div>
      <div class="dl">
        <dt>流转单号</dt><dd>{{ transfer.transferNo }}</dd>
        <dt>状态</dt><dd><el-tag :type="statusTagType(transfer.status)" size="small">{{ statusLabel(transfer.status) }}</el-tag></dd>
        <dt>类型</dt><dd><el-tag size="small">{{ typeLabel(transfer.transferType) }}</el-tag></dd>
        <dt>是否成交</dt><dd>{{ transfer.isDealt ? '✅ 已成交' : '未成交' }}<span v-if="transfer.isDealt && transfer.orderId" style="margin-left:8px"><a href="javascript:void(0)" @click="router.push(`/student/${transfer.studentId}`)">查看订单</a></span></dd>
        <dt>发起人</dt><dd>{{ transfer.initiatorName }} · {{ transfer.initiatorTeamName }}</dd>
        <dt>接收人</dt><dd>{{ transfer.toOwnerName || transfer.toSupervisorName || '待分配' }} · {{ transfer.toTeamName }}</dd>
        <dt>发起时间</dt><dd>{{ fmtTime(transfer.submittedAt || transfer.createdAt) }}</dd>
        <dt>接收时间</dt><dd>{{ fmtTime(transfer.acceptedAt) }}</dd>
      </div>

      <el-divider />
      <div class="card-title mb-3">学员快照（发起时）</div>
      <div class="dl">
        <dt>学员</dt><dd><a href="javascript:void(0)" @click="router.push(`/student/${transfer.studentId}`)">{{ transfer.studentName }}</a> ({{ transfer.studentNo }})</dd>
        <dt>原阶段</dt><dd>{{ stageLabel(transfer.fromStage) }} → {{ transfer.toTeamName }}</dd>
        <dt>原负责人</dt><dd>{{ transfer.fromOwnerName }} → {{ transfer.toOwnerName || transfer.toSupervisorName }}</dd>
      </div>
    </div>

    <!-- Right: Summary -->
    <div class="card">
      <div v-if="transfer.coreConcerns?.length" class="mb-3">
        <div class="card-title mb-2">核心顾虑</div>
        <div style="display:flex;flex-wrap:wrap;gap:6px">
          <el-tag v-for="c in transfer.coreConcerns" :key="c" size="small" type="warning">{{ c }}</el-tag>
        </div>
      </div>

      <div v-if="transfer.userPersonality?.length" class="mb-3">
        <div class="card-title mb-2">用户性格</div>
        <div style="display:flex;flex-wrap:wrap;gap:6px">
          <el-tag v-for="p in transfer.userPersonality" :key="p" size="small">{{ p }}</el-tag>
        </div>
      </div>

      <div v-if="transfer.currentStatusSummary?.length" class="mb-3">
        <div class="card-title mb-2">当前状态</div>
        <div style="display:flex;flex-wrap:wrap;gap:6px">
          <el-tag v-for="s in transfer.currentStatusSummary" :key="s" size="small" type="success">{{ s }}</el-tag>
        </div>
      </div>

      <div v-if="transfer.stageSummary">
        <el-divider />
        <div class="card-title mb-2">补充说明</div>
        <div style="font-size:13.5px;line-height:1.8;color:var(--gray-700)">{{ transfer.stageSummary }}</div>
      </div>

      <div v-if="transfer.riskAlert">
        <el-divider />
        <div class="card-title mb-2">⚠️ 风险提示</div>
        <div style="font-size:13.5px;line-height:1.8;color:var(--gray-700)">{{ transfer.riskAlert }}</div>
      </div>

      <div v-if="transfer.nextStepAdvice">
        <el-divider />
        <div class="card-title mb-2">🎯 下一步建议</div>
        <div style="font-size:13.5px;line-height:1.8;color:var(--gray-700)">{{ transfer.nextStepAdvice }}</div>
      </div>
    </div>
  </div>

  <!-- Timeline -->
  <div v-if="transfer?.logs?.length" class="card mt-4">
    <div class="card-title mb-4">状态变化时间线</div>
    <div class="timeline">
      <div v-for="log in transfer.logs" :key="log.id" :class="['timeline-item', { success: log.action === 'accept' }]">
        <div class="timeline-time">{{ fmtTime(log.createdAt) }}</div>
        <div class="timeline-title">{{ actionLabel(log.action) }} · {{ log.operatorName }} ({{ log.fromStatus || '—' }} → {{ log.toStatus }})</div>
        <div v-if="log.reason" class="timeline-desc">{{ log.reason }}</div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.dl { display: grid; grid-template-columns: auto 1fr; gap: 6px 16px; font-size: 13.5px; }
.dl dt { color: var(--gray-500); white-space: nowrap; }
.dl dd { margin: 0; }
.text-sm { font-size: 13px; }
.text-muted { color: var(--gray-500); }
.mb-2 { margin-bottom: 8px; }
.mb-3 { margin-bottom: 12px; }
.mb-4 { margin-bottom: 16px; }
.mt-4 { margin-top: 16px; }
.flex { display: flex; }
.gap-2 { gap: 8px; }
</style>
