<script setup lang="ts">
import { ref, onMounted, watch, computed, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getChatMessages,
  getConversations,
  markChatImportant,
  unmarkChatImportant,
  type ChatMessageVO,
  type ConversationSummary
} from '@/api/chat'

const props = defineProps<{
  studentId: number
  studentName?: string
  studentNo?: string
}>()

const conversations = ref<ConversationSummary | null>(null)
const messages = ref<ChatMessageVO[]>([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(50)
const loading = ref(false)

// Filters
const selectedEmployeeId = ref<number | null>(null)
const selectedConversation = ref<string>('all') // 'all' | 'important' | employee_id | 'system'
const keyword = ref('')
const timeRange = ref<string[]>([])
const onlyImportant = ref(false)
const batchId = ref<number | undefined>(undefined)

// Scroll
const messageArea = ref<HTMLElement | null>(null)

const conversationTitle = computed(() => {
  if (selectedConversation.value === 'all') return '全部消息'
  if (selectedConversation.value === 'important') return '重点消息'
  if (selectedConversation.value === 'system') return '系统消息'
  const conv = conversations.value?.conversations.find(
    c => String(c.employeeId) === selectedConversation.value
  )
  return conv ? `与 ${conv.employeeName}对话` : '消息'
})

async function fetchConversations() {
  try {
    const res = await getConversations(props.studentId) as any
    conversations.value = (res.data || res) as ConversationSummary
  } catch {}
}

async function fetchMessages() {
  loading.value = true
  try {
    const params: any = {
      studentId: props.studentId,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    }
    if (selectedConversation.value === 'important') {
      params.onlyImportant = 'true'
    } else if (selectedConversation.value === 'system') {
      params.conversationId = 'system'
    } else if (selectedConversation.value !== 'all') {
      params.employeeId = Number(selectedConversation.value)
    }
    if (keyword.value) params.keyword = keyword.value
    if (onlyImportant.value) params.onlyImportant = 'true'
    if (timeRange.value?.length === 2) {
      params.timeStart = timeRange.value[0]
      params.timeEnd = timeRange.value[1]
    }
    if (batchId.value) params.batchId = batchId.value

    const res = await getChatMessages(params) as any
    const d = res.data || res
    messages.value = d.records || []
    total.value = d.total || 0

    await nextTick()
    scrollToBottom()
  } finally {
    loading.value = false
  }
}

function scrollToBottom() {
  if (messageArea.value) {
    messageArea.value.scrollTop = messageArea.value.scrollHeight
  }
}

function selectConversation(key: string) {
  selectedConversation.value = key
  pageNum.value = 1
  fetchMessages()
}

function toggleImportant(msg: ChatMessageVO) {
  if (msg.isImportant) {
    unmarkChatImportant(msg.id).then(() => {
      msg.isImportant = 0
      msg.importantReason = ''
      ElMessage.success('已取消重点')
    })
  } else {
    ElMessageBox.prompt('标记重点原因（可选）', '标记重点', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPlaceholder: '输入标记原因...'
    }).then(({ value }) => {
      markChatImportant(msg.id, value).then(() => {
        msg.isImportant = 1
        msg.importantReason = value
        ElMessage.success('已标记重点')
        fetchConversations()
      })
    }).catch(() => {})
  }
}

function fmtTime(t: string) {
  if (!t) return ''
  return t.replace('T', ' ').substring(11, 16)
}

function fmtDate(t: string) {
  if (!t) return ''
  return t.replace('T', ' ').substring(0, 10)
}

function groupByDate(msgs: ChatMessageVO[]) {
  const groups: { date: string; msgs: ChatMessageVO[] }[] = []
  let current = ''
  for (const m of msgs) {
    const d = fmtDate(m.messageTime)
    if (d !== current) {
      current = d
      groups.push({ date: d, msgs: [m] })
    } else {
      groups[groups.length - 1].msgs.push(m)
    }
  }
  return groups
}

const groupedMessages = computed(() => groupByDate(messages.value))

// Avatar colors
const avatarColors = ['#fb7185', '#10b981', '#6366f1', '#f59e0b', '#0ea5e9', '#8b5cf6']
function avatarColor(id: number | null) {
  if (!id) return '#94a3b8'
  return avatarColors[id % avatarColors.length]
}
function avatarLetter(name: string) {
  return name ? name[0] : '?'
}

onMounted(() => {
  fetchConversations()
  fetchMessages()
})

watch(() => props.studentId, () => {
  selectedConversation.value = 'all'
  fetchConversations()
  fetchMessages()
})
</script>

<template>
  <div class="chat-wrap">
    <!-- Left: Conversation List -->
    <div class="chat-list">
      <div class="chat-list-search">
        <el-input v-model="keyword" placeholder="搜索消息内容" size="small" @keyup.enter="fetchMessages" clearable>
          <template #prefix>🔍</template>
        </el-input>
      </div>

      <!-- Important -->
      <div class="chat-conv" :class="{ active: selectedConversation === 'important' }" @click="selectConversation('important')">
        <div style="font-size:18px">⭐</div>
        <div>
          <div class="chat-conv-name">重点消息</div>
          <div class="chat-conv-last">{{ conversations?.totalImportant || 0 }} 条已标记重点</div>
        </div>
      </div>

      <!-- All -->
      <div class="chat-conv" :class="{ active: selectedConversation === 'all' }" @click="selectConversation('all')">
        <div style="font-size:18px">💬</div>
        <div>
          <div class="chat-conv-name">全部消息</div>
          <div class="chat-conv-last">{{ conversations?.totalMessages || 0 }} 条</div>
        </div>
      </div>

      <!-- Employee conversations -->
      <div v-for="conv in conversations?.conversations" :key="conv.employeeId ?? 'system'"
        class="chat-conv"
        :class="{ active: selectedConversation === String(conv.employeeId) }"
        @click="selectConversation(String(conv.employeeId))">
        <div class="avatar-circle avatar-sm" :style="{ background: conv.employeeName === '系统消息' ? '#94a3b8' : avatarColor(conv.employeeId) }">
          {{ conv.employeeName === '系统消息' ? '🔔' : avatarLetter(conv.employeeName) }}
        </div>
        <div style="flex:1">
          <div class="chat-conv-name">与 {{ conv.employeeName }}对话</div>
          <div class="chat-conv-last">{{ conv.lastMessage ? (conv.lastMessage.length > 20 ? conv.lastMessage.substring(0, 20) + '...' : conv.lastMessage) : '' }}</div>
          <div class="chat-conv-meta">{{ conv.messageCount }} 条 · ⭐ {{ conv.importantCount }} · {{ fmtTime(conv.lastMessageTime || '') }}</div>
        </div>
      </div>
    </div>

    <!-- Right: Message Area -->
    <div class="chat-area">
      <!-- Toolbar -->
      <div class="chat-toolbar-bar">
        <div class="flex items-center gap-2">
          <el-date-picker v-model="timeRange" type="daterange" size="small" start-placeholder="开始日期" end-placeholder="结束日期" style="width:240px" @change="fetchMessages" />
          <el-checkbox v-model="onlyImportant" @change="fetchMessages">仅看重点 ({{ conversations?.totalImportant || 0 }})</el-checkbox>
        </div>
        <div class="text-sm text-muted">
          ⌨️ 一期仅查看，<b>不支持发送</b>
        </div>
      </div>

      <!-- Header -->
      <div class="chat-header">
        <div class="flex items-center gap-2">
          <div>
            <div style="font-weight:500">{{ conversationTitle }}</div>
            <div class="text-sm text-muted">{{ total }} 条消息</div>
          </div>
        </div>
      </div>

      <!-- Messages -->
      <div ref="messageArea" class="chat-msgs" v-loading="loading">
        <template v-for="group in groupedMessages" :key="group.date">
          <div class="chat-day"><span>{{ group.date }}</span></div>

          <template v-for="msg in group.msgs" :key="msg.id">
            <!-- System message -->
            <div v-if="msg.senderType === 'system'" class="chat-msg system">
              <div class="chat-bubble">{{ msg.textContent }}</div>
            </div>

            <!-- Student message (left) -->
            <div v-else-if="msg.senderType === 'student'" class="chat-msg">
              <div class="avatar-circle avatar-sm" :style="{ background: '#fb7185' }">{{ avatarLetter(msg.senderName) }}</div>
              <div>
                <div class="chat-bubble" :class="{ starred: msg.isImportant }">
                  {{ msg.messageType === 'text' ? msg.textContent : '📎 暂不支持的消息类型（' + msg.messageType + '）' }}
                </div>
                <div class="chat-meta">
                  {{ msg.senderName }} · {{ fmtTime(msg.messageTime) }}
                  <a v-if="msg.isImportant" href="javascript:void(0)" @click="toggleImportant(msg)"> · ⭐ {{ msg.importantReason }}</a>
                  <a v-else href="javascript:void(0)" @click="toggleImportant(msg)"> · 标重点</a>
                </div>
              </div>
            </div>

            <!-- Employee message (right) -->
            <div v-else class="chat-msg right">
              <div>
                <div class="chat-bubble" :class="{ starred: msg.isImportant }">
                  {{ msg.messageType === 'text' ? msg.textContent : '📎 暂不支持的消息类型（' + msg.messageType + '）' }}
                </div>
                <div class="chat-meta">
                  {{ msg.senderName }} · {{ fmtTime(msg.messageTime) }}
                  <span v-if="msg.batchNo"> · 来源批次 {{ msg.batchNo }}</span>
                  <a v-if="msg.isImportant" href="javascript:void(0)" @click="toggleImportant(msg)"> · ⭐ {{ msg.importantReason }}</a>
                  <a v-else href="javascript:void(0)" @click="toggleImportant(msg)"> · 标重点</a>
                </div>
              </div>
              <div class="avatar-circle avatar-sm" :style="{ background: avatarColor(msg.employeeId) }">{{ avatarLetter(msg.senderName) }}</div>
            </div>
          </template>
        </template>
      </div>

      <!-- Bottom bar -->
      <div class="chat-toolbar">
        <span class="text-sm text-muted">📊 当前会话 {{ total }} 条 · 已加载 {{ messages.length }} 条</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.chat-wrap {
  display: flex;
  border: 1px solid var(--gray-200);
  border-radius: 8px;
  overflow: hidden;
  height: 600px;
  background: #fff;
}

.chat-list {
  width: 260px;
  border-right: 1px solid var(--gray-200);
  overflow-y: auto;
  background: var(--gray-50);
  flex-shrink: 0;
}

.chat-list-search {
  padding: 12px;
}

.chat-conv {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  cursor: pointer;
  border-bottom: 1px solid var(--gray-100);
  transition: background 0.15s;
}
.chat-conv:hover { background: #f0f0f0; }
.chat-conv.active { background: #e8f4fd; }

.chat-conv-name { font-size: 13.5px; font-weight: 500; color: var(--gray-800); }
.chat-conv-last { font-size: 12px; color: var(--gray-500); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 160px; }
.chat-conv-meta { font-size: 11px; color: var(--gray-400); margin-top: 2px; }

.chat-area {
  flex: 1;
  display: flex;
  flex-direction: column;
}

.chat-toolbar-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 16px;
  border-bottom: 1px solid var(--gray-200);
  background: #fafafa;
}

.chat-header {
  padding: 10px 16px;
  border-bottom: 1px solid var(--gray-200);
  background: #fff;
}

.chat-msgs {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
}

.chat-day {
  text-align: center;
  margin: 12px 0;
}
.chat-day span {
  display: inline-block;
  padding: 2px 12px;
  background: var(--gray-100);
  border-radius: 10px;
  font-size: 12px;
  color: var(--gray-500);
}

.chat-msg {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
  align-items: flex-start;
}
.chat-msg.right {
  flex-direction: row-reverse;
}
.chat-msg.system {
  justify-content: center;
}
.chat-msg.system .chat-bubble {
  background: var(--gray-100);
  color: var(--gray-500);
  font-size: 12px;
  border-radius: 10px;
  display: inline-block;
  padding: 3px 12px;
}

.chat-bubble {
  max-width: 400px;
  padding: 8px 12px;
  border-radius: 8px;
  font-size: 13.5px;
  line-height: 1.6;
  word-break: break-word;
  background: #f0f0f0;
  color: var(--gray-800);
}
.chat-msg.right .chat-bubble {
  background: #95ec69;
  color: #000;
}
.chat-bubble.starred {
  box-shadow: 0 0 0 2px #f59e0b;
}
.chat-bubble.unsupported {
  color: var(--gray-400);
  font-style: italic;
}

.chat-meta {
  font-size: 11px;
  color: var(--gray-400);
  margin-top: 2px;
}
.chat-meta a {
  color: var(--primary-400);
  text-decoration: none;
}
.chat-meta a:hover {
  text-decoration: underline;
}

.chat-toolbar {
  padding: 6px 16px;
  border-top: 1px solid var(--gray-200);
  background: #fafafa;
  display: flex;
  align-items: center;
}

.avatar-circle {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-weight: 500;
  font-size: 14px;
  flex-shrink: 0;
}
.avatar-sm {
  width: 32px;
  height: 32px;
  font-size: 13px;
}

.flex { display: flex; }
.items-center { align-items: center; }
.gap-2 { gap: 8px; }
.text-sm { font-size: 13px; }
.text-muted { color: var(--gray-500); }
</style>
