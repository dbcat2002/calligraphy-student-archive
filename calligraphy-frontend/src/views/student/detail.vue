<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getStudentDetail, getStudentGrowth, getOwnerHistory, getLifecycleEvents, getServiceRecords, type StudentDetailVO, type StudentGrowthVO, type OwnerHistoryVO, type LifecycleEventVO, type ServiceRecordVO } from '@/api/student'
import { getOrdersByStudent, createOrder, type OrderRecordVO, type OrderCreateDTO } from '@/api/order'
import { getOpportunitiesByStudent, createOpportunity, type OpportunityVO, type OpportunityCreateDTO } from '@/api/opportunity'
import { getOperationLogByStudent, type LogOperationVO } from '@/api/log'
import ChatViewer from '@/components/ChatViewer.vue'
import { STAGE_LABELS, STAGE_TAG_TYPE, DEAL_LABELS, PRODUCT_OPTIONS, PRODUCT_AMOUNT } from '@/constants'

const route = useRoute()
const studentId = Number(route.params.id)

const student = ref<StudentDetailVO | null>(null)
const growth = ref<StudentGrowthVO | null>(null)
const ownerHistory = ref<OwnerHistoryVO[]>([])
const lifecycleEvents = ref<LifecycleEventVO[]>([])
const serviceRecords = ref<ServiceRecordVO[]>([])
const orders = ref<OrderRecordVO[]>([])
const opportunities = ref<OpportunityVO[]>([])
const opLogs = ref<LogOperationVO[]>([])
const activeTab = ref('overview')
const loading = ref(false)

const isReadOnly = computed(() => student.value?.permissionLevel === 'READ_ONLY')

const stageLabels = STAGE_LABELS
const intentLabels: Record<string, string> = { A: 'A 强意向', B: 'B 中意向', C: 'C 弱意向', D: 'D 无意向' }
const riskLabels: Record<string, string> = { normal: '正常', attention: '关注', high_risk: '高危', lost: '流失' }
const dealLabels = DEAL_LABELS
const userStatusLabels: Record<string, string> = { just_enrolled: '刚入营', high_engagement: '高参与', starting_silent: '开始沉默', re_active: '重新活跃', starting_consult: '开始咨询', hesitating: '犹豫观察', high_intent: '高意向', dealt: '已成交', stable_learning: '稳定学习', churn_risk: '有流失风险' }
const tagCategoryLabels: Record<string, string> = { learning: '📖 学习类', personality: '😊 性格类', risk: '⚠️ 风险类', conversion: '🎯 转化类' }

const riskTagType = (r: string) => ({ normal: 'success', attention: 'warning', high_risk: 'danger', lost: 'danger' }[r] || 'info')
const stageTagType = (s: string) => (STAGE_TAG_TYPE[s] || 'info') as any
const intentTagType = (i: string) => ({ A: 'danger', B: 'warning', C: 'info', D: 'info' }[i] || 'info')

function formatTime(time: string) {
  if (!time) return ''
  return time.replace('T', ' ').substring(0, 16)
}

function relativeTime(time: string) {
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

function lifecycleIcon(type: string) {
  const map: Record<string, string> = { import: '📥', stage_change: '🔄', deal: '💰', transfer: '🔗', custom: '📌' }
  return map[type] || '📌'
}

async function fetchAll() {
  loading.value = true
  try {
    const [detailRes, growthRes, historyRes, lifecycleRes, recordsRes] = await Promise.all([
      getStudentDetail(studentId),
      getStudentGrowth(studentId),
      getOwnerHistory(studentId),
      getLifecycleEvents(studentId),
      getServiceRecords(studentId)
    ])
    if (detailRes.data.code === 0) student.value = detailRes.data.data
    if (growthRes.data.code === 0) growth.value = growthRes.data.data
    if (historyRes.data.code === 0) ownerHistory.value = historyRes.data.data
    if (lifecycleRes.data.code === 0) lifecycleEvents.value = lifecycleRes.data.data
    if (recordsRes.data.code === 0) serviceRecords.value = recordsRes.data.data
  } finally {
    loading.value = false
  }
}

// Order create
const showOrderCreate = ref(false)
const orderForm = ref<OrderCreateDTO>({ studentId: 0, productType: PRODUCT_OPTIONS[0].value, amount: PRODUCT_AMOUNT[PRODUCT_OPTIONS[0].value] })
const orderStatusLabels: Record<string, string> = { paid: '已支付', refunded: '已退款', cancelled: '已取消' }
const orderStatusTagType = (s: string) => ({ paid: 'success', refunded: 'danger', cancelled: 'info' }[s] || 'info')
function onOrderProductTypeChange(val: string) {
  orderForm.value.amount = PRODUCT_AMOUNT[val] ?? 0
}
async function handleCreateOrder() {
  orderForm.value.studentId = studentId
  try {
    await createOrder(orderForm.value)
    ElMessage.success('订单创建成功')
    showOrderCreate.value = false
    orderForm.value = { studentId: 0, productType: PRODUCT_OPTIONS[0].value, amount: PRODUCT_AMOUNT[PRODUCT_OPTIONS[0].value] }
    loadOrders()
  } catch (e: any) { ElMessage.error(e?.message || '创建失败') }
}
async function loadOrders() {
  try { const res = await getOrdersByStudent(studentId); orders.value = res.data || [] } catch { /* ignore */ }
}

// Opportunity create
const showOppCreate = ref(false)
const oppForm = ref<OpportunityCreateDTO>({ studentId: 0, productType: PRODUCT_OPTIONS[0].value, intentLevel: 'B' })
const oppIntentLabels: Record<string, string> = { A: 'A 强意向', B: 'B 中意向', C: 'C 弱意向', D: 'D 无意向' }
const oppIntentTagType = (i: string) => ({ A: 'danger', B: 'warning', C: 'info', D: 'info' }[i] || 'info')
const oppStatusLabels: Record<string, string> = { open: '进行中', won: '已成交', lost: '已丢失' }
const oppStatusTagType = (s: string) => ({ open: 'info', won: 'success', lost: 'danger' }[s] || 'info')
async function handleCreateOpp() {
  oppForm.value.studentId = studentId
  try {
    await createOpportunity(oppForm.value)
    ElMessage.success('商机创建成功')
    showOppCreate.value = false
    oppForm.value = { studentId: 0, productType: PRODUCT_OPTIONS[0].value, intentLevel: 'B' }
    loadOpportunities()
  } catch (e: any) { ElMessage.error(e?.message || '创建失败') }
}
async function loadOpportunities() {
  try { const res = await getOpportunitiesByStudent(studentId); opportunities.value = res.data || [] } catch { /* ignore */ }
}
async function loadOpLogs() {
  try { const res = await getOperationLogByStudent(studentId); opLogs.value = res.data || [] } catch { /* ignore */ }
}

const opActionTagClass = (a: string) => {
  if (['create', 'import_start', 'create_grant', 'login'].includes(a)) return 'tag-success'
  if (['update', 'mark_important', 'assign_perm', 'change_supervisor', 'accept', 'submit', 'supervisor_assign'].includes(a)) return 'tag-warning'
  if (['delete', 'reject', 'revoke_grant', 'logout'].includes(a)) return 'tag-danger'
  if (['unmark_important', 'cancel', 'import_finish', 'export'].includes(a)) return 'tag-info'
  if (['assign_perm', 'change_supervisor', 'admin_force'].includes(a)) return 'tag-purple'
  return 'tag-info'
}

onMounted(() => {
  fetchAll()
  loadOrders()
  loadOpportunities()
  loadOpLogs()
})
</script>

<template>
  <div v-if="student" v-loading="loading">
    <!-- 只读提示 -->
    <div v-if="isReadOnly" class="banner banner-warning" style="margin-bottom:16px">
      <span>🔒</span>
      <div>您是此学员的历史承接人，当前为只读视图。您可查看基础信息和您承接期间的服务记录，但不能编辑。</div>
    </div>

    <!-- 学员档案头 -->
    <div class="card mb-4" style="display:flex;gap:20px;align-items:flex-start">
      <div class="avatar-circle avatar-lg" :style="{ background: ['#fb7185','#0ea5e9','#f59e0b','#10b981','#8b5cf6','#ef4444'][student.id % 6] }">{{ student.name?.[0] }}</div>
      <div style="flex:1">
        <div style="display:flex;align-items:center;gap:10px;margin-bottom:6px">
          <h2 style="font-size:20px;color:var(--gray-900)">{{ student.name }}</h2>
          <span class="text-muted">{{ student.wechatNickname }}</span>
          <el-tag :type="stageTagType(student.currentStage)" size="small">{{ stageLabels[student.currentStage] }}</el-tag>
          <el-tag v-if="student.intentLevel" :type="intentTagType(student.intentLevel)" size="small">{{ intentLabels[student.intentLevel] }}</el-tag>
          <el-tag :type="riskTagType(student.riskStatus)" size="small">{{ riskLabels[student.riskStatus] }}</el-tag>
          <el-tag v-if="student.userStatus" size="small">{{ userStatusLabels[student.userStatus] }}</el-tag>
          <el-tag v-if="student.trainingCampPeriod" size="small">{{ student.trainingCampPeriod }}</el-tag>
        </div>
        <div class="dl" style="grid-template-columns:repeat(4, auto 1fr); max-width:none">
          <dt>编号</dt><dd>{{ student.studentNo }}</dd>
          <dt>手机号</dt><dd>{{ student.phone }}</dd>
          <dt>城市</dt><dd>{{ student.city || '—' }}</dd>
          <dt>年龄段</dt><dd>{{ student.ageRange || '—' }}</dd>
          <dt>来源渠道</dt><dd>{{ student.sourceChannel || '—' }}</dd>
          <dt>当前负责人</dt><dd><b>{{ student.currentOwnerName }}</b>（{{ student.currentTeamName }} · {{ student.currentSupervisorName }}下属）</dd>
          <dt>入营时间</dt><dd>{{ student.enrollmentDate || '—' }}</dd>
          <dt>创建时间</dt><dd>{{ formatTime(student.createdAt) }}</dd>
        </div>
      </div>
      <div v-if="!isReadOnly" class="flex gap-2" style="flex-direction:column">
        <button class="btn btn-primary">🔄 发起流转</button>
        <button class="btn btn-default">✏️ 编辑信息</button>
        <button class="btn btn-default">🏷️ 添加标签</button>
        <button class="btn btn-default">📝 添加服务记录</button>
      </div>
    </div>

    <!-- 学员成长概览 -->
    <div v-if="growth" class="card mb-4" style="background:linear-gradient(135deg, #f0f4ff 0%, #faf5ff 100%); border:1px solid #e0e7ff">
      <div class="card-header" style="border-bottom-color:#e0e7ff">
        <div class="card-title">📊 学员成长概览</div>
        <span class="text-sm text-muted">让接手老师第一眼知道：这个学员目前是什么情况</span>
      </div>
      <div style="display:grid;grid-template-columns:repeat(6,1fr);gap:12px">
        <div style="text-align:center;padding:12px 8px;background:var(--gray-50);border-radius:8px">
          <div style="font-size:12px;color:var(--gray-500)">已学习天数</div>
          <div style="font-size:16px;font-weight:700;color:var(--primary-600);margin-top:4px">{{ growth.learningDays }} 天</div>
        </div>
        <div style="text-align:center;padding:12px 8px;background:var(--gray-50);border-radius:8px">
          <div style="font-size:12px;color:var(--gray-500)">当前状态</div>
          <div style="font-size:16px;font-weight:700;color:var(--success);margin-top:4px">{{ userStatusLabels[growth.currentUserStatus] || growth.currentUserStatus }}</div>
        </div>
        <div style="text-align:center;padding:12px 8px;background:var(--gray-50);border-radius:8px">
          <div style="font-size:12px;color:var(--gray-500)">当前风险</div>
          <div style="font-size:16px;font-weight:700;color:var(--warning);margin-top:4px">{{ riskLabels[growth.currentRiskStatus] || growth.currentRiskStatus }}</div>
        </div>
        <div style="text-align:center;padding:12px 8px;background:var(--gray-50);border-radius:8px">
          <div style="font-size:12px;color:var(--gray-500)">最近互动</div>
          <div style="font-size:14px;font-weight:600;color:var(--gray-900);margin-top:4px">{{ growth.lastInteractionTime }}</div>
        </div>
        <div style="text-align:center;padding:12px 8px;background:var(--gray-50);border-radius:8px">
          <div style="font-size:12px;color:var(--gray-500)">最近交作业</div>
          <div style="font-size:14px;font-weight:600;color:var(--gray-900);margin-top:4px">暂无数据</div>
        </div>
        <div style="text-align:center;padding:12px 8px;background:var(--gray-50);border-radius:8px">
          <div style="font-size:12px;color:var(--gray-500)">当前建议</div>
          <div style="font-size:13px;font-weight:600;color:var(--primary-600);margin-top:4px">{{ growth.currentAdvice }}</div>
        </div>
      </div>
    </div>

    <!-- 生命周期时间轴 -->
    <div v-if="lifecycleEvents.length" class="card mb-4">
      <div class="card-header">
        <div class="card-title">🕐 生命周期时间轴</div>
      </div>
      <div class="timeline">
        <div v-for="event in lifecycleEvents" :key="event.id" class="timeline-item">
          <div class="timeline-time">{{ formatTime(event.eventTime) }} · {{ event.operatorName || '系统' }}</div>
          <div class="timeline-title">{{ lifecycleIcon(event.eventType) }} {{ event.eventName }}</div>
        </div>
      </div>
    </div>

    <!-- 7 Tab -->
    <el-tabs v-model="activeTab">
      <el-tab-pane label="📋 概览" name="overview">
        <div class="two-col">
          <!-- 基础信息 -->
          <div class="card">
            <div class="card-header"><div class="card-title">基础信息</div></div>
            <div class="dl">
              <dt>姓名</dt><dd>{{ student.name }}</dd>
              <dt>微信昵称</dt><dd>{{ student.wechatNickname || '—' }}</dd>
              <dt>手机号</dt><dd>{{ student.phone || '—' }}</dd>
              <dt>微信号</dt><dd>{{ student.wechatId || '—' }}</dd>
              <dt>企微客户ID</dt><dd>{{ student.externalCustomerId || '—' }}</dd>
              <dt>性别</dt><dd>{{ student.gender === 'male' ? '男' : student.gender === 'female' ? '女' : '—' }}</dd>
              <dt>年龄</dt><dd>{{ student.age || '—' }}</dd>
              <dt>城市</dt><dd>{{ student.city || '—' }}</dd>
              <dt>年龄段</dt><dd>{{ student.ageRange || '—' }}</dd>
              <dt>职业/身份</dt><dd>{{ student.occupation || '—' }}</dd>
              <dt>是否退休</dt><dd>{{ student.isRetired === 1 ? '是' : student.isRetired === 0 ? '否' : '—' }}</dd>
              <dt>来源渠道</dt><dd>{{ student.sourceChannel || '—' }}</dd>
              <dt>训练营期数</dt><dd>{{ student.trainingCampPeriod || '—' }}</dd>
              <dt>初步情况概述</dt><dd style="font-weight:400;line-height:1.6">{{ student.initialOverview || '—' }}</dd>
            </div>
          </div>

          <!-- 归属信息 -->
          <div class="card">
            <div class="card-header"><div class="card-title">归属信息（核心）</div></div>
            <div class="dl">
              <dt>当前阶段</dt><dd><el-tag :type="stageTagType(student.currentStage)" size="small">{{ stageLabels[student.currentStage] }}</el-tag></dd>
              <dt>所属团队</dt><dd>{{ student.currentTeamName }}</dd>
              <dt>当前负责人</dt><dd><b>{{ student.currentOwnerName }}</b></dd>
              <dt>当前主管</dt><dd>{{ student.currentSupervisorName }}</dd>
              <dt>分配状态</dt><dd><el-tag :type="student.assignmentStatus === 'assigned' ? 'success' : 'warning'" size="small">{{ student.assignmentStatus === 'assigned' ? '已分配' : '待分配' }}</el-tag></dd>
              <dt>意向等级</dt><dd><el-tag :type="intentTagType(student.intentLevel)" size="small">{{ intentLabels[student.intentLevel] || '—' }}</el-tag></dd>
              <dt>风险状态</dt><dd><el-tag :type="riskTagType(student.riskStatus)" size="small">{{ riskLabels[student.riskStatus] }}</el-tag></dd>
              <dt>成交状态</dt><dd><el-tag :type="student.dealStatus !== 'none' ? 'success' : 'info'" size="small">{{ dealLabels[student.dealStatus] }}</el-tag></dd>
              <dt>用户状态</dt><dd><el-tag size="small">{{ userStatusLabels[student.userStatus] || '—' }}</el-tag></dd>
            </div>
            <div class="divider"></div>
            <div class="text-sm text-muted">📍 此学员当前归 <b>{{ student.currentOwnerName }}</b> 负责。如需流转，请走流转流程。</div>
          </div>
        </div>

        <!-- 标签 -->
        <div v-if="student.tagsByCategory" class="card mt-4">
          <div class="card-header">
            <div class="card-title">🏷️ 标签</div>
            <div v-if="!isReadOnly"><a href="javascript:void(0)" class="text-sm">+ 手动添加标签</a></div>
          </div>
          <div v-for="(tags, category) in student.tagsByCategory" :key="category" style="margin-bottom:12px">
            <div style="font-size:12px;color:var(--gray-500);margin-bottom:6px;font-weight:500">{{ tagCategoryLabels[category] || category }}</div>
            <div class="flex gap-2" style="flex-wrap:wrap">
              <el-tag v-for="tag in tags" :key="tag.id" :color="tag.tagColor" style="color:#fff;border:none">
                {{ tag.sourceType === 'auto' ? '🤖 ' : '' }}{{ tag.tagName }}
              </el-tag>
            </div>
          </div>
        </div>

        <!-- 会员活跃和认可度 -->
        <div v-if="student.activityLevel" class="card mt-4">
          <div class="card-header"><div class="card-title">❤️ 会员活跃和认可度</div></div>
          <div class="two-col">
            <div class="dl">
              <dt>活跃度</dt><dd>{{ student.activityLevel || '—' }}</dd>
              <dt>服务参与度</dt><dd>{{ student.serviceParticipation || '—' }}</dd>
              <dt>班级融入度</dt><dd>{{ student.classIntegration || '—' }}</dd>
              <dt>当前满意度</dt><dd>{{ student.currentSatisfaction || '—' }}</dd>
              <dt>最满意点</dt><dd>{{ student.bestPoint || '—' }}</dd>
              <dt>最大不满点</dt><dd>{{ student.worstPoint || '—' }}</dd>
            </div>
            <div class="dl">
              <dt>对老师信任度</dt><dd>{{ student.teacherTrust || '—' }}</dd>
              <dt>对班主任信任度</dt><dd>{{ student.classTeacherTrust || '—' }}</dd>
              <dt>对社群归属感</dt><dd>{{ student.communityBelonging || '—' }}</dd>
              <dt>是否愿意分享</dt><dd>{{ student.willingToShare || '—' }}</dd>
              <dt>传播意愿</dt><dd>{{ student.spreadWillingness || '—' }}</dd>
              <dt>情绪价值需求</dt><dd>{{ student.emotionalValueNeed || '—' }}</dd>
              <dt>陪伴需求</dt><dd>{{ student.companionshipNeed || '—' }}</dd>
            </div>
          </div>
        </div>

        <!-- 消费能力 -->
        <div v-if="student.paymentAbility" class="card mt-4">
          <div class="card-header"><div class="card-title">💳 会员消费能力初级判断</div></div>
          <div class="dl" style="grid-template-columns:140px 1fr 140px 1fr">
            <dt>支付能力初判</dt><dd>{{ student.paymentAbility || '—' }}</dd>
            <dt>是否需要重点跟进</dt><dd>{{ student.needFocusFollowup === 1 ? '是' : '否' }}</dd>
            <dt>历史消费能力</dt><dd>{{ student.historicalConsumption || '—' }}</dd>
            <dt>对价格敏感度</dt><dd>{{ student.priceSensitivity || '—' }}</dd>
            <dt>高客单接受度</dt><dd>{{ student.highTicketAcceptance || '—' }}</dd>
            <dt>是否适合做案例</dt><dd>{{ student.suitableAsCase === 1 ? '是' : '否' }}</dd>
            <dt>对会员权益最感兴趣点</dt><dd style="grid-column:span 3">{{ student.interestedMemberBenefit || '—' }}</dd>
          </div>
        </div>

        <!-- 赠送产品 -->
        <div v-if="student.giftProducts?.length" class="card mt-4">
          <div class="card-header"><div class="card-title">🎁 赠送产品/权益</div></div>
          <el-table :data="student.giftProducts" size="small">
            <el-table-column prop="productName" label="赠送产品" />
            <el-table-column prop="giftDate" label="赠送日期" width="120" />
            <el-table-column prop="validUntil" label="有效期" width="120" />
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-tag :type="row.status === 'active' ? 'success' : 'info'" size="small">{{ row.status === 'active' ? '有效' : '已过期' }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>

      <el-tab-pane :label="`📝 服务记录 (${serviceRecords.length})`" name="service-records">
        <div v-if="serviceRecords.length" class="timeline">
          <div v-for="record in serviceRecords" :key="record.id" :class="['timeline-item', record.serviceType === 'phone' ? 'success' : record.serviceType === 'live' ? 'warning' : '']">
            <div class="timeline-time">{{ formatTime(record.createdAt) }} · {{ record.ownerName }} · {{ record.serviceType === 'phone' ? '电话沟通' : record.serviceType === 'wechat' ? '微信跟进' : record.serviceType === 'live' ? '直播间互动' : record.serviceType }}</div>
            <div class="timeline-title">{{ record.content }}</div>
          </div>
        </div>
        <div v-else class="empty"><p>暂无服务记录</p></div>
      </el-tab-pane>

      <el-tab-pane label="💬 聊天记录" name="chat">
        <ChatViewer :studentId="studentId" :studentName="student?.name" :studentNo="student?.studentNo" />
      </el-tab-pane>

      <el-tab-pane label="🔄 流转历史" name="transfer">
        <div v-if="ownerHistory.length" class="timeline">
          <div v-for="h in ownerHistory" :key="h.id" :class="['timeline-item', h.endedAt ? '' : 'success']">
            <div class="timeline-time">{{ formatTime(h.startedAt) }}{{ h.endedAt ? ' → ' + formatTime(h.endedAt) : '（当前）' }}</div>
            <div class="timeline-title">归属：<b>{{ h.ownerName }}</b>（{{ h.teamName }} · {{ h.stage }}）</div>
            <div class="timeline-desc">来源：{{ h.sourceType === 'initial' ? '初始绑定' : h.sourceType }}</div>
          </div>
        </div>
        <div v-else class="text-sm text-muted">此学员从未发生过流转。</div>
      </el-tab-pane>

      <el-tab-pane :label="`💰 订单 (${orders.length})`" name="order">
        <div style="margin-bottom:12px" v-if="!isReadOnly">
          <button class="btn btn-primary" @click="showOrderCreate = true">➕ 新建订单</button>
        </div>
        <table v-if="orders.length" class="table">
          <thead><tr><th>订单号</th><th>产品</th><th>金额</th><th>负责人</th><th>成交时间</th><th>状态</th></tr></thead>
          <tbody>
            <tr v-for="order in orders" :key="order.id" :style="{ opacity: order.status === 'cancelled' ? 0.5 : 1 }">
              <td>{{ order.orderNo }}</td>
              <td>{{ order.productType }}</td>
              <td>¥{{ order.amount?.toLocaleString() }}</td>
              <td>{{ order.ownerName }}</td>
              <td>{{ order.dealAt ? order.dealAt.substring(0, 16).replace('T', ' ') : '-' }}</td>
              <td><el-tag :type="orderStatusTagType(order.status)" size="small">{{ orderStatusLabels[order.status] || order.status }}</el-tag></td>
            </tr>
          </tbody>
        </table>
        <div v-else class="empty"><p>暂无订单记录</p></div>

        <el-dialog v-model="showOrderCreate" title="新建订单" width="480px">
          <el-form label-width="80px">
            <el-form-item label="产品" required>
              <el-select v-model="orderForm.productType" @change="onOrderProductTypeChange" style="width:100%">
                <el-option v-for="p in PRODUCT_OPTIONS" :key="p.value" :label="p.label" :value="p.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="金额">
              <el-input-number v-model="orderForm.amount" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
            <el-form-item label="备注">
              <el-input v-model="orderForm.remark" type="textarea" :rows="2" />
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="showOrderCreate = false">取消</el-button>
            <el-button type="primary" @click="handleCreateOrder">确认创建</el-button>
          </template>
        </el-dialog>
      </el-tab-pane>

      <el-tab-pane :label="`🎯 商机 (${opportunities.length})`" name="opportunity">
        <div style="margin-bottom:12px" v-if="!isReadOnly">
          <button class="btn btn-primary" @click="showOppCreate = true">➕ 新建商机</button>
        </div>
        <table v-if="opportunities.length" class="table">
          <thead><tr><th>产品</th><th>意向</th><th>预期金额</th><th>预期成交</th><th>下一步</th><th>状态</th></tr></thead>
          <tbody>
            <tr v-for="opp in opportunities" :key="opp.id">
              <td>{{ opp.productType }}</td>
              <td><el-tag :type="oppIntentTagType(opp.intentLevel)" size="small">{{ oppIntentLabels[opp.intentLevel] || opp.intentLevel }}</el-tag></td>
              <td>{{ opp.expectedAmount ? '¥' + opp.expectedAmount.toLocaleString() : '-' }}</td>
              <td>{{ opp.expectedDealAt ? opp.expectedDealAt.substring(0, 10) : '-' }}</td>
              <td>{{ opp.nextAction || '-' }}</td>
              <td><el-tag :type="oppStatusTagType(opp.status)" size="small">{{ oppStatusLabels[opp.status] || opp.status }}</el-tag></td>
            </tr>
          </tbody>
        </table>
        <div v-else class="empty"><p>暂无商机记录</p></div>

        <el-dialog v-model="showOppCreate" title="新建商机" width="480px">
          <el-form label-width="90px">
            <el-form-item label="产品">
              <el-select v-model="oppForm.productType" style="width:100%">
                <el-option v-for="p in PRODUCT_OPTIONS" :key="p.value" :label="p.label" :value="p.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="意向等级">
              <el-select v-model="oppForm.intentLevel" style="width:100%">
                <el-option label="A 强意向" value="A" />
                <el-option label="B 中意向" value="B" />
                <el-option label="C 弱意向" value="C" />
                <el-option label="D 无意向" value="D" />
              </el-select>
            </el-form-item>
            <el-form-item label="预期金额">
              <el-input-number v-model="oppForm.expectedAmount" :min="0" :precision="2" style="width:100%" />
            </el-form-item>
            <el-form-item label="预期成交时间">
              <el-input v-model="oppForm.expectedDealAt" placeholder="yyyy-MM-dd" style="width:100%" />
            </el-form-item>
            <el-form-item label="描述">
              <el-input v-model="oppForm.description" type="textarea" :rows="2" />
            </el-form-item>
            <el-form-item label="下一步">
              <el-input v-model="oppForm.nextAction" />
            </el-form-item>
          </el-form>
          <template #footer>
            <el-button @click="showOppCreate = false">取消</el-button>
            <el-button type="primary" @click="handleCreateOpp">确认创建</el-button>
          </template>
        </el-dialog>
      </el-tab-pane>

      <el-tab-pane :label="`📜 操作日志 (${opLogs.length})`" name="log">
        <table class="table" v-if="opLogs.length">
          <thead><tr><th>操作人</th><th>动作</th><th>对象</th><th>对象ID</th><th>结果</th><th>IP</th><th>时间</th></tr></thead>
          <tbody>
            <tr v-for="log in opLogs" :key="log.id" :style="log.success === false ? 'background:#fef2f2' : ''">
              <td>{{ log.operatorName }}</td>
              <td><span :class="['tag', opActionTagClass(log.action)]">{{ log.action }}</span></td>
              <td>{{ log.targetType }}</td>
              <td>{{ log.targetId || '—' }}</td>
              <td>
                <span v-if="log.success" class="tag tag-success">成功</span>
                <span v-else class="tag tag-danger">失败{{ log.failReason ? ' ' + log.failReason.substring(0, 20) : '' }}</span>
              </td>
              <td>{{ log.ip || '—' }}</td>
              <td>{{ formatTime(log.createdAt) }}</td>
            </tr>
          </tbody>
        </table>
        <div v-else class="empty"><div class="empty-icon">📜</div><p>暂无操作日志</p></div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<style scoped>
.tag { display: inline-block; padding: 2px 8px; border-radius: 4px; font-size: 12px; font-weight: 500; }
.tag-success { color: #059669; background: #d1fae5; }
.tag-danger { color: #dc2626; background: #fee2e2; }
.tag-warning { color: #d97706; background: #fef3c7; }
.tag-info { color: #6b7280; background: #f3f4f6; }
.tag-purple { color: #7c3aed; background: #ede9fe; }
</style>
