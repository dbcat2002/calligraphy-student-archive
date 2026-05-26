import request from '@/utils/request'

// ===== Opportunity =====

export interface OpportunityVO {
  id: number
  oppNo: string
  studentId: number
  studentName: string
  ownerId: number
  ownerName: string
  productType: string
  intentLevel: string
  expectedAmount: number
  expectedDealAt: string
  status: string
  description: string
  nextAction: string
  createdAt: string
}

export interface OpportunityQueryDTO {
  studentId?: number
  studentName?: string
  productType?: string
  intentLevel?: string
  status?: string
  pageNum: number
  pageSize: number
}

export interface OpportunityCreateDTO {
  studentId: number
  ownerId?: number
  productType?: string
  intentLevel?: string
  expectedAmount?: number
  expectedDealAt?: string
  description?: string
  nextAction?: string
}

export interface OpportunityUpdateDTO {
  productType?: string
  intentLevel?: string
  expectedAmount?: number
  expectedDealAt?: string
  status?: string
  description?: string
  nextAction?: string
}

export function getOpportunityList(data: OpportunityQueryDTO) {
  return request.post('/opportunity/list', data)
}

export function createOpportunity(data: OpportunityCreateDTO) {
  return request.post('/opportunity/create', data)
}

export function updateOpportunity(id: number, data: OpportunityUpdateDTO) {
  return request.put(`/opportunity/${id}`, data)
}

export function getOpportunityDetail(id: number) {
  return request.get(`/opportunity/${id}`)
}

export function getOpportunitiesByStudent(studentId: number) {
  return request.get(`/opportunity/student/${studentId}`)
}
