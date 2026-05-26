<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { getDashboard, type DashboardVO } from '@/api/dashboard'

const router = useRouter()
const dashboard = ref<DashboardVO | null>(null)

async function loadDashboard() {
  try {
    const res = await getDashboard()
    dashboard.value = res as unknown as DashboardVO
  } catch { /* ignore */ }
}

function goToTransferPending() {
  router.push('/transfer/pending')
}

function goToStudentCreate() {
  router.push('/student/create')
}

function goToStudentImport() {
  router.push('/student/import')
}

const stageIcons: Record<string, string> = { '训练营': '🏕️', '陪伴营': '🌿', '会员服务': '💎' }
const stageColors: Record<string, string> = {
  '训练营': 'linear-gradient(90deg,#6366f1,#8b5cf6)',
  '陪伴营': 'linear-gradient(90deg,#10b981,#059669)',
  '会员服务': 'linear-gradient(90deg,#f59e0b,#d97706)'
}

const funnelMax = (val: number) => {
  if (!dashboard.value?.transferFunnel) return 100
  const max = Math.max(
    dashboard.value.transferFunnel.initiated,
    dashboard.value.transferFunnel.submitted || 1
  )
  return Math.max(Math.round(val / max * 100), 4)
}

const activityTypeClass = (type: string) => {
  if (type === 'success') return 'success'
  if (type === 'warning') return 'warning'
  if (type === 'muted') return 'muted'
  return ''
}

onMounted(loadDashboard)
</script>

<template>
  <div v-if="dashboard">
    <div class="page-header">
      <div>
        <div class="page-title">👋 你好，欢迎回来</div>
        <div class="page-subtitle">学员档案系统 · 让任何学员的归属"一句话查清楚"</div>
      </div>
      <div class="flex gap-2">
        <button class="btn btn-default" @click="goToStudentImport">📥 导入学员</button>
        <button class="btn btn-primary" @click="goToStudentCreate">➕ 新增学员</button>
      </div>
    </div>

    <!-- Pending transfer alert -->
    <div v-if="dashboard.pendingTransfers > 0" class="banner banner-warning" @click="goToTransferPending" style="cursor:pointer">
      <span style="font-size:18px">⏰</span>
      <div><b>{{ dashboard.pendingTransfers }} 个流转单待你处理</b>&nbsp;·&nbsp;请尽快接收或退回&nbsp;
        <a style="margin-left:8px">立即处理 →</a>
      </div>
    </div>

    <!-- Stat cards -->
    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-label">活跃学员（当前归属我）</div>
        <div class="stat-value">{{ dashboard.activeStudents }}</div>
        <div class="stat-trend">↑ 本周 +{{ dashboard.weeklyNew }}</div>
        <div class="stat-icon" style="background:#e0e7ff;color:#4338ca">👥</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">本周新增</div>
        <div class="stat-value">{{ dashboard.weeklyNew }}</div>
        <div class="stat-trend">新入营学员</div>
        <div class="stat-icon" style="background:#d1fae5;color:#047857">📈</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">待我接收流转</div>
        <div class="stat-value">{{ dashboard.pendingTransfers }}</div>
        <div class="stat-trend down">需在 24h 内处理</div>
        <div class="stat-icon" style="background:#fef3c7;color:#b45309">📨</div>
      </div>
      <div class="stat-card">
        <div class="stat-label">本周成交</div>
        <div class="stat-value">{{ dashboard.weeklyDeals }}</div>
        <div class="stat-trend">↑ {{ dashboard.weeklyDealDetail }}</div>
        <div class="stat-icon" style="background:#fce7f3;color:#be185d">💰</div>
      </div>
    </div>

    <div class="two-col">
      <!-- Team distribution -->
      <div class="card">
        <div class="card-header">
          <div class="card-title">📊 各团队学员分布</div>
          <router-link to="/student" class="text-sm">查看全部 →</router-link>
        </div>
        <div style="display:grid;gap:14px;">
          <div v-for="team in dashboard.teamDistribution" :key="team.stage">
            <div style="display:flex;justify-content:space-between;margin-bottom:4px;">
              <span>{{ stageIcons[team.stage] || '' }} {{ team.stage }}</span>
              <span class="text-muted text-sm">{{ team.total }} 人 · 活跃 {{ team.active }}</span>
            </div>
            <div style="height:8px;background:var(--gray-100);border-radius:4px;overflow:hidden;">
              <div :style="{ width: Math.max(Math.round(team.total / (dashboard.activeStudents || 1) * 100), 4) + '%', height: '100%', background: stageColors[team.stage] || '#6366f1' }"></div>
            </div>
          </div>
        </div>
      </div>

      <!-- Transfer funnel -->
      <div class="card" v-if="dashboard.transferFunnel">
        <div class="card-header">
          <div class="card-title">🎯 流转转化漏斗（本月）</div>
          <span class="text-sm text-muted">数据来源：stu_transfer 表</span>
        </div>
        <div style="display:grid;gap:10px;font-size:13px;">
          <div class="flex items-center gap-3">
            <span style="width:80px">已发起</span>
            <div :style="{ flex: 1, background: '#e0e7ff', height: '28px', borderRadius: '4px', width: funnelMax(dashboard.transferFunnel.initiated) + '%', display: 'flex', alignItems: 'center', padding: '0 10px', color: '#4338ca', fontWeight: 600 }">{{ dashboard.transferFunnel.initiated }}</div>
          </div>
          <div class="flex items-center gap-3">
            <span style="width:80px">已提交</span>
            <div :style="{ flex: 1, background: '#fef3c7', height: '28px', borderRadius: '4px', width: funnelMax(dashboard.transferFunnel.submitted) + '%', display: 'flex', alignItems: 'center', padding: '0 10px', color: '#b45309', fontWeight: 600 }">{{ dashboard.transferFunnel.submitted }}</div>
          </div>
          <div class="flex items-center gap-3">
            <span style="width:80px">已接收</span>
            <div :style="{ flex: 1, background: '#d1fae5', height: '28px', borderRadius: '4px', width: funnelMax(dashboard.transferFunnel.accepted) + '%', display: 'flex', alignItems: 'center', padding: '0 10px', color: '#047857', fontWeight: 600 }">{{ dashboard.transferFunnel.accepted }}</div>
          </div>
          <div class="flex items-center gap-3">
            <span style="width:80px">已退回</span>
            <div :style="{ flex: 1, background: '#fee2e2', height: '28px', borderRadius: '4px', width: funnelMax(dashboard.transferFunnel.rejected) + '%', display: 'flex', alignItems: 'center', padding: '0 10px', color: '#b91c1c', fontWeight: 600 }">{{ dashboard.transferFunnel.rejected }}</div>
          </div>
          <div class="flex items-center gap-3">
            <span style="width:80px">已取消</span>
            <div :style="{ flex: 1, background: 'var(--gray-100)', height: '28px', borderRadius: '4px', width: funnelMax(dashboard.transferFunnel.cancelled) + '%', display: 'flex', alignItems: 'center', padding: '0 10px', color: 'var(--gray-700)', fontWeight: 600 }">{{ dashboard.transferFunnel.cancelled }}</div>
          </div>
        </div>
        <div class="text-sm text-muted mt-3">接收率 <b style="color:var(--success)">{{ dashboard.transferFunnel.acceptRate }}%</b> · 退回率 {{ dashboard.transferFunnel.rejectRate }}%</div>
      </div>
    </div>

    <!-- Recent activities -->
    <div class="card mt-4">
      <div class="card-header">
        <div class="card-title">⏱️ 最近活动</div>
        <router-link to="/log" class="text-sm">查看全部日志 →</router-link>
      </div>
      <div class="timeline">
        <div v-for="(act, i) in dashboard.recentActivities" :key="i" :class="['timeline-item', activityTypeClass(act.type)]">
          <div class="timeline-time">{{ act.time }}</div>
          <div class="timeline-title">{{ act.title }}</div>
          <div v-if="act.desc" class="timeline-desc">{{ act.desc }}</div>
        </div>
        <div v-if="!dashboard.recentActivities?.length" class="empty"><div class="empty-icon">📭</div><p>暂无活动</p></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.stat-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 16px; margin-bottom: 20px; }
.stat-card {
  position: relative; padding: 20px; border-radius: 10px; border: 1px solid var(--gray-200);
  background: #fff; overflow: hidden;
}
.stat-label { font-size: 13px; color: var(--gray-500); margin-bottom: 8px; }
.stat-value { font-size: 32px; font-weight: 700; line-height: 1.2; }
.stat-trend { font-size: 12px; color: var(--green-600, #059669); margin-top: 6px; }
.stat-trend.down { color: var(--amber-600, #d97706); }
.stat-icon {
  position: absolute; top: 16px; right: 16px; width: 40px; height: 40px;
  border-radius: 10px; display: flex; align-items: center; justify-content: center; font-size: 20px;
}
.flex { display: flex; }
.gap-2 { gap: 8px; }
.gap-3 { gap: 12px; }
.items-center { align-items: center; }
.text-sm { font-size: 13px; }
.text-muted { color: var(--gray-500); }
.mt-3 { margin-top: 12px; }
.mt-4 { margin-top: 16px; }
.two-col { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.timeline { display: grid; gap: 12px; }
.timeline-item { padding: 10px 12px; border-left: 3px solid var(--gray-300); border-radius: 0 6px 6px 0; background: #fafbfc; }
.timeline-item.success { border-left-color: #059669; }
.timeline-item.warning { border-left-color: #d97706; }
.timeline-item.muted { border-left-color: #9ca3af; opacity: 0.7; }
.timeline-time { font-size: 12px; color: var(--gray-400); }
.timeline-title { font-size: 14px; font-weight: 500; margin-top: 2px; }
.timeline-desc { font-size: 12px; color: var(--gray-500); margin-top: 4px; line-height: 1.5; }

@media (max-width: 768px) {
  .stat-grid { grid-template-columns: repeat(2, 1fr); }
  .two-col { grid-template-columns: 1fr; }
}
</style>
