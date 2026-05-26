<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { downloadTemplate, uploadImport, getImportBatch, type ImportBatchVO } from '@/api/student'
import { getTeamList, getEmployeeList, type TeamVO } from '@/api/system'
import { STAGE_TRAINING, STAGE_OPTIONS, STAGE_LABELS } from '@/constants'

const router = useRouter()

// Step control
const currentStep = ref(0) // 0=config, 1=parsing, 2=result, 3=errors, 4=success

// Config form
const form = ref({
  defaultStage: STAGE_TRAINING,
  defaultTeamId: undefined as number | undefined,
  defaultOwnerId: undefined as number | undefined,
  defaultSupervisorId: undefined as number | undefined,
  defaultPeriod: '',
  defaultSourceChannel: '',
  duplicateStrategy: 'update'
})
const file = ref<File | null>(null)
const fileInputRef = ref<HTMLInputElement>()

// Options
const teamOptions = ref<TeamVO[]>([])
const employeeOptions = ref<any[]>([])
const stageOptions = STAGE_OPTIONS
const sourceOptions = [
  { value: '抖音直播', label: '抖音直播' },
  { value: '线下活动', label: '线下活动' },
  { value: '转介绍', label: '转介绍' }
]

// Parsing state
const batchId = ref<number | null>(null)
const batchData = ref<ImportBatchVO | null>(null)
const polling = ref(false)
let pollTimer: ReturnType<typeof setInterval> | null = null

// Template table
const templateColumns = [
  { name: '学员姓名', required: '是', example: '张阿姨' },
  { name: '微信昵称', required: '否', example: '春暖花开' },
  { name: '手机号', required: '推荐', example: '13888889999' },
  { name: '微信号', required: '否', example: 'zhang_ayi' },
  { name: '企微客户ID', required: '否', example: 'wxid_xxx' },
  { name: '城市', required: '否', example: '北京' },
  { name: '年龄段', required: '否', example: '56-60' },
  { name: '来源渠道', required: '否', example: '抖音直播' },
  { name: '训练营期数', required: '否', example: '2026年6月第1期' },
  { name: '负责人账号', required: '否', example: 'teacher_a' },
  { name: '标签', required: '否', example: '直播下粉;强意向' },
  { name: '备注', required: '否', example: '—' }
]

// Computed
const resolvedSupervisor = computed(() => {
  if (!form.value.defaultOwnerId) return ''
  const emp = employeeOptions.value.find(e => e.id === form.value.defaultOwnerId)
  if (!emp) return ''
  // Look up supervisor from employee's role relationships
  const sup = employeeOptions.value.find(e =>
    e.supervisedMembers?.some((m: any) => m.memberId === emp.id)
  )
  return sup ? `${sup.realName} (${sup.username})` : ''
})

const stageLabel = computed(() => {
  return STAGE_LABELS[form.value.defaultStage] || form.value.defaultStage
})

const successPct = computed(() => {
  if (!batchData.value || !batchData.value.totalCount) return '0%'
  return ((batchData.value.successCount / batchData.value.totalCount) * 100).toFixed(1) + '%'
})
const dupPct = computed(() => {
  if (!batchData.value || !batchData.value.totalCount) return '0%'
  return ((batchData.value.duplicateCount / batchData.value.totalCount) * 100).toFixed(1) + '%'
})
const failPct = computed(() => {
  if (!batchData.value || !batchData.value.totalCount) return '0%'
  return ((batchData.value.failedCount / batchData.value.totalCount) * 100).toFixed(1) + '%'
})

// Methods
function onStageChange() {
  const map = STAGE_LABELS
  const matched = teamOptions.value.find(t => t.teamName === map[form.value.defaultStage])
  if (matched) form.value.defaultTeamId = matched.id
}

function onFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  if (input.files && input.files.length > 0) {
    file.value = input.files[0]
  }
}

function handleDrop(e: DragEvent) {
  e.preventDefault()
  if (e.dataTransfer?.files.length) {
    file.value = e.dataTransfer.files[0]
  }
}

function handleDragover(e: DragEvent) {
  e.preventDefault()
}

async function handleDownloadTemplate() {
  try {
    const res = await downloadTemplate()
    const blob = new Blob([res as any], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = '学员导入模板.xlsx'
    a.click()
    URL.revokeObjectURL(url)
  } catch (e: any) {
    ElMessage.error('下载模板失败')
  }
}

async function handleSubmit() {
  if (!form.value.defaultTeamId) {
    ElMessage.warning('请选择所属团队')
    return
  }
  if (!file.value) {
    ElMessage.warning('请选择 Excel 文件')
    return
  }

  const formData = new FormData()
  formData.append('file', file.value)
  formData.append('defaultStage', form.value.defaultStage)
  if (form.value.defaultTeamId) formData.append('defaultTeamId', String(form.value.defaultTeamId))
  if (form.value.defaultOwnerId) formData.append('defaultOwnerId', String(form.value.defaultOwnerId))
  if (form.value.defaultSupervisorId) formData.append('defaultSupervisorId', String(form.value.defaultSupervisorId))
  if (form.value.defaultPeriod) formData.append('defaultPeriod', form.value.defaultPeriod)
  if (form.value.defaultSourceChannel) formData.append('defaultSourceChannel', form.value.defaultSourceChannel)
  formData.append('duplicateStrategy', form.value.duplicateStrategy)

  try {
    const res: any = await uploadImport(formData)
    batchId.value = res.batchId
    currentStep.value = 1
    startPolling()
  } catch (e: any) {
    ElMessage.error('上传失败')
  }
}

function startPolling() {
  polling.value = true
  pollTimer = setInterval(async () => {
    if (!batchId.value) return
    try {
      const res: any = await getImportBatch(batchId.value)
      batchData.value = res
      if (res.status === 'done' || res.status === 'failed') {
        stopPolling()
        currentStep.value = res.status === 'done' ? 2 : 3
      }
    } catch {
      stopPolling()
    }
  }, 2000)
}

function stopPolling() {
  polling.value = false
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

function goToErrors() { currentStep.value = 3 }
function goToSuccess() { currentStep.value = 4 }
function goToList() { router.push('/student') }
function goToUnassigned() { router.push('/student/unassigned') }

function fmtTime(t: string) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 19)
}

onMounted(async () => {
  try {
    const teamRes = await getTeamList()
    if ((teamRes as any).code === 0 || Array.isArray(teamRes)) {
      teamOptions.value = Array.isArray(teamRes) ? teamRes : (teamRes as any).data
    }
    const empRes = await getEmployeeList({ pageNum: 1, pageSize: 200 })
    if ((empRes as any).code === 0 || Array.isArray(empRes)) {
      employeeOptions.value = (empRes as any).records || (empRes as any).data?.records || (Array.isArray(empRes) ? empRes : [])
    }
  } catch {}
  // Auto-set default team based on stage
  onStageChange()
})
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">学员 Excel 导入</div>
      <div class="page-subtitle">场景 S4 · 五屏流程：配置 → 解析中 → 结果对比 → 错误明细 → 入库成功</div>
    </div>
    <router-link to="/student/import/history" class="btn btn-default">历史批次</router-link>
  </div>

  <!-- Steps -->
  <div class="steps">
    <div :class="['step', { active: currentStep === 0, done: currentStep > 0 }]">
      <div class="step-num">{{ currentStep > 0 ? '✓' : '1' }}</div>
      <div class="step-label">配置导入参数</div>
    </div>
    <div :class="['step', { active: currentStep === 1, done: currentStep > 1 }]">
      <div class="step-num">{{ currentStep > 1 ? '✓' : '2' }}</div>
      <div class="step-label">异步解析中</div>
    </div>
    <div :class="['step', { active: currentStep === 2, done: currentStep > 2 }]">
      <div class="step-num">{{ currentStep > 2 ? '✓' : '3' }}</div>
      <div class="step-label">结果对比</div>
    </div>
    <div :class="['step', { active: currentStep === 3, done: currentStep > 3 }]">
      <div class="step-num">{{ currentStep > 3 ? '✓' : '4' }}</div>
      <div class="step-label">错误明细</div>
    </div>
    <div :class="['step', { active: currentStep === 4 }]">
      <div class="step-num">5</div>
      <div class="step-label">入库成功</div>
    </div>
  </div>

  <!-- Step 1: Config -->
  <template v-if="currentStep === 0">
    <div class="two-col">
      <div class="card">
        <div class="card-title mb-4">导入配置</div>

        <div class="form-row">
          <label class="label">当前阶段 <span class="required">*</span></label>
          <el-select v-model="form.defaultStage" style="width:100%" @change="onStageChange">
            <el-option v-for="o in stageOptions" :key="o.value" :value="o.value" :label="o.label" />
          </el-select>
        </div>

        <div class="form-row">
          <label class="label">所属团队 <span class="required">*</span> <span class="text-sm text-muted">（自动联动）</span></label>
          <el-select v-model="form.defaultTeamId" placeholder="请选择" style="width:100%">
            <el-option v-for="t in teamOptions" :key="t.id" :value="t.id" :label="t.teamName" />
          </el-select>
        </div>

        <div class="form-row">
          <label class="label">训练营期数</label>
          <el-input v-model="form.defaultPeriod" placeholder="如：2026年6月第1期" />
        </div>

        <div class="form-row">
          <label class="label">默认负责人 <span class="text-sm text-muted">（留空走 Excel 行内 / 待分配池）</span></label>
          <el-select v-model="form.defaultOwnerId" placeholder='不设置（走 Excel"负责人账号"列 → 待分配池）' clearable style="width:100%">
            <el-option v-for="e in employeeOptions" :key="e.id" :value="e.id" :label="`${e.realName} (${e.username})`" />
          </el-select>
        </div>

        <div class="form-row">
          <label class="label">默认主管 <span class="text-sm text-muted">（自动联动）</span></label>
          <el-input :model-value="resolvedSupervisor || '自动根据负责人确定'" disabled style="background:var(--gray-50)" />
        </div>

        <div class="form-row">
          <label class="label">来源渠道</label>
          <el-select v-model="form.defaultSourceChannel" placeholder="请选择" clearable style="width:100%">
            <el-option v-for="o in sourceOptions" :key="o.value" :value="o.value" :label="o.label" />
          </el-select>
        </div>

        <div class="form-row">
          <label class="label">重复处理方式 <span class="required">*</span></label>
          <div style="display:flex;flex-direction:column;gap:8px">
            <label style="display:flex;align-items:flex-start;gap:6px;cursor:pointer">
              <input type="radio" v-model="form.duplicateStrategy" value="skip" />
              <span><b>跳过</b> · 已存在的学员不做任何处理</span>
            </label>
            <label style="display:flex;align-items:flex-start;gap:6px;cursor:pointer">
              <input type="radio" v-model="form.duplicateStrategy" value="update" />
              <span><b>更新基础信息</b> · 仅更新基础字段，不改归属（推荐）</span>
            </label>
            <label style="display:flex;align-items:flex-start;gap:6px;cursor:pointer">
              <input type="radio" v-model="form.duplicateStrategy" value="prompt" />
              <span><b>逐条提示</b> · 每条重复都需手动确认</span>
            </label>
          </div>
        </div>

        <div class="form-row">
          <label class="label">Excel 文件 <span class="required">*</span></label>
          <div
            style="border:2px dashed var(--gray-300);border-radius:8px;padding:32px;text-align:center;background:var(--gray-50);cursor:pointer"
            @click="fileInputRef?.click()"
            @drop="handleDrop"
            @dragover="handleDragover"
          >
            <input ref="fileInputRef" type="file" accept=".xlsx,.xls" style="display:none" @change="onFileChange" />
            <div style="font-size:32px;opacity:.5">📁</div>
            <div style="margin:8px 0 4px">将文件拖到此处，或<a href="javascript:void(0)">点击上传</a></div>
            <div class="text-sm text-muted">支持 .xlsx / .xls，单文件 ≤ 10MB</div>
            <div v-if="file" style="margin-top:8px;color:var(--primary-600);font-size:13px">已选择：{{ file.name }}</div>
          </div>
        </div>
      </div>

      <div>
        <div class="card">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px">
            <div class="card-title" style="margin:0">Excel 模板</div>
            <button class="btn btn-danger btn-sm" @click="handleDownloadTemplate">⬇ 下载模板</button>
          </div>
          <div class="text-sm text-muted mb-3">必填列：学员姓名、手机号 / 微信号 / 企微客户ID 至少一种</div>
          <el-table :data="templateColumns" size="small" style="font-size:12px">
            <el-table-column prop="name" label="列名" width="120" />
            <el-table-column prop="required" label="必填" width="60">
              <template #default="{ row }">
                <span :class="row.required === '是' ? 'tag tag-danger' : row.required === '推荐' ? 'tag tag-warning' : 'text-muted'">{{ row.required }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="example" label="示例" />
          </el-table>
        </div>

        <div class="card mt-4">
          <div class="card-title mb-3">绑定优先级（核心）</div>
          <ol style="padding-left:20px;font-size:13px;line-height:2">
            <li>Excel 行内"负责人账号" → 该用户 + 其当前主管</li>
            <li>批次"默认负责人" → 该用户 + 其当前主管</li>
            <li>来源渠道规则匹配（一期预留，暂不启用）</li>
            <li>都没匹配 → 进入<b style="color:var(--warning)">待分配池</b>（assignment_status=unassigned）</li>
          </ol>
        </div>

        <div class="card mt-4">
          <div class="card-title mb-3">重复学员三场景</div>
          <div class="text-sm" style="line-height:1.8">
            <div>① <b>已在原训练营班主任手中</b> → 按重复策略</div>
            <div>② <b>已在他人手中</b> → <span class="tag tag-danger">绝不静默改 owner</span> · 提示走流转</div>
            <div>③ <b>已进入陪伴营/会员阶段</b> → 跳过 · 提示用商机/标签承载</div>
          </div>
          <div class="text-sm text-muted mt-3">匹配优先级：external_customer_id &gt; phone &gt; wechat_id &gt; (微信昵称+渠道+±30天)</div>
        </div>
      </div>
    </div>

    <div class="flex gap-3 mt-4" style="justify-content:flex-end">
      <router-link to="/student" class="btn btn-default">取消</router-link>
      <button class="btn btn-primary" @click="handleSubmit">开始导入</button>
    </div>
  </template>

  <!-- Step 2: Parsing -->
  <template v-if="currentStep === 1">
    <div class="card" style="text-align:center;padding:60px">
      <div style="font-size:48px;margin-bottom:16px">
        <div class="el-loading-spinner" style="display:inline-block">
          <svg class="circular" viewBox="25 25 50 50" style="width:48px;height:48px">
            <circle class="path" cx="50" cy="50" r="20" fill="none" />
          </svg>
        </div>
      </div>
      <div style="font-size:18px;font-weight:500;margin-bottom:8px">正在解析 Excel...</div>
      <div class="text-muted">批次号：{{ batchData?.batchNo || '生成中' }}，请稍候</div>
      <div v-if="batchData" class="text-sm text-muted mt-4">
        总行数：{{ batchData.totalCount || '计算中' }} · 成功：{{ batchData.successCount || 0 }} · 失败：{{ batchData.failedCount || 0 }}
      </div>
    </div>
  </template>

  <!-- Step 3: Result -->
  <template v-if="currentStep === 2 && batchData">
    <div class="page-header" style="margin-bottom:0">
      <div>
        <div class="page-title">导入结果对比</div>
        <div class="page-subtitle">批次号 {{ batchData.batchNo }} · 操作人 {{ batchData.operatorName }} · 完成时间 {{ fmtTime(batchData.finishedAt) }}</div>
      </div>
      <div class="flex gap-2">
        <button class="btn btn-default" @click="currentStep = 0">返回导入</button>
        <button class="btn btn-default" @click="goToErrors">下载错误明细</button>
      </div>
    </div>

    <!-- Stats -->
    <div class="card mt-4">
      <div class="card-title mb-4">总览</div>
      <div class="stat-grid">
        <div class="stat-card" style="background:linear-gradient(135deg,#eef2ff,#fff)">
          <div class="stat-label">总行数</div>
          <div class="stat-value">{{ batchData.totalCount }}</div>
          <div class="stat-trend">本次导入</div>
        </div>
        <div class="stat-card" style="background:linear-gradient(135deg,#d1fae5,#fff)">
          <div class="stat-label">✅ 成功入库</div>
          <div class="stat-value" style="color:var(--success)">{{ batchData.successCount }}</div>
          <div class="stat-trend">{{ successPct }}</div>
        </div>
        <div class="stat-card" style="background:linear-gradient(135deg,#fef3c7,#fff)">
          <div class="stat-label">⚠️ 重复跳过</div>
          <div class="stat-value" style="color:var(--warning)">{{ batchData.duplicateCount }}</div>
          <div class="stat-trend">{{ dupPct }}</div>
        </div>
        <div class="stat-card" style="background:linear-gradient(135deg,#fee2e2,#fff)">
          <div class="stat-label">❌ 失败</div>
          <div class="stat-value" style="color:var(--danger)">{{ batchData.failedCount }}</div>
          <div class="stat-trend">{{ failPct }}</div>
        </div>
        <div class="stat-card" style="background:linear-gradient(135deg,#fce7f3,#fff)">
          <div class="stat-label">📦 进入待分配池</div>
          <div class="stat-value" style="color:#be185d">{{ batchData.unassignedCount }}</div>
          <div class="stat-trend">需主管分配</div>
        </div>
      </div>
    </div>

    <!-- Five categories -->
    <div class="card mt-4">
      <div class="card-title mb-4">详细分布（点击下钻）</div>
      <div style="display:grid;gap:10px">
        <!-- Success -->
        <div style="border:1px solid var(--gray-200);border-radius:8px;overflow:hidden">
          <div style="padding:14px 16px;background:var(--success-light, #d1fae5);display:flex;justify-content:space-between;align-items:center">
            <div>
              <span style="font-size:18px">✅</span>
              <b>成功 ({{ batchData.successCount }})</b>
              <span class="text-muted text-sm">行内匹配 · 批次默认匹配 · 进入待分配池 {{ batchData.unassignedCount }}</span>
            </div>
            <router-link to="/student" class="btn btn-text btn-sm">查看学员 →</router-link>
          </div>
        </div>

        <!-- Duplicate - own -->
        <div style="border:1px solid var(--gray-200);border-radius:8px">
          <div style="padding:14px 16px;background:var(--warning-light, #fef3c7);display:flex;justify-content:space-between;align-items:center">
            <div>
              <span style="font-size:18px">⚠️</span>
              <b>重复 - 已在你手中</b>
              <span class="text-muted text-sm">按重复策略"{{ form.duplicateStrategy === 'update' ? '更新基础信息' : form.duplicateStrategy === 'skip' ? '跳过' : '逐条提示' }}"处理</span>
            </div>
          </div>
        </div>

        <!-- Duplicate - other owner -->
        <div style="border:1px solid var(--gray-200);border-radius:8px">
          <div style="padding:14px 16px;background:var(--warning-light, #fef3c7);display:flex;justify-content:space-between;align-items:center">
            <div>
              <span style="font-size:18px">⚠️</span>
              <b>重复 - 已在他人手中 - 阻断</b>
              <span class="text-muted text-sm">绝不静默改 owner，需走流转流程</span>
            </div>
            <div class="flex gap-2">
              <button class="btn btn-text btn-sm" @click="goToErrors">查看明细</button>
            </div>
          </div>
        </div>

        <!-- Duplicate - advanced stage -->
        <div style="border:1px solid var(--gray-200);border-radius:8px">
          <div style="padding:14px 16px;background:var(--warning-light, #fef3c7);display:flex;justify-content:space-between;align-items:center">
            <div>
              <span style="font-size:18px">⚠️</span>
              <b>重复 - 已进入后续阶段 - 阻断</b>
              <span class="text-muted text-sm">已在陪伴营/会员服务，建议用商机/标签承载</span>
            </div>
            <button class="btn btn-text btn-sm" @click="goToErrors">查看明细</button>
          </div>
        </div>

        <!-- Failed -->
        <div style="border:1px solid var(--gray-200);border-radius:8px">
          <div style="padding:14px 16px;background:var(--danger-light, #fee2e2);display:flex;justify-content:space-between;align-items:center">
            <div>
              <span style="font-size:18px">❌</span>
              <b>失败 ({{ batchData.failedCount }})</b>
              <span class="text-muted text-muted">{{ batchData.errorSummary || '校验错误' }}</span>
            </div>
            <button class="btn btn-default btn-sm" @click="goToErrors">查看错误明细</button>
          </div>
        </div>

        <!-- Unassigned -->
        <div v-if="batchData.unassignedCount > 0" style="border:1px solid var(--gray-200);border-radius:8px">
          <div style="padding:14px 16px;background:#fce7f3;display:flex;justify-content:space-between;align-items:center">
            <div>
              <span style="font-size:18px">📦</span>
              <b>进入待分配池 ({{ batchData.unassignedCount }})</b>
              <span class="text-muted text-sm">未匹配负责人，待主管批量分配</span>
            </div>
            <button class="btn btn-primary btn-sm" @click="goToUnassigned">立即分配 →</button>
          </div>
        </div>
      </div>
    </div>

    <div class="flex gap-3 mt-4" style="justify-content:flex-end">
      <button class="btn btn-default" @click="goToErrors">查看错误明细</button>
      <button class="btn btn-primary" @click="goToSuccess">确认完成</button>
    </div>
  </template>

  <!-- Step 4: Errors -->
  <template v-if="currentStep === 3">
    <div class="card">
      <div style="display:flex;justify-content:space-between;align-items:center">
        <div class="card-title">错误明细</div>
        <button class="btn btn-default btn-sm">下载完整 Excel</button>
      </div>
      <p class="text-muted text-sm">请在批次详情页面下载完整错误明细 Excel 文件</p>
    </div>
    <div class="flex gap-3 mt-4" style="justify-content:flex-end">
      <button class="btn btn-default" @click="currentStep = 2">返回结果</button>
      <button class="btn btn-primary" @click="goToSuccess">确认完成</button>
    </div>
  </template>

  <!-- Step 5: Success -->
  <template v-if="currentStep === 4">
    <div class="card" style="text-align:center;padding:60px">
      <div style="font-size:64px;margin-bottom:16px">🎉</div>
      <div style="font-size:20px;font-weight:600;margin-bottom:8px">导入完成！</div>
      <div class="text-muted mb-4">批次号 {{ batchData?.batchNo }}，共导入 {{ batchData?.successCount }} 名学员</div>
      <div class="flex gap-3" style="justify-content:center">
        <router-link to="/student" class="btn btn-primary">查看学员列表</router-link>
        <button class="btn btn-default" @click="currentStep = 0; file = null; batchData = null; batchId = null">继续导入</button>
      </div>
    </div>
  </template>
</template>

<style scoped>
.form-row {
  margin-bottom: 16px;
}
.form-row .label {
  display: block;
  margin-bottom: 6px;
  font-size: 13px;
  font-weight: 500;
  color: var(--gray-700);
}
.required {
  color: var(--danger);
}
.tag {
  display: inline-block;
  padding: 1px 6px;
  border-radius: 4px;
  font-size: 11px;
  font-weight: 500;
}
.tag-danger {
  background: #fee2e2;
  color: #dc2626;
}
.tag-warning {
  background: #fef3c7;
  color: #d97706;
}
.flex { display: flex; }
.gap-2 { gap: 8px; }
.gap-3 { gap: 12px; }
.mb-3 { margin-bottom: 12px; }
.mb-4 { margin-bottom: 16px; }
.mt-4 { margin-top: 16px; }
.text-muted { color: var(--gray-500); }
.text-sm { font-size: 13px; }
</style>
