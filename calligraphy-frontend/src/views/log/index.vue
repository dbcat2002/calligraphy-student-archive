<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { getOperationLogList, getOperationLogDetail, getLoginLogList, type LogOperationVO, type LogOperationQueryDTO, type LogLoginVO, type LogLoginQueryDTO } from '@/api/log'
import { getEmployeeList, type EmployeeVO } from '@/api/system'

const activeTab = ref('operation')
const loading = ref(false)

// Operation log
const opLogs = ref<LogOperationVO[]>([])
const opTotal = ref(0)
const opQuery = ref<LogOperationQueryDTO>({ pageNum: 1, pageSize: 20 })

// Login log
const loginLogs = ref<LogLoginVO[]>([])
const loginTotal = ref(0)
const loginQuery = ref<LogLoginQueryDTO>({ pageNum: 1, pageSize: 20 })

// Diff dialog
const showDiff = ref(false)
const diffData = ref<LogOperationVO | null>(null)

const operatorOptions = ref<EmployeeVO[]>([])

const targetTypes = [
  { value: '', label: '全部' },
  { value: 'student', label: 'student' },
  { value: 'transfer', label: 'transfer' },
  { value: 'chat', label: 'chat' },
  { value: 'chat_message', label: 'chat_message' },
  { value: 'role', label: 'role' },
  { value: 'user', label: 'user' },
  { value: 'employee', label: 'employee' },
  { value: 'team', label: 'team' },
  { value: 'data_grant', label: 'grant' },
  { value: 'tag', label: 'tag' },
  { value: 'order', label: 'order' },
  { value: 'opportunity', label: 'opportunity' },
  { value: 'auth', label: 'auth' },
  { value: 'supervisor_member', label: 'supervisor_member' },
  { value: 'student_import', label: 'student_import' },
]

const actionOptions = [
  { value: '', label: '全部' },
  { value: 'create', label: 'create' },
  { value: 'update', label: 'update' },
  { value: 'delete', label: 'delete' },
  { value: 'import_start', label: 'import_start' },
  { value: 'import_finish', label: 'import_finish' },
  { value: 'mark_important', label: 'mark_important' },
  { value: 'unmark_important', label: 'unmark_important' },
  { value: 'submit', label: 'transfer_submit' },
  { value: 'accept', label: 'transfer_accept' },
  { value: 'reject', label: 'transfer_reject' },
  { value: 'cancel', label: 'transfer_cancel' },
  { value: 'supervisor_assign', label: 'supervisor_assign' },
  { value: 'admin_force', label: 'admin_force' },
  { value: 'assign_perm', label: 'role_perm_change' },
  { value: 'change_supervisor', label: 'supervisor_change' },
  { value: 'create_grant', label: 'grant_create' },
  { value: 'revoke_grant', label: 'grant_revoke' },
  { value: 'login', label: 'login' },
  { value: 'logout', label: 'logout' },
  { value: 'export', label: 'export' },
]

const successOptions = [
  { value: '', label: '全部' },
  { value: 'true', label: '成功' },
  { value: 'false', label: '失败' },
]

async function loadOpLogs() {
  loading.value = true
  try {
    const res = await getOperationLogList(opQuery.value)
    opLogs.value = res.data?.records || []
    opTotal.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

async function loadLoginLogs() {
  loading.value = true
  try {
    const res = await getLoginLogList(loginQuery.value)
    loginLogs.value = res.data?.records || []
    loginTotal.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

function handleOpSearch() {
  opQuery.value.pageNum = 1
  loadOpLogs()
}

function handleLoginSearch() {
  loginQuery.value.pageNum = 1
  loadLoginLogs()
}

function handleOpPageChange(page: number) {
  opQuery.value.pageNum = page
  loadOpLogs()
}

function handleLoginPageChange(page: number) {
  loginQuery.value.pageNum = page
  loadLoginLogs()
}

async function handleViewDiff(log: LogOperationVO) {
  const res = await getOperationLogDetail(log.id)
  diffData.value = res.data as LogOperationVO
  showDiff.value = true
}

function actionTagClass(action: string) {
  if (['create', 'import_start', 'create_grant', 'login'].includes(action)) return 'tag-success'
  if (['update', 'mark_important', 'assign_perm', 'change_supervisor', 'accept', 'submit', 'assign_supervisor', 'supervisor_assign'].includes(action)) return 'tag-warning'
  if (['delete', 'reject', 'revoke_grant', 'logout'].includes(action)) return 'tag-danger'
  if (['unmark_important', 'cancel', 'import_finish', 'export'].includes(action)) return 'tag-info'
  if (['assign_perm', 'change_supervisor', 'admin_force'].includes(action)) return 'tag-purple'
  return ''
}

function fmtTime(t: string) {
  if (!t) return '—'
  return t.replace('T', ' ').substring(0, 19)
}

function fmtRequestId(id: string) {
  if (!id) return '—'
  if (id.length > 8) return id.substring(0, 4) + '...' + id.substring(id.length - 4)
  return id
}

function formatDiffJson(str: string | null | undefined) {
  if (!str) return ''
  try {
    return JSON.stringify(JSON.parse(str), null, 2)
  } catch {
    return str
  }
}

onMounted(() => {
  loadOpLogs()
  getEmployeeList({ pageNum: 1, pageSize: 100 }).then(res => { operatorOptions.value = res.data?.records || [] }).catch(() => {})
})
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">📜 操作日志（log_operation）</div>
      <div class="page-subtitle">所有关键动作 before/after diff · 不可抵赖 · 数据范围由角色决定</div>
    </div>
  </div>

  <div class="tabs">
    <div :class="['tab', { active: activeTab === 'operation' }]" @click="activeTab = 'operation'; loadOpLogs()">📜 操作日志</div>
    <div :class="['tab', { active: activeTab === 'login' }]" @click="activeTab = 'login'; loadLoginLogs()">🔑 登录日志</div>
  </div>

  <!-- Operation Log Tab -->
  <template v-if="activeTab === 'operation'">
    <div class="filter-bar">
      <div>
        <label class="label">操作人</label>
        <select class="select" v-model="opQuery.operatorName" @change="handleOpSearch">
          <option value="">全部</option>
          <option v-for="e in operatorOptions" :key="e.id" :value="e.realName">{{ e.realName }} ({{ e.username }})</option>
        </select>
      </div>
      <div>
        <label class="label">对象类型</label>
        <select class="select" v-model="opQuery.targetType" @change="handleOpSearch">
          <option v-for="t in targetTypes" :key="t.value" :value="t.value">{{ t.label }}</option>
        </select>
      </div>
      <div>
        <label class="label">动作</label>
        <select class="select" v-model="opQuery.action" @change="handleOpSearch">
          <option v-for="a in actionOptions" :key="a.value" :value="a.value">{{ a.label }}</option>
        </select>
      </div>
      <div>
        <label class="label">时间范围</label>
        <el-date-picker v-model="opQuery.startTime" type="datetime" placeholder="开始时间" style="width:180px" value-format="YYYY-MM-DD HH:mm:ss" />
      </div>
      <div>
        <label class="label">关键词</label>
        <input class="input" v-model="opQuery.keyword" placeholder="对象 ID / IP / 备注" @keyup.enter="handleOpSearch" />
      </div>
      <div>
        <label class="label">是否成功</label>
        <select class="select" v-model="opQuery.success" @change="handleOpSearch">
          <option v-for="s in successOptions" :key="s.value" :value="s.value === '' ? null : s.value === 'true'">{{ s.label }}</option>
        </select>
      </div>
      <div class="filter-actions"><button class="btn btn-primary" @click="handleOpSearch">🔍 查询</button></div>
    </div>

    <table class="table">
      <thead><tr><th>请求 ID</th><th>操作人</th><th>动作</th><th>对象</th><th>对象 ID</th><th>结果</th><th>IP</th><th>时间</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-for="log in opLogs" :key="log.id" :style="log.success === false ? 'background:#fef2f2' : ''">
          <td><code style="font-size:11px">{{ fmtRequestId(log.requestId) }}</code></td>
          <td>{{ log.operatorName }}</td>
          <td><span :class="['tag', actionTagClass(log.action)]">{{ log.action }}</span></td>
          <td>{{ log.targetType }}</td>
          <td>{{ log.targetId || '—' }}</td>
          <td>
            <span v-if="log.success" class="tag tag-success">成功</span>
            <span v-else class="tag tag-danger">失败{{ log.failReason ? ' ' + log.failReason.substring(0, 20) : '' }}</span>
          </td>
          <td>{{ log.ip }}</td>
          <td>{{ fmtTime(log.createdAt) }}</td>
          <td class="table-actions">
            <a v-if="log.beforeData || log.afterData" href="javascript:void(0)" @click="handleViewDiff(log)">查看 diff</a>
            <a v-else href="javascript:void(0)" @click="handleViewDiff(log)">查看</a>
          </td>
        </tr>
      </tbody>
    </table>

    <div class="pagination" v-if="opTotal > opQuery.pageSize">
      <el-pagination background layout="prev, pager, next" :total="opTotal" :page-size="opQuery.pageSize" :current-page="opQuery.pageNum" @current-change="handleOpPageChange" />
    </div>
  </template>

  <!-- Login Log Tab -->
  <template v-if="activeTab === 'login'">
    <div class="filter-bar">
      <div>
        <label class="label">用户名</label>
        <input class="input" v-model="loginQuery.username" placeholder="用户名" @keyup.enter="handleLoginSearch" />
      </div>
      <div>
        <label class="label">登录 IP</label>
        <input class="input" v-model="loginQuery.loginIp" placeholder="IP 地址" @keyup.enter="handleLoginSearch" />
      </div>
      <div>
        <label class="label">是否成功</label>
        <select class="select" v-model="loginQuery.success" @change="handleLoginSearch">
          <option v-for="s in successOptions" :key="s.value" :value="s.value === '' ? null : s.value === 'true'">{{ s.label }}</option>
        </select>
      </div>
      <div>
        <label class="label">时间范围</label>
        <el-date-picker v-model="loginQuery.startTime" type="datetime" placeholder="开始时间" style="width:180px" value-format="YYYY-MM-DD HH:mm:ss" />
      </div>
      <div class="filter-actions"><button class="btn btn-primary" @click="handleLoginSearch">🔍 查询</button></div>
    </div>

    <table class="table">
      <thead><tr><th>ID</th><th>用户名</th><th>登录时间</th><th>登录 IP</th><th>User-Agent</th><th>结果</th><th>失败原因</th></tr></thead>
      <tbody>
        <tr v-for="log in loginLogs" :key="log.id" :style="log.success === false ? 'background:#fef2f2' : ''">
          <td>{{ log.id }}</td>
          <td>{{ log.username }}</td>
          <td>{{ fmtTime(log.loginAt) }}</td>
          <td>{{ log.loginIp }}</td>
          <td style="max-width:200px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap" :title="log.userAgent">{{ log.userAgent || '—' }}</td>
          <td>
            <span v-if="log.success" class="tag tag-success">成功</span>
            <span v-else class="tag tag-danger">失败</span>
          </td>
          <td>{{ log.failReason || '—' }}</td>
        </tr>
      </tbody>
    </table>

    <div class="pagination" v-if="loginTotal > loginQuery.pageSize">
      <el-pagination background layout="prev, pager, next" :total="loginTotal" :page-size="loginQuery.pageSize" :current-page="loginQuery.pageNum" @current-change="handleLoginPageChange" />
    </div>
  </template>

  <!-- Diff Dialog -->
  <el-dialog v-model="showDiff" title="🔍 日志详情" width="700px">
    <template v-if="diffData">
      <div class="dataflow" style="margin-bottom:16px">
        <span class="key">request_id</span>: {{ diffData.requestId }}
        <br><span class="key">operator</span>: {{ diffData.operatorName }} (id={{ diffData.operatorId }})
        <br><span class="key">action</span>: {{ diffData.action }}
        <br><span class="key">target</span>: {{ diffData.targetType }} / {{ diffData.targetId }}
        <br><span class="key">ip</span>: {{ diffData.ip }} · <span class="key">ua</span>: {{ diffData.userAgent || '—' }}
        <br><span class="key">created_at</span>: {{ fmtTime(diffData.createdAt) }}
        <br><span class="key">success</span>: {{ diffData.success ? '成功' : '失败' + (diffData.failReason ? ' — ' + diffData.failReason : '') }}
      </div>

      <div v-if="diffData.beforeData">
        <div class="card-title mb-2">─── before_data ───</div>
        <pre class="diff-block diff-before">{{ formatDiffJson(diffData.beforeData) }}</pre>
      </div>

      <div v-if="diffData.afterData" style="margin-top:12px">
        <div class="card-title mb-2">─── after_data ───</div>
        <pre class="diff-block diff-after">{{ formatDiffJson(diffData.afterData) }}</pre>
      </div>

      <div v-if="!diffData.beforeData && !diffData.afterData" style="color:var(--gray-500);margin-top:12px">
        此日志无 diff 数据
      </div>
    </template>
  </el-dialog>
</template>

<style scoped>
.key { color: var(--blue-500, #3b82f6); font-weight: 600; }
.dataflow { font-size: 13px; line-height: 1.8; }
.diff-block {
  background: #f8f9fa;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
  padding: 12px;
  font-size: 12.5px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 300px;
  overflow-y: auto;
}
.diff-before { border-left: 3px solid #f87171; }
.diff-after { border-left: 3px solid #34d399; }
.tag { display: inline-block; padding: 2px 8px; border-radius: 4px; font-size: 12px; font-weight: 500; }
.tag-success { color: #059669; background: #d1fae5; }
.tag-danger { color: #dc2626; background: #fee2e2; }
.tag-warning { color: #d97706; background: #fef3c7; }
.tag-info { color: #6b7280; background: #f3f4f6; }
.tag-purple { color: #7c3aed; background: #ede9fe; }
.mb-2 { margin-bottom: 8px; }
</style>
