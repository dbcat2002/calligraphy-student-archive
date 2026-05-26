import request from '@/utils/request'

// ===== Transfer =====

export interface TransferVO {
  id: number
  transferNo: string
  studentId: number
  studentName: string
  studentNo: string
  studentPhone: string
  initiatorId: number
  initiatorName: string
  initiatorTeamId: number
  initiatorTeamName: string
  fromOwnerId: number
  fromOwnerName: string
  fromStage: string
  toTeamId: number
  toTeamName: string
  toOwnerId: number
  toOwnerName: string
  toSupervisorId: number
  toSupervisorName: string
  transferType: string
  transferReason: string
  coreConcerns: string[]
  userPersonality: string[]
  currentStatusSummary: string[]
  recommendedFollowup: string
  bestContactPoint: string
  stageSummary: string
  riskAlert: string
  nextStepAdvice: string
  isDealt: number
  orderId: number
  status: string
  submittedAt: string
  acceptedAt: string
  rejectedAt: string
  cancelledAt: string
  rejectReason: string
  cancelReason: string
  remark: string
  createdAt: string
  logs: TransferLogVO[]
}

export interface TransferLogVO {
  id: number
  transferId: number
  fromStatus: string
  toStatus: string
  action: string
  operatorId: number
  operatorName: string
  reason: string
  createdAt: string
}

export interface TransferCreateDTO {
  studentId: number
  transferType: string
  toTeamId: number
  toOwnerId?: number
  transferReason?: string
  coreConcerns?: string[]
  userPersonality?: string[]
  currentStatusSummary?: string[]
  recommendedFollowup?: string
  bestContactPoint?: string
  stageSummary?: string
  riskAlert?: string
  nextStepAdvice?: string
  isDealt?: number
  orderId?: number
  remark?: string
}

export interface TransferQuery {
  status?: string
  transferType?: string
  keyword?: string
  initiatorId?: number
  toOwnerId?: number
  pageNum: number
  pageSize: number
}

export function createTransferDraft(data: TransferCreateDTO) {
  return request.post('/transfer/draft/create', data)
}

export function updateTransferDraft(id: number, data: TransferCreateDTO) {
  return request.put(`/transfer/${id}/draft`, data)
}

export function submitTransfer(id: number) {
  return request.post(`/transfer/${id}/submit`)
}

export function acceptTransfer(id: number) {
  return request.post(`/transfer/${id}/accept`)
}

export function rejectTransfer(id: number, reason: string) {
  return request.post(`/transfer/${id}/reject`, { reason })
}

export function cancelTransfer(id: number, reason?: string) {
  return request.post(`/transfer/${id}/cancel`, { reason })
}

export function supervisorAssignTransfer(id: number, ownerId: number) {
  return request.post(`/transfer/${id}/supervisor-assign`, { ownerId })
}

export function adminForceTransfer(data: TransferCreateDTO) {
  return request.post('/transfer/admin-force', data)
}

export function getTransferDetail(id: number) {
  return request.get(`/transfer/${id}`)
}

export function getTransferList(params: TransferQuery) {
  return request.get('/transfer/list', { params })
}

export function getMyPendingTransfers(params: { pageNum: number; pageSize: number }) {
  return request.get('/transfer/my-pending', { params })
}

export function getMyInitiatedTransfers(params: { pageNum: number; pageSize: number }) {
  return request.get('/transfer/my-initiated', { params })
}

export function getStudentTransferHistory(studentId: number) {
  return request.get(`/transfer/student/${studentId}/history`)
}
