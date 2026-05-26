<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createStudent } from '@/api/student'
import { getTeamList, type TeamVO } from '@/api/system'
import { STAGE_TRAINING, STAGE_OPTIONS, DEAL_OPTIONS } from '@/constants'

const router = useRouter()
const loading = ref(false)
const teamOptions = ref<TeamVO[]>([])

const form = ref({
  name: '',
  wechatNickname: '',
  phone: '',
  wechatId: '',
  externalCustomerId: '',
  gender: '',
  age: null as number | null,
  birthday: '',
  city: '',
  ageRange: '',
  occupation: '',
  maritalStatus: '',
  isRetired: null as number | null,
  freeTimeSlots: '',
  sourceChannel: '',
  memberDockingDate: '',
  initialOverview: '',
  interestedMemberBenefit: '',
  currentStage: STAGE_TRAINING,
  currentTeamId: null as number | null,
  trainingCampPeriod: '',
  currentOwnerId: null as number | null,
  userStatus: 'stable_learning',
  intentLevel: 'D',
  riskStatus: 'normal',
  dealStatus: 'none',
  remark: '',
  activityLevel: '',
  serviceParticipation: '',
  classIntegration: '',
  currentSatisfaction: '',
  bestPoint: '',
  worstPoint: '',
  teacherTrust: '',
  classTeacherTrust: '',
  communityBelonging: '',
  willingToShare: '',
  spreadWillingness: '',
  emotionalValueNeed: '',
  companionshipNeed: '',
  paymentAbility: '',
  needFocusFollowup: null as number | null,
  priceSensitivity: '',
  highTicketAcceptance: '',
  suitableAsCase: null as number | null,
  historicalConsumption: ''
})

const ageRangeOptions = ['50-55', '56-60', '61-65', '66+']
const sourceOptions = ['抖音直播', '线下活动', '转介绍']
const genderOptions = [{ value: 'male', label: '男' }, { value: 'female', label: '女' }]
const stageOptions = STAGE_OPTIONS
const intentOptions = [{ value: 'A', label: 'A 强意向' }, { value: 'B', label: 'B 中意向' }, { value: 'C', label: 'C 弱意向' }, { value: 'D', label: 'D 无意向' }]
const riskOptions = [{ value: 'normal', label: '正常' }, { value: 'attention', label: '关注' }, { value: 'high_risk', label: '高危' }, { value: 'lost', label: '流失' }]
const dealOptions = DEAL_OPTIONS
const userStatusOptions = [
  { value: 'just_enrolled', label: '刚入营' }, { value: 'high_engagement', label: '高参与' },
  { value: 'starting_silent', label: '开始沉默' }, { value: 're_active', label: '重新活跃' },
  { value: 'starting_consult', label: '开始咨询' }, { value: 'hesitating', label: '犹豫观察' },
  { value: 'high_intent', label: '高意向' }, { value: 'dealt', label: '已成交' },
  { value: 'stable_learning', label: '稳定学习' }, { value: 'churn_risk', label: '有流失风险' }
]
const lowMidHighOptions = [{ value: 'high', label: '高' }, { value: 'medium', label: '中' }, { value: 'low', label: '低' }]
const yesNoOptions = [{ value: 1, label: '是' }, { value: 0, label: '否' }]

async function handleSubmit() {
  if (!form.value.name || !form.value.currentStage) {
    ElMessage.warning('请填写必填字段')
    return
  }
  loading.value = true
  try {
    const res = await createStudent(form.value)
    if (res.data.code === 0) {
      ElMessage.success('学员创建成功')
      router.push('/student')
    } else {
      ElMessage.error(res.data.msg || '创建失败')
    }
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  try {
    const res = await getTeamList()
    if (res.data.code === 0) teamOptions.value = res.data.data
  } catch {}
})
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">➕ 新增学员</div>
      <div class="page-subtitle">逐条新增 · 批量请走 <router-link to="/student/import">学员导入</router-link></div>
    </div>
  </div>

  <div style="max-width:880px">
    <!-- 基础信息 -->
    <div class="card">
      <div class="card-title mb-4">基础信息</div>
      <div class="form-grid">
        <div class="form-row"><label class="label">姓名 <span class="required">*</span></label><el-input v-model="form.name" placeholder="请输入" /></div>
        <div class="form-row"><label class="label">微信昵称</label><el-input v-model="form.wechatNickname" placeholder="请输入" /></div>
        <div class="form-row"><label class="label">手机号 <span class="required">*</span></label><el-input v-model="form.phone" placeholder="请输入" /></div>
        <div class="form-row"><label class="label">微信号</label><el-input v-model="form.wechatId" placeholder="请输入" /></div>
        <div class="form-row"><label class="label">企微客户ID</label><el-input v-model="form.externalCustomerId" placeholder="请输入（可选）" /></div>
        <div class="form-row"><label class="label">性别</label><el-select v-model="form.gender" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in genderOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">年龄</label><el-input-number v-model="form.age" :min="1" :max="120" placeholder="请输入" style="width:100%" /></div>
        <div class="form-row"><label class="label">生日</label><el-date-picker v-model="form.birthday" type="date" placeholder="选择日期" style="width:100%" value-format="YYYY-MM-DD" /></div>
        <div class="form-row"><label class="label">城市</label><el-input v-model="form.city" placeholder="请输入" /></div>
        <div class="form-row"><label class="label">年龄段</label><el-select v-model="form.ageRange" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in ageRangeOptions" :key="o" :value="o" :label="o" /></el-select></div>
        <div class="form-row"><label class="label">职业/身份</label><el-input v-model="form.occupation" placeholder="如：退休教师、家庭主妇等" /></div>
        <div class="form-row"><label class="label">婚姻/家庭情况</label><el-input v-model="form.maritalStatus" placeholder="如：已婚，子女已独立" /></div>
        <div class="form-row"><label class="label">是否退休</label><el-select v-model="form.isRetired" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in yesNoOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">空闲时间段</label><el-input v-model="form.freeTimeSlots" placeholder="如：工作日上午、周末全天" /></div>
        <div class="form-row"><label class="label">来源渠道</label><el-select v-model="form.sourceChannel" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in sourceOptions" :key="o" :value="o" :label="o" /></el-select></div>
        <div class="form-row"><label class="label">会员对接日期</label><el-date-picker v-model="form.memberDockingDate" type="date" placeholder="选择日期" style="width:100%" value-format="YYYY-MM-DD" /></div>
      </div>
      <div class="form-row" style="margin-top:8px"><label class="label">初步基本情况概述</label><el-input v-model="form.initialOverview" type="textarea" :rows="3" placeholder="简要描述学员基本情况、学习动机等" /></div>
      <div class="form-row"><label class="label">对会员权益最感兴趣点</label><el-input v-model="form.interestedMemberBenefit" placeholder="如：1对1点评指导、系统进阶课程" /></div>
    </div>

    <!-- 归属配置 -->
    <div class="card mt-4">
      <div class="card-title mb-4">归属配置</div>
      <div class="form-grid">
        <div class="form-row"><label class="label">当前阶段 <span class="required">*</span></label><el-select v-model="form.currentStage" style="width:100%"><el-option v-for="o in stageOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">所属团队 <span class="required">*</span></label><el-select v-model="form.currentTeamId" placeholder="请选择" style="width:100%"><el-option v-for="t in teamOptions" :key="t.id" :value="t.id" :label="t.teamName" /></el-select></div>
        <div class="form-row"><label class="label">训练营期数</label><el-input v-model="form.trainingCampPeriod" placeholder="如：2026年6月第1期" /></div>
        <div class="form-row"><label class="label">负责人 <span class="text-sm text-muted">（留空进入待分配池）</span></label><el-input v-model="form.currentOwnerId" placeholder="请选择" /></div>
      </div>
    </div>

    <!-- 业务标记 -->
    <div class="card mt-4">
      <div class="card-title mb-4">业务标记</div>
      <div class="form-grid-3">
        <div class="form-row"><label class="label">意向等级</label><el-select v-model="form.intentLevel" style="width:100%"><el-option v-for="o in intentOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">风险状态</label><el-select v-model="form.riskStatus" style="width:100%"><el-option v-for="o in riskOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">成交状态</label><el-select v-model="form.dealStatus" style="width:100%"><el-option v-for="o in dealOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
      </div>
      <div class="form-row" style="margin-top:8px"><label class="label">用户状态</label><el-select v-model="form.userStatus" style="width:300px"><el-option v-for="o in userStatusOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
      <div class="form-row" style="margin-top:8px"><label class="label">备注</label><el-input v-model="form.remark" type="textarea" placeholder="请输入备注信息" /></div>
    </div>

    <!-- 会员活跃和认可度 -->
    <div class="card mt-4">
      <div class="card-title mb-4">会员活跃和认可度</div>
      <div class="form-grid">
        <div class="form-row"><label class="label">活跃度</label><el-select v-model="form.activityLevel" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in lowMidHighOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">服务参与度</label><el-select v-model="form.serviceParticipation" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in lowMidHighOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">班级融入度</label><el-select v-model="form.classIntegration" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in lowMidHighOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">当前满意度</label><el-select v-model="form.currentSatisfaction" placeholder="请选择" clearable style="width:100%"><el-option value="satisfied" label="满意" /><el-option value="neutral" label="一般" /><el-option value="unsatisfied" label="不满意" /></el-select></div>
        <div class="form-row"><label class="label">最满意点</label><el-input v-model="form.bestPoint" placeholder="请输入" /></div>
        <div class="form-row"><label class="label">最大不满点</label><el-input v-model="form.worstPoint" placeholder="请输入" /></div>
        <div class="form-row"><label class="label">对老师信任度</label><el-select v-model="form.teacherTrust" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in lowMidHighOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">对班主任信任度</label><el-select v-model="form.classTeacherTrust" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in lowMidHighOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">对社群归属感</label><el-select v-model="form.communityBelonging" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in lowMidHighOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">是否愿意分享</label><el-select v-model="form.willingToShare" placeholder="请选择" clearable style="width:100%"><el-option value="yes" label="是" /><el-option value="no" label="否" /></el-select></div>
        <div class="form-row"><label class="label">传播意愿</label><el-select v-model="form.spreadWillingness" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in lowMidHighOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">情绪价值需求</label><el-input v-model="form.emotionalValueNeed" placeholder="如：需要鼓励和认可" /></div>
      </div>
      <div class="form-row" style="margin-top:8px"><label class="label">陪伴需求</label><el-input v-model="form.companionshipNeed" placeholder="如：希望有同学互动交流" /></div>
    </div>

    <!-- 会员消费能力初级判断 -->
    <div class="card mt-4">
      <div class="card-title mb-4">会员消费能力初级判断</div>
      <div class="form-grid">
        <div class="form-row"><label class="label">支付能力初判</label><el-select v-model="form.paymentAbility" placeholder="请选择" clearable style="width:100%"><el-option value="high" label="高" /><el-option value="medium_high" label="中等偏上" /><el-option value="medium" label="中等" /><el-option value="low" label="偏低" /></el-select></div>
        <div class="form-row"><label class="label">是否需要重点跟进</label><el-select v-model="form.needFocusFollowup" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in yesNoOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
        <div class="form-row"><label class="label">历史消费能力</label><el-input v-model="form.historicalConsumption" placeholder="如：已购980" /></div>
        <div class="form-row"><label class="label">对价格敏感度</label><el-select v-model="form.priceSensitivity" placeholder="请选择" clearable style="width:100%"><el-option value="not_sensitive" label="不敏感" /><el-option value="medium" label="中等" /><el-option value="sensitive" label="敏感" /><el-option value="very_sensitive" label="非常敏感" /></el-select></div>
        <div class="form-row"><label class="label">高客单接受度</label><el-select v-model="form.highTicketAcceptance" placeholder="请选择" clearable style="width:100%"><el-option value="acceptable" label="可接受" /><el-option value="need_guidance" label="需引导" /><el-option value="resistant" label="抵触" /></el-select></div>
        <div class="form-row"><label class="label">是否适合做案例</label><el-select v-model="form.suitableAsCase" placeholder="请选择" clearable style="width:100%"><el-option v-for="o in yesNoOptions" :key="o.value" :value="o.value" :label="o.label" /></el-select></div>
      </div>
    </div>

    <div class="flex gap-3 mt-4" style="justify-content:flex-end">
      <router-link to="/student" class="btn btn-default">取消</router-link>
      <button class="btn btn-default">保存草稿</button>
      <button class="btn btn-primary" :disabled="loading" @click="handleSubmit">✓ 提交保存</button>
    </div>
  </div>
</template>
