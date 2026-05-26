import request from '@/utils/request'

// ===== Chat Import Batch =====

export interface ChatImportBatchVO {
  id: number
  batchNo: string
  fileName: string
  totalCount: number
  successCount: number
  failedCount: number
  duplicateCount: number
  status: string
  operatorId: number
  operatorName: string
  startedAt: string
  finishedAt: string
  errorSummary: string
  createdAt: string
}

export interface ChatImportErrorVO {
  id: number
  batchId: number
  rowNumber: number
  rawData: string
  errorType: string
  errorMessage: string
  createdAt: string
}

// ===== Chat Message =====

export interface ChatMessageVO {
  id: number
  batchId: number
  studentId: number
  employeeId: number
  employeeName: string
  conversationId: string
  externalMessageId: string
  senderType: string
  senderName: string
  messageTime: string
  messageType: string
  textContent: string
  rawContent: string
  mediaUrl: string
  isImportant: number
  importantReason: string
  importantMarkedBy: number
  importantMarkedAt: string
  batchNo: string
  remark: string
  createdAt: string
}

export interface ChatMessageQueryDTO {
  studentId?: number
  employeeId?: number
  conversationId?: string
  keyword?: string
  onlyImportant?: string
  batchId?: number
  timeStart?: string
  timeEnd?: string
  pageNum?: number
  pageSize?: number
}

export interface ConversationSummary {
  totalMessages: number
  totalImportant: number
  conversations: {
    employeeId: number | null
    employeeName: string
    messageCount: number
    importantCount: number
    lastMessage?: string
    lastMessageTime?: string
  }[]
}

// ===== API Functions =====

export function downloadChatTemplate() {
  return request({
    url: '/chat/template',
    method: 'get',
    responseType: 'blob'
  })
}

export function uploadChatImport(file: File) {
  const formData = new FormData()
  formData.append('file', file)
  return request({
    url: '/chat/import/upload',
    method: 'post',
    data: formData,
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function getChatImportBatch(batchId: number) {
  return request({ url: `/chat/import/batch/${batchId}`, method: 'get' })
}

export function getChatImportBatchList(params: { status?: string; pageNum?: number; pageSize?: number }) {
  return request({ url: '/chat/import/batch/list', method: 'get', params })
}

export function getChatImportErrors(batchId: number, params?: { pageNum?: number; pageSize?: number }) {
  return request({ url: `/chat/import/batch/${batchId}/errors`, method: 'get', params })
}

export function getChatMessages(data: ChatMessageQueryDTO) {
  return request({ url: '/chat/messages/by-student', method: 'post', data })
}

export function getConversations(studentId: number) {
  return request({ url: '/chat/messages/conversations', method: 'get', params: { studentId } })
}

export function markChatImportant(messageId: number, reason?: string) {
  return request({ url: `/chat/message/${messageId}/mark-important`, method: 'post', data: { reason } })
}

export function unmarkChatImportant(messageId: number) {
  return request({ url: `/chat/message/${messageId}/unmark-important`, method: 'post' })
}
