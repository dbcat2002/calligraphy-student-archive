<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import {
  downloadChatTemplate,
  uploadChatImport,
  getChatImportBatchList,
  type ChatImportBatchVO
} from '@/api/chat'

const batches = ref<ChatImportBatchVO[]>([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const statusFilter = ref('')
const uploading = ref(false)
const pollingTimer = ref<any>(null)

async function fetchBatches() {
  try {
    const res = await getChatImportBatchList({
      status: statusFilter.value || undefined,
      pageNum: pageNum.value,
      pageSize: pageSize.value
    }) as any
    const d = res.data || res
    batches.value = d.records || []
    total.value = d.total || 0
  } catch {}
}

function handleUploadSuccess() {
  ElMessage.success('上传成功，正在异步解析...')
  fetchBatches()
  startPolling()
}

async function handleFileUpload(file: File) {
  uploading.value = true
  try {
    await uploadChatImport(file)
    handleUploadSuccess()
  } catch (e: any) {
    ElMessage.error(e.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

function onFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  if (input.files && input.files[0]) {
    handleFileUpload(input.files[0])
    input.value = ''
  }
}

function onDrop(e: DragEvent) {
  e.preventDefault()
  if (e.dataTransfer?.files && e.dataTransfer.files[0]) {
    handleFileUpload(e.dataTransfer.files[0])
  }
}

function onDragOver(e: DragEvent) {
  e.preventDefault()
}

async function handleDownload() {
  try {
    const res = await downloadChatTemplate() as any
    const blob = new Blob([res], { type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = '聊天记录导入模板.xlsx'
    a.click()
    URL.revokeObjectURL(url)
  } catch {
    ElMessage.error('下载模板失败')
  }
}

function startPolling() {
  if (pollingTimer.value) clearInterval(pollingTimer.value)
  pollingTimer.value = setInterval(() => {
    const hasParsing = batches.value.some(b => b.status === 'parsing')
    if (hasParsing) {
      fetchBatches()
    } else {
      clearInterval(pollingTimer.value)
      pollingTimer.value = null
    }
  }, 3000)
}

function statusLabel(s: string) {
  const map: Record<string, string> = { parsing: '解析中', done: '已完成', failed: '失败' }
  return map[s] || s
}
function statusTagType(s: string) {
  const map: Record<string, string> = { parsing: 'warning', done: 'success', failed: 'danger' }
  return map[s] || 'info'
}
function fmtTime(t: string) {
  if (!t) return '—'
  return t.replace('T', ' ').substring(0, 19)
}
function duration(start: string, end: string) {
  if (!start || !end) return '—'
  const s = new Date(start).getTime()
  const e = new Date(end).getTime()
  const sec = Math.floor((e - s) / 1000)
  if (sec < 60) return sec + 's'
  return Math.floor(sec / 60) + 'm ' + (sec % 60) + 's'
}
function progressPercent(batch: ChatImportBatchVO) {
  if (!batch.totalCount) return 0
  return Math.round(((batch.successCount + batch.failedCount + batch.duplicateCount) / batch.totalCount) * 100)
}

onMounted(() => {
  fetchBatches()
  startPolling()
})
</script>

<template>
  <div class="page-header">
    <div>
      <div class="page-title">💬 聊天记录导入</div>
      <div class="page-subtitle">Excel 流式上传 → 异步解析 → 学员/员工匹配 → 双重去重 → 入库</div>
    </div>
  </div>

  <div class="two-col">
    <div class="card">
      <div class="card-title mb-4">📥 上传文件</div>
      <div class="drop-zone"
        @drop="onDrop"
        @dragover="onDragOver"
        @click="($refs.fileInput as HTMLInputElement)?.click()">
        <div style="font-size:32px;opacity:.5;">📁</div>
        <div style="margin:8px 0 4px;">将聊天记录 Excel 拖到此处，或<a href="javascript:void(0)">点击上传</a></div>
        <div class="text-sm text-muted">支持 .xlsx 单文件最大 50MB · 单次最多 10 万条消息</div>
        <input ref="fileInput" type="file" accept=".xlsx" style="display:none" @change="onFileChange" />
      </div>
      <div class="banner banner-info mt-4">
        <span>ℹ️</span>
        <div>上传后立即返回批次号，解析<b>异步进行</b>，可在"批次列表"实时查看进度。一期仅处理 text 类型，其他类型字段保留但 UI 显示"暂不支持"。</div>
      </div>

      <button class="btn btn-danger mt-3" @click="handleDownload">⬇️ 下载聊天记录模板</button>
    </div>

    <div class="card">
      <div class="card-title mb-3">⚙️ 导入流程说明</div>
      <ol style="padding-left:20px;line-height:2;">
        <li>上传 → 落地文件 → 创建 chat_import_batch (status=parsing)</li>
        <li>异步线程消费：EasyExcel 流式读取，每 1000 行一批</li>
        <li>每批：
          <ul style="padding-left:20px">
            <li>学员匹配：external_customer_id &gt; phone &gt; wechat_id</li>
            <li>员工匹配：account → user_id</li>
            <li>计算 content_hash (MD5)</li>
            <li>双重去重：external_message_id + content_hash</li>
            <li>批量 insert chat_message（每 1000 一事务）</li>
          </ul>
        </li>
        <li>失败行写 chat_import_error</li>
        <li>完成更新 batch.status=done + 三个计数</li>
      </ol>
    </div>
  </div>

  <!-- 批次列表 -->
  <div class="card mt-4">
    <div class="card-header">
      <div class="card-title">📜 历史批次</div>
      <div class="flex gap-2">
        <el-select v-model="statusFilter" placeholder="全部状态" clearable style="width:140px" @change="fetchBatches">
          <el-option value="parsing" label="解析中" />
          <el-option value="done" label="已完成" />
          <el-option value="failed" label="失败" />
        </el-select>
      </div>
    </div>
    <el-table :data="batches" stripe style="width:100%">
      <el-table-column prop="batchNo" label="批次号" width="160" />
      <el-table-column prop="fileName" label="文件名" min-width="200" />
      <el-table-column prop="totalCount" label="总数" width="80" align="center" />
      <el-table-column label="成功" width="80" align="center">
        <template #default="{ row }">
          <span class="text-success">{{ row.successCount || 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column label="重复" width="80" align="center">
        <template #default="{ row }">
          <span class="text-warning">{{ row.duplicateCount || 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column label="失败" width="80" align="center">
        <template #default="{ row }">
          <span class="text-danger">{{ row.failedCount || 0 }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="140" align="center">
        <template #default="{ row }">
          <el-tag v-if="row.status !== 'parsing'" :type="statusTagType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
          <div v-else>
            <el-tag type="warning" size="small">解析中 {{ progressPercent(row) }}%</el-tag>
            <div style="height:4px;background:var(--gray-100);border-radius:2px;margin-top:4px;width:100px;">
              <div :style="{ width: progressPercent(row) + '%', height: '100%', background: 'var(--warning)', borderRadius: '2px' }"></div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="operatorName" label="操作人" width="100" />
      <el-table-column label="开始时间" width="120">
        <template #default="{ row }">{{ fmtTime(row.startedAt).substring(5) }}</template>
      </el-table-column>
      <el-table-column label="耗时" width="100">
        <template #default="{ row }">{{ duration(row.startedAt, row.finishedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="140">
        <template #default="{ row }">
          <router-link v-if="row.status === 'done'" :to="`/chat/import-batch/${row.id}`" class="text-link">查看</router-link>
          <a v-if="row.status === 'done' && row.failedCount > 0" href="javascript:void(0)" class="text-link ml-2">错误明细</a>
          <a v-if="row.status === 'parsing'" href="javascript:void(0)" class="text-link">查看进度</a>
          <a v-if="row.status === 'failed'" href="javascript:void(0)" class="text-link">查看原因</a>
        </template>
      </el-table-column>
    </el-table>

    <div style="margin-top:12px;text-align:right">
      <el-pagination
        v-model:current-page="pageNum"
        :page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="fetchBatches"
      />
    </div>
  </div>
</template>

<style scoped>
.drop-zone {
  border: 2px dashed var(--gray-300);
  border-radius: 8px;
  padding: 32px;
  text-align: center;
  background: var(--gray-50);
  cursor: pointer;
  transition: border-color 0.2s;
}
.drop-zone:hover {
  border-color: var(--primary-500);
}
.mb-3 { margin-bottom: 12px; }
.mb-4 { margin-bottom: 16px; }
.mt-3 { margin-top: 12px; }
.mt-4 { margin-top: 16px; }
.ml-2 { margin-left: 8px; }
.flex { display: flex; }
.gap-2 { gap: 8px; }
.text-sm { font-size: 13px; }
.text-muted { color: var(--gray-500); }
.text-success { color: var(--success); }
.text-warning { color: var(--warning); }
.text-danger { color: var(--danger); }
.text-link { color: var(--primary-500); text-decoration: none; }
</style>
