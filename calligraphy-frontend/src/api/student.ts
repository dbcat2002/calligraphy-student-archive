import request from '@/utils/request'

// ===== Student =====

export interface StudentListVO {
  id: number
  studentNo: string
  name: string
  wechatNickname: string
  phone: string
  currentStage: string
  currentTeamName: string
  currentOwnerName: string
  currentSupervisorName: string
  intentLevel: string
  dealStatus: string
  userStatus: string
  riskStatus: string
  assignmentStatus: string
  tags: TagBriefVO[]
  lastFollowupAt: string
}

export interface TagBriefVO {
  id: number
  tagName: string
  tagColor: string
  tagCategory: string
  sourceType: string
}

export interface StudentDetailVO {
  id: number
  studentNo: string
  name: string
  wechatNickname: string
  phone: string
  wechatId: string
  externalCustomerId: string
  city: string
  ageRange: string
  sourceChannel: string
  gender: string
  age: number
  birthday: string
  occupation: string
  maritalStatus: string
  isRetired: number
  freeTimeSlots: string
  memberDockingDate: string
  initialOverview: string
  currentStage: string
  currentTeamId: number
  currentTeamName: string
  currentOwnerId: number
  currentOwnerName: string
  currentSupervisorId: number
  currentSupervisorName: string
  trainingCampPeriod: string
  assignmentStatus: string
  userStatus: string
  enrollmentDate: string
  riskStatus: string
  intentLevel: string
  dealStatus: string
  purchasedProducts: string
  activityLevel: string
  serviceParticipation: string
  classIntegration: string
  currentSatisfaction: string
  bestPoint: string
  worstPoint: string
  teacherTrust: string
  classTeacherTrust: string
  communityBelonging: string
  willingToShare: string
  spreadWillingness: string
  emotionalValueNeed: string
  companionshipNeed: string
  paymentAbility: string
  needFocusFollowup: number
  historicalConsumption: string
  priceSensitivity: string
  highTicketAcceptance: string
  suitableAsCase: number
  interestedMemberBenefit: string
  remark: string
  lastFollowupAt: string
  createdAt: string
  tagsByCategory: Record<string, TagBriefVO[]>
  giftProducts: GiftProductVO[]
  permissionLevel: string
}

export interface StudentQuery {
  keyword?: string
  currentStage?: string
  teamId?: number
  ownerId?: number
  intentLevel?: string
  riskStatus?: string
  dealStatus?: string
  userStatus?: string
  tagId?: number
  assignmentStatus?: string
  trainingCampPeriod?: string
  sourceChannel?: string
  pageNum: number
  pageSize: number
}

export interface StudentGrowthVO {
  learningDays: number
  currentUserStatus: string
  currentRiskStatus: string
  lastInteractionTime: string
  currentAdvice: string
}

export interface OwnerHistoryVO {
  id: number
  studentId: number
  ownerId: number
  ownerName: string
  supervisorId: number
  supervisorName: string
  teamId: number
  teamName: string
  stage: string
  startedAt: string
  endedAt: string
  sourceType: string
  sourceRefId: number
  operatorId: number
  operatorName: string
}

export interface StageHistoryVO {
  id: number
  studentId: number
  stage: string
  teamId: number
  teamName: string
  ownerId: number
  ownerName: string
  period: string
  startedAt: string
  endedAt: string
  sourceType: string
}

export interface LifecycleEventVO {
  id: number
  studentId: number
  eventType: string
  eventName: string
  eventTime: string
  refId: number
  refType: string
  metadata: string
  operatorId: number
  operatorName: string
}

export function getStudentList(params: StudentQuery) {
  return request.get('/student/list', { params })
}

export function getStudentDetail(id: number) {
  return request.get(`/student/${id}`)
}

export function createStudent(data: any) {
  return request.post('/student', data)
}

export function updateStudent(id: number, data: any) {
  return request.put(`/student/${id}`, data)
}

export function deleteStudent(id: number) {
  return request.delete(`/student/${id}`)
}

export function getStudentGrowth(id: number) {
  return request.get(`/student/${id}/growth`)
}

export function getOwnerHistory(studentId: number) {
  return request.get(`/student/${studentId}/owner-history`)
}

export function getStageHistory(studentId: number) {
  return request.get(`/student/${studentId}/stage-history`)
}

export function getLifecycleEvents(studentId: number) {
  return request.get(`/student/${studentId}/lifecycle`)
}

// ===== ServiceRecord =====

export interface ServiceRecordVO {
  id: number
  studentId: number
  ownerId: number
  ownerName: string
  stage: string
  content: string
  serviceType: string
  intentLevelSnapshot: string
  riskStatusSnapshot: string
  nextFollowupAt: string
  createdAt: string
}

export function getServiceRecords(studentId: number) {
  return request.get(`/student/${studentId}/service-records`)
}

export function createServiceRecord(studentId: number, data: any) {
  return request.post(`/student/${studentId}/service-records`, data)
}

export function updateServiceRecord(studentId: number, id: number, data: any) {
  return request.put(`/student/${studentId}/service-records/${id}`, data)
}

export function deleteServiceRecord(studentId: number, id: number) {
  return request.delete(`/student/${studentId}/service-records/${id}`)
}

// ===== Tag =====

export interface TagVO {
  id: number
  tagName: string
  tagColor: string
  tagCategory: string
  sortOrder: number
  status: number
  createdAt: string
}

export function getTagList() {
  return request.get('/tag/list')
}

export function createTag(data: any) {
  return request.post('/tag', data)
}

export function updateTag(id: number, data: any) {
  return request.put(`/tag/${id}`, data)
}

export function deleteTag(id: number) {
  return request.delete(`/tag/${id}`)
}

export function addStudentTags(studentId: number, tagIds: number[]) {
  return request.post(`/tag/student/${studentId}`, { tagIds })
}

export function removeStudentTag(studentId: number, tagId: number) {
  return request.delete(`/tag/student/${studentId}/${tagId}`)
}

// ===== GiftProduct =====

export interface GiftProductVO {
  id: number
  productName: string
  giftDate: string
  validUntil: string
  status: string
  grantedByName: string
  remark: string
}

export function getGiftProducts(studentId: number) {
  return request.get(`/student/${studentId}/gifts`)
}

export function createGiftProduct(studentId: number, data: any) {
  return request.post(`/student/${studentId}/gifts`, data)
}

export function updateGiftProduct(studentId: number, id: number, data: any) {
  return request.put(`/student/${studentId}/gifts/${id}`, data)
}

export function deleteGiftProduct(studentId: number, id: number) {
  return request.delete(`/student/${studentId}/gifts/${id}`)
}

// ===== Import =====

export interface ImportBatchVO {
  id: number
  batchNo: string
  fileName: string
  importType: string
  defaultTeamId: number
  defaultTeamName: string
  defaultOwnerId: number
  defaultOwnerName: string
  defaultSupervisorId: number
  defaultSupervisorName: string
  defaultStage: string
  defaultPeriod: string
  defaultSourceChannel: string
  duplicateStrategy: string
  totalCount: number
  successCount: number
  failedCount: number
  duplicateCount: number
  unassignedCount: number
  status: string
  operatorId: number
  operatorName: string
  startedAt: string
  finishedAt: string
  errorSummary: string
  createdAt: string
}

export interface ImportErrorVO {
  id: number
  batchId: number
  rowNumber: number
  rawData: string
  errorType: string
  errorMessage: string
  createdAt: string
}

export function downloadTemplate() {
  return request.get('/student-import/template', { responseType: 'blob' })
}

export function uploadImport(formData: FormData) {
  return request.post('/student-import/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 60000
  })
}

export function getImportBatch(batchId: number) {
  return request.get(`/student-import/batch/${batchId}`)
}

export function getImportBatchList(params: { pageNum: number; pageSize: number }) {
  return request.get('/student-import/batch/list', { params })
}

export function getImportErrors(batchId: number, params: { pageNum: number; pageSize: number }) {
  return request.get(`/student-import/batch/${batchId}/errors`, { params })
}

export function exportErrors(batchId: number) {
  return request.get(`/student-import/batch/${batchId}/errors/export`, { responseType: 'blob' })
}

// ===== Batch Assign (Unassigned Pool) =====

export interface BatchAssignDTO {
  studentIds: number[]
  ownerId: number
  distributionMode: string
}

export function batchAssignStudents(data: BatchAssignDTO) {
  return request.post('/student/unassigned/assign', data)
}
