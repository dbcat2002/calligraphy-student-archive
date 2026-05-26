<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  createTransferDraft,
  updateTransferDraft,
  submitTransfer,
  getTransferDetail,
  type TransferCreateDTO,
  type TransferVO
} from '@/api/transfer'
import { getStudentList, type StudentListVO } from '@/api/student'
import { getTeamList, getEmployeeList, type TeamVO } from '@/api/system'

const route = useRoute()
const router = useRouter()
const editId = ref<number | null>(null)

const form = ref<TransferCreateDTO>({
  studentId: 0,
  transferType: 'deal_to_next',
  toTeamId: 0,
  toOwnerId: undefined,
  transferReason: '',
  coreConcerns: [],
  userPersonality: [],
  currentStatusSummary: [],
  recommendedFollowup: '',
  bestContactPoint: '',
  stageSummary: '',
  riskAlert: '',
  nextStepAdvice: '',
  isDealt: 0,
  orderId: undefined,
  remark: ''
})

const selectedStudent = ref<StudentListVO | null>(null)
const studentOptions = ref<StudentListVO[]>([])
const teamOptions = ref<TeamVO[]>([])
const employeeOptions = ref<any[]>([])
const studentKeyword = ref('')

const typeOptions = [
  { value: 'intra_team', label: '同团队（在同一团队内换班主任）' },
  { value: 'deal_to_next', label: '成交转下阶段（已成交 → 下一阶段）' },
  { value: 'cross_team', label: '跨团队（转到其他团队）' },
  { value: 'no_deal_continue', label: '未成交继续（同阶段换人）' }
]

const concernOptions = ['跟不上', '缺信心', '家人反对', '时间不足', '价格敏感']
const personalityOptions = ['慢热', '需要鼓励', '理性谨慎', '爱分享']
const statusOptions = ['稳定学习', '开始沉默', '活跃下降', '高频互动', '高意向']

function toggleMulti(field: 'coreConcerns' | 'userPersonality' | 'currentStatusSummary', value: string) {
  const arr = form.value[field] || []
  const idx = arr.indexOf(value)
  if (idx >= 0) arr.splice(idx, 1)
  else arr.push(value)
  form.value[field] = [...arr]
}

async function searchStudents() {
  if (!studentKeyword.value) return
  const res = await getStudentList({ keyword: studentKeyword.value, pageNum: 1, pageSize: 20 })
  const d = res as any
  studentOptions.value = d.records || []
}

function selectStudent(s: StudentListVO) {
  selectedStudent.value = s
  form.value.studentId = s.id
  studentKeyword.value = s.name
}

async function handleSubmit(saveOnly = false) {
  if (!form.value.studentId) { ElMessage.warning('请选择学员'); return }
  if (!form.value.toTeamId) { ElMessage.warning('请选择目标团队'); return }

  try {
    if (editId.value) {
      await updateTransferDraft(editId.value, form.value)
    } else {
      const res = await createTransferDraft(form.value)
      editId.value = (res as any).id || (res as any)
    }

    if (saveOnly) {
      ElMessage.success('草稿已保存')
    } else {
      await submitTransfer(editId.value!)
      ElMessage.success('流转已提交')
      router.push('/transfer/initiated')
    }
  } catch (e: any) {
    ElMessage.error(e.message || '操作失败')
  }
}

onMounted(async () => {
  try {
    const teamRes = await getTeamList()
    teamOptions.value = (teamRes as any).data || (Array.isArray(teamRes) ? teamRes : [])
  } catch {}
  try {
    const empRes = await getEmployeeList({ pageNum: 1, pageSize: 200 })
    employeeOptions.value = (empRes as any).records || []
  } catch {}

  // Edit existing draft
  const id = route.query.id
  if (id) {
    editId.value = Number(id)
    const res = await getTransferDetail(editId.value)
    const t = res as any as TransferVO
    form.value = {
      studentId: t.studentId,
      transferType: t.transferType,
      toTeamId: t.toTeamId,
      toOwnerId: t.toOwnerId,
      transferReason: t.transferReason,
      coreConcerns: t.coreConcerns || [],
      userPersonality: t.userPersonality || [],
      currentStatusSummary: t.currentStatusSummary || [],
      recommendedFollowup: t.recommendedFollowup,
      bestContactPoint: t.bestContactPoint,
      stageSummary: t.stageSummary,
      riskAlert: t.riskAlert,
      nextStepAdvice: t.nextStepAdvice,
      isDealt: t.isDealt,
      orderId: t.orderId,
      remark: t.remark
    }
    studentKeyword.value = t.studentName
  }
})
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">发起流转</div>
      <div class="page-subtitle">把学员的归属、跟进数据完整移交给下一位负责人</div>
    </div>
  </div>

  <div style="max-width:980px">
    <!-- ① Select Student -->
    <div class="card mb-4">
      <div class="card-title mb-3">① 选择学员</div>
      <div class="form-row">
        <label class="label">学员 <span class="required">*</span></label>
        <el-select v-model="form.studentId" filterable remote :remote-method="searchStudents" placeholder="搜索学员姓名/手机号" style="width:100%" @change="() => {}">
          <el-option v-for="s in studentOptions" :key="s.id" :value="s.id" :label="`${s.name} (${s.studentNo}) · ${s.phone || ''}`" />
        </el-select>
      </div>
    </div>

    <!-- ② Transfer Target -->
    <div class="card mb-4">
      <div class="card-title mb-3">② 流转目标</div>
      <div class="form-row">
        <label class="label">流转类型 <span class="required">*</span></label>
        <div style="display:flex;gap:8px;flex-wrap:wrap">
          <label v-for="o in typeOptions" :key="o.value"
            :style="{ border: form.transferType === o.value ? '1px solid var(--primary-500)' : '1px solid var(--gray-300)', padding: '8px 12px', borderRadius: '6px', background: form.transferType === o.value ? 'var(--primary-50)' : '#fff', cursor: 'pointer', fontSize: '13px' }">
            <input type="radio" v-model="form.transferType" :value="o.value" style="display:none" />
            {{ o.label }}
          </label>
        </div>
      </div>
      <div style="display:grid;grid-template-columns:1fr 1fr;gap:16px">
        <div class="form-row">
          <label class="label">目标团队 <span class="required">*</span></label>
          <el-select v-model="form.toTeamId" placeholder="请选择" style="width:100%">
            <el-option v-for="t in teamOptions" :key="t.id" :value="t.id" :label="t.teamName" />
          </el-select>
        </div>
        <div class="form-row">
          <label class="label">目标负责人 <span class="text-sm text-muted">（留空 = 流给该团队主管由其再分配）</span></label>
          <el-select v-model="form.toOwnerId" placeholder="留空 = 流给主管" clearable style="width:100%">
            <el-option v-for="e in employeeOptions" :key="e.id" :value="e.id" :label="`${e.realName} (${e.username})`" />
          </el-select>
        </div>
        <div class="form-row">
          <label class="label">是否已成交</label>
          <el-select v-model="form.isDealt" style="width:100%">
            <el-option :value="1" label="已成交" />
            <el-option :value="0" label="未成交" />
          </el-select>
        </div>
      </div>
    </div>

    <!-- ③ Stage Summary -->
    <div class="card mb-4">
      <div class="card-title mb-3">③ 阶段总结 <span class="required">*</span></div>

      <div class="form-row">
        <label class="label">当前核心顾虑 <span class="text-sm text-muted">（多选）</span></label>
        <div style="display:flex;flex-wrap:wrap;gap:8px">
          <label v-for="opt in concernOptions" :key="opt"
            :style="{ border: form.coreConcerns?.includes(opt) ? '1px solid var(--primary-500)' : '1px solid var(--gray-300)', padding: '6px 12px', borderRadius: '6px', fontSize: '13px', cursor: 'pointer', background: form.coreConcerns?.includes(opt) ? 'var(--primary-50)' : '#fff' }"
            @click.prevent="toggleMulti('coreConcerns', opt)">
            {{ opt }}
          </label>
        </div>
      </div>

      <div class="form-row">
        <label class="label">用户性格 <span class="text-sm text-muted">（多选）</span></label>
        <div style="display:flex;flex-wrap:wrap;gap:8px">
          <label v-for="opt in personalityOptions" :key="opt"
            :style="{ border: form.userPersonality?.includes(opt) ? '1px solid var(--primary-500)' : '1px solid var(--gray-300)', padding: '6px 12px', borderRadius: '6px', fontSize: '13px', cursor: 'pointer', background: form.userPersonality?.includes(opt) ? 'var(--primary-50)' : '#fff' }"
            @click.prevent="toggleMulti('userPersonality', opt)">
            {{ opt }}
          </label>
        </div>
      </div>

      <div class="form-row">
        <label class="label">当前状态 <span class="text-sm text-muted">（多选）</span></label>
        <div style="display:flex;flex-wrap:wrap;gap:8px">
          <label v-for="opt in statusOptions" :key="opt"
            :style="{ border: form.currentStatusSummary?.includes(opt) ? '1px solid var(--primary-500)' : '1px solid var(--gray-300)', padding: '6px 12px', borderRadius: '6px', fontSize: '13px', cursor: 'pointer', background: form.currentStatusSummary?.includes(opt) ? 'var(--primary-50)' : '#fff' }"
            @click.prevent="toggleMulti('currentStatusSummary', opt)">
            {{ opt }}
          </label>
        </div>
      </div>

      <div class="form-row">
        <label class="label">推荐跟进方式</label>
        <el-input v-model="form.recommendedFollowup" type="textarea" :rows="2" />
      </div>
      <div class="form-row">
        <label class="label">当前最有效触点</label>
        <el-input v-model="form.bestContactPoint" />
      </div>

      <el-divider />

      <div class="form-row">
        <label class="label">补充说明</label>
        <el-input v-model="form.stageSummary" type="textarea" :rows="3" />
      </div>
      <div class="form-row">
        <label class="label">⚠️ 风险提示</label>
        <el-input v-model="form.riskAlert" type="textarea" :rows="2" />
      </div>
      <div class="form-row">
        <label class="label">🎯 下一步建议</label>
        <el-input v-model="form.nextStepAdvice" type="textarea" :rows="2" />
      </div>
    </div>

    <!-- ④ Other -->
    <div class="card mb-4">
      <div class="card-title mb-3">④ 其他</div>
      <div class="form-row">
        <label class="label">备注</label>
        <el-input v-model="form.remark" type="textarea" :rows="2" />
      </div>
    </div>

    <!-- Data flow notice -->
    <div class="banner banner-info">
      <span>🔄</span>
      <div>提交后将进入 <b>pending</b> 状态，接收人会收到待办通知。<b>接收成功后</b>：① 学员归属自动更新；② 您将自动转为"有限只读"承接人；③ 系统写入 owner_history、stage_history、log_operation 完整审计记录。</div>
    </div>

    <div class="flex gap-3 mt-4" style="justify-content:flex-end">
      <button class="btn btn-default" @click="router.back()">取消</button>
      <button class="btn btn-default" @click="handleSubmit(true)">保存草稿</button>
      <button class="btn btn-primary" @click="handleSubmit(false)">提交流转</button>
    </div>
  </div>
</template>

<style scoped>
.form-row { margin-bottom: 16px; }
.form-row .label { display: block; margin-bottom: 6px; font-size: 13px; font-weight: 500; color: var(--gray-700); }
.required { color: var(--danger); }
.text-sm { font-size: 13px; }
.text-muted { color: var(--gray-500); }
.mb-3 { margin-bottom: 12px; }
.mb-4 { margin-bottom: 16px; }
.mt-4 { margin-top: 16px; }
.flex { display: flex; }
.gap-3 { gap: 12px; }
</style>
